package blocker.config

import java.time.LocalDateTime

/** The contents of rules.conf. The rules are evaluated in the local time of the time zone. */
final class Config private (timezone: Timezone, rules: Seq[Rule]):
  /** Returns the current local time in the time zone, regardless of the OS settings. */
  def now(): LocalDateTime = timezone.now()

  /** Returns every view in the rules with the domains to block in it at the given local time. */
  def blockedAt(time: LocalDateTime): Seq[(String, Set[String])] =
    rules.map(_.view).distinct.map: view =>
      view -> rules.filter(r => r.view == view && r.isActive(time)).flatMap(_.domains).toSet

object Config:
  /** Reads the lines of rules.conf. Throws IllegalArgumentException if a line is invalid or the time zone is not set
    * exactly once.
    */
  def parse(lines: Seq[String]): Config =
    val entries = for (line, i) <- lines.zipWithIndex; body = line.takeWhile(_ != '#').trim if !body.isEmpty
    yield i + 1 -> atLine(i + 1)(entry(body))
    val rules = entries.collect { case (_, rule: Rule) => rule }
    entries.collect { case (n, timezone: Timezone) => n -> timezone } match
      case Seq((_, timezone)) => new Config(timezone, rules)
      case Seq()              => throw IllegalArgumentException("timezone is required, e.g. \"timezone Asia/Tokyo\"")
      case Seq(_, (n, _), _*) => atLine(n)(throw IllegalArgumentException("timezone is already set"))

  private def entry(body: String): Timezone | Rule = body.split("\\s+").toList match
    case "timezone" :: name :: Nil => Timezone(name)
    case _                         => Rule.parse(body)

  private def atLine[A](n: Int)(body: => A): A =
    try body
    catch case e: Exception => throw IllegalArgumentException(s"line $n: ${e.getMessage}", e)
