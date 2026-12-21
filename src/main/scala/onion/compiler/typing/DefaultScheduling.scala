package onion.compiler.typing

/**
 * The order in which default arguments are typed (#2653, rule on the issue after three panel
 * blocks on #2798):
 *
 *  1. Held back: a default that mentions a top-level `val`/`var`, or calls a method or constructor
 *     whose default is held back, repeating until nothing new is held back. It is not run here;
 *     the body pass types it in source order, as before #2653.
 *  2. Every other default is typed before any body, in dependency order: a default that calls
 *     `g` is typed after `g`'s own defaults. The members of a cycle are typed in declaration
 *     order, after everything the cycle depends on.
 *
 * Matching is by name, so a false match only keeps a default in source order.
 */
private[compiler] object DefaultScheduling {
  /**
   * One declaration's defaults: its name, the names they mention, the top-level `val`/`var`s
   * among them, how to mark the declaration held back, and how to type them. `hold` gets the
   * top-level `val`/`var`s at the root of the hold and the held-back functions in between, in
   * the order they must be declared, for the E0005/E0021 hint (panel round 9 on #2798).
   */
  final case class Job(name: String, mentions: Set[String], topLevelReads: Set[String], hold: (Seq[String], Seq[String]) => Unit, run: () => Unit)

  /** Runs the jobs that are not held back, each after the jobs it depends on; `enter` runs before each job. */
  def run[U](jobs: Seq[(U, Job)])(enter: U => Unit): Unit = {
    val js = jobs.map(_._2)
    val plan = ContractPasses.inOnion.schedule(js.map(_.name).toArray, js.map(_.mentions.toArray).toArray, js.map(_.topLevelReads.toArray).toArray)
    plan.held.indices.foreach(i => js(plan.held(i)).hold(plan.roots(i).toSeq, plan.via(i).toSeq))
    plan.order.foreach { i => enter(jobs(i)._1); js(i).run() }
  }
}
