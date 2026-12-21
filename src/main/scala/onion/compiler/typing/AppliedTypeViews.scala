package onion.compiler.typing

import onion.compiler.TypedAST
import onion.compiler.TypedAST.{ClassType, Type}

import scala.collection.mutable.{HashMap, Set => MutableSet}

private[compiler] object AppliedTypeViews {

  def collectAppliedViewsFrom(target: ClassType): scala.collection.immutable.Map[ClassType, TypedAST.AppliedClassType] =
    val inOnion = TypeViews.inOnion
    val views = HashMap[ClassType, TypedAST.AppliedClassType]()
    inOnion.appliedViews(target).foreach(view => views += view.raw -> view)
    views.toMap

}

