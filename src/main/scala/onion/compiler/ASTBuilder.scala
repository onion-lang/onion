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

class DefaultASTBuilder extends ASTBuilder {
  /** The Onion factory (`OnionAstFactory.on`); this class keeps the stand-in bodies. */
  private val factory: ASTBuilder = AstFactory.create()
  private def inOnion: ASTBuilder = if (factory == null || StandIns.forced) null else factory

  private val binaryOperators: Map[String, (Location, AST.Expression, AST.Expression) => AST.Expression] = Map(
    "+" -> ((location, lhs, rhs) => AST.Addition(location, lhs, rhs)),
    "-" -> ((location, lhs, rhs) => AST.Subtraction(location, lhs, rhs)),
    "*" -> ((location, lhs, rhs) => AST.Multiplication(location, lhs, rhs)),
    "/" -> ((location, lhs, rhs) => AST.Division(location, lhs, rhs)),
    "%" -> ((location, lhs, rhs) => AST.Modulo(location, lhs, rhs)),
    "==" -> ((location, lhs, rhs) => AST.Equal(location, lhs, rhs)),
    "!=" -> ((location, lhs, rhs) => AST.NotEqual(location, lhs, rhs)),
    "<" -> ((location, lhs, rhs) => AST.LessThan(location, lhs, rhs)),
    "<=" -> ((location, lhs, rhs) => AST.LessOrEqual(location, lhs, rhs)),
    ">" -> ((location, lhs, rhs) => AST.GreaterThan(location, lhs, rhs)),
    ">=" -> ((location, lhs, rhs) => AST.GreaterOrEqual(location, lhs, rhs)),
    "&&" -> ((location, lhs, rhs) => AST.LogicalAnd(location, lhs, rhs)),
    "||" -> ((location, lhs, rhs) => AST.LogicalOr(location, lhs, rhs)),
    "=" -> ((location, lhs, rhs) => AST.Assignment(location, lhs, rhs)),
    "+=" -> ((location, lhs, rhs) => AST.AdditionAssignment(location, lhs, rhs)),
    "-=" -> ((location, lhs, rhs) => AST.SubtractionAssignment(location, lhs, rhs)),
    "*=" -> ((location, lhs, rhs) => AST.MultiplicationAssignment(location, lhs, rhs)),
    "/=" -> ((location, lhs, rhs) => AST.DivisionAssignment(location, lhs, rhs)),
    "%=" -> ((location, lhs, rhs) => AST.ModuloAssignment(location, lhs, rhs)),
    ":?" -> ((location, lhs, rhs) => AST.Elvis(location, lhs, rhs))
  )

  private val unaryOperators: Map[String, (Location, AST.Expression) => AST.Expression] = Map(
    "+" -> ((location, operand) => AST.Posit(location, operand)),
    "-" -> ((location, operand) => AST.Negate(location, operand)),
    "!" -> ((location, operand) => AST.Not(location, operand)),
    "++" -> ((location, operand) => AST.PostIncrement(location, operand)), // Parser handles pre/post.
    "--" -> ((location, operand) => AST.PostDecrement(location, operand))  // Parser handles pre/post.
  )

  def createCompilationUnit(
    location: Location,
    sourceFile: String,
    module: AST.ModuleDeclaration,
    imports: AST.ImportClause,
    toplevels: List[AST.Toplevel]
  ): AST.CompilationUnit = {
    if (inOnion != null) return inOnion.createCompilationUnit(location, sourceFile, module, imports, toplevels)
    AST.CompilationUnit(location, sourceFile, module, imports, toplevels)
  }

  def createModuleDeclaration(location: Location, name: String): AST.ModuleDeclaration = {
    if (inOnion != null) return inOnion.createModuleDeclaration(location, name)
    AST.ModuleDeclaration(location, name)
  }

  def createImportClause(
    location: Location,
    mapping: List[(String, String)],
    staticImports: List[(String, String)]
  ): AST.ImportClause = {
    if (inOnion != null) return inOnion.createImportClause(location, mapping, staticImports)
    AST.ImportClause(location, mapping, staticImports)
  }

  def createClassDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superClass: AST.TypeNode,
    interfaces: List[AST.TypeNode],
    defaultSection: Option[AST.AccessSection],
    sections: List[AST.AccessSection],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.ClassDeclaration = {
    if (inOnion != null) return inOnion.createClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)
    AST.ClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)
  }

  def createInterfaceDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superTypes: List[AST.TypeNode],
    methods: List[AST.MethodDeclaration],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.InterfaceDeclaration = {
    if (inOnion != null) return inOnion.createInterfaceDeclaration(location, modifiers, name, superTypes, methods, typeParameters)
    AST.InterfaceDeclaration(location, modifiers, name, superTypes, methods, typeParameters)
  }

  def createRecordDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.RecordDeclaration = {
    if (inOnion != null) return inOnion.createRecordDeclaration(location, modifiers, name, args, typeParameters)
    AST.RecordDeclaration(location, modifiers, name, typeParameters, args)
  }

  def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: List[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: List[AST.TypeParameter] = Nil
  ): AST.MethodDeclaration = {
    if (inOnion != null) return inOnion.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
    AST.MethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
  }

  def createTypeParameter(
    location: Location,
    name: String,
    upperBound: Option[AST.TypeNode]
  ): AST.TypeParameter = {
    if (inOnion != null) return inOnion.createTypeParameter(location, name, upperBound)
    AST.TypeParameter(location, name, upperBound)
  }

  def createConstructorDeclaration(
    location: Location,
    modifiers: Int,
    args: List[AST.Argument],
    params: List[AST.Expression],
    body: AST.BlockExpression
  ): AST.ConstructorDeclaration = {
    if (inOnion != null) return inOnion.createConstructorDeclaration(location, modifiers, args, params, body)
    AST.ConstructorDeclaration(location, modifiers, args, params, body)
  }

  def createFieldDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    typeRef: AST.TypeNode,
    init: AST.Expression
  ): AST.FieldDeclaration = {
    if (inOnion != null) return inOnion.createFieldDeclaration(location, modifiers, name, typeRef, init)
    AST.FieldDeclaration(location, modifiers, name, typeRef, init)
  }

  def createBlockExpression(
    location: Location,
    statements: List[AST.BlockElement]
  ): AST.BlockExpression = {
    if (inOnion != null) return inOnion.createBlockExpression(location, statements)
    AST.BlockExpression(location, statements)
  }

  def createBinaryExpression(
    location: Location,
    operator: String,
    lhs: AST.Expression,
    rhs: AST.Expression
  ): AST.Expression = {
    if (inOnion != null) return inOnion.createBinaryExpression(location, operator, lhs, rhs)
    binaryOperators.get(operator) match {
      case Some(factory) => factory(location, lhs, rhs)
      case None => throw new IllegalArgumentException(s"Unknown binary operator: $operator")
    }
  }

  def createUnaryExpression(
    location: Location,
    operator: String,
    operand: AST.Expression
  ): AST.Expression = {
    if (inOnion != null) return inOnion.createUnaryExpression(location, operator, operand)
    unaryOperators.get(operator) match {
      case Some(factory) => factory(location, operand)
      case None => throw new IllegalArgumentException(s"Unknown unary operator: $operator")
    }
  }

  def createLiteral(location: Location, value: Any): AST.Expression = {
    if (inOnion != null) return inOnion.createLiteral(location, value)
    value match {
      case b: Boolean => AST.BooleanLiteral(location, b)
      case c: Char => AST.CharacterLiteral(location, c)
      case i: Int => AST.IntegerLiteral(location, i)
      case l: Long => AST.LongLiteral(location, l)
      case f: Float => AST.FloatLiteral(location, f)
      case d: Double => AST.DoubleLiteral(location, d)
      case s: String => AST.StringLiteral(location, s)
      case null => AST.NullLiteral(location)
      case _ => throw new IllegalArgumentException(s"Unknown literal type: ${value.getClass}")
    }
  }

  def createIdentifier(location: Location, name: String): AST.Id = {
    if (inOnion != null) return inOnion.createIdentifier(location, name)
    AST.Id(location, name)
  }

  def createTypeNode(
    location: Location,
    desc: AST.TypeDescriptor,
    isRelaxed: Boolean
  ): AST.TypeNode = {
    if (inOnion != null) return inOnion.createTypeNode(location, desc, isRelaxed)
    AST.TypeNode(location, desc, isRelaxed)
  }

  def createArgument(
    location: Location,
    name: String,
    typeRef: AST.TypeNode
  ): AST.Argument = {
    if (inOnion != null) return inOnion.createArgument(location, name, typeRef)
    AST.Argument(location, name, typeRef)
  }

  def createAccessSection(
    location: Location,
    modifiers: Int,
    members: List[AST.MemberDeclaration]
  ): AST.AccessSection = {
    if (inOnion != null) return inOnion.createAccessSection(location, modifiers, members)
    AST.AccessSection(location, modifiers, members)
  }
}
