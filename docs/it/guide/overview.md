<!-- en: cc47cf2bc1 -->
# Panoramica del linguaggio

**Script che crescono fino a diventare programmi.** Onion è un linguaggio a tipizzazione statica che gira sulla JVM e chiama Java direttamente.

Se hai già scritto in Java, Kotlin o Scala, gran parte di questa pagina ti sembrerà familiare: classi, interfacce, generici e lambda funzionano come ti aspetti. Qui li vediamo in fretta, così puoi arrivare alla parte diversa.

<!-- en: a4292f086d -->
## A che cosa serve Onion

Onion è per i programmi che nascono piccoli e forse non lo resteranno. Il linguaggio è lo stesso a ogni dimensione:

| Fase | Che cosa fai | Che cosa ottieni |
|---|---|---|
| Script | `onion report.on` | Un file con i tipi controllati; un `main` con i tipi gli dà le opzioni e `--help` |
| Progetto | `onion init`, `onion test`, `onion add` | Più file, test, librerie Maven |
| Rilascio | `onion package` | Un unico jar che gira con il solo Java |

Per la prima fase vedi [Scripting](scripting.md), per le altre due la [CLI dei progetti](../tools/project-cli.md).

<!-- en: 161115a6e2 -->
## Leggere dati esterni

Script e servizi leggono testo dall'esterno. La maggior parte dei linguaggi ti consegna una `String` al confine (una riga di log, un corpo JSON, un argomento da riga di comando) e lascia a te il resto. Onion ti chiede di descrivere quel confine una volta sola, e da quella descrizione ricava la lettura, la scrittura, il resoconto degli errori e la riga di comando.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Un log di mille righe con cinque righe corrotte ti dà 995 righe **e** le cinque che non si sono potute leggere. La maggior parte degli strumenti ti dà 995 righe e nessun segno che le altre cinque esistessero.

L'idea è spiegata in [Shape](shapes.md). Tutto ciò che segue è il linguaggio ordinario.

<!-- en: acae06ca32 -->
## Obiettivi del progetto

1. **Un solo linguaggio a ogni dimensione** - uno script diventa un progetto senza essere riscritto
2. **Sicurezza statica dei tipi** - trova gli errori in compilazione restando conciso
3. **Confini onesti** - una lettura fallita di dati esterni è un valore che dice dove e perché
4. **Interoperabilità con Java** - usa qualsiasi libreria Java senza wrapper
5. **Controllato durante la build** - i predicati marcati `ensures result` girano in compilazione
6. **Prestazioni della JVM** - un ambiente maturo, nessuna macchina virtuale in più da installare

<!-- en: 151398199e -->
## Caratteristiche del linguaggio

<!-- en: aafcba754a -->
### Tipizzazione statica

Il tipo di ogni variabile e di ogni espressione è noto in compilazione:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Il sistema dei tipi comprende:
- Tipi primitivi: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Tipi riferimento: classi e interfacce
- Tipi array: `Type[]`
- Tipo null: trattamento speciale dei valori `null`
- Tipo minimo: `Nothing`, per le espressioni che non ritornano

<!-- en: 1c93b55d80 -->
### Orientato agli oggetti

Onion supporta pienamente la programmazione orientata agli oggetti:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Funzionalità:
- **Classi** - Incapsulano dati e comportamento
- **Ereditarietà** - Una sola classe da estendere, più interfacce da implementare
- **Polimorfismo** - Override e overload dei metodi
- **Controllo degli accessi** - Visibilità pubblica o privata
- **Interfacce** - Contratti astratti

<!-- en: 9a23d6d805 -->
### Elementi funzionali

Pur essendo soprattutto orientato agli oggetti, Onion include funzioni di programmazione funzionale:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Funzionalità:
- **Espressioni lambda** - Funzioni anonime con la sintassi `(params) -> { body }`
- **Closure** - Funzioni che catturano le variabili dell'ambito che le contiene
- **Funzioni di prima classe** - Funzioni come valori, tramite le interfacce da `Function0` a `Function10`

<!-- en: cfb1f49d72 -->
### Destinazione JVM

Onion compila direttamente in bytecode JVM:

- I file `.class` compilati sono normali classi JVM
- Si possono mettere in un JAR insieme a classi Java
- Eredita le caratteristiche prestazionali della JVM
- Accesso all'intero ecosistema Java

<!-- en: fe13ae686a -->
### Interoperabilità con Java

Accesso diretto a Java, senza strati in mezzo:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Punti chiave:
- Importa le classi Java con `import { }`
- Crea oggetti Java con `new`
- Chiama i metodi Java normalmente
- Implementa interfacce Java
- Estendi classi Java
- Usa `::` per accedere ai metodi statici

<!-- en: 497e26b67d -->
## Modello di compilazione

Il compilatore di Onion ha un'architettura a più fasi:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Modi di compilare

1. **Compilazione di file** (`onionc`) - Produce file `.class`
2. **Esecuzione di script** (`onion`) - Compila in memoria ed esegue subito
3. **REPL interattivo** (`onion repl`) - Valuta espressioni in modo interattivo

<!-- en: 05a2f2643c -->
## La sintassi in breve

<!-- en: 9ef152a93b -->
### Campi con `val` / `var`

Dichiara i campi con `val` (immutabile) o `var` (modificabile) e accedi con `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Annotazioni di tipo con `:`

Il tipo si scrive dopo i due punti. Le dichiarazioni locali possono ometterlo quando c'è un valore iniziale:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Accesso statico con `::`

Metodi e campi statici usano `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Le importazioni statiche predefinite rendono disponibili senza `::` i membri di alcune classi (per esempio `println("Hello")` da `onion.IO`). L'insieme è volutamente ristretto: solo funzioni pure, più `onion.IO` come unica eccezione per la console. Così una riga con effetti si riconosce: `Files::readText`, `Http::get`, `DateTime::now` e `System::exit` vanno scritti con il nome della classe, oppure importati in modo esplicito con `import { onion.Files::* }` (un'intera classe) o `import { java.lang.System::exit }` (un solo membro). L'elenco si trova in `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Conversioni di tipo con `as`

Le conversioni usano l'operatore `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Pattern matching con `match`

Pattern matching nello stile di uno switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## Che cosa cambia rispetto a Java?

| Funzionalità | Java | Onion |
|---------|------|-------|
| Dichiarazione di campi | `Type field` | `val/var field: Type` |
| Dichiarazione di variabili | `Type variable` | `val/var variable[: Type] = value` |
| Accesso statico | `Class.method()` | `Class::method()` |
| Conversione di tipo | `(Type) value` | `value as Type` |
| Sintassi delle lambda | `(x) -> x + 1` | `x -> x + 1` |
| Pattern matching | `switch` (Java 14+) | `match` |
| Aggiunta a una lista | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Limiti attuali

1. **Robustezza** - Il compilatore garantisce di non andare in crash e di non compilare in modo errato con un fuzzer a mutazioni, una raccolta di casi che lo facevano fallire e test di correttezza del codice generato; se trovi comunque un crash o una compilazione errata, segnala un esempio minimo
2. **Generici con cancellazione** - Nessuna informazione sui tipi durante l'esecuzione; gli argomenti di tipo sono invarianti (niente varianza né wildcard)
3. **Ottimizzazione delle chiamate in coda** - Copre la ricorsione diretta e quella mutua, non lo stile a continuazioni in generale
4. **Diagnostica** - Alcuni errori vengono segnalati più tardi del dovuto

Gli esempi nella cartella `run/` sono verificati: si compilano e girano correttamente.

<!-- en: 09b2a7b422 -->
## Passi successivi

- [Sintassi di base](basic-syntax.md) - Impara i fondamenti
- [Classi e oggetti](classes-and-objects.md) - Programmazione orientata agli oggetti
- [Interoperabilità con Java](java-interop.md) - Lavorare con le librerie Java
