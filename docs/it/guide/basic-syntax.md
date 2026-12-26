<!-- en: cd444f31cc -->
# Sintassi di base

Questa guida presenta gli elementi fondamentali della sintassi di Onion.

<!-- en: 5adaacd267 -->
## Commenti

I commenti si scrivono come in C e in Java:

```onion
// Single-line comment

/*
 * Multi-line comment
 * Spans multiple lines
 */
```

<!-- en: e68ef70099 -->
## Variabili

<!-- en: cec8d298e8 -->
### Dichiarazione di variabili

Le variabili si dichiarano con `val` (immutabile) o `var` (modificabile). Le dichiarazioni locali possono omettere il tipo quando c'è un valore iniziale; altrimenti indicalo:

```onion
val name = "Alice"
var count = 0
val age: Int = 30
val price: Double = 19.99
val isActive: Boolean = true
```

Un'assegnazione aggiorna una variabile esistente; non ne dichiara una nuova.

<!-- en: 539baab165 -->
### Convenzioni sui nomi

- I nomi delle variabili usano camelCase: `firstName`, `totalCount`
- I nomi delle classi usano PascalCase: `Person`, `Calculator`
- Ai campi si accede con `this.field`

<!-- en: 0ecddfbb00 -->
## Tipi primitivi

Onion supporta i tipi primitivi standard della JVM:

| Tipo | Descrizione | Esempio |
|------|-------------|---------|
| `Int` | Intero a 32 bit | `42` |
| `Long` | Intero a 64 bit | `42L` |
| `Double` | Numero in virgola mobile a 64 bit | `3.14` |
| `Float` | Numero in virgola mobile a 32 bit | `3.14f` |
| `Boolean` | true o false | `true`, `false` |
| `Char` | Un singolo carattere | `'A'` |
| `Byte` | Intero a 8 bit | `127` |
| `Short` | Intero a 16 bit | `1000` |

<!-- en: 21c8d3ed4c -->
## Letterali

<!-- en: 8f0a5f2ffa -->
### Letterali stringa

```onion
val greeting: String = "Hello, World!"
val multiline: String = "Line 1\nLine 2\nLine 3"
val withQuotes: String = "She said \"Hello\""
```

<!-- en: f10f5ce3bc -->
### Letterali numerici

```onion
val decimal: Int = 42
val hex: Int = 0xFF
val binary: Int = 0b1010
val octal: Int = 077
val longValue: Long = 100L
val byteValue: Byte = 5B
val shortValue: Short = 5S
val doubleValue: Double = 3.14
val floatValue: Float = 3.14f
val scientific: Double = 1.23e10
```

Il trattino basso raggruppa le cifre in qualsiasi letterale numerico:

```onion
val million = 1_000_000
val mask = 0xFF_FF
val flags = 0b1010_1010
val precise = 1_234.5
```

<!-- en: 19b7c161e6 -->
### Letterali carattere

```onion
val letter: Char = 'A'
val newline: Char = '\n'
val tab: Char = '\t'
```

<!-- en: c9c81d809b -->
### Letterali booleani

```onion
val isTrue: Boolean = true
val isFalse: Boolean = false
```

<!-- en: 9b8083ba20 -->
### Letterale null

```onion
val nullable: String? = null   // null needs a nullable type (W0012 otherwise)
```

<!-- en: e844bf426f -->
## Operatori

<!-- en: d827676d34 -->
### Operatori aritmetici

```onion
val a: Int = 10
val b: Int = 3

val sum: Int = a + b        // 13
val diff: Int = a - b       // 7
val product: Int = a * b    // 30
val quotient: Int = a / b   // 3
val remainder: Int = a % b  // 1
```

<!-- en: 179f176bec -->
### Operatori di confronto

```onion
val x: Int = 5
val y: Int = 10

x == y  // false (equal)
x != y  // true  (not equal)
x < y   // true  (less than)
x > y   // false (greater than)
x <= y  // true  (less than or equal)
x >= y  // false (greater than or equal)
```

<!-- en: 6da96c262f -->
### Operatori logici

```onion
val a: Boolean = true
val b: Boolean = false

a && b  // false (logical AND)
a || b  // true  (logical OR)
!a      // false (logical NOT)
```

<!-- en: 9f815a4008 -->
### Operatori di assegnazione

```onion
var x: Int = 10

x = 20       // Simple assignment
x += 5       // Add and assign
x -= 3       // Subtract and assign
x *= 2       // Multiply and assign
```

<!-- en: 960869a9b6 -->
### Incremento e decremento

```onion
var count: Int = 0
count++      // 1
count--      // 0
```

<!-- en: 49522c30ca -->
### Operatore di conversione

La parola chiave `as` converte il tipo. Se poi chiami un metodo, usa le parentesi:

```onion
val x: Double = 3.14
val y: Int = x as Int  // Cast to Int (3)

val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

// When chaining method calls, parentheses are required
val btn: Object = getButton()
val text: String = (btn as JButton).getText()
```

<!-- en: 2bbb3ae3c8 -->
### Operatore di aggiunta a una lista

L'operatore `<<` aggiunge elementi alle liste:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"
```

Su uno `StringBuilder`, `sb << "text"` equivale a `sb.append("text")`.

<!-- en: 370d505098 -->
## Liste e mappe

Una lista si scrive tra parentesi quadre. È la forma che userai quasi sempre: la libreria standard riceve e restituisce liste, mai array.

```onion
val colors = ["red", "green", "blue"]
val scores = [95.5, 87.3, 91.0]
val empty: List[String] = []          // annotate when there is nothing to infer from
```

Leggi e scrivi gli elementi con `[]`, e chiedi la dimensione con `.size`:

```onion
val first = colors[0]      // "red"
val n = colors.size        // 3
```

Il letterale di una mappa abbina chiavi e valori:

```onion
val ages = ["alice": 30, "bob": 25]
val lookup = ages["alice"]            // 30
val nothing: Map[String, Int] = [:]   // the empty map
```

Le liste hanno le pipeline integrate, quindi raramente ti serve un indice:

```onion
val odds = [1, 2, 3, 4, 5].filter { n -> n % 2 == 1 }   // [1, 3, 5]
val tens = odds.map { n -> n * 10 }                     // [10, 30, 50]
```

Vedi [Collezioni](collections.md) per l'elenco completo.

<!-- en: 38e2caa951 -->
### Array

Gli array esistono, ma servono in un solo posto: per parlare con Java. I casi tipici sono `main(args: String[])`, `byte[]` per l'I/O binario e i varargs.

```onion
val buffer: String[] = new String[3]
buffer[0] = "a"
val length: Int = buffer.length   // .length, not .size — arrays are the Java type
```

`args.toList` trasforma un array in una lista, quando vuoi di nuovo le pipeline.

<!-- en: 0c077656c3 -->
## Espressioni

<!-- en: de218e72f2 -->
### Espressioni aritmetiche

```onion
val result: Int = (10 + 5) * 2 - 3  // 27
val average: Double = (10 + 20 + 30) / 3.0
```

<!-- en: 3e077f50a5 -->
### Concatenazione di stringhe

```onion
val firstName: String = "Alice"
val lastName: String = "Smith"
val fullName: String = firstName + " " + lastName

val age: Int = 30
val message: String = "I am " + age + " years old"
```

<!-- en: 908c534a10 -->
### Chiamate di metodo

```onion
// Static method call
println("Hello")

// Instance method call
val text: String = "hello"
val upper: String = text.toUpperCase()
val len: Int = text.length
```

<!-- en: dc8be68e44 -->
### Creazione di oggetti

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
val array: String[] = new String[10]
val grid: Int[][] = new Int[2][3]    // 2 rows of 3
val rows: Int[][] = new Int[3][]     // 3 rows, each null until assigned
rows[0] = new Int[5]
```

<!-- en: 8f9ed94d94 -->
## Elementi di un blocco

<!-- en: 3696e3efff -->
### Espressioni nei blocchi

Qualsiasi espressione può comparire direttamente in un blocco:

```onion
println("Hello")
var x: Int = 10
x = x + 1
```

<!-- en: e3a0c4c627 -->
### Espressioni blocco

I blocchi sono racchiusi tra parentesi graffe:

```onion
{
  val temp: Int = 5
  println(temp)
  // temp is only visible in this block
}
```

<!-- en: e46e696e3c -->
## Ambito e visibilità

<!-- en: 8b461c4c61 -->
### Variabili locali

Le variabili dichiarate in un metodo o in un blocco valgono solo in quell'ambito:

```onion
def method: void {
  val local: Int = 10
  // local is only visible here
}
```

<!-- en: f21919d478 -->
### Campi

I campi si dichiarano con `val` / `var` e si raggiungono con `this.field`:

```onion
class Example {
  var count: Int
  val name: String = "default"

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 372ecccc04 -->
### Modificatori di accesso

I membri sono privati per impostazione predefinita. Usa `public:` per quelli pubblici:

```onion
class Person {
  val ssn: String = "000-00-0000"  // Private by default

  public:
    val name: String = "Alice"  // Public

    def getName: String = this.name  // Public method
}
```

<!-- en: 2354489eaa -->
## Interfacce

Un'interfaccia dichiara le firme dei metodi senza corpo. Può stare tutta su una riga, e dopo un metodo senza corpo la `}` di chiusura può seguire sulla stessa riga:

```onion
interface Shape { def area(): Double }

class Circle extends Object conforms Shape {
  val r: Double
public:
  def this(r: Double) { this.r = r }
  override def area(): Double = 3.14 * this.r * this.r
}

val s: Shape = new Circle(2.0)
println(s.area())   // 12.56
```

<!-- en: e29c4f55b3 -->
## Sistema dei moduli

<!-- en: ad86c77e93 -->
### Importazioni

Importa le classi Java da usare nel tuo codice Onion:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

<!-- en: ccc8759435 -->
### Nomi completi

Puoi anche usare il nome completo senza importare:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
```

<!-- en: c5077a3cc8 -->
## Passi successivi

- [Variabili e tipi](variables-and-types.md) - Il sistema dei tipi in dettaglio
- [Flusso di controllo](control-flow.md) - Condizioni e cicli
- [Funzioni](functions.md) - Definizioni di funzioni e lambda
