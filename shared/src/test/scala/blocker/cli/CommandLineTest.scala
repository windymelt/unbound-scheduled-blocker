package blocker.cli

import java.time.LocalDateTime

class CommandLineTest extends munit.FunSuite:
  for (args, want) <- List(
      Seq("-v")                             -> Some(Command.Version),
      Seq("--version")                      -> Some(Command.Version),
      Seq("rules.conf")                     -> Some(Command.Apply("rules.conf")),
      Seq("rules.conf", "2026-12-18T00:30") -> Some(Command.Preview("rules.conf", LocalDateTime.of(2026, 12, 18, 0, 30))),
      Seq()                                 -> None,
      Seq("-x")                             -> None,
      Seq("rules.conf", "--version")        -> None,
      Seq("--version", "rules.conf")        -> None,
      Seq("rules.conf", "2026-12-18T00:30", "extra") -> None
    )
  do test(s"parses: ${args.mkString(" ")}")(assertEquals(CommandLine.parse(args), want))
