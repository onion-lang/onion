import sbt.*
import sbt.internal.inc.classpath.*
import Keys.*
import sbt.internal.librarymanagement.StringUtilities

lazy val onion = (project in file(".")).settings(onionSettings, publishingSettings)

// ---- stage 0 --------------------------------------------------------------------
//
// Stage 0 is a compiler checked into the repository, the seed (bootstrap/seed/onion-seed.jar),
// as OCaml keeps boot/ocamlc (docs/design/self-hosting-bootstrap.md):
//   src/main/onion:      compiled by the seed before the Java runtime and parser, so Java can
//                        call a class written in Onion like any other class file. Stage 1, the
//                        compiler this build has just built, compiles them again for onion.jar;
//   src/main/onion-late: compiler parts that use this build's Java and early Onion classes,
//                        compiled by the seed against those classes.
// So an Onion source in the build may only use what the seed can compile. Refresh the seed
// with `sbt updateSeed` when a source needs a newer feature.
val stage0Seed = file("bootstrap/seed/onion-seed.jar")

// Exists only to resolve the seed's own dependencies; it has no sources and the root project
// neither aggregates nor depends on it. The seed also runs without Scala.
lazy val stage0 = (project in file("bootstrap/stage0")).settings(
  name := "onion-stage0",
  scalaVersion := "3.3.7",
  autoScalaLibrary := false,
  libraryDependencies ++= Seq(
    "org.ow2.asm" % "asm" % "9.8",
    "org.ow2.asm" % "asm-commons" % "9.8",
    "org.ow2.asm" % "asm-tree" % "9.8",
    "org.ow2.asm" % "asm-util" % "9.8",
    "net.java.dev.javacc" % "javacc" % "5.0",
    "org.jline" % "jline" % "3.25.1",
    "org.eclipse.lsp4j" % "org.eclipse.lsp4j" % "0.21.1",
    "org.tomlj" % "tomlj" % "1.1.1",
    "io.get-coursier" % "interface" % "1.0.28",
    "org.slf4j" % "slf4j-nop" % "1.7.36"
  )
)

@transient
lazy val updateSeed = taskKey[Unit]("Makes this build's onion jar the stage 0 seed")

@transient
lazy val stage0Classes = taskKey[File]("Compiles src/main/onion with the checked-in seed")

@transient
lazy val dist = taskKey[Unit]("Builds a runnable distribution under target/dist")

lazy val distPath = settingKey[File]("Output directory used by the dist task")

lazy val runScript = inputKey[Unit]("Runs the ScriptRunner with arguments")
lazy val bench = inputKey[Unit]("Runs the benchmark suite (compatibility alias)")
lazy val benchmark = inputKey[Unit]("Runs the versioned readiness benchmark suite")

fullRunInputTask(
  runScript,
  Compile,
  "onion.tools.ScriptRunner"
)

fullRunInputTask(
  bench,
  Compile,
  "onion.tools.BenchmarkRunner"
)

fullRunInputTask(
  benchmark,
  Compile,
  "onion.tools.BenchmarkRunner"
)

lazy val repl = inputKey[Unit]("Starts the interactive REPL")

fullRunInputTask(
  repl,
  Compile,
  "onion.tools.Repl"
)

def isArchive(file: File): Boolean = {
  val fileName = file.getName
  val lc = fileName.toLowerCase
  lc.endsWith(".jar") || lc.endsWith(".zip") ||
    lc.endsWith(".war") || lc.endsWith(".ear")
}

def isScalaRuntime(file: File): Boolean = {
  val name = file.getName
  name.startsWith("scala-library-") || name.startsWith("scala3-library_") ||
    name.startsWith("scala-reflect-") || name.startsWith("scala-compiler-") ||
    name.startsWith("scala3-compiler_")
}

inline def manifestExtra(classpath: Classpath) = {
  val converter = fileConverter.value
  val libs = classpath.map(_.data).map(converter.toPath).map(_.toFile).filter(isArchive)
  Package.ManifestAttributes("Main-Class" -> (Compile / mainClass).value.get,
    "Class-Path" -> libs.map("lib/" + _.getName).mkString(" "))
}

inline def distTask(target: File, out: File, artifact: File, classpath: Classpath, version: String) = {
  val converter = fileConverter.value
  val libs = classpath.map(_.data).map(converter.toPath).map(_.toFile).filter(isArchive)
  val libdir = out / "lib"
  IO.createDirectory(libdir)
  // An incremental dist may still have libraries copied by the old Scala build.
  IO.delete((libdir * "*.jar").get().filter(isScalaRuntime))
  val map = libs.map(source => (source.asFile, libdir / source.getName))
  IO.copy(map)
  IO.copyDirectory(file("bin"), out / "bin")
  IO.copyDirectory(file("run"), out / "run")
  (out / "bin" * "*").get()
    .filterNot(_.getName.toLowerCase.endsWith(".bat"))
    .foreach(_.setExecutable(true, false))
  IO.copyFile(artifact, out / "onion.jar")
  IO.copyFile(file("README.md"), out / "README.md")
  val files = (out ** AllPassFilter).get().flatMap(f=> f.relativeTo(out).map(r=>(f, r.getPath)))
  IO.zip(files, target / s"onion-dist-$version.zip", Some(System.currentTimeMillis()))
}

inline def javacc(classpath: Classpath, output: File, log: Logger): Seq[File] = {
  val parserOutput = output / "onion" / "compiler" / "parser"
  // Regenerate from scratch. JavaCC overwrites same-named files but never removes
  // ones it no longer emits, so a grammar change that adds or removes a token would
  // otherwise leave orphaned *.java behind and break the build until the directory is
  // cleaned by hand. Wiping it first makes `.jj` edits self-sufficient under sbt.
  IO.delete(parserOutput)
  IO.createDirectory(parserOutput)
  Fork.java(
    ForkOptions().withOutputStrategy(
      OutputStrategy.LoggedOutput(log)
    ),
    "-cp" ::
    Path.makeString(classpath.map(_.data).map(fileConverter.value.toPath).map(_.toFile)) ::
    List(
      "javacc",
      "-UNICODE_INPUT=true",
      "-JAVA_UNICODE_ESCAPE=true",
      "-BUILD_TOKEN_MANAGER=true",
      s"-OUTPUT_DIRECTORY=${parserOutput.toString}",
      "grammar/JJOnionParser.jj"
    )
  ) match {
    case exitCode if exitCode != 0 => sys.error("Nonzero exit code returned from javacc: " + exitCode)
    case 0 =>
  }
  (output ** "*.java").get()
}

lazy val onionSettings = Seq(
  scalaVersion := "3.3.7",
  name := "onion",
  description := "Onion: a statically typed, object-oriented language for the JVM (compiler, runtime library and tools)",
  // Scala runs the test suites. It is absent from the compiler, its POM's runtime
  // dependencies and the distribution. Keep publishing the plain onion artifact.
  autoScalaLibrary := false,
  // crossPaths stays on, so the target/out/jvm/scala-3.3.7/onion/ layout that the
  // release workflow and RELEASING.md point at does not move.
  crossVersion := CrossVersion.disabled,
  // With crossVersion disabled the thin jar would default to onion-<version>.jar, the
  // very name `assembly` gives the fat jar in the same directory, and `assembly; dist`
  // would overwrite one with the other. Keep the thin jar's local name as it was; the
  // published file name comes from the module id, not from this path.
  Compile / packageBin / artifactName := { (sv, module, artifact) =>
    Artifact.artifactName(sv, module.withCrossVersion(CrossVersion.binary), artifact)
  },
  // The thin jar is also the distribution's onion.jar. Keep its manifest as it was:
  // `homepage` (set for the POM's <url>) would otherwise add an Implementation-URL line.
  Compile / packageBin / homepage := None,
  // Document the public Java runtime API, leaving out the compiler-internal parser glue.
  Compile / doc / sources := (Compile / doc / sources).value.filter { f =>
    val p = f.toString.replace('\\', '/')
    p.contains("/src/main/java/onion/") && !p.contains("/src/main/java/onion/compiler/")
  },
  Compile / doc / javacOptions := Seq("-Xdoclint:none", "-quiet", "-encoding", "UTF-8"),
  // Generated parser sources come in via sourceGenerators (managedSources); listing
  // sourceManaged here too made them unmanaged as well, so the directory was scanned
  // before javacc's IO.delete ran and a regenerate-from-scratch tripped over the
  // already-scanned (now removed) files. Keep only the hand-written source roots.
  Compile / unmanagedSourceDirectories  := {
    Seq((Compile / javaSource).value)
  },
  scalacOptions ++= Seq("-encoding", "utf8", "-unchecked", "-deprecation", "-feature", "-language:implicitConversions", "-language:existentials"),
  javacOptions ++= Seq("-sourcepath", "src.lib", "-Xlint:unchecked", "--release", "17"),
  exportJars := false,
  libraryDependencies ++= Seq(
    "org.ow2.asm" % "asm" % "9.8",
    "org.ow2.asm" % "asm-commons" % "9.8",
    "org.ow2.asm" % "asm-tree" % "9.8",
    "org.ow2.asm" % "asm-util" % "9.8",
    "net.java.dev.javacc" % "javacc" % "5.0",
    "org.jline" % "jline" % "3.25.1",
    "org.eclipse.lsp4j" % "org.eclipse.lsp4j" % "0.21.1",
    "org.tomlj" % "tomlj" % "1.1.1",
    // Maven resolution for a project's [dependencies]. This is coursier's embedding
    // artifact: a Java API with everything shaded, so it adds no transitive baggage
    // beyond slf4j-api and cannot collide with anything Onion already ships. The Scala
    // API (`io.get-coursier::coursier`) has no Scala 3 build, so it would have to come
    // in through for3Use2_13 and drag its own dependency graph along.
    "io.get-coursier" % "interface" % "1.0.28",
    // slf4j-api above comes in transitively with no binding, so any class that logs
    // through it (coursier itself, or a JDBC driver resolved via `using dep`, e.g.
    // sqlite-jdbc) makes SLF4J print "Failed to load class StaticLoggerBinder" /
    // "Defaulting to no-operation (NOP) logger" to stderr ahead of the script's own
    // output (#1951). slf4j-nop *is* that no-op binding; shipping it means the same
    // no-op behavior, minus the warning. Pinned to slf4j-api's resolved version so the
    // two stay a matched pair.
    "org.slf4j" % "slf4j-nop" % "1.7.36",
    // A pure-Java in-memory database, test scope only, so onion.Db can be tested against
    // a real JDBC driver without a server and without growing the shipped jar.
    "com.h2database" % "h2" % "2.3.232" % "test",
    "junit" % "junit" % "4.13.2" % Test,
    "com.github.sbt" % "junit-interface" % "0.13.3" % Test,
    "org.scala-lang" % "scala3-library_3" % scalaVersion.value % Test,
    "org.scalatest" %% "scalatest" % "3.2.19" % "test"
  ),
  stage0Classes := {
    val conv = fileConverter.value
    val cp = stage0Seed +: (stage0 / Compile / externalDependencyClasspath).value.map(_.data).map(conv.toPath).map(_.toFile)
    val sources = ((baseDirectory.value / "src" / "main" / "onion") ** "*.on").get().sortBy(_.getAbsolutePath)
    val out = target.value / "stage0-classes"
    val stamp = target.value / "stage0-classes.stamp"
    val s = streams.value
    // Rerun only when a source, or the seed, changed.
    val key = Hash.toHex(Hash(stage0Seed)) + "\n" + sources.map(f => f.getAbsolutePath + " " + Hash.toHex(Hash(f))).mkString("\n")
    if (!(out.exists && stamp.exists && IO.read(stamp) == key)) {
      IO.delete(out)
      IO.createDirectory(out)
      if (sources.nonEmpty) {
        s.log.info(s"stage 0: compiling ${sources.size} Onion sources with the seed")
        val exit = Fork.java(
          ForkOptions().withOutputStrategy(OutputStrategy.LoggedOutput(s.log)),
          "-cp" :: Path.makeString(cp) ::
          "onion.tools.CompilerFrontend" :: "-d" :: out.getAbsolutePath :: sources.map(_.getAbsolutePath).toList
        )
        if (exit != 0) sys.error(
          "stage 0 failed: the seed cannot compile src/main/onion. A source there may only use " +
          "what the seed supports; `sbt updateSeed` refreshes it (docs/design/self-hosting-bootstrap.md).")
      }
      IO.write(stamp, key)
    }
    out
  },
  // Java compiles against stage 0. Runtime, tests and jars use stage 1 instead.
  Compile / unmanagedClasspath += Attributed.blank(fileConverter.value.toVirtualFile(stage0Classes.value.toPath): xsbti.HashedVirtualFileRef),
  Runtime / unmanagedClasspath := {
    val conv = fileConverter.value
    val dir = (target.value / "stage0-classes").toPath
    (Runtime / unmanagedClasspath).value.filterNot(a => conv.toPath(a.data) == dir)
  },
  // A transitive dependency can bring Scala back even with autoScalaLibrary off.
  // Check the actual production classpath used by run, packageBin and dist.
  Runtime / dependencyClasspath := {
    val cp = (Runtime / dependencyClasspath).value
    val conv = fileConverter.value
    val leaked = cp.map(a => conv.toPath(a.data).toFile).filter(isScalaRuntime)
    if (leaked.nonEmpty) sys.error("Scala on the Onion runtime classpath: " + leaked.mkString(", "))
    cp
  },
  Test / unmanagedClasspath := {
    val conv = fileConverter.value
    val dir = (target.value / "stage0-classes").toPath
    (Test / unmanagedClasspath).value.filterNot(a => conv.toPath(a.data) == dir)
  },
  Compile / sourceGenerators += Def.task {
    val cp = (Compile / externalDependencyClasspath).value
    val dir = (Compile / sourceManaged).value
    val s = streams.value
    val parser = dir / "java" / "onion" / "compiler" / "parser" / "JJOnionParser.java"
    val grammar = new java.io.File("grammar") / "JJOnionParser.jj"
    if(grammar.lastModified() > parser.lastModified()) {
      javacc(cp, dir / "java", s.log)
    } else {
      // Up to date: still report the already-generated sources so they stay on the
      // compile source path. They are managedSources now (no longer also listed as
      // unmanaged), so an empty Seq() here would drop the parser from the build.
      (dir / "java" ** "*.java").get()
    }
  }.taskValue,
  // The prelude and the standard-library classes written in Onion: Onion source under
  // src/main/onion, compiled by the compiler this build has just compiled, and shipped as
  // class files in onion.jar. The compiler finds the classes on its own classpath and
  // offers the prelude's `extension` methods to every program.
  Compile / resourceGenerators += Def.task {
    val analysis = (Compile / compile).value
    val classes = (Compile / classDirectory).value
    val deps = (Compile / dependencyClasspath).value.map(_.data).map(fileConverter.value.toPath).map(_.toFile)
    val resources = (Compile / unmanagedResourceDirectories).value
    val sources = ((baseDirectory.value / "src" / "main" / "onion") ** "*.on").get()
    val out = (Compile / resourceManaged).value
    val s = streams.value
    IO.delete((out ** "*.class").get())
    IO.createDirectory(out)
    // The late sources (src/main/onion-late): compiler parts written in Onion that use the
    // early Onion and Java classes of this build. The seed compiles them first, against those
    // classes (`classpathFirst`: a class of this checkout wins over the seed's own of the same
    // name), so the compiler this build makes always has them.
    val lateSources = ((baseDirectory.value / "src" / "main" / "onion-late") ** "*.on").get()
    if (lateSources.nonEmpty) {
      val seedCp = stage0Seed +: (stage0 / Compile / externalDependencyClasspath).value.map(_.data).map(fileConverter.value.toPath).map(_.toFile)
      val exit = Fork.java(
        ForkOptions().withOutputStrategy(OutputStrategy.LoggedOutput(s.log)),
        "-Donion.bootstrap.classpathFirst=true" ::
        "-cp" :: Path.makeString(seedCp) ::
        "onion.tools.CompilerFrontend" ::
        "-classpath" :: Path.makeString((classes +: resources) ++ deps) ::
        "-d" :: out.getAbsolutePath :: lateSources.map(_.getAbsolutePath).toList
      )
      if (exit != 0) sys.error("the seed failed to compile the late Onion sources (src/main/onion-late)")
    }
    // The prelude and the standard-library classes written in Onion (src/main/onion),
    // compiled by the compiler this build has just made, with its late parts, and shipped as
    // class files in onion.jar.
    if (sources.nonEmpty) {
      val exit = Fork.java(
        ForkOptions().withOutputStrategy(OutputStrategy.LoggedOutput(s.log)),
        "-cp" :: Path.makeString((classes +: out +: resources) ++ deps) ::
        "onion.tools.CompilerFrontend" :: "-d" :: out.getAbsolutePath :: sources.map(_.getAbsolutePath).toList
      )
      if (exit != 0) sys.error("compiling the Onion prelude failed")
    }
    (out ** "*.class").get()
  }.taskValue,
  // Keep the classpath and entry point together as cacheable manifest attributes.
  Compile / packageBin / packageOptions += manifestExtra((Runtime / dependencyClasspath).value),
  // The seed emits managed resources. Publish their Onion sources at the
  // package paths and keep the generated bytecode in the binary jar.
  Compile / packageSrc / mappings := {
    val inputs = (Compile / packageSrc / mappings).value.filterNot(_._2.endsWith(".class"))
    val conv = fileConverter.value
    val main = baseDirectory.value / "src" / "main"
    inputs ++ Seq(main / "onion", main / "onion-late").flatMap { root =>
      (root ** "*.on").get().sortBy(_.getAbsolutePath).map { source =>
        val ref = conv.toVirtualFile(source.toPath): xsbti.HashedVirtualFileRef
        ref -> IO.relativize(root, source).get
      }
    }
  },
  updateSeed := {
    val jar = fileConverter.value.toPath((Compile / packageBin).value).toFile
    IO.copyFile(jar, stage0Seed)
    streams.value.log.info(s"seed: ${stage0Seed} is now this build's onion jar")
  },
  dist := {
    val t = target.value
    val out = (dist / distPath).value
    val p = fileConverter.value.toPath((Compile / packageBin).value).toFile
    val cp = (Runtime / fullClasspath).value
    val v = version.value
    distTask(t, out, p, cp, v)
  },
  dist / distPath := {
    target.value / "dist"
  },
  Compile / mainClass := Some("onion.tools.CompilerFrontend"),
  assembly / assemblyJarName := s"onion-${version.value}.jar",
  assembly / assemblyMergeStrategy := {
    case "module-info.class" => MergeStrategy.discard
    case x =>
      val oldStrategy = (assembly / assemblyMergeStrategy).value
      oldStrategy(x)
  }
)

// The project test runner (onion.tools.project.ProjectTestRunner) has to capture
// System.out/System.err to report a failing Onion test's output, and those
// streams are process-global. With sbt's default parallel suite execution, any
// other suite printing during that window lands inside the captured text, so
// assertions on it fail at random -- one CI job on PR #335 failed this way while
// the other passed, on a change that touched only workflow YAML. Serial suites
// cost a few seconds and make the signal trustworthy.
Test / parallelExecution := false

// ---- Maven Central publishing ---------------------------------------------------
//
// sbt 2 talks to the Central Portal itself: `publishTo := localStaging.value` makes
// `publish`/`publishSigned` write a Maven layout (with .md5/.sha1) under
// target/sona-staging, and the `sonaUpload` / `sonaRelease` commands zip that directory
// and upload it as one deployment, for manual or automatic release respectively.
// Signatures come from sbt-pgp (project/plugins.sbt), which drives the `gpg` binary.
// RELEASING.md ("Publishing to Maven Central") has the whole procedure.
//
// Only a release version may reach the staging directory. sbt-dynver gives every
// untagged or dirty checkout a version like 0.136.0+27-2abbe990 (or +...-SNAPSHOT), and
// Central would accept the former as a real, permanent, immutable release.
lazy val centralVersionCheck =
  taskKey[Unit]("Fails unless the version is a release version that may be published to Maven Central")

def centralPublishable(v: String): Boolean =
  v.matches("""[0-9]+\.[0-9]+\.[0-9]+(-[A-Za-z0-9]+(\.[A-Za-z0-9]+)*)?""") &&
    !v.toUpperCase.contains("SNAPSHOT")

lazy val publishingSettings = Seq(
  organization := "org.onion-lang",
  organizationHomepage := Some(url("https://onion-lang.org")),
  homepage := Some(url("https://onion-lang.org")),
  licenses := Seq(License("BSD-3-Clause", url("https://github.com/onion-lang/onion/blob/main/LICENSE"))),
  scmInfo := Some(ScmInfo(
    url("https://github.com/onion-lang/onion"),
    "scm:git:https://github.com/onion-lang/onion.git",
    Some("scm:git:git@github.com:onion-lang/onion.git")
  )),
  developers := List(
    Developer("kmizu", "Kota Mizushima", "kmizu.main@gmail.com", url("https://github.com/kmizu"))
  ),
  versionScheme := Some("early-semver"),
  publishMavenStyle := true,
  pomIncludeRepository := { _ => false },
  publishTo := localStaging.value,
  // The Central Portal user token (the CI secrets of the same names). sonaUpload and
  // sonaRelease look credentials up by host, central.sonatype.com.
  credentials ++= (for {
    user <- sys.env.get("CENTRAL_USERNAME").filter(_.nonEmpty)
    pass <- sys.env.get("CENTRAL_PASSWORD").filter(_.nonEmpty)
  } yield Credentials("Sonatype Nexus Repository Manager", "central.sonatype.com", user, pass)).toSeq,
  centralVersionCheck := {
    val v = version.value
    if (!centralPublishable(v))
      throw new MessageOnlyException(
        s"Refusing to publish version '$v' to Maven Central. Only a release tag " +
        "(vX.Y.Z, vX.Y.Z-RC1, ...) checked out exactly, on a clean tree, gives a publishable " +
        "version; sbt-dynver's +<distance>-<sha>, dirty and SNAPSHOT versions never are. " +
        "For a local install use publishM2/publishLocal instead.")
  },
  publish := publish.dependsOn(centralVersionCheck).value,
  PgpKeys.publishSigned := PgpKeys.publishSigned.dependsOn(centralVersionCheck).value,
  sonaBundle := sonaBundle.dependsOn(centralVersionCheck).value
)

// Stage both artifacts, signed, under target/sona-staging; then `sonaUpload` (manual
// release in the Portal UI) or `sonaRelease` (automatic). The version check runs first,
// as its own command, so a bad version fails before anything is compiled.
addCommandAlias("centralStage",
  "; onion/centralVersionCheck; llm/centralVersionCheck; onion/publishSigned; llm/publishSigned")

// ---- batteries ------------------------------------------------------------------
//
// A battery is an optional library shipped as its own Maven artifact, next to (never
// inside) onion.jar: a script pulls it in with `//> using dep`, a project with
// `[dependencies]`. The root project neither aggregates nor depends on a battery, so
// `sbt assembly`/`dist`/`test` and the size of onion.jar are exactly what they were;
// build or test one by name (`sbt llm/test`, `sbt llm/publishM2`).
//
// The Onion runtime (onion.Result, onion.Shape, ...) is a *provided* dependency, and stays
// one now that org.onion-lang:onion is on Maven Central: every Onion script already runs
// with onion.jar on its classpath, and `//> using dep` / `[dependencies]` resolve the full
// transitive set with no exclusions, so a compile-scope edge would put a second (possibly
// differently versioned) compiler, ASM, JLine and LSP4J next to the running one. A Java or
// Scala consumer declares org.onion-lang:onion itself, at the same version.
lazy val llm = (project in file("batteries/llm"))
  .dependsOn(onion % "provided")
  .settings(publishingSettings)
  .settings(
    name := "onion-llm",
    description := "Onion battery: Claude (Anthropic Messages API) with Shape-typed structured output",
    scalaVersion := "3.3.7",
    // A Java library: no _3 suffix on the artifact, no Scala library in its POM.
    crossPaths := false,
    autoScalaLibrary := false,
    compile / javacOptions ++= Seq("--release", "17", "-Xlint:unchecked", "-encoding", "UTF-8"),
    // Javadoc runs on the published -javadoc.jar; keep it from failing on doc lint.
    doc / javacOptions := Seq("-Xdoclint:none", "-quiet", "-encoding", "UTF-8"),
    libraryDependencies ++= Seq(
      "com.anthropic" % "anthropic-java" % "2.68.0",
      // Scala is needed only by the ScalaTest suites.
      "org.scala-lang" % "scala3-library_3" % "3.3.7" % Test,
      "org.scalatest" %% "scalatest" % "3.2.19" % Test
    ),
    Test / parallelExecution := false
  )

run / fork := true
run / connectInput := true
repl / fork := true
repl / connectInput := true
