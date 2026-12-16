package blocker.unbound

import scala.sys.process.*

/** Calls unbound-control. The environment variable UNBOUND_CONF sets the path of unbound.conf. */
object Unbound:
  private val base = "unbound-control" +: sys.env.get("UNBOUND_CONF").toSeq.flatMap(Seq("-c", _))

  /** Makes the given domains the only ones blocked in the view. Calls report with a description of each change once it
    * has been applied.
    */
  def setBlocked(view: String, domains: Set[String])(report: String => Unit): Unit =
    val current = blocked(view)
    (domains -- current).foreach { d => block(view, d); report(s"block $view $d") }
    (current -- domains).foreach { d => unblock(view, d); report(s"unblock $view $d") }

  private def blocked(view: String): Set[String] =
    (base ++ Seq("view_list_local_zones", view)).!!.linesIterator.map(_.split("\\s+").toList).collect {
      case zone :: "always_nxdomain" :: Nil => zone.stripSuffix(".")
    }.toSet

  private def block(view: String, d: String): Unit   = (base ++ Seq("-q", "view_local_zone", view, d, "always_nxdomain")).!!
  private def unblock(view: String, d: String): Unit = (base ++ Seq("-q", "view_local_zone_remove", view, d)).!!
