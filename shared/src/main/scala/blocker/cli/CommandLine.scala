package blocker.cli

import java.time.LocalDateTime

/** What the user asked the program to do. */
enum Command:
  /** Show the version. */
  case Version

  /** Show the domains blocked at the given local time, without changing unbound. */
  case Preview(rulesFile: String, at: LocalDateTime)

  /** Make unbound block the domains that the rules block now. */
  case Apply(rulesFile: String)

object CommandLine:
  val usage: String =
    """usage: unbound-scheduled-blocker RULES_FILE [DATETIME]
      |       unbound-scheduled-blocker -v | --version""".stripMargin

  /** Returns the command for the arguments, or None if they do not match the usage. Throws DateTimeParseException if
    * DATETIME is invalid.
    */
  def parse(args: Seq[String]): Option[Command] = args match
    case Seq("-v" | "--version")             => Some(Command.Version)
    case _ if args.exists(_.startsWith("-")) => None
    case Seq(rulesFile)                      => Some(Command.Apply(rulesFile))
    case Seq(rulesFile, at)                  => Some(Command.Preview(rulesFile, LocalDateTime.parse(at)))
    case _                                   => None
