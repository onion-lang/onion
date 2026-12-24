<!-- en: aa765fafcc -->
# Macro

In Onion una macro è una **definizione di sintassi**. Dice che aspetto ha l'uso, che tipo ha ogni parte e che cosa significa. Puoi usarne una senza sapere in che cosa si espande.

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

Eseguilo con `onion main.on`: il modulo `timing` viene trovato in `timing.on`, lì accanto.

<!-- en: eb071df627 -->
## Leggere una definizione

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Parte | Significato |
|---|---|
| `NAME` | dà il nome alla sintassi, per `import syntax` e per altri pattern |
| `[T]` | parametri di tipo, ricavati a ogni uso |
| `PATTERN` | l'aspetto esatto di un uso |
| `RESULT` | il tipo di un uso |
| `TEMPLATE` | l'espressione che rappresenta |

In un pattern, `name:Kind` è una variabile e `"word"` si scrive così com'è.

| Genere | Accetta |
|---|---|
| `Expr[T]` | un'espressione di tipo `T`, valutata una volta |
| `Literal[T]` | un letterale di tipo `T` |
| `Type[T]` | un tipo, come `Class[T]`: `make!(User)` |
| `Name` | un nome nuovo, dato al blocco da `with` |
| `Block[T]` | un `{ ... }` con un valore di tipo `T` |
| `Loop[T]` | un `{ ... }` che il modello esegue in un ciclo: `break` e `continue` agiscono su quel ciclo |
| il nome di una sintassi | solo quella forma: `limit:seconds` accetta `1s`, non una variabile |

Ci sono due forme d'uso:

- **Un'espressione e una parola**, come `1s` o `500ms`. È un'espressione normale e lega più strettamente di `+`. Entrambe stanno sulla stessa riga.
- **`name!( ... )`**, seguito da un blocco quando il pattern ne prevede uno.

<!-- en: 406e154b9b -->
## Blocchi

Aggiungi una seconda sintassi a `timing.on`. Esegue di nuovo il suo blocco quando questo lancia un'eccezione:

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

`return`, `break` e `continue` in un blocco agiscono sul **tuo** codice, non sul modello:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` dà al blocco una variabile con il nome scelto da chi usa la sintassi:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

I nomi in un modello e quelli nel punto d'uso non entrano mai in conflitto, nemmeno quando sono uguali.

<!-- en: c685e07f86 -->
## Errori

Un uso sbagliato è un errore nel punto in cui l'hai scritto, prima di qualsiasi espansione:

| Scritto | Errore |
|---|---|
| `"3"s` | E0123: atteso Expr[Int], ma questo è Literal[String] |
| `retry!(3 time) { }` | E0123: atteso "times", ma questo è `time` |
| `println(1s)` senza l'importazione | E0124, con la riga da aggiungere |

Una definizione può aggiungere un messaggio proprio. Le definizioni con lo stesso nome vengono provate dall'alto:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` ora dice "Write a unit: 3s or 500ms." (E0127).

<!-- en: a3422decaa -->
## Guardare che cosa è stato scritto

Un modello può scegliere in base al tipo sintattico di un argomento. La scelta avviene durante la compilazione:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Un case nomina `Literal[T]`, `Name` o una sintassi: `case t: seconds =>`.
- Una guardia `if` confronta il valore del letterale. Non può chiamare le tue funzioni.
- `case _` è obbligatorio. Un ramo con `error("...")` rifiuta l'uso (E0127).

`x.text` è il testo sorgente di un argomento:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` fallisce con "failed: xs.size == 3".

<!-- en: a477da1841 -->
## Importare

- `import syntax { timing.seconds }` importa una sintassi, `timing.*` tutte.
- La riga va dopo `import { ... }`.
- Il modulo `a.b` viene cercato nei file che compili, poi in `a/b.on` o `b.on` accanto al file che importa, poi nel classpath.
- Un modulo compilato porta con sé la propria sintassi, quindi un jar o una dipendenza del progetto funzionano allo stesso modo.
- Una sintassi non può essere usata nel file che la definisce.
- Quando due moduli offrono la stessa forma, l'uso è un errore (E0125). Un'importazione per nome ha la precedenza su `.*`.

<!-- en: f8edea6e06 -->
## Regole per una definizione

Il compilatore controlla una definizione anche quando nessuno la usa (E0126, o i soliti errori di tipo).

- Una parola che chiude un'espressione è un solo identificatore. Non può essere un suffisso numerico: `3d` è un Double.
- Tra due variabili c'è una parola o una virgola.
- Un modello non può usare `return`, `this`, `super` o un'etichetta di ciclo.
- Un modello nomina il suo blocco una volta sola. Mettilo in un ciclo per eseguirlo di nuovo.
- Un modello usa solo membri pubblici e nessuna classe `internal`: viene eseguito dentro altri moduli.
- Un modello non può leggere un `val` o `var` di primo livello del suo file. Le funzioni vanno bene.
- `Name` e `Type` stanno solo dentro `name!( ... )`.

<!-- en: fd6bff8b87 -->
## Nell'editor

Il language server mostra il pattern al passaggio del mouse, porta da un uso alla sua definizione e completa le forme importate e le loro parole. Una sintassi non si può rinominare da lì.
