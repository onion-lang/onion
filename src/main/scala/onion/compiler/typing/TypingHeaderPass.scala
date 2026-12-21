package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.{Message, Paths}
import onion.compiler.typing.session.NameResolutionContext
import onion.compiler.typing.session.TypingUnitContext

import scala.collection.mutable.Buffer

/**
 * The first typing pass: every type a unit declares gets its name. Written in Onion
 * (`OnionHeaderPass.on`, through [[HeaderPass]]); this class only hands it the unit.
 */
final class TypingHeaderPass(private val typing: Typing, private val unitContext: TypingUnitContext) {
  private val unit = unitContext.unit

  def run(): Unit = {
    HeaderPass.inOnion.run(new HeaderPassHost(typing, unitContext))
  }

  /** Reports each single-class and static import that names no class. Runs after every
    * unit's header pass, so an import of a class declared in a file later on the command
    * line is found (#2776). */
  def checkImports(): Unit = {
    HeaderPass.inOnion.checkImports(new HeaderPassHost(typing, unitContext))
  }

  def collectStaticImports(): StaticImportList = {
    HeaderPass.inOnion.collectStaticImports(new HeaderPassHost(typing, unitContext))
  }

  private def extractTypeDescName(desc: AST.TypeDescriptor): String = {
    desc match {
      case AST.ReferenceType(name, _) => name.replace(".", "_")
      case AST.ParameterizedType(component, params) =>
        extractTypeDescName(component) + "_" + params.map(extractTypeDescName).mkString("_")
      case AST.ArrayType(component) => extractTypeDescName(component) + "_Array"
      case AST.PrimitiveType(kind) => kind.toString
      case _ => "Unknown"
    }
  }

}
