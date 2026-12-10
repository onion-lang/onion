package onion.compiler.tools

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path, Paths}
import java.util.zip.{ZipEntry, ZipOutputStream}

import onion.tools.Shell

/**
 * `onion.Archive`: zip and gzip.
 *
 * Onion could read and write files but not archives, which is most of what a release, a
 * backup or a log rotation actually touches.
 *
 * The zip-slip case is built in Scala rather than in Onion, because it needs a
 * deliberately malformed archive that no normal API would produce.
 */
class ArchiveSpec extends AbstractShellSpec {

  describe("Archive") {
    it("round-trips files through a zip") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-zip-" + Rand::uuid()
          |    Files::mkdirs(dir)
          |    Files::writeText(dir + "/a.txt", "alpha")
          |    Files::writeText(dir + "/b.txt", "beta")
          |
          |    val zip = dir + "/out.zip"
          |    Archive::zip(zip, [dir + "/a.txt", dir + "/b.txt"])
          |
          |    val names = Archive::entries(zip)
          |    val out = dir + "/extracted"
          |    Archive::unzip(zip, out)
          |    val text = Files::readText(out + "/a.txt") + Files::readText(out + "/b.txt")
          |    return names.size + ":" + names[0] + "," + names[1] + ":" + text
          |  }
          |}
          |""".stripMargin,
        "ArchiveZipRoundTrip.on",
        Array()
      )
      assert(Shell.Success("2:a.txt,b.txt:alphabeta") == result)
    }

    it("types entry names as String, so an element's methods resolve (#3425)") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-zipnames-" + Rand::uuid()
          |    Files::mkdirs(dir)
          |    Files::writeText(dir + "/one.txt", "hello")
          |    val zip = dir + "/out.zip"
          |    Archive::zip(zip, [dir + "/one.txt"])
          |    val names = Archive::entries(zip)
          |    var total = 0
          |    foreach n in Archive::unzip(zip, dir + "/x") { total = total + n.length() }
          |    return names[0].length() + ":" + names[0].toUpperCase() + ":" + (total > 0)
          |  }
          |}
          |""".stripMargin,
        "ArchiveTypedNames.on",
        Array()
      )
      assert(Shell.Success("7:ONE.TXT:true") == result)
    }

    it("keeps relative paths when zipping a directory tree") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-zipdir-" + Rand::uuid()
          |    Files::mkdirs(dir + "/site/css")
          |    Files::writeText(dir + "/site/index.html", "<h1>hi</h1>")
          |    Files::writeText(dir + "/site/css/main.css", "body{}")
          |
          |    val zip = dir + "/site.zip"
          |    Archive::zipDir(zip, dir + "/site")
          |    val names = Archive::entries(zip)
          |    return names[0] + "|" + names[1]
          |  }
          |}
          |""".stripMargin,
        "ArchiveZipDir.on",
        Array()
      )
      assert(Shell.Success("css/main.css|index.html") == result)
    }

    it("does not archive the zip it is writing when that zip is inside the directory") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-zipself-" + Rand::uuid()
          |    Files::mkdirs(dir)
          |    Files::writeText(dir + "/a.txt", "hello")
          |    Files::writeText(dir + "/b.txt", "world")
          |    val zip = dir + "/out.zip"
          |    Archive::zipDir(zip, dir)
          |    Archive::zipDir(zip, dir)
          |    val names = Archive::entries(zip)
          |    return names.size + "|" + names[0] + "|" + names[1]
          |  }
          |}
          |""".stripMargin,
        "ArchiveZipDirSelf.on",
        Array()
      )
      assert(Shell.Success("2|a.txt|b.txt") == result)
    }

    it("round-trips bytes and files through gzip") {
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-gzip-" + Rand::uuid()
          |    Files::mkdirs(dir)
          |    val original = "the quick brown fox jumps over the lazy dog"
          |    Files::writeText(dir + "/plain.txt", original)
          |
          |    Archive::gzipFile(dir + "/plain.txt", dir + "/plain.txt.gz")
          |    Archive::gunzipFile(dir + "/plain.txt.gz", dir + "/back.txt")
          |    val viaFile = Files::readText(dir + "/back.txt")
          |
          |    val viaBytes = new String(Archive::gunzip(Archive::gzip(original.getBytes())))
          |    if viaFile == original && viaBytes == original { return "round-tripped" }
          |    return viaFile + "|" + viaBytes
          |  }
          |}
          |""".stripMargin,
        "ArchiveGzip.on",
        Array()
      )
      assert(Shell.Success("round-tripped") == result)
    }

    it("produces the same bytes for the same inputs, so an artefact can be checksummed") {
      // Zip stores a modification time per entry. Left at "now", zipping identical inputs
      // twice yields different bytes, and nothing downstream can cache or verify them.
      val result = shell.run(
        """
          |class Test {
          |public:
          |  static def main(args: String[]): String {
          |    val dir = System::getProperty("java.io.tmpdir") + "/onion-zipdet-" + Rand::uuid()
          |    Files::mkdirs(dir)
          |    Files::writeText(dir + "/a.txt", "alpha")
          |    Archive::zip(dir + "/one.zip", [dir + "/a.txt"])
          |    Archive::zip(dir + "/two.zip", [dir + "/a.txt"])
          |    val first = Hash::sha256(new String(Files::readBytes(dir + "/one.zip"), "ISO-8859-1"))
          |    val second = Hash::sha256(new String(Files::readBytes(dir + "/two.zip"), "ISO-8859-1"))
          |    if first == second { return "deterministic" }
          |    return first + " != " + second
          |  }
          |}
          |""".stripMargin,
        "ArchiveDeterministic.on",
        Array()
      )
      assert(Shell.Success("deterministic") == result)
    }

    it("refuses a zip entry that would land outside the target directory") {
      // "Zip slip": an entry named ../../… makes a naive extractor write wherever it is
      // told. Built here by hand, because no normal API produces such an archive.
      val work = Files.createTempDirectory("onion-zipslip")
      val malicious = work.resolve("evil.zip")
      val stream = new ZipOutputStream(Files.newOutputStream(malicious))
      try {
        stream.putNextEntry(new ZipEntry("../escaped.txt"))
        stream.write("owned".getBytes(UTF_8))
        stream.closeEntry()
      } finally stream.close()

      val target = work.resolve("target")
      val escaped: Path = work.resolve("escaped.txt")

      val thrown = intercept[SecurityException] {
        onion.Archive.unzip(malicious.toString, target.toString)
      }
      assert(thrown.getMessage.contains("escaped.txt"))
      assert(!Files.exists(escaped), s"the entry escaped the target directory to $escaped")
    }

    it("returns absolute paths from unzip even when targetDir is given as relative") {
      val work = Files.createTempDirectory("onion-archive-relzip")
      val zip = work.resolve("rel.zip")
      val stream = new ZipOutputStream(Files.newOutputStream(zip))
      try {
        stream.putNextEntry(new ZipEntry("a.txt"))
        stream.write("hi".getBytes(UTF_8))
        stream.closeEntry()
      } finally stream.close()

      val relative = "onion-archive-relzip-out-" + java.util.UUID.randomUUID()
      val relativeDir = Paths.get(relative)
      try {
        val written = onion.Archive.unzip(zip.toString, relative)
        assert(written.size == 1)
        val path = written.get(0).asInstanceOf[String]
        assert(Paths.get(path).isAbsolute, s"expected an absolute path, got $path")
      } finally {
        if (Files.exists(relativeDir)) {
          Files.walk(relativeDir).sorted(java.util.Comparator.reverseOrder[Path]()).forEach(Files.delete(_))
        }
      }
    }

    it("reports empty or too-short gzip input with a real reason, not (null)") {
      val bytes = intercept[RuntimeException] { onion.Archive.gunzip(new Array[Byte](0)) }
      assert(!bytes.getMessage.contains("null"), bytes.getMessage)
      assert(bytes.getMessage.contains("empty"), bytes.getMessage)

      val work = Files.createTempDirectory("onion-gunzip-empty")
      val src = work.resolve("empty.bin")
      Files.write(src, new Array[Byte](0))
      val file = intercept[RuntimeException] {
        onion.Archive.gunzipFile(src.toString, work.resolve("out.bin").toString)
      }
      assert(!file.getMessage.contains("null"), file.getMessage)
      assert(file.getMessage.contains("empty.bin"), file.getMessage)
    }

    it("reports a missing zip file with a clear reason, not the raw IOException message") {
      val work = Files.createTempDirectory("onion-archive-missing")
      val missing = work.resolve("does-not-exist.zip").toString

      val entriesError = intercept[RuntimeException] { onion.Archive.entries(missing) }
      assert(entriesError.getMessage.contains("no such file"), entriesError.getMessage)
      assert(entriesError.getMessage.contains(missing), entriesError.getMessage)

      val unzipError = intercept[RuntimeException] {
        onion.Archive.unzip(missing, work.resolve("out").toString)
      }
      assert(unzipError.getMessage.contains("no such file"), unzipError.getMessage)
      assert(unzipError.getMessage.contains(missing), unzipError.getMessage)
    }

    it("zip and zipDir into a missing or non-directory parent name that parent (#3503)") {
      val work = Files.createTempDirectory("onion-zip-missing-dir")
      val src = work.resolve("a.txt")
      Files.writeString(src, "x")
      val noDir = work.resolve("nodir")
      val e1 = intercept[RuntimeException] {
        onion.Archive.zip(noDir.resolve("out.zip").toString, java.util.List.of(src.toString))
      }
      assert(e1.getMessage.contains("no such directory: " + noDir), e1.getMessage)
      val e2 = intercept[RuntimeException] {
        onion.Archive.zipDir(noDir.resolve("out.zip").toString, work.toString)
      }
      assert(e2.getMessage.contains("no such directory: " + noDir), e2.getMessage)
      val e3 = intercept[RuntimeException] {
        onion.Archive.zip(src.resolve("out.zip").toString, java.util.List.of(src.toString))
      }
      assert(e3.getMessage.contains("not a directory: " + src), e3.getMessage)
    }

    it("unzip into an existing file names the file that is not a directory (#3507)") {
      val work = Files.createTempDirectory("onion-unzip-into-file")
      val src = work.resolve("a.txt")
      Files.writeString(src, "x")
      val zip = work.resolve("ok.zip").toString
      onion.Archive.zip(zip, java.util.List.of(src.toString))
      val e1 = intercept[RuntimeException] { onion.Archive.unzip(zip, src.toString) }
      assert(e1.getMessage.contains("not a directory: " + src), e1.getMessage)
      val e2 = intercept[RuntimeException] { onion.Archive.unzip(zip, src.resolve("sub").toString) }
      assert(e2.getMessage.contains("not a directory: " + src), e2.getMessage)
      assert(Files.readString(src) == "x")
    }

    it("gzipFile and gunzipFile say which path is missing") {
      val work = Files.createTempDirectory("onion-gzip-missing")
      val src = work.resolve("a.txt")
      Files.writeString(src, "x")
      val gz = work.resolve("a.gz").toString
      onion.Archive.gzipFile(src.toString, gz)

      val noTargetDir = work.resolve("nodir").resolve("out.gz").toString
      val e1 = intercept[RuntimeException] { onion.Archive.gzipFile(src.toString, noTargetDir) }
      assert(e1.getMessage.contains("no such directory: " + work.resolve("nodir")), e1.getMessage)

      val noSrc = work.resolve("nope.txt").toString
      val e2 = intercept[RuntimeException] { onion.Archive.gzipFile(noSrc, gz + "2") }
      assert(e2.getMessage.contains("no such file: " + noSrc), e2.getMessage)

      val e3 = intercept[RuntimeException] { onion.Archive.gunzipFile(noSrc, work.resolve("o").toString) }
      assert(e3.getMessage.contains("no such file: " + noSrc), e3.getMessage)
    }

    it("gzipFile reads a non-regular source such as /dev/null, and a file-as-parent target says not a directory") {
      val work = Files.createTempDirectory("onion-gzip-special")
      val gz = work.resolve("n.gz")
      onion.Archive.gzipFile("/dev/null", gz.toString)
      val back = work.resolve("n.txt")
      onion.Archive.gunzipFile(gz.toString, back.toString)
      assert(Files.size(back) == 0L)

      val f = work.resolve("f.txt")
      Files.writeString(f, "x")
      val e = intercept[RuntimeException] { onion.Archive.gzipFile(f.toString, f.resolve("x.gz").toString) }
      assert(e.getMessage.contains("not a directory: " + f), e.getMessage)
    }

    it("gzipFile and gunzipFile refuse the same path as source and target, leaving the file intact") {
      val work = Files.createTempDirectory("onion-gzip-same")
      val f = work.resolve("same.txt")
      Files.writeString(f, "hi\n")
      val e1 = intercept[RuntimeException] { onion.Archive.gzipFile(f.toString, f.toString) }
      assert(e1.getMessage.contains("same file"), e1.getMessage)
      assert(Files.readString(f) == "hi\n")

      val gz = work.resolve("a.gz")
      onion.Archive.gzipFile(f.toString, gz.toString)
      val before = Files.readAllBytes(gz).toSeq
      val e2 = intercept[RuntimeException] { onion.Archive.gunzipFile(gz.toString, gz.toString) }
      assert(e2.getMessage.contains("same file"), e2.getMessage)
      assert(Files.readAllBytes(gz).toSeq == before)
    }

    it("zip refuses a zip path that is also one of its files, leaving every file intact") {
      val work = Files.createTempDirectory("onion-zip-same")
      val f = work.resolve("f.txt")
      Files.writeString(f, "hello\n")
      val g = work.resolve("g.txt")
      Files.writeString(g, "other\n")
      val e1 = intercept[RuntimeException] { onion.Archive.zip(f.toString, java.util.List.of(f.toString)) }
      assert(e1.getMessage.contains("same file"), e1.getMessage)
      assert(Files.readString(f) == "hello\n")

      // not only when it is the sole file, and not only when spelled the same way
      val e2 = intercept[RuntimeException] {
        onion.Archive.zip(f.toString, java.util.List.of(g.toString, work.resolve(".").resolve("f.txt").toString))
      }
      assert(e2.getMessage.contains("same file"), e2.getMessage)
      assert(Files.readString(f) == "hello\n")
      assert(Files.readString(g) == "other\n")
    }

    it("zip checks every file before it creates the zip") {
      val work = Files.createTempDirectory("onion-zip-precheck")
      val ok = work.resolve("ok.txt")
      Files.writeString(ok, "x")
      val out = work.resolve("out.zip")
      intercept[IllegalArgumentException] {
        onion.Archive.zip(out.toString, java.util.List.of(ok.toString, work.resolve("missing.txt").toString))
      }
      assert(!Files.exists(out), "a rejected call must not leave a half-written zip")
    }

    it("unzip refuses an entry that would overwrite the archive it reads, before writing anything (#2957)") {
      val work = Files.createTempDirectory("onion-unzip-same")
      val archive = work.resolve("a.zip")
      def writeZip(entries: (String, String)*): Unit = {
        val out = new ZipOutputStream(Files.newOutputStream(archive))
        try entries.foreach { case (name, text) =>
          out.putNextEntry(new ZipEntry(name)); out.write(text.getBytes(UTF_8)); out.closeEntry()
        } finally out.close()
      }
      // "0.txt" sorts before "a.zip": it must not be written either
      writeZip("0.txt" -> "first", "a.zip" -> "not a zip")
      val before = Files.readAllBytes(archive).toSeq
      val e1 = intercept[RuntimeException] { onion.Archive.unzip(archive.toString, work.toString) }
      assert(e1.getMessage.contains("same file"), e1.getMessage)
      assert(e1.getMessage.contains("a.zip"), e1.getMessage)
      assert(Files.readAllBytes(archive).toSeq == before)
      assert(!Files.exists(work.resolve("0.txt")), "a rejected unzip must not extract any entry")

      // also when the archive and the target directory are spelled differently
      val e2 = intercept[RuntimeException] {
        onion.Archive.unzip(work.resolve(".").resolve("a.zip").toString, work.resolve("..").resolve(work.getFileName).toString)
      }
      assert(e2.getMessage.contains("same file"), e2.getMessage)
      assert(Files.readAllBytes(archive).toSeq == before)

      // an entry of the same name in another directory is fine
      val out = work.resolve("out")
      val written = onion.Archive.unzip(archive.toString, out.toString)
      assert(written.size == 2)
      assert(Files.readString(out.resolve("a.zip")) == "not a zip")
      assert(Files.readAllBytes(archive).toSeq == before)
    }

    it("zip refuses two files with the same name before touching an existing zip") {
      val work = Files.createTempDirectory("onion-zip-dup")
      Files.createDirectories(work.resolve("a")); Files.createDirectories(work.resolve("b"))
      val a = work.resolve("a/x.txt"); val b = work.resolve("b/x.txt")
      Files.writeString(a, "1"); Files.writeString(b, "2")
      val zip = work.resolve("out.zip")
      onion.Archive.zip(zip.toString, java.util.List.of(a.toString))
      val before = Files.readAllBytes(zip).toSeq
      val e = intercept[IllegalArgumentException] {
        onion.Archive.zip(zip.toString, java.util.List.of(a.toString, b.toString))
      }
      assert(e.getMessage.contains("x.txt"), e.getMessage)
      assert(e.getMessage.contains(a.toString) && e.getMessage.contains(b.toString), e.getMessage)
      assert(Files.readAllBytes(zip).toSeq == before)

      val fresh = work.resolve("fresh.zip")
      intercept[IllegalArgumentException] {
        onion.Archive.zip(fresh.toString, java.util.List.of(a.toString, b.toString))
      }
      assert(!Files.exists(fresh))
    }
  }
}
