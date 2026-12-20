### Fixed

- **Two overloads that tie are handled the same way in every compilation.**
  - Before: E0006 could name the two candidates in either order, and a lambda whose arity fits neither overload could be reported against either one. It depended on what the compiler had compiled before in the same process (daemon, REPL, language server).
  - Now: the order is fixed, so the same program always gets the same message.
