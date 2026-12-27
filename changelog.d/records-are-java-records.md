### Changed

- **A record is a Java record.** `P::class.isRecord()` is true, so Jackson and other Java libraries read and write it.
  - Before: a plain final class, whose components a library could not see.
  - An annotation with `on RECORD_COMPONENT` goes on a component.
