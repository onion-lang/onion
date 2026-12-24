### Fixed

- **`é` stays `é` where no locale is set: in a container, under cron, in a service.**
  - Before: `println("é")` printed `?`, an argument lost its letters, and `é.txt` was written as `?.txt`.
  - `ONION_CONSOLE_ENCODING=native` keeps Java's choice.
