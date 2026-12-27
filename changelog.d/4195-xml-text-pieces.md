### Fixed

- **An `Xml.Element` built from text pieces equals the same XML read back.**
  - Before: `new Xml.Element("a", ["x", "y"])` was not equal to `Xml::parse("<a>xy</a>")`.
  - Now: adjacent text joins and empty text drops, so `nodes()` is `["xy"]`, as the parser gives.
