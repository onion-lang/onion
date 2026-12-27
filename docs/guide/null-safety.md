# Null Safety

Onion provides null safety features inspired by Kotlin, helping you avoid `NullPointerException` at compile time.

## Nullable Types

By default, types in Onion cannot hold `null`. To allow `null`, use the `?` suffix:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Assigning the `null` literal to a non-nullable type is a **warning**, not an
error, so that `null` stays usable where it is ordinary JVM code, such as
`val anything: Object = null`. The trade-off, and
how to turn it into an error for your own build, is described under
[Null Literal Checking](#null-literal-checking-w0012).

### Type Compatibility

- `T` to `T?` is allowed (widening)
- `T?` to `T` is **not** allowed (requires explicit handling)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

## Safe Call Operator (`?.`)

The safe call operator allows you to safely access methods or properties on a nullable value. If the target is `null`, the entire expression returns `null` instead of throwing an exception.

### Basic Usage

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

### Method Calls with Arguments

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

### Safe Call on Non-Nullable Types

You can also use `?.` on non-nullable types (though it's less useful since they can't be `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

## Combining with Elvis Operator (`?:`)

The safe call operator works great with the Elvis operator for providing default values:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

### Elvis with Nullable Primitives

The Elvis operator also works on nullable *primitive* types. The result is an
unboxed primitive, so it can be assigned straight to a non-nullable `Int`,
`Long`, `Double`, etc.:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

This pairs naturally with a safe call to a primitive-returning method: the call
yields a boxed `Integer?`, and `?:` supplies the primitive fallback when the
receiver is `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

### A Fallback of Another Type

The value and its fallback settle on the type they share:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` and `recoverWith` do the same, on an `Option`, a `Result`, an
  `Outcome` or a `Future`.
- An empty literal takes the type of the value: `m[key] ?: []` on a `Map[String, List[Int]]` is a `List[Int]`.
- Two types that share only `Object` are an error: E0001 for `?:`, E0005 for a method.
- Inside a string, any type will do: `"age: #{age ?: "unknown"}"` with `age` an `Int?`. So it is where an
  `Object` is declared: `val cell: Object = age ?: "unknown"`.

### Elvis with a Control Expression on the Right

The right-hand side of `?:` can be any expression, including control-flow
expressions such as `throw` and `return`. This makes `?:` a concise way to fail
fast or exit early when a value is missing:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

In a loop, `continue` skips a missing value and `break` ends the loop:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

When the fallback takes several steps, write a block. Its last expression is the value:

```onion
def port(given: Int?, env: Map[String, String]): Int = given ?: {
  val text = env["PORT"] ?: "8080"
  text.toIntOrNull() ?: 8080
}
```

## Null Checking with `if`

You can check for `null` using standard `if` statements:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

### Negated Conditions

`!(cond)` swaps which branch narrows — useful for early-exit style:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

### Calling a Function Only When There Is a Value {#call-with-a-value}

`x?.let(f)` is `f(x)`, or null when `x` is null:

```onion
def label(port: Int): String = "port " + port

val port: Int? = "8080".toIntOrNull()
val a = port?.let(label)                          // String?
val b = port?.let { p -> p + 1 } ?: 80            // Int
```

### Missing or Blank Text {#missing-or-blank-text}

`isNullOrBlank()` and `isNullOrEmpty()` work on a `String?`. Past the check, the text is a `String`:

```onion
def greet(name: String?): String {
  if name.isNullOrBlank() { return "Hello, guest" }
  return "Hello, " + name.trim()   // name is a String here
}
```

### Smart-Casting Nullable Fields

A null check narrows not only local variables but also immutable (`val`)
nullable fields. Inside an `if field != null { ... }` block, a `val` field of
type `T?` is treated as `T`, so you can call methods on it directly:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

A mutable (`var`) field is **not** narrowed, because its value could change
between the check and the use (E0070 if you try). Snapshot it into a local
`val` first — locals are always narrowed:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

A mutable (`var`) **local** is narrowed as well, as long as it is not reassigned
between the check and the use — so a `var` you assign once, or only reassign
elsewhere, still narrows where it matters:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

An assignment narrows too. Once `x = new Node(1)` has run, `x` is a `Node`:

```onion
class Node(val value: Int) {}

def valueOf(given: Node?): Int {
  var node = given
  if node == null { node = new Node(1) }
  return node.value       // not null on either way here
}

println(valueOf(null))    // 1
```

- After an `if`, what holds at the end of every branch still holds. A branch that ends in
  `return` or `throw` does not count.
- Assigning `null`, or a value that may be null, ends the narrowing.
- A loop, a `try` or a `match` that assigns the variable ends it too, since that part may not have run.
- It works for a top-level `var` as well, unless a function or a lambda assigns that `var`.

A type test narrows a `var` in the same way, so a loop can walk down a structure:

```onion
interface Tree {}
record Leaf(value: Int) conforms Tree
record Branch(left: Tree, right: Tree) conforms Tree

def leftmost(root: Tree): Int {
  var tree = root
  while tree is Branch { tree = tree.left() }   // a Branch on the right side
  return (tree as Leaf).value()
}

println(leftmost(new Branch(new Leaf(1), new Leaf(2))))   // 1
```

This also covers the read-loop idiom `while (line = next()) != null { ... }`,
where `line` is narrowed at the top of the loop body. A reassignment *after* the
use does not undo the narrowing, but a `var` captured by a closure stays nullable
inside the closure, since the closure may run after the variable has changed.

### Checking a value inside another value

A check also holds for a component of a record, and for a `val` field, reached through values
that cannot change:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` tells that `x` is not null either.
- `is` works the same way: after `if e.left() is Num`, `e.left()` is a `Num`.
- The path starts at a local that is never reassigned, at `this`, or at a top-level `val`.
- A `var` on the way, or a method you wrote, ends it, since the second read may differ. Store the
  value in a `val` and check that.

### Where a null check narrows

A null check narrows wherever the checked value is guaranteed non-null by
control flow — not just the `then` branch of an `if`. All of these narrow `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

The `while`/`for` narrowing is flow-sensitive, so the idiomatic pointer-advance
loop works — a use *before* the advance is narrowed, and the reassignment clears
it from that point:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

A check before a loop holds inside it, when every turn leaves the variable non-null again:

```onion
class Node(val value: Int) { public: var next: Node? = null }
def lastOf(head: Node?): Int {
  var cur = head
  if cur == null { return -1 }
  while true {
    val after = cur.next          // cur is a Node
    if after == null { return cur.value }
    cur = after                   // so it is one in the next turn, too
  }
}
```

It ends when some way back to the top of the loop, `continue` included, may leave a null.

A safe call with a default, or a comparison with a literal, settles it too:

```onion
def initial(name: String?): String {
  if name?.isEmpty() ?: true { return "?" }
  return name.substring(0, 1)          // name is a String here
}

def isShort(name: String?): Boolean = name?.length == 3 && name.startsWith("A")
```

Guarding with `if x == null || cond { return }` narrows `x` on the fall-through,
so an early-return guard leaves `x` non-null afterwards. For a `var`, that lasts until its next assignment.

## Return Type of Safe Calls

The return type of a safe call expression is always nullable (`T?`), since it can return `null` when the target is `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

For primitive return types, they are boxed (e.g., `Int` becomes `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

## Complete Example

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Output:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

## Best Practices

1. **Prefer non-nullable types** - Use `T?` only when `null` is a meaningful value
2. **Use `?.` for chains** - Avoid nested null checks with safe call chains
3. **Provide defaults with `?:`** - Use Elvis operator to provide sensible defaults
4. **Check early** - Validate nullable inputs at function boundaries

## Comparison with Other Languages

| Feature | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Nullable type | `T?` | `T?` | `@Nullable T` |
| Safe call | `?.` | `?.` | N/A |
| Safe indexing | `?[i]` | N/A | N/A |
| Elvis operator | `?:` | `?:` | N/A |
| Non-null assertion | `!!` | `!!` | N/A |

## Null Literal Checking (W0012)

Assigning the `null` literal to a non-nullable type warns:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

The warning covers declarations, assignments, arguments and returns.
Promote it to an error with `--warn error`, or suppress it with
`--Wno null-to-non-nullable`.

Java APIs are not checked, because the compiler does not know their nullness:

- A value returned from a Java method.
- A `null` argument to a Java method: `String::format("%s", null)` and
  `Http::encodeUrl(null)` do not warn.
- Except when the parameter is the receiver's own type argument: `xs.add(null)`
  on a `List[String]` warns, because you chose `String` there.
  When that type argument is a primitive, it is an error (E0000), not a warning:
  `xs.add(null)` on a `List[Int]`, `f(null)` on an `(Int) -> T`. An `Int` is
  never null; to store `null`, write the type argument as `Int?` (`List[Int?]`).

A method written in Onion warns, also when it was compiled separately (a
project's `tests/` calling `src/`, or an Onion library jar).

### Why a warning and not an error

The value written here is statically known to be `null`, so a later
dereference is a guaranteed `NullPointerException` — an error would seem
strictly better. It is a warning because `null` is also a *legitimate* value in
several places the same check covers:

- `val anything: Object = null`, which is ordinary JVM code.
- A field or local whose type is a bare type variable `T`, where `null` is the
  only value available without an instance (see issue #283).

Making it an error was tried and rejected: it broke 23 tests across 12 suites,
essentially all of them legitimate uses like the above, rather than latent
NPEs. If your own code has no such cases, `--warn error` gives you the strict
behavior for your build without imposing it on Java interop.

If you want the strictness only where it matters most, keep `null` out of
non-nullable *declarations* (`val s: String = null`) — that is the shape that
turns into a surprise NPE later — and reserve it for arguments to APIs
documented to accept it.

## `==` on Nullable Types Is Null-Safe Value Equality

`==` is **value equality** (equivalent to `java.util.Objects.equals`) even when
an operand is statically nullable. Both-null compares equal, one-null compares
not-equal, and otherwise the operands are compared with `equals`. **No
null-check is needed first:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Output:
```
no match
```

Two numbers are compared by value, whatever their types. A `Long?` that holds `3L` equals `3`, and so
does an `Object` that holds it, such as a number read from JSON.

The same holds when the type does not say `?`. A `Map` gives `null` for an absent key, and so may a
Java method:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Use `===` when you need reference identity instead of value equality.

## Safe Indexing (`?[]`) and Non-Null Assertion (`!!`)

`xs?[i]` indexes a nullable receiver: null when `xs` is null, the element
(widened to nullable) otherwise. Works for arrays, `List` and maps, and
chains with `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` asserts the value is not null: the static type loses one level
of nullability, and a `NullPointerException` is thrown at the assertion
site if the value is actually null. Prefer `?.`/`?:`/null checks; use
`!!` when you know better than the type system:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

## Nullable-Aware Generics

Type parameters interact with nullability the same way Kotlin's do.

### Bare `[T]` ranges over nullable types

A type parameter declared without a bound accepts both `String` and
`String?` as type arguments:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Because `T` may be instantiated with a nullable type, values of type `T`
cannot be dereferenced directly inside the generic body (E0057):

<!-- onion-example: fragment reason="Inside the generic class above" -->
```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Use safe navigation, the Elvis operator, or a null check — the same
tools that work on `T?`:

<!-- onion-example: fragment reason="Inside the generic class above" -->
```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

### `[T extends B]` keeps T non-null

Declaring a bound restricts the parameter to non-null types: nullable
type arguments are rejected, and values of `T` can be dereferenced
freely inside the body:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

This also applies to `[T extends Object]` — unlike a bare `[T]`, it
rejects nullable arguments.

### `[T extends B?]` opts back into nullable with a bound

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

### Inference

Type-argument inference binds nullable types when the arguments require
it, and merges mixed nullability:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Type variables coming from Java classes are *platform* parameters:
their nullability is unknown, so they accept nullable arguments and
remain dereferenceable (matching how Java values are treated
elsewhere).

### Unboxing a value that may be null (W0015)

Unboxing a null to `Int` throws, so it warns unless Onion made the value or the
collection it was read from:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Settle it with a default or a check:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Always warned: a lookup that answers null for "nothing here" (`map[k]`, `Map.get`, `Deque.poll()`).
- A check on the key settles `map[k]`: `if k in map { f(map[k]) }`, `map.containsKey(k)` or `map[k] != null`.
  The map and the key must not be reassigned.
- An element read (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`)
  follows the collection. An annotation does not change that:
  `val l: List[Int] = Arrays::asList(..)` is still a Java-made list.
- A parameter, a field or a method result declared `List[Int]` is trusted when an
  element is read straight from it. Check a Java list before you pass it on.
- A generic function or class written in Onion is trusted when it hands on what it was given:
  `def locked[T](body: () -> T): T = body()` gives no warning for `locked { 1 }`. One that may return `null` or
  `map[k]` still warns. Declare its result `T?`.
- A check settles a local. Read a field or a top-level `var` into a `val` first.
- `xs.add(null)` on a `List[Int]` does not compile. Java code that is handed the
  list can still put a null in it, and a read from `xs` does not warn about that.

### Counting in an empty map (W0036)

`counts[w] += 1` reads the old value first. On a new key there is none, so it throws:

```onion
val counts: Map[String, Int] = [:]
foreach w in ["a", "b", "a"] {
  counts[w] = (counts[w] ?: 0) + 1     // `counts[w] += 1` is W0036
}

val groups: Map[Int, List[String]] = [:]
foreach w in ["a", "bb"] {
  groups.getOrPut(w.length) { [] } << w     // `groups[w.length] << w` is W0036
}
```

`words.countBy { w -> w }` and `words.groupBy { w -> w.length }` do the same in one call.
The warning appears only where nothing else has touched the map yet.

### Library calls that can return null

A standard library call that answers null for "nothing here" has a nullable type.
Using its result unchecked is E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| Null when | Calls |
|---|---|
| the header, option or path is absent | `header(name)` of a server request or a response, `Args`' `option(name)`, `Config::get` |
| the key is absent or holds another type | `Json::get`, `getString`, `getInt` and the other getters, `asObject`, `asArray` |
| the text cannot be parsed | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| there is nothing more to read | `Net`'s `readLine()`, a channel's `receive()` and `receiveTimeout(n)` |
| there is no value | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` and `raw()` of a `Json::value` |

`Json::parse` has the plain type `Object`, though the document `null` parses to null.

## Next Steps

- [Control Flow](control-flow.md) - if, while, for, match
- [Functions](functions.md) - Function definitions and lambdas
- [Variables and Types](variables-and-types.md) - Type system overview
