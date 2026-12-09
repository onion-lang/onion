### Added

- **`"#{x,8}"` pads the value to 8 columns, right-aligned; `"#{x,-8}"` left-aligns it.**
  - Before: `,8` was silently ignored, so the tables in `run/` samples were not aligned.
  - Now: the value is padded with spaces; a wider value is left alone.
  - Anything else after the term (`#{x,y}`, `#{ 1 2 }`) is a syntax error.
