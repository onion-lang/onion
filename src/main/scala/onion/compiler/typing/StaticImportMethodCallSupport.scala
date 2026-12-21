package onion.compiler.typing

import onion.compiler.*
import onion.compiler.TypedAST.*
import onion.compiler.typing.session.TypingBodyContext

import java.util.{TreeSet => JTreeSet}

import scala.jdk.CollectionConverters.*

private[typing] enum MethodFallbackLookup[+A] {
  case Found(value: A)
  case NotFound
  case Error
}

private[compiler] final class StaticImportMethodCallSupport(
  bodyContext: TypingBodyContext,
  calls: MethodCallTyping
) {
  private val overloadSupport = new CallOverloadSupport(calls.typing, calls)
  private val part: StaticImportCalls = MethodCallParts.staticImportCalls(new MethodCallHost(calls, bodyContext, null))
  private def onion: StaticImportCalls = if (part == null || StandIns.forced) null else part

  private sealed trait StaticImportResolution
  private case class StaticImportResolved(method: Method, term: Term) extends StaticImportResolution
  private case class StaticImportAmbiguous(first: Method, second: Method) extends StaticImportResolution
  private case object StaticImportNoMatch extends StaticImportResolution
  /** The method was chosen but the call could not be built; the error is already reported. */
  private case object StaticImportFailed extends StaticImportResolution

  def resolveStaticImportMethodCall(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    expected: Type,
    context: LocalContext = null
  ): MethodFallbackLookup[Term] =
    if (onion != null) onion.resolveStaticImportMethodCall(node, params, expected, context).asInstanceOf[MethodFallbackLookup[Term]]
    else standInResolve(node, params, expected, context)

  private def standInResolve(
    node: AST.UnqualifiedMethodCall,
    params: Array[Term],
    expected: Type,
    context: LocalContext
  ): MethodFallbackLookup[Term] = {
    val mappedTypeArgs =
      if (node.typeArgs.nonEmpty) {
        calls.mapTypeArgs(node.typeArgs) match {
          case Some(mapped) => Some(mapped)
          case None => return MethodFallbackLookup.Error
        }
      } else {
        None
      }

    val resolved = scala.collection.mutable.Buffer[StaticImportResolved]()
    var ambiguous: Option[StaticImportAmbiguous] = None
    var failed = false
    staticCandidates(node.name).foreach { case (typeRef, candidates) =>
      resolveStaticImportOnType(node, typeRef, candidates, params, expected, mappedTypeArgs, context) match {
        case found: StaticImportResolved =>
          // Deduplicate: the same method may be reachable through both a
          // class-level static import and a single-method static import.
          if (!resolved.exists(_.method eq found.method)) resolved += found
        case amb: StaticImportAmbiguous =>
          if (ambiguous.isEmpty) ambiguous = Some(amb)
        case StaticImportFailed =>
          failed = true
        case StaticImportNoMatch =>
      }
    }

    if (failed && resolved.isEmpty) {
      MethodFallbackLookup.Error
    } else if (resolved.length == 1) {
      MethodFallbackLookup.Found(resolved.head.term)
    } else if (resolved.length > 1) {
      calls.reportAmbiguousMethod(node, resolved(0).method, resolved(1).method)
      MethodFallbackLookup.Error
    } else {
      ambiguous match {
        case Some(amb) =>
          calls.reportAmbiguousMethod(node, amb.first, amb.second)
          MethodFallbackLookup.Error
        case None =>
          MethodFallbackLookup.NotFound
      }
    }
  }

  /**
   * For a bare call with an untyped lambda argument: the one static-imported type with an
   * overload that fits the other arguments, and those arguments typed. The caller then types
   * the call as `Type::name(...)`, so the lambda gets its parameter types from the chosen
   * overload (#2667). None when no imported type, or more than one, fits; Some(None) when
   * typing the other arguments failed (already reported).
   */
  def soleImportedTypeFor(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Option[(ClassType, Array[Term])]] =
    if (onion != null) onion.soleImportedTypeFor(node, context, expected, untypedClosureIndices).asInstanceOf[Option[Option[(ClassType, Array[Term])]]]
    else standInSoleImportedTypeFor(node, context, expected, untypedClosureIndices)

  private def standInSoleImportedTypeFor(
    node: AST.UnqualifiedMethodCall,
    context: LocalContext,
    expected: Type,
    untypedClosureIndices: Set[Int]
  ): Option[Option[(ClassType, Array[Term])]] = {
    val imported = staticCandidates(node.name)
    if (imported.isEmpty) return None
    calls.typePreliminaryParams(node.args, context, untypedClosureIndices) match {
      case None => Some(None)
      case Some(typedArgs) =>
        val fitting = imported.filter { case (typeRef, candidates) =>
          overloadSupport.collectPartialInstanceApplicables(typeRef, candidates, node, typedArgs, expected).nonEmpty
        }
        if (fitting.length == 1) Some(Some((fitting.head._1, typedArgs))) else None
    }
  }

  /**
   * The imported types that declare a static method of this name, with those methods.
   *
   * A bare call such as `println(x)` used to walk every static import -- a couple of
   * dozen classes by default -- loading each and collecting its methods, on every call
   * site. The set of imports is fixed for the unit, so the walk is done once per name.
   */
  private val candidateMemo = scala.collection.mutable.HashMap[String, Seq[(ClassType, Seq[Method])]]()

  private def staticCandidates(name: String): Seq[(ClassType, Seq[Method])] =
    candidateMemo.getOrElseUpdate(name, {
      bodyContext.staticImportedList.getItems.iterator.flatMap { item =>
        if (!item.importsMethod(name)) Iterator.empty
        else bodyContext.loadOption(item.getName).iterator.flatMap { typeRef =>
          val candidates = new JTreeSet[Method](new MethodComparator)
          calls.collectMethodsMatching(typeRef, name, candidates, calls.isStaticMethod)
          if (candidates.isEmpty) Iterator.empty else Iterator.single((typeRef, candidates.asScala.toList))
        }
      }.toList
    })

  private def resolveStaticImportOnType(
    node: AST.UnqualifiedMethodCall,
    typeRef: ClassType,
    candidates: Seq[Method],
    params: Array[Term],
    expected: Type,
    mappedTypeArgs: Option[Array[Type]],
    context: LocalContext
  ): StaticImportResolution = {
    val applicable = overloadSupport.collectStaticApplicables(
      typeRef,
      candidates,
      node,
      params,
      expected,
      mappedTypeArgs
    )

    if (applicable.isEmpty) return StaticImportNoMatch

    overloadSupport.selectMostSpecificApplicable(applicable, argTypes = params.map(_.`type`)) match {
      case CandidateSelection.Ambiguous(first, second) =>
        StaticImportAmbiguous(first.method, second.method)
      case CandidateSelection.Selected(chosen) =>
        val classSubst = TypeSubstitution.classSubstitution(typeRef)
        // prepareCallParams wraps trailing arguments into the vararg array (and
        // fills defaults), so bare default-static-import calls to varargs
        // methods like `format`/`printf` resolve the same as `IO::format`.
        calls.prepareCallParams(node, node.args, chosen.method, params, chosen.expectedArgs) match {
          case Some(adjusted) =>
            overloadSupport.buildStaticCall(node, typeRef, chosen.method, adjusted, classSubst, chosen.methodSubst, context) match {
              case Some(term) => StaticImportResolved(chosen.method, term)
              case None => StaticImportFailed
            }
          case None => StaticImportNoMatch
        }
      case CandidateSelection.NoMatch =>
        StaticImportNoMatch
    }
  }
}
