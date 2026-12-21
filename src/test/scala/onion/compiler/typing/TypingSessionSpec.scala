package onion.compiler.typing

import onion.compiler.CompilerTestApi.*

import onion.compiler.*
import onion.compiler.TypedAST
import onion.compiler.TypedAST.*
import org.scalatest.diagrams.Diagrams
import org.scalatest.funspec.AnyFunSpec

class TypingSessionSpec extends AnyFunSpec with Diagrams {
  private val config = CompilerConfig(Seq("."), "", "UTF-8", "", 10)
  private val location = Location(1, 1)

  private def unit(name: String): AST.CompilationUnit =
    AST.CompilationUnit(
      location, s"$name.on", null, AST.ImportClause(location, java.util.List.of(), java.util.List.of()),
      java.util.List.of(), true, null
    )

  private def typeNode(name: String): AST.TypeNode =
    AST.TypeNode(location, AST.ReferenceType(name, true), false)

  describe("Typing session") {
    it("keeps structurally equal compilation units separate") {
      val session = new Typing(config).session
      val first = unit("Same")
      val second = unit("Same")
      assert(first == second)
      val original = session.activate(first)
      assert(session.activate(second) ne original)
      assert(session.activate(first) eq original)
    }

    it("resets unit-local state while preserving unit-specific static imports") {
      val typing = new Typing(config)
      val unit1 = unit("One")
      val unit2 = unit("Two")

      val context1 = typing.session.activate(unit1)
      val staticImports = new StaticImportList
      staticImports.add(new StaticImportItem("java.lang.Math", true))
      context1.setStaticImports(staticImports)
      context1.setCurrentAccess(42)
      val typeParam = TypeParam("T", new TypedAST.TypeVariableType("T", typing.rootClass), typing.rootClass, java.util.List.of())
      typing.setTypeParams(typing.emptyTypeParams.extended(java.util.List.of(typeParam)))

      typing.withSuppressedReporting { () =>
        assert(!typing.reportingEnabled)
      }
      assert(typing.reportingEnabled)

      val context2 = typing.session.activate(unit2)
      assert(typing.unit_ eq unit2)
      assert(context2.currentDefinition == null)
      assert(context2.currentMapper == null)
      assert(context2.currentAccess == 0)
      assert(typing.typeParams_ == typing.emptyTypeParams)
      assert(context2.staticImports.getItems.isEmpty)
      assert(typing.reportingEnabled)

      val context1Again = typing.session.activate(unit1)
      assert(typing.unit_ eq unit1)
      assert(context1Again.staticImports eq staticImports)
      assert(context1Again.currentAccess == 0)
      assert(typing.typeParams_ == typing.emptyTypeParams)
      assert(typing.reportingEnabled)
    }

    it("restores reporting after an abandoned nested attempt and counts only its muted error") {
      val typing = new Typing(config)
      typing.session.activate(unit("Suppressed"))
      intercept[IllegalArgumentException] {
        typing.withSuppressedReporting[Boolean] { () =>
          typing.withSuppressedReporting[Boolean] { () =>
            typing.report(SemanticError.INCOMPATIBLE_TYPE, location, Array[AnyRef](BasicType.INT, BasicType.BOOLEAN))
            typing.reportingEnabled
          }
          assert(!typing.reportingEnabled)
          throw new IllegalArgumentException("abandon speculative argument typing")
        }
      }
      assert(typing.reportingEnabled)
      assert(typing.suppressedErrorCount == 1)
      assert(typing.problemCount == 0)
    }

    it("runs nested bound checks in order at the end of the outer scope and holds explicit batches") {
      val typing = new Typing(config)
      typing.session.activate(unit("Bounds"))
      val completed = scala.collection.mutable.ArrayBuffer.empty[String]
      def check(name: String): Runnable = () => { completed += name; () }

      val result = typing.withDeferredBoundChecks { () =>
        typing.deferBoundCheck(check("outer"))
        val inner = typing.withDeferredBoundChecks { () =>
          typing.deferBoundCheck(check("inner"))
          "resolved"
        }
        assert(completed.isEmpty)
        inner
      }
      assert(result == "resolved")
      assert(completed.toList == List("outer", "inner"))
      assert(!typing.boundChecksDeferred)
      val pending = typing.holdBoundChecks(() => typing.deferBoundCheck(check("held")))
      assert(completed.toList == List("outer", "inner"))
      pending.run()
      assert(completed.toList == List("outer", "inner", "held"))
    }

    it("keeps global type alias and extension registries visible across unit switches") {
      val typing = new Typing(config)
      val unit1 = unit("One")
      val unit2 = unit("Two")

      val aliasDecl = AST.TypeAliasDeclaration(location, 0, "Alias", java.util.Collections.emptyList(), typeNode("java.lang.String"))
      val aliasEntry = TypeAliasEntry(
        "example.Alias",
        java.util.List.of(),
        aliasDecl.targetType.desc,
        aliasDecl,
        java.util.List.of()
      )

      val container = ClassDefinition.newClass(location, Modifier.PUBLIC, "example.ExtensionContainer", typing.rootClass, Array.empty[ClassType])
      val extensionMethod = new TypedAST.ExtensionMethodDefinition(
        location,
        Modifier.PUBLIC | Modifier.STATIC,
        typing.rootClass,
        container,
        "ext",
        Array.empty,
        typing.rootClass,
        null
      )

      typing.session.activate(unit1)
      typing.typeAliases_.put("example.Alias", aliasEntry)
      typing.registerExtensionMethod("java.lang.String", extensionMethod)

      typing.session.activate(unit2)
      assert(typing.typeAliases_.get("example.Alias") == aliasEntry)
      // The registry also holds builtin String extensions (onion.Strings); the
      // user-registered method must remain visible across the unit switch.
      assert(typing.lookupExtensionMethods("java.lang.String").contains(extensionMethod))
    }
  }
}
