package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Classes
import onion.compiler.typing.session.TypingUnitContext

import scala.jdk.CollectionConverters.*
import scala.reflect.ClassTag
import java.util.{TreeSet => JTreeSet}

/**
 * The fourth typing pass: the members a declaration has twice. Written in Onion
 * (`OnionDuplicationPass.on`, through [[DuplicationPass]]); this class only hands it the unit.
 */
final class TypingDuplicationPass(private val typing: Typing, private val unitContext: TypingUnitContext) {
  private val unit = unitContext.unit

  def run(): Unit = {
    DuplicationPass.inOnion.run(new DuplicationPassHost(typing, unitContext))
  }

}
