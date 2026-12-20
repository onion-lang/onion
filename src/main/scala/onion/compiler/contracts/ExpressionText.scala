package onion.compiler.contracts

import onion.compiler.AST

/**
 * A contract clause as the short source text a reader recognises, for the message of a run-time
 * guard (RFC #2557, design 7.4). Only the forms contracts are written in are covered; any other
 * form is shown as `...` rather than as a dump of the syntax tree.
 */
object ExpressionText {
  def of(e: AST.Expression): String = {
    val logic = ContractLogic.inOnion
    if (logic == null) standIn(e) else ContractLogic.checked(logic.text(e), standIn(e), "the text of a clause")
  }

  /** The Scala stand-in for the Onion code ([[ContractLogic]]). */
  def standIn(e: AST.Expression): String = e match {
    case AST.Id(_, n)                       => n
    case AST.UnqualifiedFieldReference(_, n) => n
    case AST.IntegerLiteral(_, v, _)        => v.toString
    case AST.CurrentInstance(_)             => "this"
    case AST.BooleanLiteral(_, v)           => v.toString
    case AST.StringLiteral(_, v)            => "\"" + v + "\""
    case AST.Not(_, t)                      => "!" + wrap(t)
    case AST.Negate(_, t)                   => "-" + wrap(t)
    case AST.Indexing(_, l, r)              => wrap(l) + "[" + standIn(r) + "]"
    case b: AST.BinaryExpression            => wrap(b.lhs) + " " + b.symbol + " " + wrap(b.rhs)
    case AST.UnqualifiedMethodCall(_, n, args, _) => n + args.map(standIn).mkString("(", ", ", ")")
    case AST.NullLiteral(_)                 => "null"
    case AST.MethodCall(_, t, n, args, Nil) =>
      (if (t == null) "" else wrap(t) + ".") + n + args.map(standIn).mkString("(", ", ", ")")
    case AST.StaticMethodCall(_, AST.TypeNode(_, AST.ReferenceType(tn, _), _), n, args, Nil) =>
      tn + "::" + n + args.map(standIn).mkString("(", ", ", ")")
    case AST.MemberSelection(_, t, n)       => (if (t == null) "" else standIn(t) + ".") + n
    case _                                  => "..."
  }

  /** Parenthesise an operand that is itself an operation, so the text keeps its meaning. */
  private def wrap(e: AST.Expression): String = e match {
    case _: AST.BinaryExpression => "(" + standIn(e) + ")"
    case _                       => standIn(e)
  }
}
