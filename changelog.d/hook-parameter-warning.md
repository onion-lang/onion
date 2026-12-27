### Fixed

- **An empty method that a subclass can override no longer warns about its parameters (W0006).**
  `def onEnter(state: String): void {}` is a hook, with nothing to use them in.
  The same goes for a method with a body in an interface.
