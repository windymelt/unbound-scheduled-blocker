package blocker.config

import java.nio.file.{Files, Path}
import java.time.LocalDateTime
import scala.scalanative.posix.stdlib.setenv
import scala.scalanative.posix.time.{localtime_r, time, time_t, tm, tzset}
import scala.scalanative.posix.timeOps.*
import scala.scalanative.unsafe.*

/** A time zone in the IANA database, such as Asia/Tokyo. */
private[config] final class Timezone private (file: Path):
  /** Returns the current local time in this time zone, regardless of the OS settings. */
  def now(): LocalDateTime =
    // Let the OS convert the time, so that updates to its time zone database apply without rebuilding this tool.
    Zone:
      if setenv(c"TZ", toCString(s":$file"), 1) != 0 then throw RuntimeException("setenv failed")
    tzset()
    val seconds = stackalloc[time_t]()
    val local   = stackalloc[tm]()
    time(seconds)
    if localtime_r(seconds, local) == null then throw RuntimeException("localtime_r failed")
    LocalDateTime.of(local.tm_year + 1900, local.tm_mon + 1, local.tm_mday, local.tm_hour, local.tm_min)

private[config] object Timezone:
  private val database = Path.of("/usr/share/zoneinfo")

  /** Returns the time zone with the given name. Throws IllegalArgumentException if the OS has none. */
  def apply(name: String): Timezone =
    // The C library silently falls back to UTC for an unknown name, so check the file here.
    val file = database.resolve(name).normalize
    if !file.startsWith(database) || !isZoneFile(file) then
      throw IllegalArgumentException(s"unknown timezone: $name (not found in $database)")
    new Timezone(file)

  private def isZoneFile(file: Path): Boolean =
    Files.isRegularFile(file) && Files.readAllBytes(file).startsWith("TZif".getBytes)
