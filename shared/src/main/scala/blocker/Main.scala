package blocker

import blocker.config.Config
import blocker.unbound.Unbound
import java.nio.file.{Files, Path}
import java.time.LocalDateTime
import scala.jdk.CollectionConverters.*

@main def unboundScheduledBlocker(config: String, at: String*): Unit =
  try
    val rules = Config.parse(Files.readAllLines(Path.of(config)).asScala.toSeq)
    at.headOption.map(LocalDateTime.parse(_)) match
      case Some(time) =>
        for (view, domains) <- rules.blockedAt(time) do
          println(s"$view: ${if domains.isEmpty then "(none)" else domains.toSeq.sorted.mkString(" ")}")
      case None =>
        for (view, domains) <- rules.blockedAt(rules.now()) do Unbound.setBlocked(view, domains)(println)
  catch case e: Exception =>
    System.err.println(s"unbound-scheduled-blocker: ${e.getMessage}")
    sys.exit(1)
