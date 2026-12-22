### Added

- **One `api.events` feed can serve many rooms.** The path may name the room, and `send` takes a condition:
  `changes.send(change) { page -> page.param("id") == id }`. Before: every page received everything.
- **A feed says who comes and goes.** `onOpen { page -> page.send(state) }` sends one page the current state, and
  `onClose { page -> ... }` runs when it is gone.
- **`api.subscribe` takes `onLost`**, called when the connection breaks. It also connects again after an error
  status, where the browser gives up by itself.
