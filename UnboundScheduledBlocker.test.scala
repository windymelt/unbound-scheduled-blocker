//> using test.dep org.scalameta::munit::1.3.6
import java.time.LocalDateTime
class RuleTest extends munit.FunSuite:
  // 2026-12-18 は金曜日
  for (rule, at, want) <- List(
    ("v daily 00:00-07:00 a.com", "2026-12-18T00:00", true), ("v daily 00:00-07:00 a.com", "2026-12-18T06:59", true),
    ("v daily 00:00-07:00 a.com", "2026-12-18T07:00", false), ("v daily 00:00-07:00 a.com", "2026-12-18T23:59", false),
    ("v fri 23:00-07:00 a.com", "2026-12-18T06:00", false), ("v fri 23:00-07:00 a.com", "2026-12-18T23:00", true),
    ("v fri 23:00-07:00 a.com", "2026-12-19T06:59", true), ("v fri 23:00-07:00 a.com", "2026-12-19T07:00", false),
    ("v mon-fri 09:00-12:00 a.com", "2026-12-19T10:00", false), ("v sat-mon 09:00-12:00 a.com", "2026-12-20T10:00", true),
    ("v sat-mon 09:00-12:00 a.com", "2026-12-18T10:00", false))
  do test(s"$rule @ $at")(assertEquals(Rule.parse(rule).isActive(LocalDateTime.parse(at)), want))
  for bad <- List("v daily 00:00-07:00", "v foo 00:00-07:00 a.com", "v daily 25:00-07:00 a.com", "v daily 07:00-07:00 a.com")
  do test(s"error: $bad")(interceptMessageContains(bad))
  def interceptMessageContains(bad: String) =
    val e = intercept[IllegalArgumentException](Rule.parseAll(Seq("# c", bad)))
    assert(e.getMessage.startsWith("line 2"), e.getMessage)
