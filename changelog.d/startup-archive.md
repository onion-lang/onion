### Changed

- **`onion` and `onionc` from the distribution ZIP start in about half the time, with no setup.**
  - Before: `ONION_GENERATE_CDS=1 onion run/Hello.on` had to be run once, and again after each upgrade.
  - Now: the first run makes the startup archive in the background. An upgrade of Onion or the JDK renews it.
