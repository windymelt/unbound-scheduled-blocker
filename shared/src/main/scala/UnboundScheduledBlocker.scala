import java.nio.file.{Files, Path}
import java.time.{DayOfWeek, LocalDateTime, LocalTime}
import scala.jdk.CollectionConverters.*
import scala.sys.process.*

/** A single restriction. The time range includes its start and excludes its end. A range that crosses midnight belongs to
  * the day it starts on.
  */
case class Rule(view: String, days: Set[DayOfWeek], start: LocalTime, end: LocalTime, domains: Set[String]):
  def isActive(now: LocalDateTime): Boolean =
    val time  = now.toLocalTime
    val today = days(now.getDayOfWeek)
    if start.isBefore(end) then today && !time.isBefore(start) && time.isBefore(end)
    else (today && !time.isBefore(start)) || (days(now.getDayOfWeek.minus(1)) && time.isBefore(end))

object Rule:
  private val names = DayOfWeek.values.map(d => d.name.take(3).toLowerCase -> d).toMap

  private def day(s: String): DayOfWeek = names.getOrElse(s, throw IllegalArgumentException(s"invalid day: $s"))

  private def days(s: String): Set[DayOfWeek] = s match
    case "daily" => DayOfWeek.values.toSet
    case _ =>
      s.split(",").flatMap {
        case s"$from-$to" => Iterator.iterate(day(from))(_.plus(1)).take((day(to).getValue - day(from).getValue + 7) % 7 + 1)
        case one          => Iterator(day(one))
      }.toSet

  def parse(line: String): Rule = line.trim.split("\\s+").toList match
    case view :: d :: s"$start-$end" :: domains if domains.nonEmpty =>
      val (s, e) = (LocalTime.parse(start), LocalTime.parse(end))
      require(s != e, "start and end are the same")
      Rule(view, days(d), s, e, domains.map(_.toLowerCase.stripSuffix(".")).toSet)
    case _ => throw IllegalArgumentException("expected: view days start-end domain...")

/** The contents of rules.conf. The rules are evaluated in the local time of the time zone. */
case class Config(timezone: Timezone, rules: Seq[Rule])

object Config:
  /** Reads the lines of rules.conf. Throws IllegalArgumentException if a line is invalid or the time zone is not set
    * exactly once.
    */
  def parse(lines: Seq[String]): Config =
    val entries = for (line, i) <- lines.zipWithIndex; body = line.takeWhile(_ != '#').trim if !body.isEmpty
    yield i + 1 -> atLine(i + 1)(entry(body))
    val rules = entries.collect { case (_, rule: Rule) => rule }
    entries.collect { case (n, timezone: Timezone) => n -> timezone } match
      case Seq((_, timezone)) => Config(timezone, rules)
      case Seq()              => throw IllegalArgumentException("timezone is required, e.g. \"timezone Asia/Tokyo\"")
      case Seq(_, (n, _), _*) => atLine(n)(throw IllegalArgumentException("timezone is already set"))

  private def entry(body: String): Timezone | Rule = body.split("\\s+").toList match
    case "timezone" :: name :: Nil => Timezone(name)
    case _                         => Rule.parse(body)

  private def atLine[A](n: Int)(body: => A): A =
    try body
    catch case e: Exception => throw IllegalArgumentException(s"line $n: ${e.getMessage}", e)

def desired(rules: Seq[Rule], view: String, now: LocalDateTime): Set[String] =
  rules.filter(r => r.view == view && r.isActive(now)).flatMap(_.domains).toSet

/** Calls unbound-control. The environment variable UNBOUND_CONF sets the path of unbound.conf. */
object Unbound:
  private val base = "unbound-control" +: sys.env.get("UNBOUND_CONF").toSeq.flatMap(Seq("-c", _))

  def blocked(view: String): Set[String] =
    (base ++ Seq("view_list_local_zones", view)).!!.linesIterator.map(_.split("\\s+").toList).collect {
      case zone :: "always_nxdomain" :: Nil => zone.stripSuffix(".")
    }.toSet

  def block(view: String, d: String): Unit   = (base ++ Seq("-q", "view_local_zone", view, d, "always_nxdomain")).!!
  def unblock(view: String, d: String): Unit = (base ++ Seq("-q", "view_local_zone_remove", view, d)).!!

@main def unboundScheduledBlocker(config: String, at: String*): Unit =
  try
    val Config(timezone, rules) = Config.parse(Files.readAllLines(Path.of(config)).asScala.toSeq)
    val now                     = at.headOption.fold(timezone.now())(LocalDateTime.parse(_))
    for view <- rules.map(_.view).distinct do
      val want = desired(rules, view, now)
      if at.nonEmpty then println(s"$view: ${if want.isEmpty then "(none)" else want.toSeq.sorted.mkString(" ")}")
      else
        val have = Unbound.blocked(view)
        (want -- have).foreach { d => Unbound.block(view, d); println(s"block $view $d") }
        (have -- want).foreach { d => Unbound.unblock(view, d); println(s"unblock $view $d") }
  catch case e: Exception =>
    System.err.println(s"unbound-scheduled-blocker: ${e.getMessage}")
    sys.exit(1)
