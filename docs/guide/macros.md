# Macros

A macro in Onion is a **syntax definition**. It says what the use looks like, what type each part
has, and what it means. You can use one without knowing what it expands to.

This is a preview feature. Its notation may still change.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

Compile both files together: `onionc timing.on main.on`.

## Reading a definition

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Part | Meaning |
|---|---|
| `NAME` | names the syntax, for `import syntax` and for other patterns |
| `[T]` | type parameters, worked out at each use |
| `PATTERN` | exactly what a use looks like |
| `RESULT` | the type of a use |
| `TEMPLATE` | the expression it stands for |

In a pattern, `name:Kind` is a variable and `"word"` is written as it is.

| Kind | Takes |
|---|---|
| `Expr[T]` | an expression of type `T`, evaluated once |
| `Literal[T]` | a literal of type `T` |
| `Name` | a new name, given to the block by `with` |
| `Block[T]` | a `{ ... }` with a value of type `T` |
| `Loop[T]` | a `{ ... }` the template runs in a loop: `break` and `continue` act on that loop |
| a syntax's name | that form only: `limit:seconds` takes `1s`, not a variable |

There are two forms of use:

- **An expression and a word**, such as `1s` or `500ms`. It is an ordinary expression and binds
  tighter than `+`. Both stand on one line.
- **`name!( ... )`**, with a block after it when the pattern has one.

## Blocks

`return`, `break` and `continue` in a block act on **your** code, not on the template:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` gives the block a variable under the name the user chose:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Names in a template and names at a use never clash, even when they are the same.

## Errors

A wrong use is an error at the place you wrote it, before anything expands:

| Written | Error |
|---|---|
| `"3"s` | E0123: expected Expr[int], but this is Literal[String] |
| `retry!(3 time) { }` | E0123: expected "times", but this is `time` |
| `println(1s)` without the import | E0124, with the line to add |

A definition can add its own message. Definitions with the same name are tried from the top:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` now says "Write a unit: 3s or 500ms." (E0127).

## Importing

- `import syntax { timing.seconds }` brings in one syntax, and `timing.*` all of them.
- The line stands after `import { ... }`.
- A syntax cannot be used in the file that defines it.
- When two modules give the same form, the use is an error (E0125). An import by name wins over `.*`.

## Rules for a definition

The compiler checks a definition even when nobody uses it (E0126, or the usual type errors).

- A word that ends an expression is one identifier. It cannot be a number suffix: `3d` is a Double.
- A word or a comma stands between two variables.
- A template cannot use `return`, `this`, `super` or a loop label.
- A template names its block once. Put it in a loop to run it again.
- A template uses public members only, and no `internal` class: it runs inside other modules.

## Limits of the preview

- `onion main.on` compiles one file, so it cannot see `timing.on`. Use `onionc` or a project.
- A jar does not carry its syntax definitions yet.
- A template cannot inspect the code it is given.
