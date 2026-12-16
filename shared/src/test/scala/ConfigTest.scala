package blocker

import java.time.temporal.ChronoUnit

class ConfigTest extends munit.FunSuite:
  private val rule = "v daily 00:00-07:00 a.com"

  private def error(lines: String*): String = intercept[IllegalArgumentException](Config.parse(lines)).getMessage

  test("reads the timezone and the rules in any order"):
    assertEquals(Config.parse(Seq("# comment", rule, "", "timezone Asia/Tokyo # comment")).rules, Seq(Rule.parse(rule)))

  test("accepts a view named timezone"):
    assertEquals(Config.parse(Seq("timezone UTC", "timezone daily 00:00-07:00 a.com")).rules.map(_.view), Seq("timezone"))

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
    val utc   = Timezone("UTC").now()
    val tokyo = Timezone("Asia/Tokyo").now()
    assert(Set(0L, 1L)(ChronoUnit.MINUTES.between(utc.plusHours(9), tokyo)), s"$utc $tokyo")
