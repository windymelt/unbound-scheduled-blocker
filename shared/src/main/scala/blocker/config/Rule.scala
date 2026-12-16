package blocker.config

import java.time.{DayOfWeek, LocalDateTime, LocalTime}

/** A single restriction. The time range includes its start and excludes its end. A range that crosses midnight belongs to
  * the day it starts on.
  */
private[config] case class Rule(view: String, days: Set[DayOfWeek], start: LocalTime, end: LocalTime, domains: Set[String]):
  def isActive(now: LocalDateTime): Boolean =
    val time  = now.toLocalTime
    val today = days(now.getDayOfWeek)
    if start.isBefore(end) then today && !time.isBefore(start) && time.isBefore(end)
    else (today && !time.isBefore(start)) || (days(now.getDayOfWeek.minus(1)) && time.isBefore(end))

private[config] object Rule:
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
