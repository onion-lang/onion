### Fixed

- **A `history` over a method call (`history snap >= old(snap)`) now warns (W0024) at an inherited method that writes a field.**
  - Before: no warning; the history was broken silently.
  - Now: W0024 at the inherited writer says the subclass inherits it without overriding it, and suggests the override.
