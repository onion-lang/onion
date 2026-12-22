### Added

- **Macros: `syntax(name)` defines new syntax that is type checked before it expands.**
  - `syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)` makes `1s` an expression.
  - `retry!(3 times) { ... }` takes a block; `return`, `break` and `continue` in it act on your code.
  - A wrong use is an error where you wrote it (E0123-E0127), never in the expanded code.
  - Define a syntax in one file and bring it in with `import syntax { timing.* }`, also from a jar.
  - A template can choose by what was written: `select n { case k is Literal[Int] when k.value < 0: error("...") else: ... }`.
  - The language server hovers, completes and finds definitions of imported syntax.
