### Fixed

- **`Text::wrap` no longer splits a Korean word.**
  - Before: `Text::wrap("나는 학교에 갑니다", 10)` gave `["나는 학교", "에 갑니다"]`.
  - Now: `["나는", "학교에", "갑니다"]`. Korean breaks only at spaces; Japanese and Chinese are unchanged.
