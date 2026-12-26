### Fixed

- **`while (line = r.readLine()) != null { line.length() }` compiles at the top level of a script.**
  - Before: E0070 inside the loop. In a function it already worked.
- **One mistake in a call gives one error.** `["a"].sum` said E0119 and then that `sum` does not exist; now it says E0119 alone.
- **Calling a function kept in a record or a field with the wrong number of arguments names its type.**
  - Before: `p.run(1, 2)` said "it takes no arguments".
  - Now: `a function of type Int -> Int does not take (Int, Int)`.
- **`while (var line = next()) != null` and `if (val x = f()) != null` show how to write it.** Before, the hint was to quote `var` as a name.
