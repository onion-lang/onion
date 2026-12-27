### Added

- **`Archive::tarDir("site.tar.gz", "site")` and `Archive::untar(..)` write and read tar archives.**
  - They read what GNU, BSD and POSIX `tar` write, links included.
  - An entry or a link that leads outside the target directory is refused.
- **`Text::diff(before, after)` gives the changed lines as `diff -u` does.** With two names it is a patch for `git apply`.
- **`"MID".toEnumOrNull(Level::class)` finds an enum constant by its name.** It is null where `Level::valueOf` throws.
