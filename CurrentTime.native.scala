//> using target.platform native

import java.time.LocalDateTime
import scala.scalanative.posix.time.{localtime_r, time, time_t, tm}
import scala.scalanative.posix.timeOps.*
import scala.scalanative.unsafe.*

/** Scala Native では LocalDateTime.now() が OS のタイムゾーンを見ずに UTC を返すため、localtime_r を使う */
def currentLocalDateTime(): LocalDateTime =
  val seconds = stackalloc[time_t]()
  val local   = stackalloc[tm]()
  time(seconds)
  if localtime_r(seconds, local) == null then throw RuntimeException("localtime_r failed")
  LocalDateTime.of(local.tm_year + 1900, local.tm_mon + 1, local.tm_mday, local.tm_hour, local.tm_min)
