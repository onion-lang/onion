### Added

- **`urls.parallelMap(16) { u -> .. }` works on several elements at once.** Results keep the order of the list, and an exception reaches the caller.
- **`Stats::percentile`, `Stats::mode` and `Stats::correlation`.** `Stats::percentile(times, 95.0)` is what 95 % of the numbers do not exceed.
- **`Rand::shuffle`, `choice` and `sample` take a `Random`.** With `new Random(42L)` a test draws alike in every run.
- **`Codec::htmlEscape` and `Hash::crc32`.** `Future::first` takes a list, and `Format::percent(0.756)` is `"76%"`.

### Changed

- **Names from other languages get a hint in more modules.** `Json::pretty` says `did you mean: stringifyPretty`; so do `Files::read`, `Rand::pick` and others.
