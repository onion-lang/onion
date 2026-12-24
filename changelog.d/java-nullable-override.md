### Fixed

- **A class may implement a Java method with a nullable result: `override def call(): String? = null`.**
  Before: E0000, although Java's own type does not say whether null is allowed. An Onion interface that says
  `String` still wants `String`.
