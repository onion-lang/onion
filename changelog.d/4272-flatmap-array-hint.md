### Fixed

- **The hint for a `flatMap` lambda that gives an array is whole in Japanese and drops the stray `xs`.**
  - Before: `ヒント: `xs.toList` in the function: ...` (half English, and names `xs`, which the code never had).
  - Now: `ヒント: この関数は、リストではなく配列を返します。結果の末尾に `.toList` を付けてください。` No example names code the program never wrote.
