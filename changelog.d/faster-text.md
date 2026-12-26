### Changed

- **Reading text is 2 to 300 times faster in `Strings` and `Text`.** Results are the same.
  - `toIntOrNull`, `toLongOrNull` and `toIntOr` on text that is no number: 1,000 ns, now 3 ns.
  - `lines`, `words`, `chars`, `any`, `toDoubleOrNull` and `Text::wrap`: 2 to 40 times faster.
