package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

import scala.jdk.CollectionConverters.*
import scala.collection.mutable.Buffer

/** A script's entry point. Written in Onion (`OnionTopLevel.on`, through [[EntryPoints]]). */
private[compiler] final class EntryPointSupport(
  typing: Typing,
  addReturnNode: (ActionStatement, Type) => StatementBlock
) {
  def stringArgsType: ArrayType =
    typing.loadArray(typing.loadRequired("java.lang.String"), 1)

  def createStartMethod(
    unit: AST.CompilationUnit,
    klass: ClassDefinition,
    argsType: Type
  ): MethodDefinition =
    new MethodDefinition(unit.location, AST.M_PUBLIC, klass, "start", Array[Type](argsType), BasicType.VOID, null)

  private def host = new EntryPointHost(typing, addReturnNode)

  def createMain(top: ClassType, ref: Method, name: String, args: Array[Type], ret: Type): MethodDefinition = {
    TopLevelParts.entryPointsInOnion.createMain(host, top, ref, name, args, ret)
  }

  def attachStartAndMain(
    klass: ClassDefinition,
    startMethod: MethodDefinition,
    statements: java.util.List[ActionStatement],
    fieldInitStatements: java.util.List[ActionStatement],
    context: LocalContext,
    argsType: Type
  ): Unit = {
    TopLevelParts.entryPointsInOnion.attachStartAndMain(host, klass, startMethod, statements, fieldInitStatements, context, argsType)
  }

}
