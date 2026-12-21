package onion.compiler

import scala.jdk.CollectionConverters.*

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.diagrams.Diagrams
import onion.compiler.TestSupport._
import onion.compiler.exceptions.CompilationException

/**
 * Unit tests for the Rewriting phase of the Onion compiler.
 *
 * The Rewriting phase performs AST transformations before type checking,
 * including desugaring of do notation and recursive rewriting of nested expressions.
 */
class RewritingSpec extends AnyFunSpec with Diagrams {
  import RewritingSpec.Patterns

  private object Arguments {
    def unapplySeq(args: java.util.List[AST.Expression]): Some[Seq[AST.Expression]] =
      Some(args.asScala.toSeq)
  }

  // ============================================
  // Do Notation Desugaring Tests
  // ============================================

  describe("Do notation desugaring") {

    /** Helper to extract do expression from parsed class */
    def extractDoExpression(source: String): AST.Expression = {
      val unit = parseUnit(source)
      val rewritten = rewrite(unit)
      val clazz = rewritten.toplevelsList.get(0).asInstanceOf[AST.ClassDeclaration]
      val method = clazz.sectionsList.get(0).membersList.get(0).asInstanceOf[AST.MethodDeclaration]
      // Find the variable declaration with the do expression
      method.block.elementsList.asScala.toList.collectFirst {
        case Patterns.LocalVariableDeclaration(_, _, "result", _, init) => init
        case Patterns.ReturnExpression(_, result) => result
      }.getOrElse(fail("Could not find do expression in rewritten AST"))
    }

    it("desugars a single yield statement to M::successful(e)") {
      // do[Future] { yield 42 } => Future::successful(42)
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    val result = do[Future] { yield 42 };
          |    return result
          |  }
          |}""".stripMargin

      val result = extractDoExpression(source)
      result match {
        case Patterns.StaticMethodCall(_, typeRef, "successful", Arguments(Patterns.IntegerLiteral(_, 42, _)), _) =>
          assert(typeRef.desc.toString == "Future")
        case other =>
          fail(s"Expected StaticMethodCall to Future::successful, got: $other")
      }
    }

    it("desugars a single expression to M::successful(e)") {
      // do[Future] { 42 } => Future::successful(42)
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    val result = do[Future] { 42 };
          |    return result
          |  }
          |}""".stripMargin

      val result = extractDoExpression(source)
      result match {
        case Patterns.StaticMethodCall(_, typeRef, "successful", Arguments(Patterns.IntegerLiteral(_, 42, _)), _) =>
          assert(typeRef.desc.toString == "Future")
        case other =>
          fail(s"Expected StaticMethodCall to Future::successful, got: $other")
      }
    }

    it("desugars a binding followed by yield to a single map call") {
      // do[Future] { x <- getX(); yield x }
      // => getX().map((x) -> { x })   — map instead of bind+successful, so a
      // monad only needs map/bind (which is what lets do[List] work)
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    val result = do[Future] { x <- getX(); yield x };
          |    return result
          |  }
          |}""".stripMargin

      val result = extractDoExpression(source)
      result match {
        case Patterns.MethodCall(_, _: AST.UnqualifiedMethodCall, "map", Arguments(closure: AST.ClosureExpression), _) =>
          assert(closure.argsList.get(0).name == "x")
        case other =>
          fail(s"Expected MethodCall to map, got: $other")
      }
    }

    it("desugars multiple bindings to bind with a final map") {
      // do[Future] { x <- getX(); y <- getY(); yield x + y }
      // => getX().bind((x) -> { getY().map((y) -> { x + y }) })
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    val result = do[Future] { x <- getX(); y <- getY(); yield x + y };
          |    return result
          |  }
          |}""".stripMargin

      val result = extractDoExpression(source)
      result match {
        case Patterns.MethodCall(_, _, "bind", Arguments(outerClosure: AST.ClosureExpression), _) =>
          assert(outerClosure.argsList.get(0).name == "x")
          outerClosure.body.elementsList.get(0) match {
            case Patterns.MethodCall(_, _, "map", Arguments(innerClosure: AST.ClosureExpression), _) =>
              assert(innerClosure.argsList.get(0).name == "y")
            case other =>
              fail(s"Expected nested MethodCall to map, got: $other")
          }
        case other =>
          fail(s"Expected MethodCall to bind, got: $other")
      }
    }

    it("desugars intermediate expression as side-effect bind") {
      // do[Future] { sideEffect(); yield 42 }
      // => sideEffect().bind((_unused) -> { Future::successful(42) })
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    val result = do[Future] { sideEffect(); yield 42 };
          |    return result
          |  }
          |}""".stripMargin

      val result = extractDoExpression(source)
      result match {
        case Patterns.MethodCall(_, _, "bind", Arguments(closure: AST.ClosureExpression), _) =>
          assert(closure.argsList.get(0).name == "_unused")
        case other =>
          fail(s"Expected MethodCall to bind with _unused arg, got: $other")
      }
    }

    it("rejects empty do expression at parse time") {
      // Empty do expressions are rejected by the parser, not the rewriter
      import onion.compiler.parser.ParseException
      val source =
        """class Test {
          |public:
          |  def test(): Object {
          |    return do[Future] { }
          |  }
          |}""".stripMargin

      assertThrows[ParseException] {
        parseUnit(source)
      }
    }
  }

  // ============================================
  // Binary Expression Passthrough Tests
  // ============================================

  describe("Binary expression rewriting") {

    it("passes through addition with recursive rewriting") {
      val lhs = intLit(1)
      val rhs = intLit(2)
      val expr = add(lhs, rhs)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Addition(_, Patterns.IntegerLiteral(_, 1, _), Patterns.IntegerLiteral(_, 2, _)) =>
          // Success
        case other =>
          fail(s"Expected Addition(1, 2), got: $other")
      }
    }

    it("passes through subtraction with recursive rewriting") {
      val lhs = intLit(10)
      val rhs = intLit(5)
      val expr = sub(lhs, rhs)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Subtraction(_, Patterns.IntegerLiteral(_, 10, _), Patterns.IntegerLiteral(_, 5, _)) =>
          // Success
        case other =>
          fail(s"Expected Subtraction(10, 5), got: $other")
      }
    }

    it("passes through assignment with recursive rewriting") {
      val lhs = id("x")
      val rhs = intLit(42)
      val expr = assign(lhs, rhs)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Assignment(_, Patterns.Id(_, "x"), Patterns.IntegerLiteral(_, 42, _)) =>
          // Success
        case other =>
          fail(s"Expected Assignment(x, 42), got: $other")
      }
    }

    it("recursively rewrites nested binary expressions") {
      // (1 + 2) * 3
      val nested = add(intLit(1), intLit(2))
      val expr = mul(nested, intLit(3))
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Multiplication(_, Patterns.Addition(_, _, _), Patterns.IntegerLiteral(_, 3, _)) =>
          // Success
        case other =>
          fail(s"Expected Multiplication(Addition, 3), got: $other")
      }
    }
  }

  // ============================================
  // Unary Expression Passthrough Tests
  // ============================================

  describe("Unary expression rewriting") {

    it("passes through negation") {
      val expr = AST.Negate(defaultLoc, intLit(42))
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Negate(_, Patterns.IntegerLiteral(_, 42, _)) =>
          // Success
        case other =>
          fail(s"Expected Negate(42), got: $other")
      }
    }

    it("passes through logical not") {
      val expr = AST.Not(defaultLoc, boolLit(true))
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Not(_, Patterns.BooleanLiteral(_, flag)) if flag.booleanValue() =>
          // Success
        case other =>
          fail(s"Expected Not(true), got: $other")
      }
    }

    it("recursively rewrites nested unary expressions") {
      // -(-42)
      val inner = AST.Negate(defaultLoc, intLit(42))
      val expr = AST.Negate(defaultLoc, inner)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.Negate(_, Patterns.Negate(_, Patterns.IntegerLiteral(_, 42, _))) =>
          // Success
        case other =>
          fail(s"Expected Negate(Negate(42)), got: $other")
      }
    }
  }

  // ============================================
  // Literal Passthrough Tests
  // ============================================

  describe("Literal passthrough") {

    it("passes through integer literal unchanged") {
      val expr = intLit(42)
      val result = rewriteExpression(expr)
      assert(result == expr)
    }

    it("passes through long literal unchanged") {
      val expr = longLit(123456789L)
      val result = rewriteExpression(expr)
      assert(result == expr)
    }

    it("passes through double literal unchanged") {
      val expr = doubleLit(3.14)
      val result = rewriteExpression(expr)
      assert(result == expr)
    }

    it("passes through boolean literal unchanged") {
      val trueExpr = boolLit(true)
      val falseExpr = boolLit(false)
      assert(rewriteExpression(trueExpr) == trueExpr)
      assert(rewriteExpression(falseExpr) == falseExpr)
    }

    it("passes through string literal unchanged") {
      val expr = stringLit("hello")
      val result = rewriteExpression(expr)
      assert(result == expr)
    }

    it("passes through null literal unchanged") {
      val expr = nullLit
      val result = rewriteExpression(expr)
      assert(result == expr)
    }
  }

  // ============================================
  // Control Flow Rewriting Tests
  // ============================================

  describe("If expression rewriting") {

    it("rewrites if condition, then block, and else block") {
      val condition = boolLit(true)
      val thenBlock = block(exprBox(intLit(1)))
      val elseBlock = block(exprBox(intLit(2)))
      val expr = ifExpr(condition, thenBlock, elseBlock)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.IfExpression(_, Patterns.BooleanLiteral(_, flag), thenB, elseB) if flag.booleanValue() =>
          assert(thenB != null)
          assert(elseB != null)
        case other =>
          fail(s"Expected IfExpression, got: $other")
      }
    }

    it("handles if without else") {
      val condition = boolLit(true)
      val thenBlock = block(exprBox(intLit(1)))
      val expr = ifExpr(condition, thenBlock, null)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.IfExpression(_, _, _, elseB) =>
          assert(elseB == null)
        case other =>
          fail(s"Expected IfExpression without else, got: $other")
      }
    }
  }

  describe("While expression rewriting") {

    it("rewrites while condition and body") {
      val condition = boolLit(true)
      val body = block(exprBox(intLit(1)))
      val expr = whileExpr(condition, body)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.WhileExpression(_, Patterns.BooleanLiteral(_, flag), bodyBlock) if flag.booleanValue() =>
          assert(bodyBlock != null)
        case other =>
          fail(s"Expected WhileExpression, got: $other")
      }
    }
  }

  describe("For expression rewriting") {

    it("rewrites for init, condition, update, and body") {
      val init = localVar("i", intType, intLit(0))
      val condition = AST.LessThan(defaultLoc, id("i"), intLit(10))
      val update = AST.PostIncrement(defaultLoc, id("i"))
      val body = block(exprBox(intLit(1)))
      val expr = forExpr(forInit(init), condition, update, body)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.ForExpression(_, _, cond, upd, bodyBlock) =>
          assert(cond != null)
          assert(upd != null)
          assert(bodyBlock != null)
        case other =>
          fail(s"Expected ForExpression, got: $other")
      }
    }

    it("handles for with null condition") {
      val init = emptyExpr
      val body = block(exprBox(intLit(1)))
      val expr = forExpr(init, null, null, body)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.ForExpression(_, _, cond, upd, _) =>
          assert(cond == null)
          assert(upd == null)
        case other =>
          fail(s"Expected ForExpression with null condition, got: $other")
      }
    }
  }

  describe("Block expression rewriting") {

    it("rewrites all elements in a block") {
      val blk = block(exprBox(intLit(1)), exprBox(intLit(2)), exprBox(intLit(3)))
      val result = rewriteBlock(blk)

      assert(result.elementsList.size() == 3)
    }

    it("handles empty block") {
      val blk = block()
      val result = rewriteBlock(blk)
      assert(result.elementsList.isEmpty)
    }

    it("handles null block") {
      val result = rewriteBlock(null)
      assert(result == null)
    }
  }

  // ============================================
  // Method Call Rewriting Tests
  // ============================================

  describe("Method call rewriting") {

    it("rewrites target and arguments") {
      val target = id("obj")
      val arg1 = intLit(1)
      val arg2 = intLit(2)
      val expr = methodCall(target, "foo", arg1, arg2)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.MethodCall(_, Patterns.Id(_, "obj"), "foo", Arguments(_, _), _) =>
          // Success
        case other =>
          fail(s"Expected MethodCall, got: $other")
      }
    }

    it("rewrites unqualified method call arguments") {
      val expr = call("foo", intLit(1), intLit(2))
      val result = rewriteExpression(expr)

      result match {
        case Patterns.UnqualifiedMethodCall(_, "foo", Arguments(_, _), _) =>
          // Success
        case other =>
          fail(s"Expected UnqualifiedMethodCall, got: $other")
      }
    }

    it("rewrites static method call arguments") {
      val expr = staticCall(refType("Math"), "abs", intLit(-42))
      val result = rewriteExpression(expr)

      result match {
        case Patterns.StaticMethodCall(_, _, "abs", Arguments(Patterns.IntegerLiteral(_, -42, _)), _) =>
          // Success
        case other =>
          fail(s"Expected StaticMethodCall, got: $other")
      }
    }
  }

  // ============================================
  // Closure Rewriting Tests
  // ============================================

  describe("Closure expression rewriting") {

    it("rewrites closure body") {
      val closureArg = arg("x", intType)
      val body = block(exprBox(add(id("x"), intLit(1))))
      val expr = closure(List(closureArg), body)
      val result = rewriteExpression(expr)

      result match {
        case Patterns.ClosureExpression(_, _, _, args, _, body) =>
          assert(args.get(0).name == "x")
          assert(body != null)
        case other =>
          fail(s"Expected ClosureExpression, got: $other")
      }
    }
  }

  // ============================================
  // Declaration Rewriting Tests
  // ============================================

  describe("Declaration rewriting") {

    it("rewrites method body") {
      val body = block(returnExpr(intLit(42)))
      val method = methodDecl("test", Nil, intType, body)
      val section = accessSection(AST.M_PUBLIC, method)
      val clazz = classDecl("Test", List(section))
      val unit = compilationUnit(List(clazz))

      val result = rewrite(unit)
      val resultClass = result.toplevelsList.get(0).asInstanceOf[AST.ClassDeclaration]
      val resultMethod = resultClass.sectionsList.get(0).membersList.get(0).asInstanceOf[AST.MethodDeclaration]

      assert(resultMethod.block != null)
    }

    it("rewrites field initializer") {
      val field = fieldDecl("x", intType, intLit(42))
      val section = accessSection(AST.M_PUBLIC, field)
      val clazz = classDecl("Test", List(section))
      val unit = compilationUnit(List(clazz))

      val result = rewrite(unit)
      val resultClass = result.toplevelsList.get(0).asInstanceOf[AST.ClassDeclaration]
      val resultField = resultClass.sectionsList.get(0).membersList.get(0).asInstanceOf[AST.FieldDeclaration]

      result.toplevelsList.get(0) match {
        case declaration: AST.ClassDeclaration =>
          declaration.sectionsList.get(0).membersList.get(0) match {
            case Patterns.FieldDeclaration(_, _, "x", _, Patterns.IntegerLiteral(_, 42, _)) =>
              // Success
            case other =>
              fail(s"Expected FieldDeclaration, got: $other")
          }
        case other =>
          fail(s"Expected ClassDeclaration, got: $other")
      }
    }

    it("rewrites global variable initializer") {
      // Create a GlobalVariableDeclaration directly since the parser
      // treats top-level val/var as LocalVariableDeclaration
      val globalVar = AST.GlobalVariableDeclaration(
        defaultLoc, 0, "x", intType, add(intLit(40), intLit(2))
      )
      val unit = compilationUnit(List(globalVar))
      val result = rewrite(unit)

      result.toplevelsList.get(0) match {
        case Patterns.GlobalVariableDeclaration(_, _, "x", _, Patterns.Addition(_, _, _)) =>
          // Success - initializer expression was rewritten
        case other =>
          fail(s"Expected GlobalVariableDeclaration with rewritten init, got: $other")
      }
    }
  }

  // ============================================
  // Complex Nested Rewriting Tests
  // ============================================

  describe("Complex nested rewriting") {

    it("rewrites deeply nested expressions") {
      // if (true) { while (x < 10) { x = x + 1 } }
      val source =
        """
          |class Test {
          |public:
          |  def test(): Void {
          |    var x: Int = 0
          |    if (true) {
          |      while (x < 10) {
          |        x = x + 1
          |      }
          |    }
          |  }
          |}
          |""".stripMargin

      val unit = parseUnit(source)
      val result = rewrite(unit)

      // If it parses and rewrites without exception, the test passes
      assert(result.toplevelsList.size() > 0)
    }

    it("rewrites do expression inside loop") {
      val source =
        """
          |class Test {
          |public:
          |  def test(): Object {
          |    var i: Int = 0
          |    while (i < 10) {
          |      i = i + 1
          |    }
          |    return do[Future] { yield i }
          |  }
          |}
          |""".stripMargin

      val unit = parseUnit(source)
      val result = rewrite(unit)

      // Verify the do expression was desugared
      val testClass = result.toplevelsList.get(0).asInstanceOf[AST.ClassDeclaration]
      val testMethod = testClass.sectionsList.get(0).membersList.get(0).asInstanceOf[AST.MethodDeclaration]
      val returnExpr = testMethod.block.elementsList.asScala.toList.last.asInstanceOf[AST.ReturnExpression]

      returnExpr.result match {
        case Patterns.StaticMethodCall(_, typeRef, "successful", _, _) =>
          assert(typeRef.desc.toString == "Future")
        case other =>
          fail(s"Expected StaticMethodCall to Future::successful, got: $other")
      }
    }
  }
}


private object RewritingSpec {
  // Keep the structural assertions local to the suite that uses them.
  object Patterns {
    object Addition {
      def unapply(n: AST.Addition) = Some((n.location, n.lhs, n.rhs))
    }
    object Assignment {
      def unapply(n: AST.Assignment) = Some((n.location, n.lhs, n.rhs))
    }
    object BooleanLiteral {
      def unapply(n: AST.BooleanLiteral) = Some((n.location, n.value))
    }
    object ClosureExpression {
      def unapply(n: AST.ClosureExpression) = Some((n.location, n.typeRef, n.mname, n.argsList, n.returns, n.body))
    }
    object Id {
      def unapply(n: AST.Id) = Some((n.location, n.name))
    }
    object IntegerLiteral {
      def unapply(n: AST.IntegerLiteral) = Some((n.location, n.value, n.hexEndsInB))
    }
    object MethodCall {
      def unapply(n: AST.MethodCall) = Some((n.location, n.target, n.name, n.argsList, n.typeArgsList))
    }
    object Multiplication {
      def unapply(n: AST.Multiplication) = Some((n.location, n.lhs, n.rhs))
    }
    object Negate {
      def unapply(n: AST.Negate) = Some((n.location, n.term))
    }
    object Not {
      def unapply(n: AST.Not) = Some((n.location, n.term))
    }
    object UnqualifiedMethodCall {
      def unapply(n: AST.UnqualifiedMethodCall) = Some((n.location, n.name, n.argsList, n.typeArgsList))
    }
    object StaticMethodCall {
      def unapply(n: AST.StaticMethodCall) = Some((n.location, n.typeRef, n.name, n.argsList, n.typeArgsList))
    }
    object Subtraction {
      def unapply(n: AST.Subtraction) = Some((n.location, n.lhs, n.rhs))
    }
    object ForExpression {
      def unapply(n: AST.ForExpression) = Some((n.location, n.init, n.condition, n.update, n.block))
    }
    object IfExpression {
      def unapply(n: AST.IfExpression) = Some((n.location, n.condition, n.thenBlock, n.elseBlock))
    }
    object LocalVariableDeclaration {
      def unapply(n: AST.LocalVariableDeclaration) = Some((n.location, n.modifiers, n.name, n.typeRef, n.init))
    }
    object ReturnExpression {
      def unapply(n: AST.ReturnExpression) = Some((n.location, n.result))
    }
    object WhileExpression {
      def unapply(n: AST.WhileExpression) = Some((n.location, n.condition, n.block))
    }
    object GlobalVariableDeclaration {
      def unapply(n: AST.GlobalVariableDeclaration) = Some((n.location, n.modifiers, n.name, n.typeRef, n.init))
    }
    object FieldDeclaration {
      def unapply(n: AST.FieldDeclaration) = Some((n.location, n.modifiers, n.name, n.typeRef, n.init))
    }
  }
}
