package onion.compiler.tools

import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files

import onion.compiler.{ClassTable, CompilationOutcome, CompiledClass, CompilerConfig, OnionCompiler, StringInputSource, TypedAST}
import onion.compiler.backend.asm.OnionSignature
import org.objectweb.asm.{Attribute, ClassReader, ClassVisitor, ClassWriter, FieldVisitor, MethodVisitor, Opcodes}
import org.scalatest.funspec.AnyFunSpec
import org.scalatest.matchers.should.Matchers

/**
 * A nullable type (`T?`) survives separate compilation: a class compiled to a class file
 * carries an `OnionSignature` attribute on each member whose type mentions `?`, and a later
 * compilation that sees only the class file checks the member as the first one did.
 *
 * Each rejection is asserted twice: the client compiled against the class files must report
 * the same error codes as the client compiled in one unit with the library source.
 */
class SeparateCompilationNullabilitySpec extends AnyFunSpec with Matchers {

  private val library: String =
    """import { java.util.* }
      |class Lib {
      |public:
      |  static def maybe(s: String): String? = if s == "" { null } else { s }
      |  static def sure(s: String): String = s + "!"
      |  static def names(): List[String?] {
      |    val out: List[String?] = []
      |    out.add("a")
      |    out.add(null)
      |    return out
      |  }
      |  static def pick[T](xs: List[T]): T? = if xs.isEmpty() { null } else { xs[0] }
      |  static def size(s: String?): Int? = if s == null { null } else { s.length() }
      |}
      |class Holder {
      |public:
      |  var note: String?
      |  var label: String
      |  def this {
      |    this.note = null
      |    this.label = "label"
      |  }
      |}
      |class Crate[T] {
      |  val v: T
      |public:
      |  def this(v: T) { this.v = v }
      |  def get(): T = v
      |  def orNull(keep: Boolean): T? = if keep { v } else { null }
      |}
      |record Entry(key: String, note: String?)
      |class Gh {
      |public:
      |  static def search(token: String?): String = token ?: "none"
      |  static def strict(token: String): String = token
      |  def this(base: String?) { }
      |}
      |extension[T] List[T] {
      |  def firstOrNull(): T? = if this.isEmpty() { null } else { this[0] }
      |}
      |""".stripMargin

  private def config(classPath: Seq[String], out: File): CompilerConfig =
    CompilerConfig(classPath = classPath, superClass = null, encoding = "UTF-8",
      outputDirectory = out.getAbsolutePath, maxErrorReports = 20)

  private def compile(source: String, name: String, classPath: Seq[String], out: File): Either[Seq[String], Seq[CompiledClass]] =
    new OnionCompiler(config(classPath, out)).compile(Seq(StringInputSource(source, name))) match
      case CompilationOutcome.Success(classes) => Right(classes)
      case CompilationOutcome.Failure(errors)  => Left(errors.map(_.errorCode.getOrElse("syntax")).distinct.sorted)

  private def write(classes: Seq[CompiledClass], dir: File): Unit =
    for c <- classes do
      val file = new File(dir, c.className.replace('.', '/') + ".class")
      Option(file.getParentFile).foreach(_.mkdirs())
      Files.write(file.toPath, c.content)

  private def newDir(tmp: File, name: String): File = { val d = new File(tmp, name); d.mkdirs(); d }

  /** The library's class files, compiled once; `rewrite` may alter each class before it is written. */
  private def libraryDir(rewrite: Array[Byte] => Array[Byte] = identity): File =
    val dir = newDir(Files.createTempDirectory("onion-sepnull").toFile, "lib")
    compile(library, "Lib.on", Seq.empty, dir) match
      case Right(classes) => write(classes.map(c => c.copy(c.className, c.outputPath, rewrite(c.content))), dir)
      case Left(codes)    => fail(s"the library did not compile: $codes")
    dir

  private lazy val lib: File = libraryDir()

  private def client(body: String): String =
    s"""class App {
       |public:
       |  static def run(): String {
       |$body
       |  }
       |}
       |""".stripMargin

  /** The error codes of the client compiled against the library's class files. */
  private def separately(body: String, libDir: File = lib): Seq[String] =
    compile(client(body), "App.on", Seq(libDir.getAbsolutePath), newDir(libDir.getParentFile, "app")).left.getOrElse(Nil)

  /** The error codes of the client compiled in one unit with the library's source. */
  private def together(body: String): Seq[String] =
    compile(library + client(body), "All.on", Seq.empty, newDir(lib.getParentFile, "all")).left.getOrElse(Nil)

  /** Compiles the client against the class files and returns what `App::run()` returns. */
  private def run(body: String, libDir: File = lib): String =
    val appDir = newDir(libDir.getParentFile, "run")
    compile(client(body), "App.on", Seq(libDir.getAbsolutePath), appDir) match
      case Left(codes) => fail(s"the client did not compile: $codes")
      case Right(classes) =>
        write(classes, appDir)
        val loader = new URLClassLoader(Array(libDir.toURI.toURL, appDir.toURI.toURL), getClass.getClassLoader)
        String.valueOf(Class.forName("App", true, loader).getMethod("run").invoke(null))

  private def rejectedAlike(body: String, code: String): Unit =
    val one = together(body)
    one should contain(code)
    separately(body) shouldBe one

  describe("a nullable type across separate compilation") {
    it("accepts a String? argument for a String? parameter, of a method and of a constructor") {
      val body =
        """    val t: String? = null
          |    val gh: Gh = new Gh(t)
          |    return Gh::search(t)""".stripMargin
      separately(body) shouldBe Nil
      run(body) shouldBe "none"
    }

    it("still rejects a String? argument for a non-null String parameter (E0005)") {
      rejectedAlike(
        """    val t: String? = null
          |    return Gh::strict(t)""".stripMargin, "E0005")
    }

    it("rejects a dereference of a nullable return value (E0070)") {
      rejectedAlike("""    return "" + Lib::maybe("a").length()""", "E0070")
    }

    it("rejects assigning a nullable return value to a non-null variable") {
      val body =
        """    val s: String = Lib::maybe("")
          |    return s""".stripMargin
      together(body) should not be empty
      separately(body) shouldBe together(body)
    }

    it("keeps a nullable primitive return type (Int?)") {
      val body =
        """    val n: Int = Lib::size("abc")
          |    return "" + n""".stripMargin
      together(body) should not be empty
      separately(body) shouldBe together(body)
      run("""    return "" + (Lib::size("abc") ?: -1) + "," + (Lib::size(null) ?: -1)""") shouldBe "3,-1"
    }

    it("keeps a `?` inside a type argument (List[String?])") {
      rejectedAlike("""    return "" + Lib::names()[0].length()""", "E0070")
      val body =
        """    val xs: List[String] = Lib::names()
          |    return "" + xs.size""".stripMargin
      together(body) should not be empty
      separately(body) shouldBe together(body)
    }

    it("keeps a nullable field, and a nullable record component") {
      rejectedAlike("""    return "" + new Holder().note.length()""", "E0070")
      rejectedAlike("""    return "" + new Entry("k", null).note().length()""", "E0070")
      run("""    return "" + new Holder().label.length() + new Entry("k", null).key().length()""") shouldBe "51"
    }

    it("keeps the `T?` of a generic method and of a generic class's member") {
      rejectedAlike("""    return "" + Lib::pick(["a"]).length()""", "E0070")
      rejectedAlike("""    return "" + new Crate[String]("a").orNull(true).length()""", "E0070")
      run("""    return (Lib::pick(["a"]) ?: "none") + (new Crate[String]("b").orNull(false) ?: "none")""") shouldBe "anone"
    }

    it("keeps the `T?` of an extension method compiled first") {
      // Only the prelude's extensions are offered from class files, so the method is read
      // the way the prelude's are: as the static method of its container class.
      val table = new ClassTable(lib.getAbsolutePath, Some(ClassTable.shared))
      val method = table.loadRequired("Extension$List_T").methods("firstOrNull").head
      method.returnType match
        case nullable: TypedAST.NullableType =>
          nullable.innerType shouldBe a[TypedAST.TypeVariableType]
          nullable.innerType.name shouldBe "T"
        case other => fail(s"expected T?, but read ${other.name}")
      method.arguments.map(_.name).toSeq shouldBe Seq("java.util.List")
    }

    it("leaves a non-null return type usable without a check") {
      run("""    return Lib::sure("a") + Lib::sure("b").length() + new Crate[String]("c").get().length()""") shouldBe "a!21"
      run("""    return (Lib::maybe("a")?.length() ?: 0) + (Lib::maybe("") ?: "none")""") shouldBe "1none"
    }

    it("reads a Java class, which has no attribute, as before") {
      run(
        """    val m: Map[String, String] = ["a": "bc"]
          |    return "" + m.get("a").length() + new StringBuilder("x").append(1).toString()""".stripMargin) shouldBe "2x1"
    }
  }

  describe("the OnionSignature attribute") {
    it("is written only on members whose type mentions `?`") {
      val found = scala.collection.mutable.Map[String, String]()
      new ClassReader(Files.readAllBytes(new File(lib, "Lib.class").toPath)).accept(new ClassVisitor(Opcodes.ASM9) {
        override def visitMethod(access: Int, name: String, desc: String, signature: String, exceptions: Array[String]): MethodVisitor =
          new MethodVisitor(Opcodes.ASM9) {
            override def visitAttribute(attribute: Attribute): Unit = attribute match
              case a: OnionSignature.Attr => found(name) = a.value
              case _                      =>
          }
      }, OnionSignature.prototypes, ClassReader.SKIP_CODE)
      found.toMap shouldBe Map(
        "maybe" -> "1:(Ljava/lang/String;)?Ljava/lang/String;",
        "names" -> "1:()Ljava/util/List<?Ljava/lang/String;>;",
        "pick" -> "1:(Ljava/util/List<TT;>;)?TT;",
        "size" -> "1:(?Ljava/lang/String;)?I"
      )
    }

    it("parses its own grammar") {
      import OnionSignature.{Argument, Node, Parsed}
      val string = Node.Class("java/lang/String", Nil)
      OnionSignature.parse("1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;") shouldBe Some(
        Parsed(1,
          Some(List(Node.Class("java/util/List", List(Argument.Exact(Node.Nullable(string)))), Node.Basic('I'))),
          Node.Nullable(Node.Class("java/util/Map", List(Argument.Exact(string), Argument.Exact(Node.Nullable(Node.Variable("T", false))))))))
      OnionSignature.parse("1:?[[?I") shouldBe Some(Parsed(1, None, Node.Nullable(Node.Array(2, Node.Nullable(Node.Basic('I'))))))
      OnionSignature.parse("1:()La/B$C<*+La/D;-!TT;>;") shouldBe Some(
        Parsed(1, Some(Nil), Node.Class("a/B$C", List(
          Argument.Unbounded,
          Argument.Extends(Node.Class("a/D", Nil)),
          Argument.Super(Node.Variable("T", true))))))
      OnionSignature.parse("1:()N") shouldBe Some(Parsed(1, Some(Nil), Node.Nothing))
    }

    it("gives nothing for an unknown version or malformed text") {
      val bad = Seq(
        null, "", "1", "1:", ":I", "2:I", "x:I", "99999999999:I", "1:Q", "1:I trailing", "1:(I", "1:(I)", "1:L;",
        "1:Ljava/lang/String", "1:Ljava/util/List<>;", "1:Ljava/util/List<I;", "1:T;", "1:TT", "1:??I", "1:?V", "1:?N",
        "1:!I", "1:[", "1:()", "1:(?)I", "\u0000￿", "1:" + "[" * 100000
      )
      for text <- bad do withClue(String.valueOf(text).take(30)) { OnionSignature.parse(text) shouldBe None }
    }

    it("falls back to the descriptor when a class file's attribute is corrupted") {
      for garbage <- Seq("1:garbage", "7:(Ljava/lang/String;)?Ljava/lang/String;", "1:(I)?I", "1:(Lno/Such;)?Lno/Such;", "") do
        val corrupted = libraryDir(bytes => {
          val reader = new ClassReader(bytes)
          val writer = new ClassWriter(0)
          reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            override def visitMethod(access: Int, name: String, desc: String, signature: String, exceptions: Array[String]): MethodVisitor =
              new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                override def visitAttribute(attribute: Attribute): Unit = attribute match
                  case _: OnionSignature.Attr => super.visitAttribute(new OnionSignature.Attr(garbage))
                  case other                  => super.visitAttribute(other)
              }
            override def visitField(access: Int, name: String, desc: String, signature: String, value: Object): FieldVisitor =
              new FieldVisitor(Opcodes.ASM9, super.visitField(access, name, desc, signature, value)) {
                override def visitAttribute(attribute: Attribute): Unit = attribute match
                  case _: OnionSignature.Attr => super.visitAttribute(new OnionSignature.Attr(garbage))
                  case other                  => super.visitAttribute(other)
              }
          }, OnionSignature.prototypes, 0)
          writer.toByteArray
        })
        withClue(garbage) {
          // Read as a class without the attribute: the nullable return is not seen, nothing crashes.
          run("""    return "" + Lib::maybe("a").length() + new Holder().label""", corrupted) shouldBe "1label"
        }
    }
  }
}
