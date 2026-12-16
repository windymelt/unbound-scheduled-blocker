package blocker

import blocker.cli.{Command, CommandLine}
import blocker.config.Config
import blocker.unbound.Unbound
import java.nio.file.{Files, Path}
import scala.jdk.CollectionConverters.*

@main def unboundScheduledBlocker(args: String*): Unit =
  try
    CommandLine.parse(args) match
      case Some(command) => run(command)
      case None =>
        System.err.println(CommandLine.usage)
        sys.exit(1)
  catch case e: Exception =>
    System.err.println(s"${BuildInfo.name}: ${e.getMessage}")
    sys.exit(1)

private def run(command: Command): Unit = command match
  case Command.Version => println(s"${BuildInfo.name} ${BuildInfo.version}")
  case Command.Preview(rulesFile, at) =>
    for (view, domains) <- readConfig(rulesFile).blockedAt(at) do
      println(s"$view: ${if domains.isEmpty then "(none)" else domains.toSeq.sorted.mkString(" ")}")
  case Command.Apply(rulesFile) =>
    val config = readConfig(rulesFile)
    for (view, domains) <- config.blockedAt(config.now()) do Unbound.setBlocked(view, domains)(println)

private def readConfig(file: String): Config = Config.parse(Files.readAllLines(Path.of(file)).asScala.toSeq)
