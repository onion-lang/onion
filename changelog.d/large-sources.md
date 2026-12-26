### Fixed

- **A string with many `#{}` compiles at once.** With 30 of them, compiling took a minute; with 40, it did not end.
- **Very large sources compile, or the error says what is too large.**
  - A string over 64 KB, 6,000 terms in a row and 5,000 nested brackets now compile.
  - Before: `StackOverflowError` or I0000.
  - What the JVM cannot hold, such as 64 KB of code in one method, is E0132 at that method.
- **An error in a very long line shows only the part around it.** The whole line was printed, even one of 100,000 characters.
