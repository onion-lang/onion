<!-- en: aa765fafcc -->
# Makros

Ein Makro ist in Onion eine **Syntaxdefinition**. Sie sagt, wie die Verwendung aussieht, welchen Typ jeder Teil hat und was das Ganze bedeutet. Sie können ein Makro verwenden, ohne zu wissen, wozu es expandiert.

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

Starten Sie es mit `onion main.on`: Das Modul `timing` wird in `timing.on` daneben gefunden.

<!-- en: eb071df627 -->
## Eine Definition lesen

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Teil | Bedeutung |
|---|---|
| `NAME` | benennt die Syntax, für `import syntax` und für andere Muster |
| `[T]` | Typparameter, bei jeder Verwendung ermittelt |
| `PATTERN` | genau das Aussehen einer Verwendung |
| `RESULT` | der Typ einer Verwendung |
| `TEMPLATE` | der Ausdruck, für den sie steht |

In einem Muster ist `name:Kind` eine Variable, und `"word"` wird so geschrieben, wie es dasteht.

| Art | Nimmt |
|---|---|
| `Expr[T]` | einen Ausdruck vom Typ `T`, einmal ausgewertet |
| `Literal[T]` | ein Literal vom Typ `T` |
| `Type[T]` | einen Typ, als `Class[T]`: `make!(User)` |
| `Name` | einen neuen Namen, den `with` dem Block gibt |
| `Block[T]` | ein `{ ... }` mit einem Wert vom Typ `T` |
| `Loop[T]` | ein `{ ... }`, das die Vorlage in einer Schleife ausführt: `break` und `continue` wirken auf diese Schleife |
| der Name einer Syntax | nur diese Form: `limit:seconds` nimmt `1s`, keine Variable |

Es gibt zwei Formen der Verwendung:

- **Ein Ausdruck und ein Wort**, etwa `1s` oder `500ms`. Das ist ein gewöhnlicher Ausdruck und bindet stärker als `+`. Beide stehen in einer Zeile.
- **`name!( ... )`**, gefolgt von einem Block, wenn das Muster einen hat.

<!-- en: 406e154b9b -->
## Blöcke

Ergänzen Sie `timing.on` um eine zweite Syntax. Sie führt ihren Block erneut aus, wenn er eine Exception wirft:

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

`return`, `break` und `continue` in einem Block wirken auf **Ihren** Code, nicht auf die Vorlage:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` gibt dem Block eine Variable unter dem Namen, der bei der Verwendung gewählt wurde:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Namen in einer Vorlage und Namen an der Verwendungsstelle kommen sich nie in die Quere, auch wenn sie gleich sind.

<!-- en: c685e07f86 -->
## Fehler

Eine falsche Verwendung ist ein Fehler an der Stelle, an der Sie sie geschrieben haben, noch bevor etwas expandiert:

| Geschrieben | Fehler |
|---|---|
| `"3"s` | E0123: Expr[Int] erwartet, aber das hier ist Literal[String] |
| `retry!(3 time) { }` | E0123: "times" erwartet, aber das hier ist `time` |
| `println(1s)` ohne den Import | E0124, mit der Zeile, die zu ergänzen ist |

Eine Definition kann eine eigene Meldung mitbringen. Definitionen mit demselben Namen werden von oben nach unten versucht:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` meldet nun „Write a unit: 3s or 500ms.“ (E0127).

<!-- en: a3422decaa -->
## Untersuchen, was geschrieben wurde

Eine Vorlage kann nach dem syntaktischen Typ eines Arguments auswählen. Die Auswahl fällt beim Kompilieren:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Ein Fall nennt `Literal[T]`, `Name` oder eine Syntax: `case t: seconds =>`.
- Ein Wächter mit `if` vergleicht den Wert des Literals. Ihre Funktionen kann er nicht aufrufen.
- `case _` ist Pflicht. Ein Zweig, der `error("...")` ist, weist die Verwendung zurück (E0127).

`x.text` ist der Quelltext eines Arguments:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` scheitert mit „failed: xs.size == 3“.

<!-- en: a477da1841 -->
## Importieren

- `import syntax { timing.seconds }` holt eine einzelne Syntax, `timing.*` alle.
- Die Zeile steht nach `import { ... }`.
- Das Modul `a.b` wird in den Dateien gesucht, die Sie kompilieren, dann in `a/b.on` oder `b.on` neben der importierenden Datei, dann im Klassenpfad.
- Ein kompiliertes Modul führt seine Syntax mit sich, daher funktionieren ein Jar und eine Projektabhängigkeit genauso.
- Eine Syntax lässt sich nicht in der Datei verwenden, die sie definiert.
- Bieten zwei Module dieselbe Form an, ist die Verwendung ein Fehler (E0125). Ein Import über den Namen hat Vorrang vor `.*`.

<!-- en: f8edea6e06 -->
## Regeln für eine Definition

Der Compiler prüft eine Definition auch dann, wenn niemand sie verwendet (E0126 oder die üblichen Typfehler).

- Das Wort, das einen Ausdruck abschließt, ist ein einziger Bezeichner. Es darf kein Zahlensuffix sein: `3d` ist ein Double.
- Zwischen zwei Variablen steht ein Wort oder ein Komma.
- Eine Vorlage darf weder `return`, `this` oder `super` noch ein Schleifenlabel verwenden.
- Eine Vorlage nennt ihren Block nur einmal. Um ihn erneut auszuführen, setzen Sie ihn in eine Schleife.
- Eine Vorlage verwendet nur öffentliche Member und keine `internal`-Klasse, denn sie läuft in anderen Modulen.
- Eine Vorlage kann kein `val` oder `var` der obersten Ebene ihrer Datei lesen. Funktionen sind erlaubt.
- `Name` und `Type` stehen nur innerhalb von `name!( ... )`.

<!-- en: fd6bff8b87 -->
## Im Editor

Der Sprachserver zeigt das Muster beim Darüberfahren, führt von einer Verwendung zu ihrer Definition und vervollständigt importierte Formen und deren Wörter. Eine Syntax selbst lässt sich dort nicht umbenennen.
