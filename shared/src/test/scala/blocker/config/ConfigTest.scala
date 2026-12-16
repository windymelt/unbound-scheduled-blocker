package blocker.config

import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class ConfigTest extends munit.FunSuite:
  private val rule = "v daily 00:00-07:00 a.com"
  private val at   = LocalDateTime.of(2026, 12, 18, 0, 0)

  private def error(lines: String*): String = intercept[IllegalArgumentException](Config.parse(lines)).getMessage

  test("reads the timezone and the rules in any order"):
    val config = Config.parse(Seq("# comment", rule, "", "timezone Asia/Tokyo # comment"))
    assertEquals(config.blockedAt(at), Seq("v" -> Set("a.com")))

  test("accepts a view named timezone"):
    val config = Config.parse(Seq("timezone UTC", "timezone daily 00:00-07:00 a.com"))
    assertEquals(config.blockedAt(at), Seq("timezone" -> Set("a.com")))

  test("rejects a file without a timezone"):
    assertEquals(error(rule), "timezone is required, e.g. \"timezone Asia/Tokyo\"")

  test("rejects a second timezone"):
    assertEquals(error("timezone Asia/Tokyo", rule, "timezone UTC"), "line 3: timezone is already set")

  for name <- Seq("Asia/Tokio", "Asia", "JST-9", "+09:00", "../zoneinfo/nowhere", "/etc/passwd")
  do
    test(s"rejects an unknown timezone: $name"):
      val message = error(rule, s"timezone $name")
      assert(message.startsWith(s"line 2: unknown timezone: $name"), message)

  test("returns the current time in the timezone"):
    val utc   = Config.parse(Seq("timezone UTC")).now()
    val tokyo = Config.parse(Seq("timezone Asia/Tokyo")).now()
    assert(Set(0L, 1L)(ChronoUnit.MINUTES.between(utc.plusHours(9), tokyo)), s"$utc $tokyo")
