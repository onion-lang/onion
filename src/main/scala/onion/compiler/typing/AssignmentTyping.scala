package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*

object AssignmentTyping {
  /** A `val` field, including a top-level one whose field is not JVM-final. */
  private[typing] def isReadOnly(field: FieldRef): Boolean = Modifier.isFinal(field.modifier) || (field match {
    case d: FieldDefinition => d.readOnly
    case _ => false
  })

  /** `Iterable[E]` when `target` is `List[E]` and `actual` is an `Iterable[E]` that is not a
   *  `List`, so it can never be assigned to `target`; otherwise None. */
  private[typing] def iterableWideningOf(table: ClassTable, target: Type, actual: Type): Option[Type] = {
    def rawOf(t: Type): Option[ClassType] = t match {
      case _: TypeVariableType => None
      case a: AppliedClassType => Some(a.raw)
      case c: ClassType => Some(c)
      case _ => None
    }
    for {
      list <- Option(table.loadOrNull("java.util.List"))
      iterable <- Option(table.loadOrNull("java.lang.Iterable"))
      targetRaw <- rawOf(target) if targetRaw.name == list.name
      actualRaw <- rawOf(actual)
      if !TypeRules.isSuperType(list, actualRaw) && TypeRules.isSuperType(iterable, actualRaw)
      wider = target match {
        case a: AppliedClassType if a.typeArguments.length == 1 => AppliedClassType(iterable, java.util.Collections.singletonList(a.typeArguments.head))
        case _ => iterable
      }
      if TypeRelations.isAssignableWithBoxing(wider, actual, table)
    } yield wider
  }
}
