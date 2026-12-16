import java.time.LocalDateTime
import scala.scalanative.posix.time.{localtime_r, time, time_t, tm}
import scala.scalanative.posix.timeOps.*
import scala.scalanative.unsafe.*

/** The current time in the OS time zone.
  *
  * Without scala-java-time-tzdb, LocalDateTime.now() of scala-java-time cannot resolve the time zone and returns UTC
  * without raising an error. Even with tzdb, the same can happen where /etc/localtime is not a symbolic link, for
  * example, so this uses localtime_r of the OS.
  */
def currentLocalDateTime(): LocalDateTime =
  val seconds = stackalloc[time_t]()
  val local   = stackalloc[tm]()
  time(seconds)
  if localtime_r(seconds, local) == null then throw RuntimeException("localtime_r failed")
  LocalDateTime.of(local.tm_year + 1900, local.tm_mon + 1, local.tm_mday, local.tm_hour, local.tm_min)
