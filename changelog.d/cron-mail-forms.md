### Added

- **`Cron` runs work at given times.** `Cron::run("30 3 * * *") { backup() }` takes a crontab line, and
  `Cron::of(line).next(time)` tells the next time.
- **`Mail` sends mail through an SMTP server.** It has HTML, attachments and login with a password or a token. The
  connection is encrypted, or nothing is sent.
- **`Http::form()` sends forms and files.**
  `Http::request("POST", url).form(Http::form().field("title", "Cat").file("photo", "cat.png")).send()`
