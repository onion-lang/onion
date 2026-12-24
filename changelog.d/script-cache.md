### Changed

- **Running an unchanged script again takes about half the time.**
  - Before: `onion script.on` compiled the script on every run.
  - Now: it reuses the classes of the last run until the script, its options or something it uses changes. `ONION_SCRIPT_CACHE=off` turns this off.
