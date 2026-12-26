<!-- en: 91544410c9 -->
# Flusso di controllo

Onion offre vari costrutti per condizioni, cicli e pattern matching.

<!-- en: f00e805083 -->
## Istruzioni condizionali

<!-- en: 4fad95e061 -->
### Il flusso di controllo come espressione

Le forme di controllo sono espressioni. Un blocco vale la sua ultima espressione, e `return`/`throw`/`break`/`continue` hanno il tipo minimo (non producono mai un valore). I cicli valgono `void`.

```onion
val label: String = if age >= 18 { "Adult" } else { "Minor" }

val word: String = {
  val base = "a"
  base + "!"
}
```

<!-- en: 4f3f76b076 -->
### If-Else

Esecuzione condizionale di base:

```onion
val age: Int = 18

if age >= 18 {
  println("Adult")
} else {
  println("Minor")
}
```

<!-- en: 6ebcea8014 -->
### If-Else If-Else

Più condizioni:

```onion
val score: Int = 85

if score >= 90 {
  println("Grade: A")
} else if score >= 80 {
  println("Grade: B")
} else if score >= 70 {
  println("Grade: C")
} else if score >= 60 {
  println("Grade: D")
} else {
  println("Grade: F")
}
```

<!-- en: f8ea4708df -->
### Assegnazione nelle condizioni

Puoi assegnare e verificare in una sola espressione:

```onion
import {
  java.io.BufferedReader;
  java.io.InputStreamReader;
}

val reader: BufferedReader = new BufferedReader(
  new InputStreamReader(System::in)
)

var line: String? = null
while (line = reader.readLine()) != null {
  println("Read: " + line)
}
```

<!-- en: 98a40227ba -->
## Cicli

<!-- en: 5247c5dcb1 -->
### Ciclo while

Esegue finché una condizione è vera:

```onion
var count: Int = 0
while count < 5 {
  println("Count: " + count)
  count = count + 1
}
```

Output:
```
Count: 0
Count: 1
Count: 2
Count: 3
Count: 4
```

<!-- en: 72fb5a5fe9 -->
### Ciclo for

Il tradizionale ciclo for in stile C:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  println(i)
}
```

Sintassi: `for init; condition; update { body }`

<!-- en: d4e41addba -->
### Ciclo do-while

Esegue il corpo almeno una volta e controlla la condizione dopo. `continue` salta al controllo, `break` esce:

```onion
var i = 0
do {
  i = i + 1
} while i < 3
```

<!-- en: aa9b70dd48 -->
### Ciclo foreach

Percorre una lista, un array, i caratteri di una String o qualsiasi cosa abbia un `iterator()`:

```onion
val fruits = ["apple", "banana", "cherry"]

foreach fruit: String in fruits {
  println("Fruit: " + fruit)
}
```

Con le collezioni:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "First"
list << "Second"
list << "Third"

foreach item: Object in list {
  println((item as String))
}
```

Gli intervalli si percorrono senza costruire un array (`a..b` comprende la fine, `a..<b` la esclude) e le mappe si scompongono in coppie chiave/valore:

```onion
foreach i: Int in 0..<5 { println("" + i) }     // 0 1 2 3 4

val ages = ["alice": 30, "bob": 25]
foreach (name, age) in ages {
  println(name + " is " + age)
}
```

Anche le date, i `Long` e i caratteri hanno intervalli, e `in` chiede se un valore vi rientra:

```onion
val from = java.time.LocalDate::of(2026, 1, 30)
foreach day in from..from.plusDays(2) { println(day) }   // 2026-01-30, 2026-01-31, 2026-02-01
foreach c in 'a'..'e' { print(c) }                       // abcde
println(0.5 in 0.0..<1.0)                                // true
```

Anche altri elementi si scompongono, quando sono record, voci, liste o array:

```onion
record Point(x: Int, y: Int, z: Int)
foreach (x, y, z) in [new Point(1, 2, 3)] { println(x + y + z) }   // 6
foreach (key, value) in ["a=1", "b=2"].map { s -> s.split("=") } { println(key) }
```

<!-- en: 7de67cf867 -->
## Pattern matching

<!-- en: 788164a69b -->
### Match

Pattern matching nello stile di uno switch, con più valori per caso:

```onion
val day: Int = 3

day match {
  case 1 =>
    println("Monday")
  case 2 =>
    println("Tuesday")
  case 3 =>
    println("Wednesday")
  case 4 =>
    println("Thursday")
  case 5 =>
    println("Friday")
  case 6 | 7 =>
    println("Weekend")
  case _ =>
    println("Invalid day")
}
```

`match` può anche produrre un valore:

```onion
val grade: String = score match {
  case 90..100 =>
    "A"
  case 80..<90 =>
    "B"
  case _ =>
    "F"
}
```

<!-- en: 3c7bb213c3 -->
### Intervalli

`case 90..100 =>` prende ogni valore tra i due estremi, compresi entrambi. `80..<90` esclude la fine.

```onion
def kind(c: Char): String = c match {
  case 'a'..'z' | 'A'..'Z' => "letter"
  case '0'..'9' => "digit"
  case _ => "other"
}

def level(load: Double): String = load match {
  case 0.0..<0.5 => "low"
  case 0.5..<0.9 => "busy"
  case _ => "full"
}
```

- Gli estremi si confrontano come fanno `<=` e `<`, quindi vanno bene anche una `String` o una `LocalDate`: `case start..end =>`.
- Un `null` non appartiene a nessun intervallo.
- Gli intervalli non coprono mai un tipo per intero, quindi un `match` usato come valore ha comunque bisogno di `case _ =>`.

<!-- en: 9b7f23766e -->
### Valori che possono essere null

`case null =>` prende il null di un `T?`. Gli altri casi devono coprire il resto, come per un `T`:

```onion
def label(n: Int?): String = n match {
  case null => "none"
  case 0 => "zero"
  case k => "#{k + 1}"      // k is an Int here, not an Int?
}

def show(p: Pair[Int, String]?): String = p match {
  case null => "none"
  case Pair(id, name) => "#{id}: #{name.trim()}"
}
```

Senza `case null =>` né `case _ =>`, un `match` su un `T?` è E0070.

<!-- en: 2ed8f76c66 -->
### Più valori per caso

Raggruppa più valori in un solo caso:

```onion
val num: Int = (Math::random() * 10) as Int

num match {
  case 0 | 1 | 2 | 3 =>
    println("Low")
  case 4 | 5 | 6 =>
    println("Medium")
  case 7 | 8 | 9 =>
    println("High")
  case _ =>
    println("Other")
}
```

<!-- en: 0189587d1d -->
### Match con espressioni

```onion
val score: Int = 85
var grade: String? = null

score match {
  case 90..100 =>
    grade = "A"
  case 80..<90 =>
    grade = "B"
  case 70..<80 =>
    grade = "C"
  case _ =>
    grade = "F"
}

println("Grade: " + grade)
```

<!-- en: d85e2e5ab3 -->
### Pattern di tipo, scomposizione e guardie

`match` riconosce anche i tipi e la struttura dei record. Un pattern di tipo lega un nuovo nome, con il tipo ristretto, nel proprio ramo:

```onion
o match {
  case s: String => println("string of length " + s.length())
  case i: Integer => println("int " + i)
  case _ => println("something else")
}
```

I record si scompongono per posizione (`_` ignora un componente), e `if` aggiunge una guardia a qualsiasi pattern:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

val shape: Shape = new Circle(12)
shape match {
  case Circle(r) if r > 10 => println("big circle")
  case Circle(r) => println("circle " + r)
  case Rect(w, _) => println("rect of width " + w)
}
```

I pattern si annidano, compresi quelli di tipo, quindi un componente si può restringere sul posto e usare con il tipo ristretto:

```onion
sealed interface E {}
record Num(v: Int) conforms E
record Add(l: E, r: E) conforms E
record Wrap(x: Object)

e match {
  case Add(l, n: Num) => println("added " + n.v())  // n is a Num here
  case Add(l, r) => println("added something else")
  case n: Num => println("just " + n.v())
}

// Works for a component whose declared type is not a record, which a
// nested constructor pattern cannot express:
w match {
  case Wrap(s: String) => println(s.toUpperCase())
  case Wrap(o) => println("not a string")
}
```

Un componente può essere anche un valore, confrontato con `==`: un letterale, `null`, `Color::RED` o un'espressione come `limit + 1`:

```onion
sealed interface Expr {}
record Lit(n: Int) conforms Expr
record Bin(op: String, l: Expr, r: Expr) conforms Expr

def eval(e: Expr): Int = e match {
  case Lit(n) => n
  case Bin("+", l, r) => eval(l) + eval(r)
  case Bin("*", l, r) => eval(l) * eval(r)
  case Bin(op, _, _) => throw new Exception("unknown operator: " + op)
}
```

- Un caso del genere non copre il suo record: senza l'ultimo `case`, questo `match` è E0042.
- Più casi insieme possono coprire un record: `F(true, _)`, `F(false, true)` e `F(false, false)` non hanno bisogno di `case _`.
- Un nome da solo crea sempre un legame, quindi scrivi una costante con la sua classe: `Color::RED`.

Quando il tipo del valore è un'interfaccia `sealed`, il compilatore controlla che i casi siano esaustivi (E0042) ed elenca i sottotipi non coperti; `case _` non serve più quando tutti i casi sono gestiti.

<!-- en: 472410891e -->
### Riconoscere tipi Java annidati

Un pattern di tipo può nominare una classe Java annidata con i punti, come nel codice Java: `Result.Ok`, `onion.Result.Ok`, `Map.Entry`. È così che si riconoscono caso per caso i tipi somma della libreria standard: `onion.Result` (`Ok`/`Err`), `onion.Outcome` (`Ok`/`Bad`) e `onion.Option` (`Some`/`None`):

```onion
def describe(r: Result[Int, String]): String = r match {
  case o: Result.Ok => "ok " + (o.value() + 1)    // o: Result.Ok[Int, String]
  case e: Result.Err => "failed: " + e.error()
}
```

Il legame recupera gli argomenti di tipo del valore esaminato, come per un `enum` di Onion, quindi `o.value()` è un `Int` ed `e.error()` una `String`. Le tre interfacce sono interfacce Java `sealed`, e il controllo di esaustività legge anche l'elenco `permits` di una classe Java: se qui sopra togli `Result.Err`, il match è E0042; con entrambi i casi non serve `case _`. Lo stesso vale per una gerarchia sealed in un tuo jar.

Una classe annidata si può anche importare con il nome puntato, con o senza alias, e poi usare con il nome semplice:

```onion
import {
  onion.Result.Ok
  onion.Result.Err as Failed
}
```

Un nome puntato si legge come in Java: vince il prefisso più lungo che nomina una classe di primo livello, e il resto sono classi membro al suo interno. Quindi `a.b.C.D` è `D` dentro la classe `a.b.C`, prima di essere `C.D` dentro la classe `a.b`. Un membro sconosciuto (`Result.Okk`) è E0003, con un suggerimento preso dai membri della classe esterna (`did you mean: Result.Ok`).

La scomposizione accetta qualsiasi record, anche di una libreria compilata, scritto con il nome puntato: `case Result.Ok(v) => v`.

<!-- en: 93dbef94cc -->
### Pattern con espressioni regolari

Il letterale di un'espressione regolare è un pattern a tutti gli effetti: `case re"..." (g1, g2)` confronta una `String` con un'espressione **ancorata** (deve corrispondere l'intera stringa) e lega i gruppi catturati a variabili locali `String`. Le guardie possono usare quei gruppi:

```onion
request match {
  case re"GET (\S+) HTTP/(\S+)" (path, ver) => handleGet(path, ver)
  case re"POST (\S+)" (path) => handlePost(path)
  case re"(\d+)-(\d+)" (lo, hi) if Integer::parseInt(lo) < 20 => low(lo, hi)
  case re"PING" => pong()   // exact-match test
  case _ => bad()
}
```

Poiché il pattern è un letterale, viene verificato in compilazione: un'espressione malformata è E0059, e un numero di nomi diverso da quello dei gruppi è E0060. Il testo è grezzo: `\d` non ha bisogno di doppio escape.

<!-- en: 2a48c18871 -->
## Notazione do (composizione monadica)

La notazione do offre una sintassi pulita per concatenare operazioni su tipi monadici come `Option`, `Result` e `Future`. Viene tradotta in chiamate a `flatMap`/`map`.

<!-- en: 64e9a022f0 -->
### Sintassi di base

```onion
do[MonadType] {
  x <- expr1   // Bind: extract value from monad
  y <- expr2   // Chain multiple bindings
  yield result   // Return: wrap result in monad
}
```

<!-- en: ee371df477 -->
### Con Option

Concatena operazioni che possono fallire:

```onion
def findUser(id: Int): Option[User] { /* ... */ }
def getEmail(user: User): Option[String] { /* ... */ }

val email: Option[String] = do[Option] {
  user <- findUser(42)
  email <- getEmail(user)
  yield email
}

// Equivalent to:
// findUser(42).flatMap((user) -> getEmail(user).map((email) -> email))
```

<!-- en: 4a4c792ba2 -->
### Con Result

Gestisci gli errori con eleganza:

```onion
def parseNumber(s: String): Result[Int, String] { /* ... */ }
def divide(a: Int, b: Int): Result[Int, String] { /* ... */ }

val result: Result[Int, String] = do[Result] {
  x <- parseNumber("10")
  y <- parseNumber("2")
  z <- divide(x, y)
  yield z
}
```

<!-- en: 247211eded -->
### Con Future

Componi operazioni asincrone:

```onion
def fetchUser(id: Int): Future[User] { /* ... */ }
def fetchPosts(user: User): Future[List[String]] { /* ... */ }

val posts: Future[List[String]] = do[Future] {
  user <- fetchUser(42)
  posts <- fetchPosts(user)
  yield posts
}
```

<!-- en: d55f381280 -->
### Con List (comprehension)

`do[List]` percorre ogni combinazione dei suoi legami, cioè è una list comprehension:

```onion
val pairs = do[List] {
  x <- [1, 2]
  y <- ["a", "b"]
  yield x + y
}
// [1a, 1b, 2a, 2b]
```

<!-- en: f6d7b5825a -->
### Valori intermedi ed effetti collaterali

Un blocco do contiene solo legami `x <- expr` e uno `yield` finale. Non ha `val`/`var` né istruzioni isolate.

- Per dare un nome a un valore intermedio, legalo: `doubled <- Option::some(x * 2)`.
- In `do[Result]`, `y <- Result::ok(e)` (o `Result::successful(e)`) equivale a `val y = e`; il tipo d'errore del blocco viene allora dagli altri legami. Vale solo per `onion.Result`, non per una tua classe chiamata `Result`.
- Per eseguire un effetto collaterale, mettilo nel blocco `yield`, prima del risultato.

```onion
def parseNumber(s: String): Option[Int] = Option::some(JInteger::parseInt(s))
def validateRange(n: Int): Option[Int] = if n < 100 { Option::some(n) } else { Option::none() }

val result: Option[Int] = do[Option] {
  x <- parseNumber("21")
  doubled <- Option::some(x * 2)   // an intermediate value
  y <- validateRange(doubled)
  yield {
    println("Valid: " + y)         // a side effect
    y
  }
}
println(result.get())
```

Output:
```
Valid: 42
42
```

<!-- en: a22c073db5 -->
### Interruzione al primo errore

Se un passo fallisce, l'intero blocco do si interrompe:

```onion
val result: Option[Int] = do[Option] {
  x <- Option::some(10)    // Success
  y <- Option::none()      // Fails here - short circuits
  z <- Option::some(30)    // Never executed
  yield x + y + z
}
// result is Option::none()
```

<!-- en: 589f10c26d -->
## Break e continue

<!-- en: 27e7f3b3b4 -->
### Istruzione break

Esci da un ciclo in anticipo:

```onion
var i: Int = 0
while true {
  if i >= 5 {
    break
  }
  println(i)
  i = i + 1
}
```

<!-- en: 80fb453194 -->
### Istruzione continue

Passa all'iterazione successiva:

```onion
for var i: Int = 0; i < 10; i = i + 1 {
  if i % 2 == 0 {
    continue  // Skip even numbers
  }
  println(i)  // Print odd numbers only
}
```

Output: `1 3 5 7 9`

<!-- en: 1837eea4d8 -->
### Break e continue con etichetta

Un ciclo può avere un'etichetta: `name: while ...`, `name: for ...`, `name: foreach ...` o `name: do { ... } while ...`. `break name` / `continue name` (l'etichetta deve stare sulla stessa riga di `break`/`continue`) agisce su quel ciclo esterno invece che sul più interno. È l'unico modo per uscire da un ciclo esterno, o continuarlo, da dentro uno annidato. Un'etichetta che non appartiene a nessun ciclo che lo contiene è `[E0058]`.

`break name` esce del tutto dal ciclo con l'etichetta:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if i == 1 && j == 1 {
      break outer
    }
    println(i + "," + j)
  }
}
```

Output:
```
0,0
0,1
0,2
1,0
```

`continue name` salta il resto di entrambi i corpi e va direttamente all'iterazione successiva del ciclo con l'etichetta:

```onion
outer: for var i: Int = 0; i < 3; i = i + 1 {
  for var j: Int = 0; j < 3; j = j + 1 {
    if j == 1 {
      continue outer
    }
    println(i + "," + j)
  }
}
```

Output:
```
0,0
1,0
2,0
```

Un `break`/`continue` con etichetta esce correttamente anche dai blocchi `synchronized` e `try` (compreso try-with-resources) che stanno in mezzo: i monitor vengono rilasciati e le risorse chiuse esattamente come in un'uscita normale.

<!-- en: f1798268cb -->
## Gestione delle eccezioni

<!-- en: db5b2636c7 -->
### Try-catch

Gestisci le eccezioni con blocchi try-catch:

```onion
import { java.lang.NumberFormatException; }

val input: String = "not a number"

try {
  val number: Int = JInteger::parseInt(input)
  println("Parsed: " + number)
} catch e: NumberFormatException {
  println("Invalid number: " + e.getMessage())
}
```

<!-- en: 26deef558d -->
### Più blocchi catch

```onion
import {
  java.io.FileReader;
  java.io.FileNotFoundException;
  java.io.IOException;
}

try {
  val reader: FileReader = new FileReader("file.txt")
  // Use reader...
} catch e: FileNotFoundException {
  println("File not found: " + e.getMessage())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}
```

<!-- en: 60df600088 -->
### Catch multiplo

Un solo gestore per più tipi di eccezione:

```onion
try {
  risky()
} catch e: IllegalArgumentException | IllegalStateException {
  println("bad state or argument: " + e.getMessage())
} catch e: Exception {
  println("anything else")
}
```

<!-- en: 82485388b8 -->
### Try-with-resources

Le risorse dichiarate tra parentesi dopo `try` si chiudono da sole all'uscita dal blocco, normale o per eccezione. Se sono più d'una si chiudono in ordine inverso di dichiarazione; `catch`/`finally` si combinano come al solito:

```onion
import { java.io.* }

try (val reader = new BufferedReader(new FileReader("file.txt"))) {
  println(reader.readLine())
} catch e: IOException {
  println("IO error: " + e.getMessage())
}

try (val a = openA(); val b = openB()) {
  // b closes first, then a
}
```

Il tipo della risorsa deve avere un metodo `close(): void` (`AutoCloseable` / `Closeable` di Java funzionano direttamente).

<!-- en: d81e833c93 -->
### Accedere alle informazioni di un'eccezione

```onion
try {
  val result: Int = 10 / 0
} catch e: ArithmeticException {
  println("Error: " + e.getMessage())
  println("Type: " + e.getClass().getName())
}
```

<!-- en: aae7097a88 -->
## Buone pratiche per il flusso di controllo

<!-- en: 9d3767a844 -->
### Uscita anticipata

Usa uscite anticipate per ridurre l'annidamento:

```onion
def processData(data: String): Int {
  if data == null {
    return 0
  }

  if data.length() == 0 {
    return 0
  }

  // Process data...
  return data.length()
}
```

<!-- en: 26721a7557 -->
### Clausole di guardia

Verifica subito le precondizioni:

```onion
def divide(a: Int, b: Int): Int {
  if b == 0 {
    println("Error: Division by zero")
    return 0
  }

  return a / b
}
```

<!-- en: ebc8d9eadc -->
### Evita l'annidamento profondo

Preferisci codice piatto a condizioni molto annidate:

```onion
// Bad: Deep nesting
if condition1 {
  if condition2 {
    if condition3 {
      // Code here
    }
  }
}

// Good: Early returns or guard clauses
if !condition1 { return }
if !condition2 { return }
if !condition3 { return }
// Code here
```

<!-- en: cd577e93da -->
## Passi successivi

- [Funzioni](functions.md) - Definizioni di funzioni e lambda
- [Classi e oggetti](classes-and-objects.md) - La programmazione a oggetti in Onion
- [Esempi](../examples/basic.md) - Il flusso di controllo in azione
