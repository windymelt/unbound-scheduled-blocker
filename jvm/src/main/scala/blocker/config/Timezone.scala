package blocker.config

import java.time.{LocalDateTime, ZoneId}

/** A time zone in the IANA database, such as Asia/Tokyo. */
private[config] final class Timezone private (zone: ZoneId):
  /** Returns the current local time in this time zone, regardless of the OS settings. */
  def now(): LocalDateTime = LocalDateTime.now(zone)

private[config] object Timezone:
  /** Returns the time zone with the given name. Throws IllegalArgumentException if there is none. */
  def apply(name: String): Timezone =
    if !ZoneId.getAvailableZoneIds.contains(name) then throw IllegalArgumentException(s"unknown timezone: $name")
    new Timezone(ZoneId.of(name))
