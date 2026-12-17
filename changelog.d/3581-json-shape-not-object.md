### Fixed

- **A json or yaml shape given an array, number or `null` instead of an object reports one defect.**
  - Before: `Person::doc().parse("[1,2]")` listed every component as `found absent`, and `"null"` said `expected valid JSON`.
  - Now: one defect, `expected object, found an array` (or `found 5`, `found null`).
