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

`old(...)` cannot stand inside the braces (`E0107`), so "the other elements stay as they were"
cannot be written yet.

[`run/VerifiedSearch.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedSearch.on)
has a sort and a binary search, both proved for arrays of every length.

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
stricter than it should be, and whether a clause only repeats the code. Read those yourself.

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
- fields, arrays, records, enums, `null`, the length of a `String`
- `if`, `match`, loops, early `return`, `break`, `throw`, calls and recursion

It does not follow `Float` and `Double` arithmetic, what a `try` leaves behind, the elements
of a `Map`, what adding to a `List` leaves in it, or what a function value does. A clause that depends on one of these is
reported as not proved, never as proved.

A proof says: **if** the method returns, the clause holds. So these are not covered:

- a loop that never ends, and an exception that is thrown
- another thread that changes the same object at the same time
- an `equals`, `hashCode` or `toString` that writes a field
- a `List[Int]` in which Java code put a `null`

The whole example is in
[`run/VerifiedAccount.on`](https://github.com/onion-lang/onion/blob/main/run/VerifiedAccount.on).
