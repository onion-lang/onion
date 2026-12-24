### Changed

- **`onion build` after a change is faster in larger projects.** It keeps the class files that did not change instead of writing them all again. With 9,000 lines and 2,700 classes, a build after a one-line change took about 2.1 s, now 1.8.
