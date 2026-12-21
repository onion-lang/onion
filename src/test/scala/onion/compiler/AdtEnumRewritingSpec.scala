package onion.compiler

import onion.compiler.CompilerTestApi.*

import scala.jdk.CollectionConverters.*

import onion.compiler.AST.*
import onion.compiler.exceptions.CompilationException
import onion.compiler.toolbox.Message
import org.scalatest.funsuite.AnyFunSuite

/** Full-AST characterization of the ADT expansion and its position in Rewriting. */
class AdtEnumRewritingSpec extends AnyFunSuite {
  private val loc = Location(3, 5, 12, 6)
  private val fieldLoc = Location(4, 17)
  private val intType = TypeNode(fieldLoc, PrimitiveType(KInt), false)
  private val field = Argument(fieldLoc, "value", intType, IntegerLiteral(fieldLoc, 7, false), false)

  private def choice(
    params: List[Argument] = Nil,
    constants: List[EnumConstant] = List(
      enumCaseConstant(Location(4, 7), "Value", java.util.List.of(field)),
      enumCaseConstant(Location(5, 7), "Empty", java.util.List.of())
    ),
    sections: List[AccessSection] = Nil,
    typeParameters: List[TypeParameter] = Nil
  ): EnumDeclaration =
    EnumDeclaration(loc, M_PUBLIC, "Choice", params.asJava, constants.asJava, sections.asJava, typeParameters.asJava,
      java.util.List.of(), java.util.List.of())

  private val declaration = choice()

  private def expectedInterface(methods: List[MethodDeclaration] = Nil, params: List[TypeParameter] = Nil): InterfaceDeclaration =
    InterfaceDeclaration(loc, M_PUBLIC | M_SEALED, "Choice", java.util.List.of(), methods.asJava, params.asJava,
      java.util.List.of(), java.util.List.of(), null)

  private def expectedRecord(at: Location, name: String, params: List[TypeParameter], fields: List[Argument],
                             parent: TypeNode): RecordDeclaration =
    RecordDeclaration(at, M_PUBLIC, name, params.asJava, fields.asJava, java.util.List.of(parent), null,
      java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(),
      java.util.List.of(), java.util.List.of())

  private def unit(tops: List[Toplevel], rewriteBodies: Boolean = true): CompilationUnit =
    CompilationUnit(Location(1, 1), "choices.on", ModuleDeclaration(Location(1, 1), "demo"),
      ImportClause(Location(2, 1), java.util.List.of(AST.pair("List", "java.util.List")), java.util.List.of()),
      tops.asJava, rewriteBodies, java.util.Set.of("existing"))

  private def withTops(input: CompilationUnit, tops: List[Toplevel]): CompilationUnit =
    input.copy(input.location, input.sourceFile, input.module, input.imports, tops.asJava,
      input.needsBodyRewrite, input.topLevelAssignedNamesSet)

  private def method(bodyLoc: Location, name: String, monad: TypeNode, body: BlockExpression): MethodDeclaration =
    MethodDeclaration(bodyLoc, M_PUBLIC, name, java.util.List.of(), monad, body,
      java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of())

  test("expand products and singleton cases in place, retaining fields, spans and unit metadata") {
    val before = IntegerLiteral(Location(2, 8), 1, false)
    val after = StringLiteral(Location(14, 1), "after")
    val input = unit(List(before, declaration, after), rewriteBodies = false)
    val parent = TypeNode(loc, ReferenceType("Choice", false), false)
    val expected = withTops(input, List(
      before,
      expectedInterface(),
      expectedRecord(Location(4, 7), "Value", Nil, List(field), parent),
      expectedRecord(Location(5, 7), "Empty", Nil, Nil, parent),
      after
    ))
    assert(TestSupport.rewrite(input) == expected)
  }

  test("propagate ordered type parameters and bounds to every case and apply the parent type") {
    val params = List(
      TypeParameter(Location(3, 17), "T", TypeNode(loc, ReferenceType("Object", false), false), java.util.List.of()),
      TypeParameter(Location(3, 20), "U", null, java.util.List.of())
    )
    val genericField = withArgType(field, TypeNode(fieldLoc, ReferenceType("T", false), false))
    val generic = choice(typeParameters = params, constants = List(
      enumCaseConstant(fieldLoc, "Value", java.util.List.of(genericField)),
      enumCaseConstant(Location(5, 7), "Empty", java.util.List.of())))
    val input = unit(List(generic))
    val parent = TypeNode(loc, ParameterizedType(ReferenceType("Choice", false),
      java.util.List.of(ReferenceType("T", false), ReferenceType("U", false))), false)
    assert(TestSupport.rewrite(input) == withTops(input, List(
      expectedInterface(params = params),
      expectedRecord(fieldLoc, "Value", params, List(genericField), parent),
      expectedRecord(Location(5, 7), "Empty", params, Nil, parent)
    )))
  }

  test("preserve section method order and rewrite generated interface method bodies") {
    val bodyLoc = Location(8, 9)
    val monad = TypeNode(bodyLoc, ReferenceType("Future", false), false)
    val literal = IntegerLiteral(bodyLoc, 42, false)
    val body = BlockExpression(bodyLoc, java.util.List.of(DoExpression(bodyLoc, monad, java.util.List.of(literal))), null)
    val concrete = method(bodyLoc, "answer", monad, body)
    val abstractMethod = method(bodyLoc, "other", monad, null)
    val input = unit(List(choice(sections = List(
      AccessSection(loc, M_PUBLIC, java.util.List.of(concrete,
        FieldDeclaration(fieldLoc, M_PUBLIC, "ignored", intType, null))),
      AccessSection(bodyLoc, M_PUBLIC, java.util.List.of(abstractMethod))
    ))))
    val successful = StaticMethodCall(bodyLoc, monad, "successful", java.util.List.of(literal), java.util.List.of())
    val loweredMethod = method(bodyLoc, "answer", monad, BlockExpression(bodyLoc, java.util.List.of(successful), null))
    val parent = TypeNode(loc, ReferenceType("Choice", false), false)
    assert(TestSupport.rewrite(input) == withTops(input, List(
      expectedInterface(List(loweredMethod, abstractMethod)),
      expectedRecord(Location(4, 7), "Value", Nil, List(field), parent),
      expectedRecord(Location(5, 7), "Empty", Nil, Nil, parent)
    )))
  }

  test("leave homogeneous enums untouched and only lower case constants in mixed AST input") {
    val plain = enumConstant(loc, "PLAIN", java.util.List.of())
    val homogeneous = choice(constants = List(plain))
    val input = unit(List(homogeneous))
    assert(TestSupport.rewrite(input) == input)
    val mixed = choice(constants = plain :: declaration.constantsList.asScala.toList)
    assert(TestSupport.rewrite(unit(List(mixed))) == TestSupport.rewrite(unit(List(declaration))))
  }

  test("reject shared parameters with the original diagnostic and attach the unit source file") {
    val input = unit(List(choice(params = List(field))))
    val expected = CompileError("choices.on", loc,
      Message("error.semantic.adtEnumMixesSharedParams", Array[Any]("Choice")),
      SemanticError.ADT_ENUM_MIXES_SHARED_PARAMS.errorCode)
    val processed = intercept[CompilationException](TestSupport.rewrite(input))
    assert(processed.problems.toList == List(expected))
  }
}
