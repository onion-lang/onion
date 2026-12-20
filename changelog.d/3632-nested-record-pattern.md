### Fixed

- **`case Tok(k, t):` destructures a nested record.**
  - Before: E0047, "Tok is not a record type or does not exist", inside or outside the host.
  - Now: the name resolves as in `new` and `case t is Tok:` (`Tok` inside, `Parser.Tok` outside), including the cases of a nested sealed interface or `case`-enum.
