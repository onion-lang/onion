### Changed

- **Onion has a new logo, a favicon, and a gentler voice.**
  - The REPL greets you (`Hi! Type :help to see what we can do.`), says `I do not know :foo yet.` for an unknown command, and `See you!` on exit. In a Japanese locale it speaks Japanese.
  - `1 error is found.` is now `1 error to fix.`; with more, `3 errors. Start with the first one.`
  - `-bogus is an invalid argument.` is now `-bogus is not an option here.`; `-maxErrorReport` says it `takes a whole number, 1 or more.`
  - `onion` with no arguments ends its usage with `New here? Try: onion repl`.
  - Error codes, positions and exit codes are unchanged.
