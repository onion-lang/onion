package onion.compiler

import scala.collection.immutable.List

/** The AST factory written in Onion (`OnionAstFactory.on`), loaded by name. */
object AstFactory {
  private lazy val implementation: Class[?] =
    try Class.forName("onion.compiler.OnionAstFactory")
    catch {
      case e: ClassNotFoundException =>
        throw new IllegalStateException("internal error: the AST factory (OnionAstFactory) is missing from this build", e)
    }
  def create(): ASTBuilder =
    implementation.getConstructor(classOf[AstFactoryHost]).newInstance(new AstFactoryHost).asInstanceOf[ASTBuilder]
}

/**
 * What the AST factory written in Onion reaches: the nodes whose constructors have parameters
 * the parser does not give (their Scala defaults), built here so both versions get the same ones.
 */
final class AstFactoryHost {
  def compilationUnit(location: Location, sourceFile: String, module: AST.ModuleDeclaration, imports: AST.ImportClause,
                      toplevels: List[AST.Toplevel]): AST.CompilationUnit =
    AST.CompilationUnit(location, sourceFile, module, imports, toplevels)
  def classDeclaration(location: Location, modifiers: Int, name: String, superClass: AST.TypeNode, interfaces: List[AST.TypeNode],
                       defaultSection: Option[AST.AccessSection], sections: List[AST.AccessSection],
                       typeParameters: List[AST.TypeParameter]): AST.ClassDeclaration =
    AST.ClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)
  def interfaceDeclaration(location: Location, modifiers: Int, name: String, superTypes: List[AST.TypeNode],
                           methods: List[AST.MethodDeclaration], typeParameters: List[AST.TypeParameter]): AST.InterfaceDeclaration =
    AST.InterfaceDeclaration(location, modifiers, name, superTypes, methods, typeParameters)
  def recordDeclaration(location: Location, modifiers: Int, name: String, args: List[AST.Argument],
                        typeParameters: List[AST.TypeParameter]): AST.RecordDeclaration =
    AST.RecordDeclaration(location, modifiers, name, typeParameters, args)
  def methodDeclaration(location: Location, modifiers: Int, name: String, args: List[AST.Argument], returnType: AST.TypeNode,
                        body: AST.BlockExpression, typeParameters: List[AST.TypeParameter]): AST.MethodDeclaration =
    AST.MethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
  def typeParameter(location: Location, name: String, upperBound: Option[AST.TypeNode]): AST.TypeParameter =
    AST.TypeParameter(location, name, upperBound)
  def constructorDeclaration(location: Location, modifiers: Int, args: List[AST.Argument], params: List[AST.Expression],
                             body: AST.BlockExpression): AST.ConstructorDeclaration =
    AST.ConstructorDeclaration(location, modifiers, args, params, body)
  def blockExpression(location: Location, statements: List[AST.BlockElement]): AST.BlockExpression =
    AST.BlockExpression(location, statements)
  def argument(location: Location, name: String, typeRef: AST.TypeNode): AST.Argument = AST.Argument(location, name, typeRef)
  def integerLiteral(location: Location, value: Int): AST.Expression = AST.IntegerLiteral(location, value)
}
