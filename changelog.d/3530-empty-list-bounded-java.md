### Fixed

- **`Stats::median([])` compiles and returns `0.0` (#3530).**
  - Before: E0000, "type Number is expected, but type Object is used".
  - Now: an empty `[]` passed to a Java method's bounded type variable takes the bound, as in an Onion generic method.
