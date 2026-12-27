### Breaking

- **`f()` calls the parameter or local `f` that holds a function, before a function of the file with that name.**
  - Before: `def run(f: () -> Int): Int = f()` silently called a top-level `def f()` when the file had one.
  - Rename one of the two for the old result. In a class, `this.f()` calls the method.
