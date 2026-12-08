### Fixed

- **`Show[String]::show` finds `instance Show[java.lang.String]`, and the other way round.**
  - Before: E0003 "no instance Show[String] is declared", or the name `java_lang_String`.
  - Now: both spellings name one instance, as they name one type.
