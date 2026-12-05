### Fixed

- **A nullable type (`T?`) survives separate compilation.**
  - Before: a class read back from its class file lost the `?` of a return type, a field
    and a type argument, so `Lib::maybe("a").length()` compiled and could throw
    `NullPointerException`.
  - Now: it is E0070, as in one compilation. The class file records the type in an
    `OnionSignature` attribute; recompile a library to get it.
