package blocker

import java.time.LocalDateTime

/** The contents of rules.conf. The rules are evaluated in the local time of the time zone. */
case class Config(timezone: Timezone, rules: Seq[Rule]):
  /** Returns every view in the rules with the domains to block in it at the given local time. */
  def blockedAt(now: LocalDateTime): Seq[(String, Set[String])] =
    rules.map(_.view).distinct.map: view =>
      view -> rules.filter(r => r.view == view && r.isActive(now)).flatMap(_.domains).toSet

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
