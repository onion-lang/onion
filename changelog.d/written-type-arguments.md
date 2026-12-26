### Fixed

- **A type argument written on a call reaches its lambda.** `actor.ask[Boolean] { f -> new Query(1, f) }` was E0021, because `f` was still a `CompletableFuture[R]`. Static calls already worked.
- **A method of `extension[T] List[T]` takes only its own type arguments:** `xs.into[String]([]) { ... }`. Before, `T` had to be written too, or the call was E0034.
