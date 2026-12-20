package onion.compiler

/**
 * The switch between a compiler part written in Onion (a late source) and its Scala
 * stand-in. A part asks [[forced]] before it delegates to the Onion class; the parity
 * specs compile the same program both ways with [[run]].
 */
object StandIns {
  private val onThisThread: ThreadLocal[java.lang.Boolean] = ThreadLocal.withInitial(() => java.lang.Boolean.FALSE)

  /** Whether this thread is asked to use the Scala stand-ins. */
  def forced: Boolean = onThisThread.get()

  /** Runs `body` with every Scala stand-in doing this thread's work. */
  def run[A](body: => A): A = {
    val before = onThisThread.get()
    onThisThread.set(java.lang.Boolean.TRUE)
    try body finally onThisThread.set(before)
  }
}
