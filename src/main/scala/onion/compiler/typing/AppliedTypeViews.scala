package onion.compiler.typing

import onion.compiler.TypedAST.{AppliedClassType, ClassType}

/** Keep the traversal order while allowing a later view of the same class to replace it. */
private[compiler] object AppliedTypeViews:
  def collectAppliedViewsFrom(target: ClassType): java.util.Map[ClassType, AppliedClassType] =
    val views = new java.util.LinkedHashMap[ClassType, AppliedClassType]()
    TypeViews.inOnion.appliedViews(target).foreach(view => views.put(view.raw, view))
    java.util.Collections.unmodifiableMap(views)
