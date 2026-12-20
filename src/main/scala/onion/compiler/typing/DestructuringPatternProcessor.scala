package onion.compiler.typing

import onion.compiler.*
import onion.compiler.SemanticError.*
import onion.compiler.TypedAST.*
import onion.compiler.toolbox.Boxing

import scala.util.boundary, boundary.break

/**
 * Processes destructuring patterns for pattern matching.
 *
 * Handles record pattern matching like `case Point(x, y)` where:
 * - The pattern type is verified to be a record
 * - Field bindings are extracted with their access paths
 * - Nested destructuring patterns are supported to arbitrary depth
 */
private[typing] class DestructuringPatternProcessor(private val typing: Typing) {
  /**
   * Find the getter method for a field in a record type.
   * Records expose fields as zero-argument methods.
   */
  def findFieldGetter(classDef: ObjectType, fieldName: String): Option[Method] = {
    val getters = classDef.methods(fieldName)
    if (getters.isEmpty) None
    else Some(getters.find(m => m.arguments.isEmpty).getOrElse(getters.head))
  }

  /**
   * Process a destructuring pattern.
   *
   * @param dp The destructuring pattern AST node
   * @param bind The binding for the matched value
   * @param context The local context (for error reporting)
   * @return Some((instanceOfCheck, bindingInfo)) on success, None on error
   */
  def process(
    dp: AST.DestructuringPattern,
    bind: ClosureLocalBinding,
    context: LocalContext
  ): Option[(Term, PatternBindingInfo)] = boundary {
    val AST.DestructuringPattern(_, constructor, fieldPatterns) = dp

    // An Onion record, or a Java record (`Result.Ok`, #1932) written with its dotted name.
    def resolveRecordClass(node: AST.Node, name: String): ClassType = {
      typing.load(name) match {
        case Some(classDef: ClassDefinition) =>
          classDef
        case _ =>
          val javaRecord = typing.mapFrom(AST.TypeNode(node.location, AST.ReferenceType(name, false), false)) match {
            // A nested Onion record (`Tok` inside its host, `Parser.Tok` outside, #3632):
            // resolved the way a type pattern resolves it.
            case Some(cd: ClassDefinition) if cd.isRecord => Some(cd)
            case Some(ct: ClassType) if ct.superClass != null && ct.superClass.name == "java.lang.Record" => Some(ct)
            case _ => None
          }
          javaRecord.getOrElse {
            typing.report(NOT_A_RECORD_TYPE, node, name)
            break(None)
          }
      }
    }

    // A Java record's components are its instance fields, in declaration order.
    def componentsOf(ct: ClassType): Array[FieldRef] = ct match {
      case _: ClassDefinition => ct.fields
      case _ => ct.fields.filter(f => (f.modifier & AST.M_STATIC) == 0)
    }

    // Recursive helper to process nested field patterns at any depth
    def processNestedFieldPattern(
      fieldPattern: AST.Pattern,
      fieldType: Type,
      currentPath: List[AccessStep],
      bindingEntries: scala.collection.mutable.ArrayBuffer[BindingEntry],
      nestedConditions: scala.collection.mutable.ArrayBuffer[Term],
      parentNode: AST.Node
    ): Unit = fieldPattern match {
      case AST.WildcardPattern(_) =>
        // Skip wildcard - no binding created

      case AST.BindingPattern(_, bindingName) =>
        // Simple binding
        bindingEntries += BindingEntry(bindingName, fieldType, currentPath)

      case nested @ AST.DestructuringPattern(_, ctorName, fieldPats) =>
        // Nested destructuring pattern - recurse to any depth
        val nestedClassDef = resolveRecordClass(nested, ctorName)
        val nestedType = nestedClassDef

        val nestedFields = componentsOf(nestedClassDef)
        if (fieldPats.length != nestedFields.length) {
          typing.report(WRONG_BINDING_COUNT, nested, Int.box(nestedFields.length), Int.box(fieldPats.length), ctorName)
          break(None)
        }

        // `fieldType` is the enclosing field's type as seen from the outer
        // scrutinee (already specialized if that field was itself generic),
        // so it doubles as the scrutinee for recovering this nested record's
        // own type arguments -- same trick as the top-level record below.
        val nestedAppliedType = TypeSubst.specializeFromScrutinee(nestedType.asInstanceOf[ClassType], fieldType)

        // Build accessor for nested type check by following the access path
        def buildAccessorForCondition(base: Term, path: List[AccessStep]): Term = path match {
          case Nil => base
          case AccessStep(castType, getter) :: rest =>
            val cast = new AsInstanceOf(Boxing.asReference(typing.table_, base), castType)
            if (getter == null) buildAccessorForCondition(cast, rest)
            else {
              val call = new Call(cast, getter, Array.empty)
              buildAccessorForCondition(call, rest)
            }
        }

        val fieldAccess = buildAccessorForCondition(new RefLocal(bind), currentPath)
        val nestedInstanceOf = new InstanceOf(Boxing.asReference(typing.table_, fieldAccess), nestedType.asInstanceOf[ObjectType])
        nestedConditions += nestedInstanceOf

        // Process nested field patterns recursively
        for ((nestedFieldPat, nestedField) <- fieldPats.zip(nestedFields)) {
          val nestedGetter = findFieldGetter(nestedClassDef, nestedField.name).getOrElse {
            typing.report(NOT_A_RECORD_TYPE, nested, ctorName)
            break(None)
          }
          val nestedPath = currentPath :+ AccessStep(nestedType.asInstanceOf[ClassType], nestedGetter)
          val nestedFieldType = TypeSubst.withClassOnly(nestedField.`type`, nestedAppliedType)
          processNestedFieldPattern(nestedFieldPat, nestedFieldType, nestedPath, bindingEntries, nestedConditions, nested)
        }

      case tp @ AST.TypePattern(_, bindingName, typeRef) =>
        // A nested type pattern: `Add(l, n is Num)`. Like the nested
        // destructuring case it contributes an instanceof condition on the
        // field, but binds the field itself at the narrowed type instead of
        // decomposing it further -- so it also works for a component whose type
        // is not a record (`Wrap(s is String)`), which a nested constructor
        // pattern cannot express (issue #299).
        val mappedType = typing.mapFrom(typeRef).getOrElse(break(None))
        if (!mappedType.isObjectType) {
          typing.report(INCOMPATIBLE_TYPE, tp, typing.rootClass, mappedType)
          break(None)
        }
        def buildAccessor(base: Term, path: List[AccessStep]): Term = path match {
          case Nil => base
          case AccessStep(castType, getter) :: rest =>
            val cast = new AsInstanceOf(Boxing.asReference(typing.table_, base), castType)
            if (getter == null) buildAccessor(cast, rest)
            else buildAccessor(new Call(cast, getter, Array.empty), rest)
        }
        nestedConditions +=
          new InstanceOf(Boxing.asReference(typing.table_, buildAccessor(new RefLocal(bind), currentPath)), mappedType.asInstanceOf[ObjectType])
        // The field is declared at its component type, so the binding's access
        // path needs a final cast-only step down to the narrowed type. Without
        // it the loaded value keeps the wider static type while the binding
        // claims the narrower one, and codegen emits an unverifiable frame.
        bindingEntries += BindingEntry(
          bindingName,
          mappedType,
          currentPath :+ AccessStep(mappedType.asInstanceOf[ClassType], null))

      case other =>
        // Other patterns not supported in destructuring position
        typing.report(NOT_A_RECORD_TYPE, parentNode, s"unsupported pattern type in destructuring: ${other.getClass.getSimpleName}")
        break(None)
    }

    // Look up the record type by constructor name
    val classDef = resolveRecordClass(dp, constructor)
    val recordType = classDef

    // `constructor` names a raw record (`Wrap`, not `Wrap[Int]`), so a
    // generic record's fields would otherwise stay typed at their bare type
    // parameters. Recover the actual type arguments from the scrutinee being
    // destructured (`bind`), same trick as a root `is`-pattern (#311), so
    // e.g. matching `Wrap(v)` out of a `Wrap[Int]` binds `v: Int`.
    val appliedRecordType = TypeSubst.specializeFromScrutinee(recordType.asInstanceOf[ClassType], bind.tp, typing)

    // Get fields in order (records store fields in insertion order)
    val fields = componentsOf(classDef)
    val fieldCount = fields.length

    // Check binding count matches field count
    if (fieldPatterns.length != fieldCount) {
      typing.report(WRONG_BINDING_COUNT, dp, Int.box(fieldCount), Int.box(fieldPatterns.length), constructor)
      break(None)
    }

    // Create instanceof check
    val instanceOfCheck = new InstanceOf(new RefLocal(bind), recordType.asInstanceOf[ObjectType])

    // Process each field pattern recursively
    val bindingEntries = scala.collection.mutable.ArrayBuffer[BindingEntry]()
    val nestedConditions = scala.collection.mutable.ArrayBuffer[Term]()

    for ((fieldPattern, field) <- fieldPatterns.zip(fields)) {
      val getter = findFieldGetter(classDef, field.name).getOrElse {
        typing.report(NOT_A_RECORD_TYPE, dp, constructor)
        break(None)
      }
      val currentPath = List(AccessStep(recordType.asInstanceOf[ClassType], getter))
      val fieldType = TypeSubst.withClassOnly(field.`type`, appliedRecordType)
      processNestedFieldPattern(fieldPattern, fieldType, currentPath, bindingEntries, nestedConditions, dp)
    }

    val bindingInfo = MultiBindings(recordType.asInstanceOf[ClassType], bindingEntries.toList, nestedConditions.toList)
    Some((instanceOfCheck, bindingInfo))
  }
}
