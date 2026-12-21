package onion.compiler

import scala.collection.immutable.List

trait ASTBuilder {
  def createCompilationUnit(
    location: Location,
    sourceFile: String,
    module: AST.ModuleDeclaration,
    imports: AST.ImportClause,
    toplevels: List[AST.Toplevel]
  ): AST.CompilationUnit

  def createModuleDeclaration(location: Location, name: String): AST.ModuleDeclaration

  def createImportClause(
    location: Location,
    mapping: List[(String, String)],
    staticImports: List[(String, String)]
  ): AST.ImportClause

  def createClassDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superClass: AST.TypeNode,
    interfaces: List[AST.TypeNode],
    defaultSection: Option[AST.AccessSection],
    sections: List[AST.AccessSection],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.ClassDeclaration

  def createInterfaceDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superTypes: List[AST.TypeNode],
    methods: List[AST.MethodDeclaration],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.InterfaceDeclaration

  def createRecordDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.RecordDeclaration

  def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.MethodDeclaration

  def createTypeParameter(
    location: Location,
    name: String,
    upperBound: Option[AST.TypeNode]
  ): AST.TypeParameter

  def createConstructorDeclaration(
    location: Location,
    modifiers: Int,
    args: List[AST.Argument],
    params: List[AST.Expression],
    body: AST.BlockExpression
  ): AST.ConstructorDeclaration

  def createFieldDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    typeRef: AST.TypeNode,
    init: AST.Expression
  ): AST.FieldDeclaration

  def createBlockExpression(
    location: Location,
    statements: List[AST.BlockElement]
  ): AST.BlockExpression

  def createBinaryExpression(
    location: Location,
    operator: String,
    lhs: AST.Expression,
    rhs: AST.Expression
  ): AST.Expression

  def createUnaryExpression(
    location: Location,
    operator: String,
    operand: AST.Expression
  ): AST.Expression

  def createLiteral(location: Location, value: Any): AST.Expression

  def createIdentifier(location: Location, name: String): AST.Id

  def createTypeNode(
    location: Location,
    desc: AST.TypeDescriptor,
    isRelaxed: Boolean
  ): AST.TypeNode

  def createArgument(
    location: Location,
    name: String,
    typeRef: AST.TypeNode
  ): AST.Argument

  def createAccessSection(
    location: Location,
    modifiers: Int,
    members: List[AST.MemberDeclaration]
  ): AST.AccessSection
}

/** The AST factory written in Onion (`OnionAstFactory.on`), loaded by name. */
object AstFactory {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.OnionAstFactory")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the AST factory (OnionAstFactory) is missing from this build", e)
    }
  def create(): ASTBuilder = implementation.getConstructor().newInstance().asInstanceOf[ASTBuilder]
}

/**
 * The AST factory the JavaCC parser calls. The work is done by `OnionAstFactory.on`
 * (docs/design/self-hosting-parsing.md); subclasses may override a factory method.
 */
class DefaultASTBuilder extends ASTBuilder {
  private val factory: ASTBuilder = AstFactory.create()

  def createCompilationUnit(
    location: Location,
    sourceFile: String,
    module: AST.ModuleDeclaration,
    imports: AST.ImportClause,
    toplevels: List[AST.Toplevel]
  ): AST.CompilationUnit =
    factory.createCompilationUnit(location, sourceFile, module, imports, toplevels)

  def createModuleDeclaration(location: Location, name: String): AST.ModuleDeclaration =
    factory.createModuleDeclaration(location, name)

  def createImportClause(
    location: Location,
    mapping: List[(String, String)],
    staticImports: List[(String, String)]
  ): AST.ImportClause =
    factory.createImportClause(location, mapping, staticImports)

  def createClassDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superClass: AST.TypeNode,
    interfaces: List[AST.TypeNode],
    defaultSection: Option[AST.AccessSection],
    sections: List[AST.AccessSection],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.ClassDeclaration =
    factory.createClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)

  def createInterfaceDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superTypes: List[AST.TypeNode],
    methods: List[AST.MethodDeclaration],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.InterfaceDeclaration =
    factory.createInterfaceDeclaration(location, modifiers, name, superTypes, methods, typeParameters)

  def createRecordDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.RecordDeclaration =
    factory.createRecordDeclaration(location, modifiers, name, args, typeParameters)

  def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.MethodDeclaration =
    factory.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)

  def createTypeParameter(
    location: Location,
    name: String,
    upperBound: Option[AST.TypeNode]
  ): AST.TypeParameter =
    factory.createTypeParameter(location, name, upperBound)

  def createConstructorDeclaration(
    location: Location,
    modifiers: Int,
    args: List[AST.Argument],
    params: List[AST.Expression],
    body: AST.BlockExpression
  ): AST.ConstructorDeclaration =
    factory.createConstructorDeclaration(location, modifiers, args, params, body)

  def createFieldDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    typeRef: AST.TypeNode,
    init: AST.Expression
  ): AST.FieldDeclaration =
    factory.createFieldDeclaration(location, modifiers, name, typeRef, init)

  def createBlockExpression(
    location: Location,
    statements: List[AST.BlockElement]
  ): AST.BlockExpression =
    factory.createBlockExpression(location, statements)

  def createBinaryExpression(
    location: Location,
    operator: String,
    lhs: AST.Expression,
    rhs: AST.Expression
  ): AST.Expression =
    factory.createBinaryExpression(location, operator, lhs, rhs)

  def createUnaryExpression(
    location: Location,
    operator: String,
    operand: AST.Expression
  ): AST.Expression =
    factory.createUnaryExpression(location, operator, operand)

  def createLiteral(location: Location, value: Any): AST.Expression =
    factory.createLiteral(location, value)

  def createIdentifier(location: Location, name: String): AST.Id =
    factory.createIdentifier(location, name)

  def createTypeNode(
    location: Location,
    desc: AST.TypeDescriptor,
    isRelaxed: Boolean
  ): AST.TypeNode =
    factory.createTypeNode(location, desc, isRelaxed)

  def createArgument(
    location: Location,
    name: String,
    typeRef: AST.TypeNode
  ): AST.Argument =
    factory.createArgument(location, name, typeRef)

  def createAccessSection(
    location: Location,
    modifiers: Int,
    members: List[AST.MemberDeclaration]
  ): AST.AccessSection =
    factory.createAccessSection(location, modifiers, members)
}
