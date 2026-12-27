# Style Guide

How to write Onion that other people can read at once. `onion fmt` takes care of the indentation
and the spacing. The rest is here.

## Names

| What | How | Example |
|---|---|---|
| Class, record, interface, enum, trait | `UpperCamelCase`, a noun | `OrderStore` |
| Function, method, variable, parameter | `lowerCamelCase` | `findOrder`, `lineCount` |
| Constant (`static val`), enum constant | `UPPER_CASE` | `MAX_RETRIES` |
| Type parameter | one capital letter | `T`, `K`, `V` |
| Module | lower case, with dots | `shop.orders` |
| File | lower case; what it holds, not one class for each file | `orders.on` |
| Test file | the same name with `_test` | `orders_test.on` |

- A function that answers yes or no reads as a question: `isEmpty`, `hasNext`.
- In a pattern, a small letter makes a new name and a capital one compares. So keep to these rules, or
  `case limit =>` will not do what it seems to.

## Layout

- Indent by 2 spaces. Keep lines to 120 characters.
- Leave out semicolons.
- Put `public:`, `private:` at the level of the class. Members before the first one are private.
- Write one short expression after `=`. Use braces for anything longer.

<!-- onion-example: compile -->
```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

## Choose the simple form

| Situation | Write |
|---|---|
| A value that does not change | `val`. Use `var` only when you assign again |
| The type is clear from the right side | `val name = "ann"`, without the type |
| A public function | Its parameter and return types, always |
| Data | A `record`, not a class with fields |
| One of several kinds | A `sealed interface` or an `enum` with `case`, and `match` |
| Turning a list into another | `map`, `filter`, `fold` |
| Doing something for each element | `foreach` |
| A helper that needs no state | A top-level function, not a class of `static` methods |
| Text with values in it | `"#{name}: #{count}"`, not `+` |

## Missing values and errors

| Situation | Write |
|---|---|
| A value may be missing, and the caller knows why | Return `T?` |
| The caller must know what went wrong | Return `Result[T, E]` |
| Reading something from outside | A shape, which returns an `Outcome` with every reason |
| The program itself is wrong, or cannot go on | `throw` |

- Use `!!` only where you can say why the value is there. Mostly `?:`, `?.` or `if x != null` is better.
- Catch the exception you can handle. A `catch e: Exception` belongs at the edge of the program, where it
  is logged.
- Never leave a `catch` empty.

<!-- onion-example: run -->
```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
<!-- onion-output: stdout -->
```text
port 8080
not a number: http
out of range: 99999
```

## Projects

- **Start every file with a `module`** once the project has more than a few. Two files with a class of the
  same name then do not collide.
- **Cut by subject:** `shop.orders`, `shop.billing`. Not by kind, such as `models` and `utils`.
- **Pass what a class needs** to its constructor: the database, the clock. Tests can then
  [replace it](testing.md#replace-what-a-test-cannot-use).
- **Keep `src/main.on` short.** It reads the settings, puts the parts together and starts them.
- **`internal`** hides a member or a class from other modules.

## Comments

- Say why, not what. The code says what.
- `/** ... */` in front of a public class or function is its documentation. `onion doc` and the editor
  show it. The first sentence should stand alone.

## Let the tools check

```bash
onion fmt                         # indent and tidy src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Fix a warning rather than hide it. Where it is wrong, turn off that one kind with `--Wno`, by its code.

## Next Steps

- [Testing](testing.md)
- [Null Safety](null-safety.md)
- [Classes and Objects](classes-and-objects.md)
