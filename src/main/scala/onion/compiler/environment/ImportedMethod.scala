package onion.compiler.environment

/** A class-file method with recoverable contract clauses. */
trait ImportedMethod extends onion.compiler.TypedAST.Method {
  def contract: onion.compiler.contracts.ContractClauses
}
