### Removed

- **`-Donion.parser.javacc=true` is gone, and `onion.jar` no longer contains a JavaCC parser.**
  - The compiler has one parser, written in Onion. It already read every program.
  - The Maven artifact no longer depends on `net.java.dev.javacc:javacc`.
