### Changed

- **`onion.Codec` is now written in Onion.** Its methods and results are unchanged.
- **Building Onion from source fetches the released compiler once.**
  - The build compiles `src/main/onion` with `org.onion-lang:onion:0.170.0` first, so Java and Scala code can call classes written in Onion.
  - `onion.jar` still ships the classes the new compiler produces; a test checks that recompiling them gives the same bytes.
