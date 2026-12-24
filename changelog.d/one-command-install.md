### Added

- **One command installs Onion on Windows too:** `irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex`
- **The installers need no Java.** Without a JDK 17 or later, they download one that only Onion uses.
- **`install.sh --uninstall` and `install.ps1 -Uninstall` remove Onion.**

### Changed

- **`install.sh` leaves nothing to set up by hand.**
  - It adds the commands to the `PATH` (`--no-modify-path` turns that off) and checks the download against the release's checksums.
  - It installs `onion-lsp` too, so editors get errors, completion and debugging.
