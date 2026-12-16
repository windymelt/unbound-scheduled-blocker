//> using scala 3.lts
//> using platforms native jvm
//> using nativeVersion 0.5.13
//> using dep io.github.cquiroz::scala-java-time::2.11.0

import java.nio.file.{Files, Path}
import java.time.{DayOfWeek, LocalDateTime, LocalTime}
import scala.jdk.CollectionConverters.*
import scala.sys.process.*

/** 1件の制限。時間帯は開始を含み、終了を含まない。日をまたぐ場合、曜日は開始した日で数える */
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

  def parseAll(lines: Seq[String]): Seq[Rule] =
    for (line, i) <- lines.zipWithIndex; body = line.takeWhile(_ != '#') if !body.isBlank
    yield
      try parse(body)
      catch case e: Exception => throw IllegalArgumentException(s"line ${i + 1}: ${e.getMessage}", e)

def desired(rules: Seq[Rule], view: String, now: LocalDateTime): Set[String] =
  rules.filter(r => r.view == view && r.isActive(now)).flatMap(_.domains).toSet

/** unbound-control の呼び出し。環境変数 UNBOUND_CONF で unbound.conf の場所を指定できる */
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
    val rules = Rule.parseAll(Files.readAllLines(Path.of(config)).asScala.toSeq)
    val now   = at.headOption.fold(currentLocalDateTime())(LocalDateTime.parse(_))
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
