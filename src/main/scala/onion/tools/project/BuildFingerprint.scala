package onion.tools.project

import scala.jdk.CollectionConverters.*

/** The digest that decides whether a build is cached. Written in Onion: `OnionProjectFiles.fingerprint`. */
object BuildFingerprint:
  /** Bumped to 2 when the resolved dependency set joined the digest. */
  val SchemaVersion = 2

  /**
   * @param dependencyCoordinates the whole *resolved* set, not the manifest's direct
   *   entries: a transitive version can change without `onion.toml` changing a byte.
   * @param compilerIdentity the compiler's version *and* a digest of its jar (see
   *   [[CompilerIdentity]]).
   */
  def compute(
    manifestBytes: Array[Byte],
    sources: Vector[(String, Array[Byte])],
    compilerIdentity: String,
    javaFeature: Int,
    dependencyCoordinates: Seq[String]
  ): String =
    ProjectInOnion.files.fingerprint(manifestBytes, sources.map(_._1).asJava, sources.map(_._2).asJava, compilerIdentity,
      javaFeature, dependencyCoordinates.asJava)
