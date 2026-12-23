### Breaking

- **A class of your own library comes before the standard library's class of the same name.** With
  `import { geo.* }`, `Server` is `geo.Server`.
  - Before: it was silently `onion.Server`. A project's tests had the same problem with classes of `src/`.
  - To use the standard one, write `import { onion.Server }`.
  - Java packages are unchanged: after `import { java.nio.file.* }`, `Files` is still `onion.Files`.
