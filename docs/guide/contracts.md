# Contracts

A contract says what a method needs and what it gives back. The compiler proves it for
**every** input, before the program runs. When it cannot, it shows values that break it.

```onion
def middle(lo: Int, hi: Int): Int
  requires 0 <= lo && lo <= hi
  ensures lo <= result && result <= hi
  = (lo + hi) / 2
```

```text
warning W0028: 'middle' can break its ensures: for example when lo = 536870914,
hi = 1619001342, result = -1069547520.
```

`lo + hi` can pass the largest `Int`. Write `lo + (hi - lo) / 2` and the compiler accepts it.

A clause is an ordinary `Boolean` expression, so there is no second language to learn.

## The clauses

| Clause | Where | It says |
|---|---|---|
| `requires e` | after a signature | what must hold when the method is called |
| `ensures e` | after a signature | what holds when it returns; `result` is its value |
| `old(e)` | in an `ensures` | the value of `e` when the method was called |
| `invariant e` | in a class | what holds between calls, for every object |
| `invariant e` | after the condition of a loop | what holds before and after each round |

A clause may call methods that change nothing. It may not print, read a file or write a field.

## Callers are checked too

Whoever calls a method must meet its `requires`:

```onion
def half(n: Int): Int
  requires n >= 0
  ensures result * 2 <= n
  = n / 2

def careful(k: Int): Int {
  if k < 1 { return 0 }
  return half(k - 1)      // fine: k is at least 1 here
}
```

Without the `if`, the compiler reports that `half` can be called with a negative number, and
gives `k = 0` as an example. A caller relies on the `ensures` of what it calls, not on its body.

## Loops

A loop may run any number of times. An `invariant` says what stays true in every round:

```onion
def root(n: Int): Int
  requires 0 <= n && n <= 1000000
  ensures 0 <= result && result <= 1000
  ensures result * result <= n && n < (result + 1) * (result + 1)
{
  var r = 0
  while (r + 1) * (r + 1) <= n
    invariant 0 <= r && r <= 1000 && r * r <= n
  {
    r++
  }
  return r
}
```

- `result <= 1000` matters. Without it, 524288 would do for `n = 0`: its square overflows to 0.
- `for` and `foreach` take `invariant` in the same place. A loop may have several.
- Without it, the message names the loop's line and asks for one (`W0048`).
- A counter that goes up or down by one often needs no `invariant` for its bounds.

## Every element

`all`, `any` and `none` say something about each element, as they do in any other code:

```onion
def fill(xs: Int[], v: Int): void
  ensures (0..<xs.length).all { i -> xs[i] == v }
{
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { j -> xs[j] == v }
  {
    xs[i] = v
  }
}
```

- The `invariant` says the same of the part that the loop has done so far. That is the usual shape.
- `xs.toList.all { x -> x > 0 }` speaks of the elements of an array without their positions.
- `xs.all { x -> x > 0 }` does so for a `List`.
- For a sorted array, compare every pair:
  `(0..<n).all { i -> (i..<n).all { j -> xs[i] <= xs[j] } }`.

A mistake comes with an array that shows it. A `max` that returns `xs[0]`:

```text
warning W0028: 'max' can break its ensures: for example when xs = [2, 3, 0].
```

`old(xs[i])` is what the element was when the method was called. So you can say that the others stay as
they were:

```onion
def swap(xs: Int[], a: Int, b: Int): void
  requires 0 <= a && a < xs.length && 0 <= b && b < xs.length
  ensures xs[a] == old(xs[b]) && xs[b] == old(xs[a])
  ensures (0..<xs.length).all { i -> i == a || i == b || xs[i] == old(xs[i]) }
{
  val t = xs[a]
  xs[a] = xs[b]
  xs[b] = t
}
```

A sort may move the numbers, but not lose one. Compare the sorted lists before and after:

```onion
def sort(xs: Int[]): void
  ensures (0..<xs.length).all { i -> (i..<xs.length).all { j -> xs[i] <= xs[j] } }
  ensures xs.toList.sorted() == old(xs.toList.sorted())
{ ... }
```

- Each loop that moves elements needs the second clause as an `invariant` too.
- It is proved for arrays of whole numbers and of `Char`, when the code swaps elements. Code that holds one
  number aside while it moves the others breaks the clause in between.

With `--contracts runtime`, a clause that has `old(...)` inside the braces is not checked while the
program runs (`W0026`).

[`run/VerifiedSearch.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedSearch.on)
has a sort and a binary search, both proved for arrays of every length.

## Texts and `Double`

A contract can speak of a text's length, its characters, and what it starts with, ends with or contains:

```onion
def path(dir: String, name: String): String
  ensures result.startsWith(dir) && result.endsWith(name) && result.contains("/")
  = if dir.endsWith("/") { dir + name } else { dir + "/" + name }

def twoDigits(n: Int): String
  requires 0 <= n && n < 100
  ensures result.length() == 2
  = if n < 10 { "0#{n}" } else { "#{n}" }
```

- It follows `+`, `"#{n}"`, `s[1..3]`, `substring`, `charAt`, `indexOf`, `repeat` and `trim`.
- Of `trim` it knows only that the text gets no longer. It does not know what `split`, `replace`,
  `toUpperCase` or `format` give.

`Double` and `Float` are treated as they really are, with rounding, infinity and `NaN`. So this has a mistake:

```onion
def discounted(price: Double, rate: Double): Double
  requires price >= 0.0 && 0.0 <= rate && rate <= 1.0
  ensures 0.0 <= result && result <= price
  = price * (1.0 - rate)
```

```text
warning W0028: 'discounted' can break its ensures: for example when price = Infinity, rate = 1.0, result = NaN.
```

- An upper bound such as `price <= 1.0e9` in the `requires` makes it provable.
- Signs, comparisons and bounds can be proved. An exact equation such as `a + 0.1 - 0.1 == a` is often
  false, and the message then shows a number for which it is.

## `@Verified`: a specification with no gaps

An empty promise such as `ensures true` is easy to keep. `@Verified` on a class refuses it:

```onion
@Verified
class Account {
  var held: Int = 0
  invariant held >= 0
public:
  def balance(): Int
    ensures result == held
    = held

  def withdraw(amount: Int): Boolean
    requires amount > 0
    ensures result == (amount <= old(balance()))
    ensures balance() == (if result { old(balance()) - amount } else { old(balance()) })
  {
    if amount > held { return false }
    held -= amount
    return true
  }
}
```

With `@Verified`, each of these is an error:

- a clause that is broken (`E0136`) or not proved (`E0137`)
- a public method that returns or changes something, and has no `ensures`
- an `ensures` that two different outcomes satisfy. The outcomes are the result, and what the
  public methods without arguments answer afterwards. For an array it is the length and what it holds
- a `requires` that no call can meet
- `@Trusted`, which skips a proof, on a method or on one it relies on

Had `withdraw` said only `ensures balance() >= 0`:

```text
E0137: the ensures of 'withdraw' leaves `balance()` open: more than one value is allowed.
For example when balance() = 9 or 8.
```

Write `@Loose` on a method whose answer is meant to stay open. It is easy to search for.

`@Verified` may also stand on one method or on a top-level function.

**What it cannot see:** whether the specification is what you wanted, whether a `requires` is
stricter than it should be, and whether a clause only repeats the code. Read those yourself, and let
another model look for holes.

## Let another AI look for holes

A proof is only as good as the clause. This one is kept by a `sort` that fills the array with zeros:

```onion
/** Puts the numbers in order, smallest first. */
def sort(xs: Int[]): void
  ensures (0..<xs.length).all { i -> (i..<xs.length).all { j -> xs[i] <= xs[j] } }
{ ... }
```

`onion audit` shows the specification, without the bodies, to an AI model. The model must write an
implementation that is plainly wrong and still proved. The compiler judges it:

```text
$ onion audit --with codex sort.on
The specification has a hole: the compiler proves this implementation too.
WRONG: sort([3, 1, 2]) leaves [0, 0, 0]; anyone would expect [1, 2, 3]

def sort ... {
  for var i: Int = 0; i < xs.length; i++
    invariant (0..<i).all { a -> xs[a] == 0 }
  { xs[i] = 0 }
}

If this is not acceptable, add an `ensures` that rules it out, and audit again.

Auditor: codex (OpenAI). Author: claude.
```

You decide one thing: is this implementation acceptable? Here it is not, and
`ensures xs.toList.sorted() == old(xs.toList.sorted())` rules it out.

| Option | Meaning |
|---|---|
| `--with codex`, `claude` or `agy` | who audits. The agent must be installed and signed in |
| `--with "<command>"` | any program that reads the task from its input and prints the answer |
| `--model <name>` | the model the agent uses. For a command of your own it is only recorded |
| `--author <agent>` | who wrote the code |
| `--rounds <n>` | how often the auditor may try, 3 unless given |
| `--answer <file>` | judge this implementation, and ask no agent |

- **Choose a model of another maker** than the one that wrote the code. A model tends to be lenient with
  its own kind, so the result warns when both come from one maker.
- **Nothing is sent without `--with`.** The command then only prints the task. With it, the file goes to
  that agent's service, without the bodies of the methods that have an `ensures`.
- **The auditor should see only the specification.** `codex` and `claude` start without
  your configuration, MCP servers, plugins and shell. Codex then uses its own default model; choose another with `--model`.
- **`agy` and a command of your own keep their tools.** They may read your files and use the services connected
  to them. The command warns about it.
- **"No hole found" is not a proof.** It says that this model found none.
- **An implementation that never returns, or always throws,** is proved too. The auditor is told not to
  hand one in, but the compiler does not refuse it.
- **A body that prints, or reads or writes a file, where yours does not,** is no hole. A contract speaks of values.
- The exit code is 0 for no hole, 1 for a hole, and 2 when nothing was audited.

## Warnings or errors

| How | A broken or unproved clause is |
|---|---|
| by default | a warning, `W0028` or `W0048` |
| `@Verified` | an error, there |
| `--contracts verify` | an error, everywhere |
| `--contracts runtime` | a warning, and the clause is also checked while the program runs (a loop's `invariant` is not) |

## What is proved, and what is not

The compiler follows:

- `Int`, `Long`, `Short`, `Byte`, `Char` and `Boolean`, with overflow as on the JVM
- `String`, `Double` and `Float`, as [above](#texts-and-double)
- fields, arrays, records, enums, `null`
- `if`, `match`, loops, early `return`, `break`, `throw`, calls and recursion

It does not follow what a `try` leaves behind, the elements of a `Map`, what adding to a `List` leaves
in it, or what a function value does. A clause that depends on one of these is reported as not proved,
never as proved.

A proof says: **if** the method returns, the clause holds. So these are not covered:

- a loop that never ends, and an exception that is thrown
- another thread that changes the same object at the same time
- an `equals`, `hashCode` or `toString` that writes a field
- a `List[Int]` in which Java code put a `null`

The whole example is in
[`run/VerifiedAccount.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedAccount.on).
