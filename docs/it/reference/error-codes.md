<!-- en: 00bf233eb5 -->
# Codici di errore del compilatore Onion

Onion segnala gli errori di compilazione con codici stabili. Questa pagina spiega i codici più comuni e suggerisce come correggerli.

<!-- en: 5524f9afb0 -->
## Errori interni

<!-- en: 3314a98f47 -->
### `I0000` — Errore interno del compilatore

Un'eccezione imprevista è uscita da una fase del compilatore. È un bug del compilatore, non del tuo programma. Riduci il sorgente a un esempio minimo che lo riproduca e apri una segnalazione.

<!-- en: c0a3d9009b -->
## Errori di tipo

<!-- en: 2ad12e0615 -->
### `E0000` — Tipo incompatibile

È stato usato un valore di un tipo dove era atteso un tipo diverso.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Correzione: converti il valore in modo esplicito, per esempio con `Integer::parseInt(s)`. Un valore che ammette null (`T?`) usato dove è atteso `T` è [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001` — Tipo di operando incompatibile

Un operatore è stato applicato a un tipo che non lo supporta.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066` — Tipo generico grezzo non ammesso

Un tipo generico è stato usato senza argomenti di tipo. Onion vieta i tipi generici grezzi: scrivi esplicitamente gli argomenti di tipo.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067` — Manca il return

Un metodo che restituisce un valore ha un corpo a blocco che può terminare senza restituirlo. Restituisci un valore su ogni percorso, oppure usa un corpo a espressione.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Correzioni:
- Aggiungi un `return` esplicito: `{ return 5 + 10 }`.
- Usa un corpo a espressione: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027` — Il tipo non ammette boxing

Un'espressione di tipo `void` (il risultato di chiamare un metodo `void`) è stata usata dove serve un valore, per esempio come operando di una concatenazione di stringhe. `void` non ha una forma boxed, quindi non c'è nulla da convertire.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Correzione: non usare come valore il risultato di una chiamata `void`; scrivila come istruzione a sé.

<!-- en: 80a2a545f6 -->
### `E0028` — Serve un lvalue

Il lato sinistro di un'assegnazione non è una posizione assegnabile (una variabile locale, un campo o un elemento di array): per esempio è il risultato di una chiamata o un letterale.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Correzione: assegna a una variabile, a un campo o a un elemento di array.

<!-- en: 2b86ccbae6 -->
### `E0036` — Impossibile assegnare a un val

Un nome dichiarato con `val` è stato riassegnato (o incrementato o decrementato) dopo la sua assegnazione iniziale. Può essere una variabile locale, o un campo di istanza scritto da fuori del suo costruttore.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Correzione: dichiaralo `var` se deve cambiare, oppure assegna un campo `val` di istanza una sola volta, dentro il costruttore.

<!-- en: a9e08f9a7c -->
### `E0030` — Il tipo non è generico

Sono stati dati argomenti di tipo a un tipo che non ne accetta.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Correzione: togli gli argomenti di tipo (`String`, non `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031` — Numero di argomenti di tipo errato

Un tipo generico è stato applicato con un numero sbagliato di argomenti di tipo.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

Viene segnalato anche quando l'errore sta dentro un'annotazione di tipo che ammette null, per esempio `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032` — L'argomento di tipo deve essere un tipo riferimento

`void` non può essere un argomento di tipo. La sintassi attuale non permette di scriverlo: `new Box[void]()` e `type T = void` sono errori di sintassi, quindi non dovresti vedere questo codice.

<!-- en: ca4fbcf9fb -->
### `E0033` — Il metodo non è generico

In una chiamata sono stati dati argomenti di tipo a un metodo che non ne accetta.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Correzione: togli gli argomenti di tipo dalla chiamata (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034` — Numero di argomenti di tipo del metodo errato

La chiamata di un metodo generico ha fornito un numero sbagliato di argomenti di tipo espliciti.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035` — Collisione tra firme JVM cancellate

Due overload hanno tipi di parametro diversi in Onion, ma uguali nella JVM. I generici vengono cancellati, quindi lì `List[String]` e `List[Integer]` sono lo stesso tipo.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Correzione: dai a un overload un altro numero di parametri o un'altra classe, oppure uniscili in un solo metodo.

<!-- en: 9e66fdcb0d -->
## Errori di risoluzione

<!-- en: 0631ffd10c -->
### `E0002` — Variabile non trovata

Una variabile locale a cui si fa riferimento non esiste nell'ambito. Quando è possibile, il compilatore suggerisce nomi simili.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003` — Classe non trovata

Non è stato possibile risolvere un nome di tipo. Controlla l'ortografia e gli import.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Un blocco `extension` dichiara i suoi parametri di tipo dopo la parola chiave. Un argomento di tipo che non è dichiarato lì viene risolto come un normale riferimento a un tipo:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

La diagnostica aggiunge un suggerimento con entrambe le forme: `extension[T] List[T] { ... }` per ogni `List`, ed `extension List[Int] { ... }` per una singola istanziazione concreta.

<!-- en: 5a05a09e39 -->
### `E0004` — Campo non trovato

Sul tipo di destinazione non esiste un campo con quel nome. Controlla l'ortografia e la visibilità del campo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005` — Metodo non trovato

Nessun metodo corrisponde alla chiamata. Se il nome esiste con altri tipi di argomento, il messaggio elenca le firme disponibili. Se un metodo raggiungibile dalla chiamata ha un nome simile, il messaggio lo suggerisce.

Quando può trattarsi di una sola firma, un suggerimento dice quale argomento ha il tipo sbagliato, quale manca o che sono troppi. `E0021` fa lo stesso per un costruttore.

<!-- en: 08969cb260 -->
### `E0006` — Metodo ambiguo

Due overload sono ugualmente applicabili alla chiamata e nessuno è più specifico dell'altro. Spesso succede perché il tipo statico di un argomento (per esempio `null`, o un supertipo comune) va bene per più tipi di parametro senza relazione tra loro.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Correzione: fissa l'overload con un cast dell'argomento (`foo(null as A)`), oppure rinomina o unisci uno degli overload in modo che resti un solo candidato.

<!-- en: f878bac269 -->
### `E0011` — Definizione duplicata di variabile globale

Due dichiarazioni `var`/`val` di primo livello hanno lo stesso nome, con o senza un modificatore come `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012` — Definizione duplicata di funzione

Due funzioni `def` di primo livello hanno lo stesso nome e gli stessi tipi di parametro. L'overloading con tipi di parametro diversi resta ammesso.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013` — Metodo non accessibile

Un metodo, un costruttore o un metodo statico `private` (o comunque non abbastanza visibile) viene chiamato da fuori della classe che può vederlo.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Un metodo `internal` si può chiamare solo nel suo modulo, e un metodo Java senza modificatore di accesso solo dal modulo che ha il nome del suo pacchetto. Da qualsiasi altro posto entrambi sono E0013.

<!-- en: 63f2415443 -->
### `E0014` — Campo non accessibile

Un campo non pubblico viene letto o scritto da fuori della classe che lo dichiara.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015` — Classe non accessibile

Si seleziona un membro su un valore il cui tipo statico è una classe `internal` dichiarata in un altro modulo. L'accessibilità vale per modulo: una classe `internal` è visibile solo nel modulo (il prefisso con i punti prima del nome della classe) che la dichiara.

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Anche nominare una classe del genere è E0015 (`new Hidden()`, `val h: Hidden`), e lo è anche nominare da un altro pacchetto una classe Java che non è pubblica.

Lo stesso codice segnala un tipo annidato di una sezione `private:` nominato fuori dal tipo più esterno che lo racchiude:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016` — Ereditarietà ciclica

La catena di supertipi di una classe o di un'interfaccia (`extends`/`conforms`) torna su se stessa, direttamente o attraverso un tipo intermedio.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Correzione: spezza il ciclo; uno dei due non deve estendere l'altro.

<!-- en: ac45a89506 -->
### `E0018` — Ereditarietà non ammessa

Una classe o un'interfaccia indica con `extends`/`conforms` un supertipo che non può usare: il supertipo è `final`, oppure nella posizione di un'interfaccia c'è una classe (o viceversa), oppure il supertipo è `sealed` ed è stato compilato altrove. Neanche una lambda può implementare un'interfaccia sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Correzione: estendi una classe non `final`, oppure usa `conforms` solo con le interfacce ed `extends` solo con una classe.

<!-- en: c3265b83e1 -->
### `E0019` — Chiamata di metodo non ammessa

Un metodo `static` è stato chiamato attraverso un'istanza (`obj.m(...)` o `obj?.m(...)`) invece che attraverso la classe.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Correzione: chiamalo attraverso la classe, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071` — Chiamata statica su un'istanza

È stato usato `s::m()` dove `s` è una variabile locale, non un tipo: l'abitudine di Java e Kotlin di usare `::` su un'istanza. Invece del generico «tipo non trovato», il compilatore indica la correzione.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Correzione: usa `.` per una chiamata di istanza (`s.length()`); `::` serve solo per i membri statici di un tipo. Un tipo reale con lo stesso nome di una variabile locale viene ancora risolto correttamente: l'errore scatta solo quando `::` è applicato a una variabile.

<!-- en: d28529afef -->
### `E0091` — Classe usata come valore

È stato usato il nome di una classe dove è atteso un valore, di solito prima di un `.`. È l'opposto di `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Correzione: usa `::` per un membro statico (`System::currentTimeMillis()`). `.` serve per i membri di un'istanza.

<!-- en: 910411e56c -->
### `E0092` — Impossibile istanziare un tipo primitivo

`new` è stato applicato a un tipo primitivo (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Correzione: scrivi il letterale (`val d = 1.5`). Il boxing è automatico dove serve un oggetto. Le classi wrapper sono `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` e `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020` — Impossibile restituire il valore

In un metodo il cui tipo di ritorno dichiarato non è `void` compare un semplice `return;`, oppure un `return` dà un'espressione di tipo `void` dove era atteso un valore.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Correzione: restituisci un valore del tipo dichiarato (`return 0`), oppure cambia in `void` il tipo di ritorno del metodo.

<!-- en: 945c18c891 -->
### `E0021` — Costruttore non trovato

Nessun costruttore corrisponde agli argomenti. Il compilatore elenca i costruttori disponibili.

<!-- en: 8cd040d089 -->
### `E0022` — Costruttore ambiguo

Due overload del costruttore sono ugualmente applicabili a una chiamata con `new`. Spesso succede perché il tipo statico di un argomento (per esempio `null`) va bene per più tipi di parametro senza relazione tra loro.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Correzione: fissa l'overload con un cast dell'argomento (`new C(null as String)`), oppure cambia o unisci uno dei costruttori in modo che resti un solo candidato.

<!-- en: a77751308b -->
### `E0023` — Serve un'interfaccia

Una posizione che richiede un tipo interfaccia (il tipo dichiarato di un campo delegato con `forward`, o il tipo di destinazione di un letterale di chiusura `{ ... }`) ha ricevuto un tipo che non è un'interfaccia, per esempio una classe.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Correzione: dichiara il campo o la destinazione con un tipo interfaccia, oppure togli `forward` se la delega in realtà non serve.

<!-- en: 6e193d5afd -->
### `E0037` — Metodo astratto non implementato

Una classe non fornisce l'implementazione di un metodo astratto dichiarato da un'interfaccia a cui è conforme con `conforms` (o da una classe astratta che estende con `extends`), e la classe stessa non è dichiarata `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Correzione: implementa i metodi mancanti, oppure dichiara la classe `abstract`.

<!-- en: 17173b592d -->
### `E0038` — Impossibile istanziare una classe astratta

Un'espressione `new` indica una classe dichiarata `abstract`, che abbia o no metodi astratti propri.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Correzione: istanzia invece una sottoclasse concreta.

<!-- en: 6ffe46f5a9 -->
### `E0039` — Impossibile ridefinire un metodo final

Un metodo contrassegnato con `override` ridefinisce un metodo che la superclasse ha dichiarato `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Correzione: togli `override`, oppure togli `final` dal metodo della superclasse se volevi davvero ridefinirlo.

<!-- en: 2cc5877bd4 -->
### `E0068` — Metodo da ridefinire non trovato

Un metodo contrassegnato con `override` in realtà non ridefinisce nulla: nessuna classe base o interfaccia nella sua catena di supertipi dichiara un metodo con quel nome (e quella firma).

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Correzione: correggi il nome o la firma perché corrisponda al metodo da ridefinire, oppure togli `override` se è un metodo nuovo.

<!-- en: 739ae71fad -->
### `E0072` — Metodo astratto con un corpo

Un metodo dichiarato esplicitamente `abstract` ha anche un corpo. `abstract` e un corpo si contraddicono, quindi il compilatore lo rifiuta invece di scartare il corpo in silenzio.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Correzione: togli `abstract` per tenere il corpo (un metodo concreto), oppure togli il corpo per lasciarlo astratto. Il metodo default di un'interfaccia (un corpo senza la parola chiave `abstract`) non è interessato.

<!-- en: 125af1186a -->
### `E0040` — Impossibile chiamare un metodo su un tipo primitivo

L'espressione su cui si chiama il metodo è di tipo `void`: di solito si è concatenata una chiamata al risultato di un'altra che non restituisce nulla.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Correzione: separa le due chiamate in istruzioni distinte.

<!-- en: 100a2c6d31 -->
### `E0041` — Destinazione della chiamata non valida

Una chiamata di metodo (o un'indicizzazione `[...]`) è rivolta a un'espressione il cui tipo non può essere un ricevente: per esempio un valore di tipo classe che ammette null (`T?`) non ancora estratto, o un tipo jolly senza un limite superiore concreto.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Correzione: escludi prima `null` (`if b != null { ... }`, `b ?: default`, oppure `b?.method()`/`b?[...]`), così il ricevente ha un tipo certo che non ammette null.

<!-- en: 87d02d73c4 -->
### `E0061` — Tipo di componente di record non supportato da `from re"..."` o da una clausola `shape`

Una clausola che legge un testo in un record ha incontrato un tipo di componente che non sa leggere.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Clausola | Tipi di componente che legge |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; un enum; un valore `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; e `T?` di ciascuno di questi |
| `shape name = json`, `yaml`, `toml` | gli stessi; un record con una propria shape di questo tipo; `List[T]` e `Map[String, T]` di questi; e `T?` di ciascuno di questi |

Un componente `T?` assente è `null`. Questi sono E0061 in ogni clausola: una `Map` con altre chiavi, un array, `List[List[S]]`, `List[S?]` e un record senza una shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Tutte le shape di un record leggono gli stessi componenti. Quindi un record con una `List[String]` non può avere anche una shape regex. Il messaggio nomina la clausola che è fallita.

Correzione: usa un tipo della tabella, oppure dai al record annidato una propria `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062` — Tipo di componente di record non supportato da `derive!`

`derive!(Json)` e `derive!(Yaml)` leggono e scrivono componenti che sono un solo valore: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, un enum, un valore `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` di ciascuno di questi.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Un componente `T?` legge come `null` una chiave mancante o un `null`, e riscrive `null`. Un valore del tipo sbagliato fa comunque fallire l'intero record:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Correzione: usa un tipo dell'elenco qui sopra. Per liste e record annidati, usa `shape doc = json` invece di `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063` — Marcatore `derive!` sconosciuto

`derive!(...)` nomina un formato che il compilatore non implementa. I marcatori supportati sono `Json` e `Yaml`, da soli o insieme come `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Correzione: usa `derive!(Json)`, `derive!(Yaml)` o `derive!(Json, Yaml)`, oppure togli la clausola.

<!-- en: 473176fc53 -->
### `E0086` — Componente di record duplicato

Due componenti di un record hanno lo stesso nome.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Correzione: rinominane uno.

<!-- en: 2378ff4fa3 -->
### `E0073` — Una Map non si può scorrere direttamente

`foreach` scorre un array o qualcosa con un `iterator()`; una `Map` non è né l'uno né l'altro.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Scorri le voci con la forma destrutturante, oppure scegli una vista:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076` — Formato di shape sconosciuto

Una clausola `shape name = <format>` nomina un formato di documento che il compilatore non conosce. Tirare a indovinare darebbe una shape che in silenzio non legge nulla, quindi è un errore che elenca i formati supportati.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Per un pattern scritto sul posto, usa `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Errori di capacità

Una dichiarazione `tool` traccia un confine con una clausola `requires { ... }`. Il compilatore inferisce gli effetti dell'intero corpo (anche quelli indiretti, attraverso funzioni ordinarie) e li confronta con la dichiarazione.

<!-- en: 506f57cf61 -->
### `E0077` — Il tool ha un effetto non dichiarato

Il corpo ha un effetto che la clausola `requires` non copre. La diagnostica nomina l'effetto mancante, ciò che viene chiamato e il punto della chiamata.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Quando l'effetto viene da una funzione del programma più in profondità, il messaggio mostra le chiamate che vi portano, per esempio `calling app.Report.save -> onion.Files::writeText`.

Correzione: aggiungi la capacità mancante, `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078` — Capacità dichiarata che il corpo non può usare

Una capacità in `requires` non è usata: nulla nel corpo la esercita. Un confine onesto elenca solo ciò che succede davvero.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Correzione: togli la capacità inutilizzata.

<!-- en: 124a0adf71 -->
### `E0079` — Voce di capacità non valida

Una voce di `requires` non è una capacità valida: il nome di un effetto sconosciuto, un argomento dato a un effetto che non ne accetta, oppure un argomento che non è il nome di un parametro del tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Il vocabolario degli effetti è `read write net exec env clock rand console unknown`; solo `read`, `write`, `net` ed `exec` accettano un parametro come argomento.

<!-- en: 9d132cf860 -->
## Errori di sicurezza rispetto a null

<!-- en: 9cbdf1d028 -->
### `E0057` — Il parametro di tipo può essere null

Un semplice parametro di tipo `[T]` si può istanziare con un tipo che ammette null, quindi non è permesso accedere direttamente ai suoi membri senza un controllo su null o un limite che escluda null.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Correzioni:
- Usa `?.` / `?:` / `if x != null`.
- Dichiara un limite che esclude null: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070` — Valore che ammette null usato senza un controllo su null

Un valore di un tipo che ammette null (`T?`) è stato usato dove `null` non è permesso, senza un controllo su null.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Correggilo in uno di questi modi:

- `?.` o `?[` per accedervi in modo sicuro
- `?:` per dare un valore predefinito
- `!!` per asserire che non è null
- prima un controllo: `if x != null { ... }`

Il codice copre questi usi di un valore che ammette null:

| Uso | Esempio |
|---|---|
| accesso a un membro, indicizzazione | `x.length`, `b[i]`, `b[i] = v` |
| un operando | `n + 1`, `-n`, `n++`, `n += 1` |
| una condizione o una guardia di `match` | `if flag { }` con un `Boolean?` |
| la collezione di un `foreach`, l'estremo di un intervallo, la dimensione di un array | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| destrutturazione | `val (a, b) = p` |
| il valore di un `match`, a meno che un pattern accetti tutto | `s match { case "a" => 1 }` |
| `throw`, o una risorsa di `try` | `throw e`, `try (val r = res) { }` |
| assegnare, inizializzare o restituire dove il tipo non ammette null | `val s: String = name` |

Anche `catch e: E?` è E0070. Un'eccezione catturata non è mai null, quindi togli il `?`.

**Una `var` di primo livello:** un controllo su null non basta quando anche una funzione o una lambda assegna la variabile. Dopo il controllo potrebbe tornare `null`:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Copiala prima in un `val` (`val t = s`), e controlla `t`.

<!-- en: 3efb4700d6 -->
### `E0081` — Il parametro del tool non si può leggere dalla riga di comando

La riga di comando di un `tool` deriva dai suoi parametri, quindi ognuno deve potersi leggere da un argomento.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

Anche uno `String[]` è E0081: scrivi `List[String]`. Una lista senza valore predefinito prende tutti gli argomenti rimasti, quindi deve essere l'ultimo parametro obbligatorio. Con un valore predefinito è un'opzione che si può ripetere:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082` — Nome di tool duplicato

Due `tool` hanno lo stesso nome. L'overloading delle funzioni va bene, ma la riga di comando sceglie un tool **solo per nome**, quindi il secondo non si potrebbe mai invocare e `--contract` li elencherebbe entrambi con lo stesso nome, senza modo di distinguerli.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093` — Due parametri rispondono allo stesso flag della riga di comando

Un parametro flag di una CLI automatica `def main` o di un `tool` è accettato sia con il suo nome sia in kebab-case (`makeSample` risponde a `--makeSample` e a `--make-sample`). Quando due parametri flag hanno una grafia in comune, uno dei due non si potrebbe mai impostare, quindi il secondo viene segnalato in compilazione.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Rinominane uno. I parametri posizionali (quelli senza valore predefinito) non hanno un flag e non vengono controllati.

<!-- en: e855469fd9 -->
### `E0094` — Un parametro di `main` ha un tipo che la CLI automatica non sa leggere

Il tipo di un parametro del `main` di primo livello con CLI automatica non è uno scalare supportato (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), né un enum dello stesso modulo, né una `List` di questi. Uno `String[]` è accettato come ultimo parametro.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Usa uno scalare, o una `List[String]` per raccogliere gli argomenti finali (per esempio `def main(cmd: String, files: List[String])`).

Anche un parametro varargs (`files: String...`) è E0094: scrivi `files: String[]`. Un `tool` segnala lo stesso errore come `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Il parametro `String[]` o `List` di `main` è nel posto sbagliato

Uno `String[]` o una `List` senza valore predefinito prende tutti gli argomenti rimasti. Qui un altro parametro ne ha ancora bisogno, oppure uno `String[]` sta accanto a un'opzione.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parametro | Dove può stare |
|---|---|
| `args: String[]` | da solo, o per ultimo dopo i parametri obbligatori |
| `files: List[String]` | ultimo dei parametri obbligatori; può avere opzioni accanto |
| `tags: List[String] = []` | ovunque: è un'opzione che si può ripetere |

L'esempio compila con `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Errori di try/catch

<!-- en: d68ad4965a -->
### `E0083` — Clausola catch irraggiungibile

Una clausola `catch` successiva il cui tipo di eccezione è già un sottotipo di quello di una clausola precedente (o lo stesso) non può mai essere eseguita: se ne occupa prima la clausola precedente.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Riordina in modo che il tipo più specifico venga prima, oppure togli la clausola irraggiungibile. Le alternative di una singola clausola multi-catch (`catch e: A | B`) non vengono controllate tra loro.

<!-- en: d1efabd4d9 -->
## Errori dei metodi di estensione

<!-- en: 33b32a0268 -->
### `E0084` — Metodo di estensione duplicato

Un blocco `extension` ha due metodi con lo stesso nome e gli stessi tipi di parametro.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Correzione: togline o rinominane uno. Metodi con tipi di parametro diversi sono normali overload.

<!-- en: bfa6cf332b -->
### `E0102` — Blocco `extension` duplicato per lo stesso tipo ricevente

Un file ha due blocchi `extension` per esattamente lo stesso tipo ricevente.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Correzione: metti i metodi in un solo blocco. `extension List[Int]` ed `extension List[String]` sono tipi diversi e possono stare fianco a fianco.

<!-- en: e5ecf3c965 -->
### `E0103` — `foreach (a, b)` su elementi che non si possono scomporre

`foreach (a, b) in xs` scorre le voci di una `Map` (o di qualsiasi classe con un proprio `entrySet()`). Su qualsiasi altra cosa scompone ogni elemento, come fa `val (a, b) = p`: un record, una `Map.Entry`, una `List` o un array. Elementi di un altro tipo danno questo errore.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Correzione: dai un nome all'elemento intero.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104` — La ridefinizione cambia un tipo di ritorno primitivo

Un metodo, o il metodo di accesso di un componente di record, ridefinisce un metodo ereditato con un altro tipo di ritorno, e uno dei due tipi è primitivo. Nella JVM questa non è una ridefinizione, quindi una chiamata attraverso il supertipo eseguirebbe il metodo ereditato.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Correzione: usa il tipo ereditato (`area: JInteger`), oppure rinomina il componente o il metodo.

<!-- en: 1c11eaf1bd -->
### `E0105` — Una clausola di contratto con i contratti disattivati

Il programma ha una clausola `requires`, `ensures`, `invariant` o `history` ed è stato compilato con `--contracts off`. Un contratto ignorato in silenzio trarrebbe in inganno, quindi è un errore.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Correzione: compila con `--contracts check` (il valore predefinito), oppure togli la clausola.

<!-- en: fd5bfdefd8 -->
### `E0106` — Un contratto non puro

L'espressione di un contratto chiama qualcosa che fa I/O, scrive in memoria, o per cui l'inferenza degli effetti non può garantire. Un contratto dice che cosa vale; non può cambiare nulla. È ammessa la chiamata a un metodo del programma quando quel metodo è puro.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Correzione: chiama un metodo puro (`xs.size`, `xs.get(0)`), oppure sposta il lavoro fuori dal contratto.

<!-- en: b0cd559f54 -->
### `E0107` — `old(...)` fuori posto

`old(e)` è il valore di `e` all'ingresso di un metodo. Ha questo significato solo in un `ensures` o in una `history`. In un `requires` o in un `invariant` non c'è uno stato precedente da guardare.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Correzione: usa il valore semplice in un `requires`, oppure sposta la condizione in un `ensures`.

Dentro una lambda, `old(...)` è E0107 anche in un `ensures` o in una `history`: il metodo conserva il valore d'ingresso nel proprio frame, che una lambda non può leggere (`result` e i parametri si possono catturare, `old(...)` no). Passa invece il valore come argomento:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108` — Una `history` che non è un preordine

Una `history` mette in relazione due stati di un oggetto. Deve essere riflessiva (`h(a, a)` vale) e transitiva, così controllare una chiamata alla volta equivale a controllare l'intera vita dell'oggetto. `n == old(n) + 1` non è né l'una né l'altra; `n > old(n)` non è riflessiva.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Correzione: usa `x >= old(x)`, `x <= old(x)` o `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109` — Una scrittura che può violare una `history`

`history n >= old(n)` dice che `n` non diminuisce mai. Un metodo che abbassa `n` può violarla. Può farlo anche un metodo che imposta `n` a una costante mentre un altro metodo lo aumenta.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Correzione: togli la scrittura, oppure indebolisci la history.

- Conta anche una scrittura dentro una lambda.
- Una history in una sottoclasse vincola anche i metodi che questa eredita. Ridefinisci un metodo del genere, oppure dichiara la history nella superclasse.
- Quando il compilatore non può stabilire se una scrittura rispetta la history, dà l'avviso `W0024`.
- Una scrittura attraverso un altro oggetto (`o.n = 0`) è `E0110`.

<!-- en: cc05e7944c -->
### `E0110` — Un `invariant` o una `history` su un oggetto modificabile, o un suo campo scritto attraverso un altro oggetto

Una clausola può nominare solo campi di un tipo primitivo, `String`, enum o record. Una `List` o un altro oggetto può cambiare senza che questa classe se ne accorga.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Correzione: nomina un campo di un tipo del genere, oppure chiama un metodo puro che legge l'oggetto.

Un campo nominato da una clausola si può scrivere solo attraverso `this` (`n` o `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Correzione: chiama un metodo dell'altro oggetto, oppure imposta il valore in un costruttore (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111` — Un `invariant` o una `history` su una classe con una superclasse Java

Una superclasse Java può avere metodi che cambiano lo stato, e il compilatore non può né dimostrarli né sorvegliarli. Estendi solo `Object` o una classe Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112` — Una history violata quando il codice viene eseguito

Il risolutore ha trovato uno stato in cui un metodo viola una `history`, ed eseguire il codice compilato da quello stato lo conferma. `n = n + 1` con `history n >= old(n)` la viola per `n = 2147483647`, dove `n + 1` ricomincia da un numero negativo.

Correzione: aggiungi un `invariant` o un `requires` che escluda quello stato, oppure indebolisci la history. Un controesempio che non la viola quando viene eseguito resta l'avviso `W0021`.

<!-- en: f355a3fad5 -->
### `E0113` — Un predicato chiuso falso

Una `static def` o una `def` di primo livello che restituisce `Boolean` e dichiara `ensures result` viene eseguita durante la compilazione. Deve restituire `true`. Se ha parametri, deve farlo per ogni valore campione.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Correzione: correggi l'espressione, oppure il codice che controlla.

La compilazione non esegue un predicato che stampa, fa I/O o chiama qualcosa con effetti sconosciuti, né uno che impiega più di 10 secondi. Dà invece l'avviso `W0023`, che nomina il punto dell'effetto. Conta tutto ciò che l'esecuzione può raggiungere: ridefinizioni, inizializzatori statici, e metodi come `toString` chiamati dalla libreria.

<!-- en: 6faa6b6a0a -->
### `E0114` — Una `Shape` che non fa andata e ritorno

Ogni `onion.Shape` ha un contratto: `parse(print(v))` deve essere uguale a `v` per ogni valore che la shape sa stampare. La compilazione campiona valori del tipo della shape e lo controlla. Un valore che non torna uguale è E0114, con il valore e i `--contract-seed` / `--contract-samples` per riprodurlo.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Correzione: ridefinisci `printable` per dire quali valori la shape sa stampare, oppure correggi `print` / `parse`. Una shape con `canPrint() == false` non ha obblighi. Un tipo di valore che non si può campionare è l'avviso `W0022`, mai un successo silenzioso.

<!-- en: 5d6c0701a7 -->
### `E0115` — Chiamata `super` a un metodo astratto

`super.f()` esegue il corpo della superclasse. Se lì `f` è astratto, o è lasciato aperto da una classe astratta che implementa un'interfaccia, non c'è alcun corpo da eseguire. Senza questo errore la chiamata veniva compilata e lanciava `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Correzione: chiama la ridefinizione su `this` (`f()`), oppure dai un corpo al metodo della superclasse.

<!-- en: 9c1a85e213 -->
### `E0116` — Metodi default di interfacce senza relazione per uno stesso metodo

Una classe è conforme a due interfacce che danno entrambe un corpo allo stesso metodo, e nessuna delle due estende l'altra. La JVM non può sceglierne uno, quindi prima di questo errore la chiamata veniva compilata e lanciava `AbstractMethodError`. Anche Java rifiuta una classe del genere.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Correzione: ridefinisci il metodo nella classe (`override def g(): Int = 1`). Risolve anche un metodo che la classe eredita da una superclasse, e così un metodo default in un'interfaccia che estende le altre.

<!-- en: ab9821e3d9 -->
## Errori di dichiarazione

<!-- en: f3e4cdb6aa -->
### `E0007` — Variabile locale duplicata

Lo stesso nome è dichiarato due volte come variabile locale nello stesso ambito.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Correzione: rinomina una delle variabili, oppure togli la dichiarazione superflua.

<!-- en: ca95c1581d -->
### `E0008` — Classe duplicata

Due classi di primo livello (o interfacce, record, enum) hanno lo stesso nome.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Correzione: rinomina o togli una delle dichiarazioni.

<!-- en: 9ffbc65ab5 -->
### `E0009` — Campo duplicato

Lo stesso nome di campo è dichiarato due volte in una classe.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Correzione: togli il campo duplicato, oppure dagli un altro nome.

<!-- en: f23ac022c7 -->
### `E0010` — Metodo duplicato

Una classe ha due metodi con lo stesso nome e gli stessi tipi di parametro.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Correzione: rinominane uno, oppure dagli altri tipi di parametro.

Un componente di record ha già un metodo di accesso, quindi un record non può definire un metodo con quel nome senza parametri:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Un record ha anche `equals(Object)`, `hashCode()` e `toString()`. Un metodo di istanza pubblico o protetto sostituisce quello generato. Uno privato o `static` è E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025` — Costruttore duplicato

Due costruttori della stessa classe hanno tipi di parametro identici, quindi nessuno dei due è un overload valido dell'altro.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Correzione: dai a un costruttore tipi di parametro diversi, oppure togli il duplicato.

<!-- en: c148f3113b -->
### `E0026` — Metodo generato duplicato

Una clausola come `shape doc = json` genera un metodo con il suo nome, qui `doc()`. Il nome è già preso: dal metodo di accesso di un componente, o da un'altra clausola.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Correzione: rinomina la clausola o il componente.

<!-- en: efb4c3767e -->
### `E0029` — Parametro di tipo duplicato

Lo stesso nome di parametro di tipo compare due volte nell'elenco di una classe, di un'interfaccia o di un metodo.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Correzione: dai ai parametri di tipo nomi distinti.

<!-- en: 662b63bee2 -->
### `E0051` — Serve il tipo di ritorno

Una funzione di primo livello o un metodo di estensione non dichiara il tipo di ritorno, e il compilatore non può inferirlo. Di solito succede perché la funzione è ricorsiva, quindi non c'è un corpo già tipizzato da cui inferire il tipo.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Correzione: dai alla funzione un tipo di ritorno esplicito, per esempio `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052` — Il parametro della lambda deve specificare un tipo

Un parametro della lambda non ha un'annotazione di tipo, e il contesto in cui compare la lambda non dà al compilatore un tipo funzionale da cui inferirlo.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Correzione: annota esplicitamente il parametro (`(x: Int) -> x + 1`), oppure usa la lambda dove il tipo di destinazione è noto, per esempio passata direttamente come argomento a un metodo con un parametro dichiarato di tipo funzione.

<!-- en: 58e1e5abe8 -->
### `E0053` — Alias di tipo ciclico

Due o più alias `type` fanno riferimento l'uno all'altro, quindi risolverne uno porterebbe a una ricorsione infinita.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Correzione: spezza il ciclo facendo puntare almeno un alias a un tipo concreto.

<!-- en: 0d11da177b -->
### `E0054` — Alias di tipo duplicato

Lo stesso nome di alias `type` è dichiarato due volte nello stesso ambito.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Correzione: rinomina o togli una delle dichiarazioni.

<!-- en: b1e2d4b6dd -->
### `E0055` — La funzione deve avere un corpo

Una funzione di primo livello è stata dichiarata senza corpo (né `{ ... }` né `= expr`). A differenza di un metodo di classe, una funzione di primo livello non può mai essere astratta, quindi deve sempre avere un'implementazione.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Correzione: dai un corpo alla funzione.

<!-- en: 7a8cf9c07e -->
### `E0085` — Metodo statico senza corpo

Un metodo `static` non ha un corpo. Non può nemmeno essere astratto, perché un metodo statico non viene mai ridefinito.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Correzione: aggiungi un corpo, oppure togli `static` per dichiarare un metodo di istanza astratto.

<!-- en: 5f469477f0 -->
### `E0120` — Dichiarazione di annotazione non ammessa

Una dichiarazione `annotation` chiede qualcosa che un file di classe non può contenere: un componente di un altro tipo, un valore predefinito che non è un letterale del tipo del componente, oppure un nome sconosciuto in `on` o `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Correzione: usa un primitivo, `String`, `Class`, un enum, un'annotazione o un array di questi, e un letterale di quel tipo come valore predefinito.

<!-- en: fb56dad59e -->
### `E0096` — Metodo astratto privato

Un metodo astratto (una `def` senza corpo) è privato. Un membro dichiarato prima di qualsiasi sezione `public:`/`protected:` è privato, come tutto ciò che sta sotto `private:`, e un metodo privato non si può ridefinire, quindi nessuna sottoclasse potrebbe mai implementarlo. La JVM rifiuta la combinazione `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Correzione: dichiaralo sotto `public:` o `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097` — `instance` duplicata per la stessa coppia (trait, tipo)

Due dichiarazioni `instance` danno lo stesso trait per lo stesso tipo.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Correzione: togline una, oppure uniscile. Un primitivo e il suo tipo boxed (`Int` e `Integer`) contano come lo stesso tipo.

<!-- en: 5ac0e0255f -->
### `E0098` — Un enum ADT mescola parametri condivisi e casi `case`

Un enum con casi `case` ha anche parametri propri. In un enum del genere, ogni caso dichiara i propri campi.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Correzione: sposta i dati condivisi nei casi, oppure togli la parola chiave `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121` — Campo o costruttore nel corpo di un enum `case`

Il corpo di un enum con casi `case` dichiara un `val`, una `var` o un `def this`. Un enum del genere diventa un'interfaccia sealed, che contiene solo metodi. Prima il membro veniva scartato senza errori.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Correzione: trasforma una costante in una `static def` (`static def pi(): Double = 3.14`), e metti i dati di ciascun caso nel caso stesso.

<!-- en: 60272777b2 -->
### `E0122` — Clausola shape che un enum non può avere

Un enum con casi `case` può avere una shape `json`. La chiave `type` contiene il nome del caso. Questi non si possono esprimere così:

- un altro formato, come `shape doc = yaml` o `shape line = re"..."`
- un enum senza casi `case`
- un enum con parametri di tipo
- un caso con un campo di nome `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Correzione: scrivi `shape doc = json`. Per un enum di semplici costanti, leggi una `String` e usa `Color::valueOf(name)`. Rinomina un campo che si chiama `type`.

<!-- en: 2e83a4d051 -->
### `E0123` — L'uso non corrisponde alla sintassi

Le parti di un uso hanno il tipo sintattico sbagliato o la forma sbagliata.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Correzione: scrivi la forma mostrata dal messaggio. Vedi [Macro](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124` — Sintassi non importata

Un uso come `1s` o `retry!(...)` non ha una sintassi importata, oppure sta nel file che la definisce.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Correzione: aggiungi la riga `import syntax`. Definisci una sintassi in un file diverso da quelli che la usano.

<!-- en: 87417a6960 -->
### `E0125` — `import syntax` sbagliato

Un `import syntax` nomina un modulo o una sintassi che non esiste, oppure due import danno la stessa forma.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Correzione: importane uno per nome. Un import per nome prevale su `.*`.

<!-- en: d072237a41 -->
### `E0126` — Definizione di sintassi che non può funzionare

Il pattern non si può leggere, oppure il modello agirebbe sul codice intorno a un uso.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Correzione: segui il messaggio. [Macro](../guide/macros.md#rules-for-a-definition) elenca le regole.

<!-- en: a89eddaeab -->
### `E0127` — Uso rifiutato dalla sintassi

La definizione rifiuta questo uso con un proprio messaggio, scritto come `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Correzione: fai ciò che dice il messaggio.

<!-- en: ba259976ac -->
### `E0128` — L'implementazione di un metodo di interfaccia non è pubblica

Un metodo che implementa quello di un'interfaccia è `protected` o `internal`. Una chiamata attraverso l'interfaccia non potrebbe raggiungerlo.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Correzione: sposta il metodo in una sezione `public:`, oppure togli `internal`. Una classe astratta può tenerlo così, se ogni sottoclasse concreta lo ridefinisce con uno pubblico.

<!-- en: 9ba45f8e94 -->
### `E0129` — Un `match` usato come valore non ha un caso predefinito

Un `match` di cui si usa il risultato (assegnato, restituito, passato) non ha `case _ =>`. Se nessun caso corrisponde, non ci sarebbe un valore.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Correzione: aggiungi `case _ => ...`. Un `match` su un tipo sealed che elenca tutti i casi non ne ha bisogno (altrimenti è E0042).

Un pattern di record che guarda dentro un componente copre solo i valori che accetta. Il messaggio ne nomina uno che resta fuori:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130` — Un campo resta senza valore

Un costruttore può terminare senza dare un valore al campo. Il campo verrebbe poi letto come `null`, o come `0` per un `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

Il controllo copre ogni `val`, e ogni `var` il cui tipo non ammette `null`. Un campo `static` ha bisogno del suo valore nella dichiarazione.

Correggi in uno di questi modi:

- Dai il valore nella dichiarazione: `var name: String = ""`.
- Imposta il campo su ogni percorso di ogni costruttore. Un percorso che lancia un'eccezione non conta.
- Dichiara il tipo come `T?` quando `null` è davvero un valore del campo.

<!-- en: fbd5976025 -->
### `E0099` — Enum omogeneo con parametri di tipo

Un enum omogeneo (senza casi `case`) dichiara parametri di tipo. Si compila in un `java.lang.Enum`, che la JVM non permette di rendere generico; solo un enum ADT (con casi `case`, tradotto in un'interfaccia sealed più record) può essere generico.

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Correzione: togli i parametri di tipo, oppure ristrutturalo come enum ADT (`case`) se ogni caso ha davvero bisogno di un proprio argomento di tipo.

<!-- en: 1f468a4d41 -->
### `E0100` — Alternative che legano un nome in un solo `case`

Un `case` separa i pattern con `|`, e uno di essi lega un nome: un pattern di tipo, di destrutturazione o regex, o un semplice nome. Un'altra alternativa lascerebbe quel nome senza valore.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Correzione: scrivi un `case` per ciascuno:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

I valori semplici (`case 1 | 2 | 3 =>`) vanno bene.

<!-- en: ff76f126c4 -->
### `E0101` — La lambda ha un numero di parametri errato

Il numero di parametri di una lambda è diverso da quello del tipo funzione atteso. Il messaggio dà entrambi i numeri e il tipo atteso.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Correzione: scrivi la lambda con i parametri che il tipo funzione prevede: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069` — Un val locale richiede un inizializzatore

Un `val` locale è stato dichiarato senza inizializzatore (senza `= expr`). A differenza di una `var`, un `val` non si può assegnare più tardi, quindi senza inizializzatore si potrebbe leggere solo lo zero predefinito della JVM: un bug, non un valore.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Correzione: dagli un inizializzatore nella dichiarazione (`val x: String = ...`), oppure usa `var` se il valore va davvero assegnato più tardi. Un campo `val` inizializzato nel costruttore non è interessato.

<!-- en: a1d1642401 -->
## Errori dei costruttori

<!-- en: 99d650a73b -->
### `E0087` — Il costruttore secondario deve delegare al primario

La classe ha un costruttore primario: un elenco di parametri, o argomenti su `extends`. Un suo `def this` non delega a quel costruttore. Solo il costruttore primario chiama la superclasse e salva i parametri `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Correzione: aggiungi la delega: `def this(x: Int) : this(x, 0) { }`.

È ammesso un solo `def this { ... }` senza parametri. Viene eseguito dopo che i campi sono impostati; un secondo è E0087.

<!-- en: f19b908d54 -->
### `E0088` — Ciclo di deleghe tra costruttori

Due o più costruttori si delegano a vicenda in un ciclo, quindi nessun percorso raggiunge mai un costruttore che chiama la superclasse. Con `new` questo è uno `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Correzione: fai in modo che un costruttore del ciclo non deleghi (oppure, in una classe con un primario, delega al primario).

<!-- en: 37275f48d7 -->
### `E0089` — Costruttore nel corpo di un record o di un enum

Un record o un enum ha un solo costruttore, ricavato dall'elenco dei componenti o dei parametri. Il suo corpo non può dichiararne un altro.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Correzione: usa un metodo factory statico (`static def of(a: Int): R = new R(a, 0)`). Per controllare i componenti di un record, scrivi un solo `def this { ... }` senza parametri né `return`.

<!-- en: d18f2f6611 -->
### `E0090` — `this` prima della delega del costruttore

Gli argomenti di `: this(...)` o `extends B(...)` usano `this` o un campo. In quel punto l'oggetto non esiste ancora.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Correzione: passa un parametro o una costante. Lì una lambda può usare `this`, perché viene eseguita più tardi.

<!-- en: 1c587532f1 -->
## Errori di controllo del flusso

<!-- en: 8b356543ec -->
### `E0048` — Break fuori da un ciclo

Un `break` (con o senza etichetta) compare fuori da qualsiasi ciclo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Correzione: usa `break` solo dentro un ciclo `while`, `for` o `foreach`.

<!-- en: 2f5b35350f -->
### `E0049` — Continue fuori da un ciclo

Un `continue` (con o senza etichetta) compare fuori da qualsiasi ciclo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Correzione: usa `continue` solo dentro un ciclo `while`, `for` o `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050` — Istanza corrente non disponibile in un contesto statico

`this` è stato usato dentro un metodo `static`, dove non c'è un'istanza ricevente.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Correzione: togli `static`, oppure passa l'istanza esplicitamente come parametro.

Anche `super` dentro un metodo di `extension` è E0050, con un proprio messaggio: il ricevente è `this`, quindi chiama il metodo su di esso.

<!-- en: 6545da5cd9 -->
### `E0117` — `self` è stato ritirato

`self` era una seconda grafia di `this`. È stato ritirato (RFC #2788), quindi ogni `self` è questo errore. Un file segnala tutti i suoi usi di `self` in una volta. Nel codice statico, E0117 sostituisce E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Correzione: scrivi `this`. `onion migrate <path>` riscrive ogni `self` nei file che indichi, compresi quelli dentro `#{...}` nelle stringhe.

<!-- en: 346985323d -->
### `E0118` — Un passo di un blocco do non è un valore della monade

In un blocco `do[M]`, il lato destro di ogni `x <- e` e ogni istruzione semplice devono essere un valore di `M`. Il codice è lo stesso qualunque sia il tipo del passo (prima, un passo `void` era E0040 e qualsiasi altro tipo E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Anche un passo di un'altra monade è E0118: ogni blocco `do` lavora in una sola monade.

Correzione: avvolgi il valore (`x <- Option::some(42)`), oppure lega un valore semplice con `val` fuori dal blocco. Metti un effetto collaterale nel blocco `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119` — `sum` ha bisogno di un'istanza `Numeric` per il tipo degli elementi

`sum` funziona sulle liste il cui tipo di elemento ha un'istanza `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger` e `BigDecimal`. Un altro tipo di elemento (`Short`, `Number`, un tipo tuo) è E0119. Prima il messaggio parlava di un tipo mancante di nome `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Correzione: `xs.sumBy { x -> x.doubleValue() }` per un totale `Double`, oppure dichiara `instance Numeric[Short] { ... }` dopo `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058` — Etichetta non trovata

Un `break`/`continue` con etichetta nomina un'etichetta che non è legata a nessun ciclo che lo racchiude.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Correzione: metti l'etichetta al ciclo voluto (`outer: foreach ... { break outer }`), oppure correggi l'ortografia dell'etichetta.

<!-- en: 166a136a77 -->
## Errori di pattern matching

<!-- en: 53afec7fee -->
### `E0042` — Pattern matching non esaustivo

Un `match` su un tipo sealed non copre tutti i casi.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043` — Argomento con nome sconosciuto

Una chiamata ha usato la forma `name = value` con un nome che non corrisponde a nessun parametro del metodo, del costruttore o della funzione individuati.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Correzione: confronta l'ortografia del nome con la dichiarazione di ciò che chiami.

<!-- en: 31235725fc -->
### `E0044` — Argomento duplicato

Lo stesso parametro è stato legato due volte in una chiamata: per esempio da un argomento con nome che ripete un nome già usato prima nella stessa chiamata.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Correzione: togli il legame duplicato.

<!-- en: eca6d47e80 -->
### `E0045` — Argomento posizionale dopo un argomento con nome

Una chiamata mette un argomento posizionale dopo uno con nome. Quando una chiamata comincia a dare nomi agli argomenti, anche tutti i successivi devono averlo; altrimenti è ambiguo quale parametro riempia il valore posizionale.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Correzione: dai un nome a tutti gli argomenti restanti, oppure sposta prima quelli posizionali.

<!-- en: 82b28f7ae2 -->
### `E0046` — Numero di legami errato nel pattern di destrutturazione

Una dichiarazione destrutturante `val`/`var (a, b, ...)` (o un pattern di destrutturazione annidato) nomina un numero di variabili diverso dal numero di componenti del record.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Correzione: fai corrispondere il numero di legami al numero di componenti del record.

<!-- en: cfe613d755 -->
### `E0047` — Non è un tipo record

Una dichiarazione destrutturante `val`/`var (a, b, ...) = expr` è stata usata con un valore il cui tipo non è un record, quindi non ci sono componenti da legare per posizione.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Correzione: destruttura un valore record, oppure lega l'intero valore con un semplice `val`/`var`.

<!-- en: 642ae5ef31 -->
### `E0059` — Letterale di espressione regolare non valido

Un letterale `re"..."` (da solo, in un `match case` o in una clausola `from re"..."`) non è un'espressione regolare ben formata. Viene convalidato in compilazione, così un pattern errato si scopre lì invece di lanciare `PatternSyntaxException` in esecuzione.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Correzione: correggi il pattern.

<!-- en: ccfba498e0 -->
### `E0131` — Letterale di durata non valido

Il testo di un letterale `duration"..."` non è una durata.

```onion
val limit = duration"5 minutes"   // E0131
```

Correzione: scrivi numeri con le unità `w`, `d`, `h`, `m`, `s` e `ms`, dalla più grande alla più piccola: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060` — Numero di gruppi di cattura e di legami diverso

Un pattern `case re"..." (b1, b2, ...)` (o una clausola `record ... from re"..."`) nomina un numero di legami o componenti diverso dal numero di gruppi di cattura del pattern.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Correzione: fai corrispondere il numero di legami (o di componenti del record) al numero di gruppi di cattura del pattern.

<!-- en: c5e26879b8 -->
## Errori del parser

Gli errori del parser non hanno codici `E`; riportano il token incontrato e i token attesi.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Avvisi

A differenza dei codici `E`, i codici `W` di norma non fanno fallire la compilazione (`--warn error` li trasforma in errori) e si possono sopprimere uno per uno con `--Wno` (per il nome `--Wno` di ogni codice vedi [Compilatore](../tools/compiler.md#-wno-codes)).

Un codice contrassegnato **(reserved)** (riservato) è dichiarato e si può nominare con `--Wno`, ma nessuna fase del compilatore lo segnala ancora: non può mai comparire nell'output di una compilazione.

| Codice | Significato |
|------|---------|
| `W0001` | variabile non usata |
| `W0002` | import non usato (riservato) |
| `W0003` | codice irraggiungibile |
| `W0004` | funzionalità deprecata (riservato) |
| `W0005` | variabile che ne nasconde un'altra |
| `W0006` | parametro non usato |
| `W0007` | blocco vuoto (riservato) |
| `W0008` | cast superfluo (riservato) |
| `W0009` | possibile dereferenziazione di null (riservato) |
| `W0010` | conversione di tipo non necessaria (riservato) |
| `W0011` | cast non controllato: `e as D` in cui il controllo in esecuzione non può verificare gli argomenti di tipo di D (`o as List[String]`) o una variabile di tipo D (`o as T`); non danno avvisi un cast verso l'alto, argomenti tutti `Object`, e un cast verso il basso i cui argomenti seguono dall'origine (`ls as ArrayList[String]`) |
| `W0012` | null assegnato a un tipo che non ammette null |
| `W0013` | sintassi di interpolazione di stringa sospetta |
| `W0014` | istruzioni di primo livello ignorate perché è definito un main |
| `W0015` | valore di piattaforma boxed convertito implicitamente in un primitivo non null |
| `W0016` | è presente l'annotazione `@TailRecursive`, ma non è stato possibile ottimizzare il metodo o il suo gruppo di ricorsione mutua |
| `W0017` | il file `META-INF/onion/effect-table.txt` di un jar di libreria è malformato ed è stato ignorato per intero (segnalato con jar e riga) |
| `W0018` | la tabella degli effetti di un jar di libreria nomina classi fuori dal jar; quelle voci sono state ignorate |
| `W0019` | il risultato di un metodo di un builder immutabile (`Http.Request.header`, ...) viene scartato come istruzione, quindi la chiamata non fa nulla. Lo stesso vale per la copia modificata di una `String`, una `List`, un valore `java.time` o un `BigDecimal`: `xs.sort()` e `s.trim()` lasciano `xs` e `s` come sono |
| `W0020` | il nome e il numero di parametri di un metodo di `extension` coincidono con quelli di un membro esistente (proprio o ereditato); il membro esistente ha sempre la precedenza, quindi il metodo di estensione non viene mai chiamato |
| `W0021` | un metodo può violare una `history`: il risolutore ha trovato un controesempio (è un avviso, perché può dipendere da un overflow di interi che il programma non raggiunge mai) |
| `W0022` | il contratto di una Shape non è stato controllato: il suo tipo di valore non si può campionare |
| `W0023` | la compilazione non ha eseguito un predicato di contratto: i suoi effetti vanno oltre `mutate` (stampa, fa I/O o chiama qualcosa di `unknown`), oppure non è terminato entro 10 secondi; anche una `Shape` il cui controllo di andata e ritorno (`E0114`) eseguirebbe codice con un effetto del genere, o non è terminato in tempo |
| `W0024` | un metodo scrive un campo nominato da una `history`, e nessun controllo ha stabilito se la history vale ancora: il campo non è un `Int`, il risolutore non modella il corpo del metodo, la scrittura è in una lambda, la dimostrazione richiede un `invariant` di classe (in compilazione nulla dimostra ancora un invariante, quindi un costruttore può violarlo), oppure la history non ha la forma `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Lì nulla garantisce la history |
| `W0025` | una ridefinizione può violare il contratto che eredita: il risolutore ha trovato un controesempio (è un avviso, perché può dipendere da un overflow di interi che il programma non raggiunge mai) |
| `W0026` | una clausola di contratto non viene fatta rispettare in esecuzione da `--contracts runtime`, con il motivo (è un avviso, così una clausola non sorvegliata non passa mai in silenzio) |
| `W0027` | il contratto di un metodo è dato per buono, non verificato (`@Trusted`): il suo corpo non viene controllato e i chiamanti vi fanno affidamento; ogni uso viene elencato |
| `W0028` | un metodo può violare il suo `ensures`: il risolutore ha trovato valori per cui il corpo termina con la clausola falsa |
| `W0030` | un metodo senza `override` è diverso da un metodo concreto ereditato solo per `?` o per il boxing (`dec(k: Int?)` accanto a `Base.dec(k: Int)`, o il contrario), quindi è un overload separato e una chiamata attraverso il tipo base esegue il metodo base. Una ridefinizione prende esattamente i tipi di parametro del metodo base: aggiungi `override` con quelli (`override def dec(k: Int)`), oppure rinomina il metodo per tenerlo separato |
| `W0031` | un import con carattere jolly (`import { totally.nonexistent.pkg.* }`) nomina un pacchetto che non contiene classi nel JDK, nel classpath o nei sorgenti. Controlla l'ortografia, oppure aggiungi il jar al classpath. |
| `W0032` | non viene più segnalato. Ora una classe che legge un `val` di primo livello lo trova impostato, qualunque sia il file da cui parte il programma. |
| `W0033` | un tipo funzione è scritto `Function1[A, B]` (o `Function0[R]`, `Function2[A, B, R]`, ...) nella posizione di un tipo. È lo stesso tipo di `A -> B`, `() -> R`, `(A, B) -> R`; scrivi la forma con la freccia. `onion migrate` riscrive ogni punto. Non viene segnalato per un `onion.Function1[...]` qualificato o in un `import`. |
| `W0034` | `split` di una `String` prende un'espressione regolare, e qui riceve un solo carattere speciale: `path.split(".")` non dà alcuna parte, e `split("\|")` taglia tra due lettere qualsiasi. Per dividere su quel carattere, scrivi `path.split(re"\.")`, che dà anche una `List`. |

<!-- en: bf2566f419 -->
## Tutti i codici di diagnostica

Le sezioni precedenti spiegano, con esempi, i codici che più probabilmente incontrerai. Questa tabella elenca tutti i codici `E` e `I`, così un codice visto nell'output di una compilazione si può sempre cercare; per i codici `W` vedi [Avvisi](#warnings) qui sopra.

| Codice | Significato |
|------|---------|
| `I0000` | errore interno del compilatore: un bug del compilatore, non del tuo programma |
| `E0000` | è atteso il tipo …, ma è usato il tipo … |
| `E0001` | l'operatore … non è applicabile al tipo … |
| `E0002` | variabile non trovata |
| `E0003` | classe non trovata |
| `E0004` | il campo ….… non è stato trovato |
| `E0005` | non è stato trovato un metodo applicabile a ….…(…) |
| `E0006` | metodo ambiguo |
| `E0007` | definizione duplicata della variabile locale … |
| `E0008` | definizione duplicata della classe … |
| `E0009` | definizione duplicata del campo ….… |
| `E0010` | definizione duplicata del metodo ….…(…) |
| `E0011` | definizione duplicata della variabile globale … |
| `E0012` | definizione duplicata della funzione …(…) |
| `E0013` | il metodo ….…(…) non è accessibile dalla classe … |
| `E0014` | il campo ….… non è accessibile dalla classe … |
| `E0015` | la classe … non è accessibile dalla classe … |
| `E0016` | le relazioni di ereditarietà che comprendono … sono cicliche |
| `E0018` | la classe … ha un'ereditarietà non ammessa: … |
| `E0019` | il metodo ….… non si può chiamare |
| `E0020` | questo metodo non può restituire un valore |
| `E0021` | non è stato trovato un costruttore applicabile a …(…) |
| `E0022` | costruttore ambiguo |
| `E0023` | serve un'interfaccia, ma è usato il tipo … |
| `E0025` | definizione duplicata del costruttore …(…) |
| `E0026` | metodo generato duplicato ….…(…) |
| `E0027` | il tipo … non ammette boxing |
| `E0028` | serve un lvalue |
| `E0029` | definizione duplicata del parametro di tipo … |
| `E0030` | il tipo … non accetta argomenti di tipo |
| `E0031` | il tipo … prevede … argomenti di tipo, ma ne sono stati dati … |
| `E0032` | l'argomento di tipo … deve essere un tipo riferimento |
| `E0033` | il metodo ….… non accetta argomenti di tipo |
| `E0034` | il metodo ….… prevede … argomenti di tipo, ma ne sono stati dati … |
| `E0035` | collisione tra firme JVM cancellate: ….…… |
| `E0036` | impossibile assegnare al val … |
| `E0037` | la classe … deve implementare il metodo astratto …(…) o essere dichiarata abstract |
| `E0038` | impossibile istanziare la classe astratta … |
| `E0039` | il metodo …(…) non può ridefinire un metodo final in … |
| `E0040` | impossibile chiamare il metodo … sul tipo primitivo … |
| `E0041` | il tipo … non è una destinazione valida per una chiamata di metodo |
| `E0042` | pattern matching non esaustivo |
| `E0043` | nome di parametro sconosciuto: … |
| `E0044` | argomento duplicato: … |
| `E0045` | un argomento posizionale dopo un argomento con nome non è ammesso |
| `E0046` | numero di legami errato nel pattern di destrutturazione |
| `E0047` | … non è un tipo record o non esiste |
| `E0048` | break è ammesso solo dentro un ciclo |
| `E0049` | continue è ammesso solo dentro un ciclo |
| `E0050` | l'istanza corrente non è disponibile in un contesto statico |
| `E0051` | serve un tipo di ritorno per il metodo … |
| `E0052` | il parametro … della lambda deve specificare un tipo |
| `E0053` | rilevato un alias di tipo ciclico: … |
| `E0054` | alias di tipo duplicato: … |
| `E0055` | la funzione … deve avere un corpo |
| `E0057` | un valore del parametro di tipo … può essere null e non si può dereferenziare direttamente |
| `E0058` | l'etichetta … non è definita su nessun ciclo che la racchiude |
| `E0059` | letterale di espressione regolare non valido: … |
| `E0060` | il pattern regex ha … gruppi di cattura, ma sono stati dati … legami |
| `E0061` | il componente di record … ha il tipo …, che non si può derivare da una clausola `…` |
| `E0062` | il componente di record … ha il tipo …, che derive! non sa serializzare |
| `E0063` | marcatore derive! sconosciuto `…` |
| `E0066` | il tipo grezzo … non è ammesso; scrivi gli argomenti di tipo (per es. |
| `E0067` | il metodo … può raggiungere la fine del corpo senza restituire un … |
| `E0068` | il metodo …(…) è contrassegnato override ma non ridefinisce alcun metodo in una classe base o interfaccia di … |
| `E0069` | il val locale … deve essere inizializzato nella dichiarazione |
| `E0070` | un valore di tipo … può essere null e non si può dereferenziare direttamente |
| `E0071` | … è una variabile, non un tipo |
| `E0072` | il metodo astratto … non può avere un corpo (il corpo verrebbe ignorato in silenzio) |
| `E0073` | una Map (…) non si può scorrere direttamente con foreach |
| `E0076` | formato di shape sconosciuto `…` |
| `E0077` | il tool `…` qui ha l'effetto `…` (chiamando …) ma non lo dichiara |
| `E0078` | il tool `…` dichiara la capacità `…` ma nulla nel suo corpo può esercitarla |
| `E0079` | il tool `…` ha una capacità non valida `…`: … |
| `E0081` | parametro del tool non convertibile da CLI |
| `E0082` | nome di tool duplicato `…` |
| `E0083` | questa clausola catch per … non è mai raggiungibile: una clausola catch precedente per … se ne occupa già |
| `E0084` | metodo di estensione duplicato …(…) su … |
| `E0085` | il metodo statico … deve avere un corpo |
| `E0086` | componente di record duplicato … in … |
| `E0087` | la classe … ha un costruttore primario, quindi ogni `def this` deve delegare a esso |
| `E0088` | la delega tra costruttori in … non raggiunge mai un costruttore che chiama la superclasse |
| `E0089` | un record / un enum non può dichiarare `def this`: … ha già il suo costruttore canonico |
| `E0090` | `this` è usato negli argomenti di delega di un costruttore prima che l'oggetto di … esista |
| `E0091` | … è una classe, non una variabile |
| `E0092` | impossibile istanziare il tipo primitivo … con `new` |
| `E0093` | i parametri `…` e `…` di `…` risponderebbero entrambi al flag della riga di comando `--…` |
| `E0094` | il parametro `…` di `main` ha il tipo … che non si può leggere da un argomento |
| `E0095` | `main` ha un parametro String[] o List, `…`, che non è in una posizione supportata |
| `E0096` | il metodo astratto … non può essere privato |
| `E0097` | l'istanza … è già definita (è ammessa al massimo un'istanza per (trait, tipo)) |
| `E0098` | l'enum … mescola parametri condivisi e casi `case` |
| `E0099` | l'enum … non può avere parametri di tipo |
| `E0100` | questo `case` combina più di un pattern di tipo/destrutturazione/regex/legame con `,` |
| `E0101` | questa lambda prende … parametri, ma il tipo funzione atteso … ne prende … |
| `E0102` | un blocco extension per … è già definito (riunisci in un solo blocco i metodi per lo stesso tipo) |
| `E0103` | `foreach (a, b) in ...` scorre le voci di una Map, o scompone elementi che sono record, voci, liste o array, ma questo è … |
| `E0104` | …(): … non può ridefinire ….…(): … (quando uno dei due tipi di ritorno è primitivo, devono essere uguali) |
| `E0105` | la clausola `…` è un contratto, e i contratti sono disattivati (compila con `--contracts check`) |
| `E0106` | questo contratto chiama …, che … (un contratto non può fare I/O né scrivere in memoria) |
| `E0107` | `old(...)` è ammesso solo in un `ensures` o in una `history` |
| `E0108` | questa `history` non è un preordine: … non è sia riflessiva sia transitiva |
| `E0109` | questa scrittura può violare la history … su … |
| `E0110` | un `invariant` o una `history` nomina un campo che contiene un oggetto modificabile, oppure un campo del genere viene scritto attraverso un altro oggetto |
| `E0111` | una classe con un `invariant` o una `history` estende una classe Java |
| `E0112` | questo metodo viola la history … quando viene eseguito da … |
| `E0113` | il predicato chiuso … è … quando la compilazione lo esegue |
| `E0114` | la Shape … viola il suo contratto di andata e ritorno |
| `E0115` | `super.…(...)` chiama un metodo astratto di … |
| `E0116` | la classe … eredita un metodo default …(…) da ciascuna tra …, e nessuna di esse ridefinisce quello delle altre |
| `E0117` | `self` è stato ritirato; scrivi `this` |
| `E0118` | il lato destro di `<-` (o un'istruzione) in un blocco do deve essere un valore della monade, ma questo è … |
| `E0119` | `sum` ha bisogno di un'istanza `Numeric` per il tipo degli elementi: vanno bene Int, Long, Double, Float, BigInteger e BigDecimal; per gli altri scrivi `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | annotazione …: destinazione sconosciuta, retention sconosciuta, oppure un tipo di componente o un valore predefinito non ammesso |
| `E0121` | l'enum … ha casi `case`, quindi il suo corpo può dichiarare solo metodi |
| `E0122` | l'enum … può avere solo una shape json |
| `E0123` | qui era atteso …, ma questo è …. La forma è: … |
| `E0124` | … non è importato; aggiungi `import syntax { … }` |
| `E0125` | non esiste una sintassi del genere da importare, oppure … potrebbe essere … o … |
| `E0126` | definizione di sintassi: il pattern o il modello non può funzionare |
| `E0127` | il messaggio che una definizione di sintassi dà con `error("...")` |
| `E0128` | il metodo …(…) in … implementa un metodo dell'interfaccia …, quindi deve essere pubblico |
| `E0129` | questo `match` è usato come valore, quindi ha bisogno di un `case _ =>` |
| `E0130` | il campo … resta senza valore |
| `E0131` | «…» non è una durata |

<!-- en: 73c9499ed9 -->
## Vedi anche

- [Specifica del linguaggio](specification.md)
- [Libreria standard](stdlib.md)
