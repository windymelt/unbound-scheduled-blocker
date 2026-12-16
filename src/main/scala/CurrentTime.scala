import java.time.LocalDateTime
import scala.scalanative.posix.time.{localtime_r, time, time_t, tm}
import scala.scalanative.posix.timeOps.*
import scala.scalanative.unsafe.*

/** OS のタイムゾーンでの現在時刻。
  *
  * scala-java-time の LocalDateTime.now() は、scala-java-time-tzdb がないとタイムゾーンを解決できず、
  * エラーを出さずに UTC を返す。tzdb を足しても、/etc/localtime がシンボリックリンクでない環境などでは
  * 同じことが起こりうるため、OS の localtime_r を使う。
  */
def currentLocalDateTime(): LocalDateTime =
  val seconds = stackalloc[time_t]()
  val local   = stackalloc[tm]()
  time(seconds)
  if localtime_r(seconds, local) == null then throw RuntimeException("localtime_r failed")
  LocalDateTime.of(local.tm_year + 1900, local.tm_mon + 1, local.tm_mday, local.tm_hour, local.tm_min)
