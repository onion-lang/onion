package onion.compiler.verification

import scala.jdk.CollectionConverters._

/**
 * Deterministic sample values for parameter type `t`, for property-based law checking.
 * The values come from `SampleValues`, which is written in Onion
 * (`src/main/onion/onion/compiler/verification/SampleValues.on`); this is its Scala face.
 */
object ArgGenerator {

  /** Defaults, mirrored by CompilerConfig.contractSamples / contractSeed. */
  val DefaultSamples: Int = 40
  val DefaultSeed: Long = 42L

  /**
   * Returns up to `samples` deterministic values (as AnyRef) for the given JVM type,
   * or None when the type is unsupported.
   *
   * @param t       JVM class obtained from e.g. Method.getParameterTypes
   * @param loader  unused; the type's own class is instantiated
   * @param samples upper bound on how many values to produce
   * @param seed    RNG seed; report it with any counterexample so the run reproduces
   */
  def generateValues(
      t: Class[?],
      loader: ClassLoader,
      samples: Int = DefaultSamples,
      seed: Long = DefaultSeed
  ): Option[List[AnyRef]] =
    Option(SampleValues.generate(t.asInstanceOf[Class[AnyRef]], samples, seed)).map(_.asScala.toList)
}
