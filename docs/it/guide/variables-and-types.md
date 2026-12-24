<!-- en: 81688c829f -->
# Variabili e tipi

Onion è un linguaggio a tipizzazione statica: il tipo di ogni variabile è stabilito in compilazione.

<!-- en: a8bc8d5ab9 -->
## Annotazioni di tipo

Le dichiarazioni `val` / `var` locali e di primo livello possono omettere il tipo quando hanno un valore iniziale. Un campo di una classe può ometterlo solo se il valore nomina il tipo, come fanno `new T(...)` o un letterale. Una dichiarazione senza valore iniziale ne ha sempre bisogno:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val height: Double = 5.8
```

<!-- en: 81438b58a8 -->
## Sistema dei tipi

<!-- en: 6833dbbb5d -->
### Tipi primitivi

Onion supporta tutti i tipi primitivi della JVM:

```onion
val byteVal: Byte = 127
val shortVal: Short = 32767
val intVal: Int = 2147483647
val longVal: Long = 9223372036854775807L
val floatVal: Float = 3.14f
val doubleVal: Double = 3.14159
val charVal: Char = 'A'
val boolVal: Boolean = true
```

<!-- en: 54d1c6256f -->
### Tipi riferimento

<!-- en: b952a1cbbd -->
#### Tipo stringa

```onion
val message: String = "Hello, World!"
val empty: String = ""
val multiline: String = "Line 1\nLine 2"
```

<!-- en: fcd6f4e79d -->
#### Tipi classe

Qualsiasi classe Java o Onion può fare da tipo:

```onion
import {
  java.util.ArrayList;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val file: File = new File("data.txt")
```

<!-- en: f70bc322ae -->
#### Tipi interfaccia

```onion
import {
  java.util.List;
  java.util.ArrayList;
}

val list: List[String] = new ArrayList[String]()  // Interface type
```

<!-- en: 24f58be676 -->
### Tipi lista e mappa

Di solito usi `List[T]` e `Map[K, V]`; entrambi hanno una forma letterale, quindi raramente scrivi il tipo:

```onion
val names = ["ann", "bo"]              // List[String], inferred
val ages  = ["ann": 30, "bo": 25]      // Map[String, Int], inferred

val empty: List[String] = []           // annotate when there is nothing to infer from
val blank: Map[String, Int] = [:]
```

La libreria standard riceve e restituisce liste, quindi sono questi i tipi che attraversano il tuo programma.

<!-- en: f0536133f2 -->
### Tipi array

Gli array si dichiarano con `Type[]` e servono soprattutto per parlare con Java: `main(args: String[])`, `byte[]` per l'I/O binario, varargs:

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val n = buffer.length     // .length for an array, .size for a list
```

`args.toList` ne trasforma uno in una lista, quando vuoi di nuovo le pipeline.

<!-- en: ca815a5208 -->
### Tipo null e tipi che ammettono null

Il letterale `null` si può assegnare ai tipi riferimento. Per maggiore sicurezza, usa i tipi che ammettono null (`T?`):

```onion
// Traditional (allows null implicitly)
val maybeString: String = null
val maybeObject: Object = null

// Recommended: Explicit nullable types
val safeName: String? = null        // Clearly nullable
val definite: String = "hello"      // Cannot be null
val upper: Object? = safeName?.toUpperCase()  // Safe call
```

Vedi [Sicurezza rispetto a null](null-safety.md) per i dettagli su questi tipi e sull'operatore di chiamata sicura (`?.`).

<!-- en: 7dba8e4c01 -->
### Tipo minimo (Nothing)

`Nothing` è sottotipo di tutti i tipi e si usa per le espressioni che non ritornano mai, come `return`, `throw`, `break` e `continue`.

<!-- en: 9fe479f218 -->
## Conversioni di tipo

<!-- en: 7a55f9b963 -->
### Usare l'operatore `as`

Converti da un tipo all'altro con l'operatore `as`:

```onion
// Numeric casting
val x: Double = 3.14
val y: Int = (x as Int)  // 3

// Object casting
val obj: Object = "Hello"
val str: String = (obj as String)

// Random number to Int
val random: Int = (Math::random() * 100) as Int
```

<!-- en: 4e39a8e450 -->
### Ampliamento automatico

I tipi numerici più piccoli si ampliano da soli a quelli più grandi:

```onion
val i: Int = 42
val l: Long = i  // Int → Long (automatic)
val d: Double = l  // Long → Double (automatic)
```

<!-- en: 328f1e44ee -->
### Riduzione esplicita

Le conversioni che riducono vanno scritte in modo esplicito:

```onion
val d: Double = 3.14
val i: Int = (d as Int)  // Must use an explicit cast
```

<!-- en: df1b6d5baa -->
## Compatibilità dei tipi

<!-- en: d5897ab911 -->
### Compatibilità nelle assegnazioni

Un valore si può assegnare a una variabile se:

1. I tipi sono esattamente uguali
2. Il tipo del valore è un sottotipo di quello della variabile
3. Si applica l'ampliamento automatico (per i primitivi)

```onion
import { java.util.ArrayList; java.util.List; }

// Same type
val s1: String = "Hello"
val s2: String = s1  // OK

// Subtype
val arrayList: ArrayList[String] = new ArrayList[String]()
val list: List[String] = arrayList  // OK (ArrayList implements List)

// Widening
val i: Int = 42
val l: Long = i  // OK (Int → Long)
```

<!-- en: af0a3486c8 -->
## Ambito delle variabili

<!-- en: 73b57e1291 -->
### Variabili locali

Variabili dichiarate in metodi o blocchi:

```onion
def method: void {
  val local: Int = 10
  if true {
    val nested: Int = 20
    println(local)   // OK
    println(nested)  // OK
  }
  // println(nested)  // ERROR: nested not in scope
}
```

<!-- en: a39d4e674d -->
### Campi

Dichiara i campi con `val` / `var` e accedi con `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def this {
      this.count = 0  // Initialize member
    }

    def increment: void {
      this.count = this.count + 1  // Access member
    }

    def getCount: Int = this.count  // Return member value
}
```

<!-- en: 5f7e91f0c4 -->
### Variabili statiche

I membri statici appartengono alla classe, non alle istanze:

```onion
class MathUtils {
  public:
    static val PI: Double = 3.14159

    static def square(x: Double): Double = x * x
}

// Access static members
val pi: Double = MathUtils::PI
val result: Double = MathUtils::square(5.0)
```

<!-- en: aa5fc1d117 -->
### Valori di primo livello in più file

I file di un progetto vedono per nome i `val` e i `var` di primo livello degli altri, come fanno con le funzioni:

```onion
// src/config.on
val names = ["a", "b"]
def size(): Int = names.size
```

```onion
// src/main.on
println(names[0])   // a
println(size())     // 2
```

- **Il file che viene eseguito** calcola i suoi valori in ordine, tra le altre sue istruzioni.
- **Qualsiasi altro file** calcola tutti i suoi valori insieme, subito prima che si usi una funzione, un metodo o una classe che ne legge uno. Le sue altre istruzioni non vengono eseguite, e lì `args` è vuoto.
- I nomi del file stesso hanno la precedenza. Un nome dichiarato da altri due file è E0002.
- Un `var` si può modificare da un altro file di `src/`. Un test in `tests/` può solo leggerlo.
- Quando due valori in file diversi hanno bisogno l'uno del tipo dell'altro, scrivi il tipo di uno dei due: `val limit: Int = ...`.

Le funzioni e i valori di una libreria compilata arrivano con il suo modulo. I suoi `var` sono in sola lettura:

```onion
import { geo.* }          // the library has `module geo`

println(area(3, 2))       // a top-level function of geo
println(names.size)       // a top-level value of geo
```

- I nomi del tuo progetto hanno la precedenza, e così le importazioni statiche. `max(1, 2)` resta `Math::max`, che ogni file importa; per quello della libreria scrivi `geoMain::max(1, 2)`.
- Un nome presente in due librerie importate non viene trovato. Scrivi la sua classe: `geoMain::area(3, 2)` per `area` in `geo.on`.
- `internal def` tiene una funzione dentro il suo modulo.

<!-- en: 16601c5aae -->
## Inferenza dei tipi

Onion ricava il tipo di un `val` / `var` locale o di primo livello dal valore iniziale. Il campo di una classe ha bisogno del tipo scritto, a meno che il valore lo nomini, come fanno `new T(...)` o un letterale:

```onion
// With explicit type
val name: String = "Alice"

// Inferred from the initializer
val age = 30         // Int
var greeting = "Hi"  // String
```

<!-- en: debba09019 -->
## Dichiarazioni che scompongono

`val (a, b) = expr` lega i nomi ai componenti di un record in base alla posizione (o a una `Map.Entry` tramite getKey/getValue). `var` rende modificabili i nomi. Il valore iniziale si calcola una volta sola; un numero di nomi sbagliato è un errore di compilazione.

```onion
record Point(x: Int, y: Int)

val (a, b) = new Point(1, 2)   // a = 1, b = 2
var (mx, my) = new Point(7, 8)
mx = mx + 1
```

Una `List` e un array si scompongono per indice. Se sono più corti dei nomi, viene lanciata un'eccezione:

```onion
val (key, value) = "name=Alice".split("=", 2)   // key = "name", value = "Alice"
```

`_` ignora un valore, tutte le volte che serve: `val (_, _, year) = date.split("/")`. Un `foreach` ([Flusso di controllo](control-flow.md)) e una [lambda finale](lambda-expressions.md#trailing-lambdas) scompongono un valore allo stesso modo.

<!-- en: 770dc7d410 -->
## Tipi generici (generici di Java)

Con i tipi generici di Java, indica i parametri di tipo con `[]`:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
}

val list: ArrayList[String] = new ArrayList[String]
val map: HashMap[String, Int] = new HashMap[String, Int]
```

<!-- en: b3a86918f8 -->
### Argomenti di tipo primitivi

Gli argomenti di tipo possono essere primitivi (per esempio `Int`). Onion usa la cancellazione dei tipi della JVM, quindi questi valori vengono impacchettati e spacchettati (boxing e unboxing) ai confini delle chiamate:

```onion
val list: ArrayList[Int] = new ArrayList[Int]
list.add(1)
val x: Int = list.get(0)
```

<!-- en: 87b300482b -->
### Invarianza degli argomenti di tipo

Gli argomenti di tipo sono **invarianti**: `Box[Dog]` *non* si può assegnare a `Box[Animal]`, anche se `Dog` è un sottotipo di `Animal`. Così si evita di corrompere i dati (altrimenti una vista `Box[Animal]` potrebbe conservare qualcosa che non è un `Dog`). È compatibile solo una parametrizzazione identica:

```onion
class Animal { public: def this {} }
class Dog extends Animal { public: def this {} }

class Box[T] {
  val v: T
public:
  def this(x: T) { v = x }
  def get(): T = v
}

val bd: Box[Dog] = new Box(new Dog())
val same: Box[Dog] = bd        // OK: identical parameterization
// val wide: Box[Animal] = bd  // ERROR E0000: Box[Dog] is not a Box[Animal]
```

L'invarianza riguarda gli *argomenti* di tipo; la classe generica segue le normali regole dei sottotipi (per esempio, `ArrayList[String]` è una `List[String]`).

<!-- en: 7cf480db6d -->
## Tipi funzione

Le funzioni sono rappresentate dalle interfacce da `Function0` a `Function10`:

```onion
val func: (Int) -> Int = (x: Int) -> { return x * 2; }
val result: Int = func(5)  // 10
```

Quando il tipo di funzione atteso è noto, i parametri della lambda possono omettere il tipo. Se non è indicato, il tipo di ritorno si ricava dal corpo.

- `Function0` - Nessun parametro
- `Function1` - Un parametro
- `Function2` - Due parametri
- ... fino a `Function10`

<!-- en: 13405cb5bd -->
## Passi successivi

- [Sicurezza rispetto a null](null-safety.md) - Tipi che ammettono null e operatore di chiamata sicura
- [Flusso di controllo](control-flow.md) - if, while, for, match
- [Funzioni](functions.md) - Definizioni di funzioni e lambda
- [Classi e oggetti](classes-and-objects.md) - Programmazione orientata agli oggetti
