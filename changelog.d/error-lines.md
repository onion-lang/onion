### Fixed

- **A runtime error in the value of a top-level `var` or of a field names its own line.** Before: the line of the statement before it, or none.
- **A runtime error shows the top-level statement that led to it:** `called from report.on:12`. A step inside a lambda reads `(lambda)`, no longer `(call)`.
- **When a `static val` fails, the report shows what went wrong.** Before: only `ExceptionInInitializerError`, or a raw JVM trace.
- **`onion script.on` sets a class up when it is first used, as `java` does.** Before: a failing `static val` in any class stopped the script before its first line.
- **No false W0015 for `xs.fold(0) { ... }`** when the lambda has a loop, nor for a local `var n = queue.poll()!!`.
