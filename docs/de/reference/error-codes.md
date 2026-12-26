<!-- en: 00bf233eb5 -->
# Fehlercodes des Onion-Compilers

Onion meldet Kompilierfehler mit stabilen Codes. Diese Seite erklärt die häufigsten und schlägt Lösungen vor.

<!-- en: 5524f9afb0 -->
## Interne Fehler

<!-- en: 3314a98f47 -->
### `I0000`: Interner Compilerfehler

Eine unerwartete Ausnahme ist aus einer Compilerphase entkommen. Das ist ein Fehler im Compiler, nicht in Ihrem Programm. Kürzen Sie den Code auf ein minimales Beispiel, das den Fehler zeigt, und eröffnen Sie ein Issue.

<!-- en: c0a3d9009b -->
## Typfehler

<!-- en: 2ad12e0615 -->
### `E0000`: Typ passt nicht

Ein Wert eines Typs wurde verwendet, wo ein anderer erwartet war.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Lösung: Wandeln Sie den Wert ausdrücklich um, zum Beispiel mit `Integer::parseInt(s)`. Ein nullable Wert (`T?`), wo `T` erwartet wird, ist [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001`: Operandentyp passt nicht

Ein Operator wurde auf einen Typ angewendet, der ihn nicht unterstützt.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`: Generischer Typ ohne Argumente nicht erlaubt

Ein generischer Typ wurde ohne Typargumente verwendet. Onion erlaubt keine solchen Raw-Typen; schreiben Sie die Typargumente.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`: Fehlendes return

Eine Methode, die einen Wert zurückgibt, hat einen Blockrumpf, der enden kann, ohne etwas zurückzugeben. Geben Sie auf jedem Weg einen Wert zurück oder verwenden Sie einen Ausdrucksrumpf.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Lösungen:
- Fügen Sie ein ausdrückliches `return` hinzu: `{ return 5 + 10 }`.
- Verwenden Sie einen Ausdrucksrumpf: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027`: Boxing für diesen Typ nicht möglich

Ein Ausdruck vom Typ `void` (das Ergebnis eines Aufrufs einer `void`-Methode) wurde verwendet, wo ein Wert nötig ist, zum Beispiel beim Verketten von Strings. `void` hat keine Objektform.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Lösung: Verwenden Sie das Ergebnis eines `void`-Aufrufs nicht als Wert; schreiben Sie den Aufruf als eigene Anweisung.

<!-- en: 80a2a545f6 -->
### `E0028`: Zuweisbares Ziel erforderlich

Die linke Seite einer Zuweisung ist kein zuweisbares Ziel (eine lokale Variable, ein Feld oder ein Array-Element), sondern zum Beispiel das Ergebnis einer Methode oder ein Literal.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Lösung: Weisen Sie einer Variablen, einem Feld oder einem Array-Element zu.

<!-- en: 2b86ccbae6 -->
### `E0036`: Zuweisung an ein val nicht möglich

Einem `val` wurde nach der ersten Zuweisung erneut zugewiesen (oder es wurde erhöht oder verringert). Das ist eine lokale Variable oder ein Instanzfeld, das außerhalb seines Konstruktors geschrieben wird.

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

Lösung: Deklarieren Sie es als `var`, wenn es sich ändern muss, oder weisen Sie dem `val`-Feld genau einmal im Konstruktor zu.

<!-- en: a9e08f9a7c -->
### `E0030`: Typ ist nicht generisch

Einem Typ, der keine Typargumente annimmt, wurden welche übergeben.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Lösung: Entfernen Sie die Typargumente (`String`, nicht `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031`: Falsche Anzahl von Typargumenten

Ein generischer Typ wurde mit einer falschen Anzahl von Typargumenten verwendet.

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

Der Fehler wird auch innerhalb einer nullable Typangabe gemeldet, zum Beispiel `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032`: Typargument muss ein Referenztyp sein

`void` kann kein Typargument sein. Die heutige Syntax lässt es gar nicht zu: `new Box[void]()` und `type T = void` sind Syntaxfehler, daher sollten Sie diesen Code nicht sehen.

<!-- en: ca4fbcf9fb -->
### `E0033`: Methode ist nicht generisch

Beim Aufruf einer Methode, die keine Typargumente annimmt, wurden welche übergeben.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Lösung: Entfernen Sie die Typargumente aus dem Aufruf (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034`: Falsche Anzahl von Typargumenten bei einer Methode

Der Aufruf einer generischen Methode gab eine falsche Anzahl ausdrücklicher Typargumente an.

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
### `E0035`: Konflikt der JVM-Signaturen nach der Löschung

Zwei Überladungen haben Parametertypen, die in Onion verschieden, auf der JVM aber gleich sind. Generics werden gelöscht, daher sind `List[String]` und `List[Integer]` dort derselbe Typ.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Lösung: Geben Sie einer Überladung eine andere Parameterzahl oder eine andere Klasse, oder fassen Sie beide zu einer Methode zusammen.

<!-- en: 9e66fdcb0d -->
## Auflösungsfehler

<!-- en: 0631ffd10c -->
### `E0002`: Variable nicht gefunden

Es wurde eine lokale Variable verwendet, die im Gültigkeitsbereich nicht existiert. Der Compiler schlägt nach Möglichkeit ähnliche Namen vor.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`: Klasse nicht gefunden

Ein Typname konnte nicht aufgelöst werden. Prüfen Sie Schreibweise und Importe.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Ein `extension`-Block deklariert seine Typparameter direkt nach dem Schlüsselwort. Ein Typargument, das dort nicht deklariert ist, wird als gewöhnlicher Typname aufgelöst:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

Die Meldung nennt als Hinweis beide Formen: `extension[T] List[T] { ... }` für jede `List` und `extension List[Int] { ... }` für eine konkrete Instanziierung.

<!-- en: 5a05a09e39 -->
### `E0004`: Feld nicht gefunden

Der Typ hat kein Feld mit diesem Namen. Prüfen Sie Schreibweise und Sichtbarkeit des Feldes.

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
### `E0005`: Methode nicht gefunden

Keine Methode passt zum Aufruf. Gibt es den Namen mit anderen Argumenttypen, zählt die Meldung die verfügbaren Signaturen auf. Hat eine zugängliche Methode einen ähnlichen Namen, schlägt die Meldung sie vor.

Wenn nur eine Signatur gemeint sein kann, sagt ein Hinweis, welches Argument den falschen Typ hat, welches fehlt oder dass es zu viele sind. `E0021` tut dasselbe für einen Konstruktor.

<!-- en: 08969cb260 -->
### `E0006`: Mehrdeutige Methode

Zwei Überladungen passen gleich gut zum Aufruf, und keine ist spezifischer. Das passiert oft, wenn der statische Typ eines Arguments (etwa `null` oder ein gemeinsamer Obertyp) zu mehreren nicht verwandten Parametertypen passt.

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

Lösung: Wählen Sie die Überladung mit einem Cast des Arguments (`foo(null as A)`), oder benennen Sie eine um oder fassen Sie sie zusammen, damit nur ein Kandidat bleibt.

<!-- en: f878bac269 -->
### `E0011`: Doppelte globale Variable

Zwei `var`/`val`-Deklarationen auf oberster Ebene haben denselben Namen, mit oder ohne Modifikator wie `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`: Doppelte Funktion

Zwei `def`-Funktionen auf oberster Ebene haben denselben Namen und dieselben Parametertypen. Überladen mit anderen Typen ist erlaubt.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`: Methode nicht zugänglich

Eine `private` (oder nicht ausreichend sichtbare) Methode, statische Methode oder ein solcher Konstruktor wird von außerhalb der Klasse aufgerufen, die sie sehen darf.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Eine `internal`-Methode kann nur in ihrem Modul aufgerufen werden, eine Java-Methode ohne Zugriffsmodifikator nur aus dem Modul, das wie ihr Paket heißt. Von überall sonst sind beide E0013.

<!-- en: 63f2415443 -->
### `E0014`: Feld nicht zugänglich

Ein nicht öffentliches Feld wird von außerhalb der Klasse gelesen oder geschrieben, die es deklariert.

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
### `E0015`: Klasse nicht zugänglich

Es wird auf ein Mitglied eines Wertes zugegriffen, dessen statischer Typ eine `internal`-Klasse eines anderen Moduls ist. Eine `internal`-Klasse ist nur in dem Modul sichtbar, das sie deklariert (das Präfix mit Punkten vor dem Klassennamen).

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

Auch das Nennen einer solchen Klasse ist E0015 (`new Hidden()`, `val h: Hidden`), ebenso das Nennen einer nicht öffentlichen Java-Klasse aus einem anderen Paket.

Derselbe Code meldet einen verschachtelten Typ aus einem `private:`-Abschnitt, der außerhalb des äußersten umgebenden Typs genannt wird:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`: Zyklische Vererbung

Die Kette der Obertypen (`extends`/`conforms`) einer Klasse oder eines Interface führt zu ihr selbst zurück, direkt oder über einen anderen Typ.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Lösung: Brechen Sie den Zyklus auf; einer der beiden Typen darf den anderen nicht erweitern.

<!-- en: ac45a89506 -->
### `E0018`: Unzulässige Vererbung

Eine Klasse oder ein Interface nennt bei `extends`/`conforms` einen Obertyp, der dort nicht erlaubt ist: Er ist `final`, eine Klasse steht an der Stelle eines Interface (oder umgekehrt), oder er ist `sealed` und wurde anderswo kompiliert. Auch ein Lambda kann kein sealed-Interface implementieren.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Lösung: Erweitern Sie eine Klasse, die nicht `final` ist, und verwenden Sie `conforms` nur mit Interfaces und `extends` nur mit einer Klasse.

<!-- en: c3265b83e1 -->
### `E0019`: Unzulässiger Methodenaufruf

Eine `static`-Methode wurde über eine Instanz (`obj.m(...)` oder `obj?.m(...)`) statt über die Klasse aufgerufen.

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

Lösung: Rufen Sie sie über die Klasse auf, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071`: Statischer Aufruf auf einer Instanz

Es wurde `s::m()` geschrieben, aber `s` ist eine lokale Variable und kein Typ. Das ist die Gewohnheit aus Java und Kotlin, `::` auf einer Instanz zu verwenden. Statt nur „Typ nicht gefunden“ zu melden, nennt der Compiler die Lösung.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Lösung: Verwenden Sie `.` für einen Aufruf auf einer Instanz (`s.length()`); `::` ist nur für die statischen Mitglieder eines Typs. Ein echter Typ, der wie eine lokale Variable heißt, wird weiterhin richtig aufgelöst: Der Fehler erscheint nur, wenn `::` auf eine Variable angewendet wird.

<!-- en: d28529afef -->
### `E0091`: Klasse als Wert verwendet

Der Name einer Klasse wurde verwendet, wo ein Wert erwartet wird, meist vor einem `.`. Das ist das Gegenstück zu `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Lösung: Verwenden Sie `::` für ein statisches Mitglied (`System::currentTimeMillis()`). Der `.` ist für Mitglieder einer Instanz.

<!-- en: 910411e56c -->
### `E0092`: Primitiver Typ kann nicht instanziiert werden

`new` wurde auf einen primitiven Typ angewendet (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Lösung: Schreiben Sie das Literal (`val d = 1.5`). Wo ein Objekt nötig ist, geschieht das Boxing automatisch. Die Wrapper-Klassen sind `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` und `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020`: Wert kann nicht zurückgegeben werden

Ein `return;` ohne Wert steht in einer Methode, deren Rückgabetyp nicht `void` ist, oder ein `return` gibt einen `void`-Ausdruck zurück, wo ein Wert erwartet war.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Lösung: Geben Sie einen Wert des deklarierten Typs zurück (`return 0`), oder ändern Sie den Rückgabetyp der Methode in `void`.

<!-- en: 945c18c891 -->
### `E0021`: Konstruktor nicht gefunden

Kein Konstruktor passt zu den Argumenten. Der Compiler zählt die verfügbaren Konstruktoren auf.

<!-- en: 8cd040d089 -->
### `E0022`: Mehrdeutiger Konstruktor

Zwei Konstruktoren passen gleich gut zu einem `new`-Aufruf. Das passiert oft, wenn der statische Typ eines Arguments (etwa `null`) zu mehreren nicht verwandten Parametertypen passt.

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

Lösung: Wählen Sie die Überladung mit einem Cast des Arguments (`new C(null as String)`), oder ändern Sie einen der Konstruktoren oder fassen Sie sie zusammen, damit nur ein Kandidat bleibt.

<!-- en: a77751308b -->
### `E0023`: Interface erforderlich

Ein Typ, der kein Interface ist (etwa eine Klasse), wurde angegeben, wo eines nötig ist: als Typ eines mit `forward` delegierten Feldes oder als Zieltyp einer Closure `{ ... }`.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Lösung: Deklarieren Sie das Feld oder das Ziel mit einem Interface-Typ, oder entfernen Sie `forward`, wenn Sie die Delegation nicht brauchen.

<!-- en: 6e193d5afd -->
### `E0037`: Abstrakte Methode nicht implementiert

Eine Klasse implementiert eine abstrakte Methode eines Interface aus `conforms` (oder einer abstrakten Klasse aus `extends`) nicht und ist selbst nicht als `abstract` deklariert.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Lösung: Implementieren Sie die fehlenden Methoden, oder deklarieren Sie die Klasse als `abstract`.

<!-- en: 17173b592d -->
### `E0038`: Abstrakte Klasse kann nicht instanziiert werden

Ein `new`-Ausdruck verwendet eine als `abstract` deklarierte Klasse, ob sie eigene abstrakte Methoden hat oder nicht.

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

Lösung: Instanziieren Sie eine konkrete Unterklasse.

<!-- en: 6ffe46f5a9 -->
### `E0039`: final-Methode kann nicht überschrieben werden

Eine Methode mit `override` versucht, eine Methode zu überschreiben, die ihre Oberklasse als `final` deklariert hat.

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

Lösung: Entfernen Sie `override`, oder entfernen Sie `final` von der Methode der Oberklasse, wenn Sie sie wirklich überschreiben wollten.

<!-- en: 2cc5877bd4 -->
### `E0068`: Nichts zu überschreiben

Eine Methode mit `override` überschreibt nichts: Keine Basisklasse und kein Interface deklariert eine Methode mit diesem Namen (und dieser Signatur).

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

Lösung: Passen Sie Namen oder Signatur an die ursprüngliche Methode an, oder entfernen Sie `override`, wenn die Methode neu ist.

<!-- en: 739ae71fad -->
### `E0072`: Abstrakte Methode mit Rumpf

Eine als `abstract` deklarierte Methode hat auch einen Rumpf. Das widerspricht sich, daher lehnt der Compiler sie ab, statt den Rumpf stillschweigend zu verwerfen.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Lösung: Entfernen Sie `abstract`, um den Rumpf zu behalten (eine konkrete Methode), oder entfernen Sie den Rumpf, damit sie abstrakt bleibt. Standardmethoden eines Interface (mit Rumpf und ohne das Schlüsselwort `abstract`) sind nicht betroffen.

<!-- en: 125af1186a -->
### `E0040`: Methode kann nicht auf einem primitiven Typ aufgerufen werden

Das Ziel des Aufrufs hat den Typ `void`. Das passiert oft, wenn ein Aufruf an das Ergebnis eines anderen gehängt wird, der nichts zurückgibt.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Lösung: Teilen Sie die beiden Aufrufe in getrennte Anweisungen auf.

<!-- en: 100a2c6d31 -->
### `E0041`: Unzulässiges Aufrufziel

Ein Methodenaufruf (oder ein Indexzugriff `[...]`) verwendet einen Ausdruck, dessen Typ kein Empfänger sein kann: zum Beispiel ein nicht ausgepackter nullable Wert (`T?`) oder ein Platzhaltertyp ohne konkrete Obergrenze.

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

Lösung: Schließen Sie zuerst `null` aus (`if b != null { ... }`, `b ?: default` oder `b?.method()`/`b?[...]`), damit der Empfänger einen festen Typ hat, der nicht nullable ist.

<!-- en: 87d02d73c4 -->
### `E0061`: Komponententyp wird von `from re"..."` oder einer `shape`-Klausel nicht unterstützt

Eine Klausel, die Text liest und einen Record erzeugt, traf auf eine Komponente, deren Typ sie nicht lesen kann.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Klausel | Komponententypen, die sie liest |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; ein Enum; ein Wert aus `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; und `T?` von jedem davon |
| `shape name = json`, `yaml`, `toml` | dieselben; ein Record mit einem eigenen Shape dieser Art; `List[T]` und `Map[String, T]` von all diesen; und `T?` von jedem davon |

Eine fehlende `T?`-Komponente ist `null`. Folgendes ist in jeder Klausel E0061: eine `Map` mit anderen Schlüsseln, ein Array, `List[List[S]]`, `List[S?]` und ein Record ohne Shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Alle Shapes eines Records lesen dieselben Komponenten. Ein Record mit einer `List[String]` kann daher nicht auch einen Regex-Shape haben. Die Meldung nennt die Klausel, die fehlgeschlagen ist.

Lösung: Verwenden Sie einen Typ aus der Tabelle, oder geben Sie dem verschachtelten Record ein eigenes `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062`: Komponententyp wird von `derive!` nicht unterstützt

`derive!(Json)` und `derive!(Yaml)` lesen und schreiben Komponenten, die aus einem einzigen Wert bestehen: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, ein Enum, ein Wert aus `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI` und `T?` von jedem davon.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Eine `T?`-Komponente liest einen fehlenden Schlüssel oder ein `null` als `null` und schreibt wieder `null`. Ein Wert vom falschen Typ lässt weiterhin den ganzen Record scheitern:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Lösung: Verwenden Sie einen Typ aus der Liste oben. Für Listen und verschachtelte Records verwenden Sie `shape doc = json` statt `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063`: Unbekannter `derive!`-Marker

`derive!(...)` nennt ein Format, das der Compiler nicht implementiert. Unterstützt werden die Marker `Json` und `Yaml`, einzeln oder zusammen: `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Lösung: Verwenden Sie `derive!(Json)`, `derive!(Yaml)` oder `derive!(Json, Yaml)`, oder entfernen Sie die Klausel.

<!-- en: 473176fc53 -->
### `E0086`: Doppelte Record-Komponente

Zwei Komponenten eines Records haben denselben Namen.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Lösung: Benennen Sie eine davon um.

<!-- en: 2378ff4fa3 -->
### `E0073`: Eine Map kann nicht direkt durchlaufen werden

`foreach` durchläuft ein Array oder etwas mit einem `iterator()`; eine `Map` ist keines von beiden.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Durchlaufen Sie die Einträge mit der destrukturierenden Form, oder wählen Sie eine Sicht:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`: Unbekanntes Shape-Format

Eine Klausel `shape name = <format>` nennt ein Dokumentformat, das der Compiler nicht kennt. Raten ergäbe einen Shape, der stillschweigend nichts liest. Deshalb ist es ein Fehler, der die unterstützten Formate aufzählt.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Für ein Muster an Ort und Stelle schreiben Sie `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Berechtigungsfehler

Eine `tool`-Deklaration zieht mit einer `requires { ... }`-Klausel eine Grenze. Der Compiler leitet die Effekte des ganzen Rumpfs ab (auch durch gewöhnliche Funktionen hindurch) und vergleicht sie mit der Deklaration.

<!-- en: 506f57cf61 -->
### `E0077`: Das Tool hat einen nicht deklarierten Effekt

Der Rumpf hat einen Effekt, den die `requires`-Klausel nicht abdeckt. Die Meldung nennt den fehlenden Effekt, die aufgerufene Funktion und die Stelle des Aufrufs.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Entsteht der Effekt in einer tieferen Funktion des Programms, zeigt die Meldung die Aufrufe, die dorthin führen, zum Beispiel `calling app.Report.save -> onion.Files::writeText`.

Lösung: Fügen Sie die fehlende Berechtigung hinzu: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078`: Deklarierte Berechtigung, die der Rumpf nicht nutzen kann

Eine Berechtigung in `requires` bleibt ungenutzt: Nichts im Rumpf braucht sie. Eine ehrliche Grenze zählt nur auf, was wirklich geschieht.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Lösung: Entfernen Sie die ungenutzte Berechtigung.

<!-- en: 124a0adf71 -->
### `E0079`: Ungültige Berechtigung

Ein Eintrag in `requires` ist keine gültige Berechtigung: Der Effektname existiert nicht, ein Effekt ohne Parameter hat einen bekommen, oder das Argument nennt keinen Parameter des Tools.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Die Effekte sind `read write net exec env clock rand console unknown`; nur `read`, `write`, `net` und `exec` nehmen einen Parameter an.

<!-- en: 9d132cf860 -->
## Fehler der Null-Sicherheit

<!-- en: 9cbdf1d028 -->
### `E0057`: Typparameter kann null sein

Ein Typparameter `[T]` ohne Schranke kann mit einem nullable Typ instanziiert werden. Deshalb ist ohne Null-Prüfung oder eine Schranke, die null ausschließt, kein direkter Zugriff auf seine Mitglieder möglich.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Lösungen:
- Verwenden Sie `?.` / `?:` / `if x != null`.
- Deklarieren Sie eine Schranke, die null ausschließt: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070`: Nullable Wert ohne Null-Prüfung verwendet

Ein Wert eines nullable Typs (`T?`) wurde ungeprüft verwendet, wo `null` nicht erlaubt ist.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Beheben Sie das auf eine dieser Arten:

- `?.` oder `?[` für sicheren Zugriff
- `?:` für einen Standardwert
- `!!` für die Zusicherung, dass der Wert nicht null ist
- eine vorherige Prüfung: `if x != null { ... }`

Der Code umfasst diese Verwendungen eines nullable Wertes:

| Verwendung | Beispiel |
|---|---|
| Zugriff auf ein Mitglied, Indexzugriff | `x.length`, `b[i]`, `b[i] = v` |
| ein Operand | `n + 1`, `-n`, `n++`, `n += 1` |
| eine Bedingung oder ein `match`-Guard | `if flag { }` mit einem `Boolean?` |
| die Sammlung eines `foreach`, die Grenze eines Bereichs, die Größe eines Arrays | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| Destrukturierung | `val (a, b) = p` |
| der Wert eines `match`, außer ein Muster nimmt alles an | `s match { case "a" => 1 }` |
| `throw` oder eine Ressource von `try` | `throw e`, `try (val r = res) { }` |
| zuweisen, initialisieren oder zurückgeben, wo der Typ nicht nullable ist | `val s: String = name` |

`catch e: E?` ist ebenfalls E0070. Eine gefangene Ausnahme ist nie null, also entfernen Sie das `?`.

**Ein `var` auf oberster Ebene:** Die Null-Prüfung hilft nicht, wenn auch eine Funktion oder ein Lambda der Variablen zuweist. Sie könnte nach der Prüfung wieder `null` werden:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Kopieren Sie sie zuerst in ein `val` (`val t = s`) und prüfen Sie `t`.

<!-- en: 3efb4700d6 -->
### `E0081`: Ein Tool-Parameter kann nicht von der Kommandozeile gelesen werden

Die Kommandozeile eines `tool` entsteht aus seinen Parametern, also muss jeder aus einem Argument lesbar sein.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

Auch ein `String[]` ist E0081: Schreiben Sie `List[String]`. Eine Liste ohne Standardwert nimmt alle übrigen Argumente und muss deshalb der letzte Pflichtparameter sein. Mit einem Standardwert ist sie eine Option, die sich wiederholen lässt:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`: Doppelter Tool-Name

Zwei `tool` haben denselben Namen. Funktionen zu überladen ist erlaubt, aber die Kommandozeile wählt ein Tool **nur nach dem Namen** aus. Das zweite könnte nie aufgerufen werden, und `--contract` würde zwei gleichnamige zeigen, die nicht zu unterscheiden sind.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`: Zwei Parameter antworten auf dieselbe Option

Ein Optionsparameter eines `def main` mit automatischer CLI oder eines `tool` wird unter seinem eigenen Namen und in Kebab-Case angenommen (`makeSample` antwortet auf `--makeSample` und `--make-sample`). Teilen sich zwei Parameter eine Schreibweise, könnte einer nie gesetzt werden. Deshalb wird der zweite beim Kompilieren gemeldet.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Benennen Sie einen um. Positionsparameter (solche ohne Standardwert) haben keine Option und werden nicht geprüft.

<!-- en: e855469fd9 -->
### `E0094`: Die automatische CLI kann den Typ eines `main`-Parameters nicht lesen

Der Typ eines Parameters des `main` auf oberster Ebene ist weder ein unterstützter Skalar (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) noch ein Enum desselben Moduls noch eine `List` davon. Ein `String[]` ist als letzter Parameter erlaubt.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Verwenden Sie einen Skalar oder eine `List[String]`, um die restlichen Argumente zu sammeln (etwa `def main(cmd: String, files: List[String])`).

Ein Varargs-Parameter (`files: String...`) ist ebenfalls E0094: Schreiben Sie `files: String[]`. Ein `tool` meldet denselben Fehler als `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — Der `String[]`- oder `List`-Parameter von `main` steht an der falschen Stelle

Ein `String[]` oder eine `List` ohne Standardwert nimmt alle übrigen Argumente. Hier braucht noch ein anderer Parameter eines, oder ein `String[]` steht neben einer Option.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parameter | Wo er stehen darf |
|---|---|
| `args: String[]` | allein oder zuletzt nach Pflichtparametern |
| `files: List[String]` | als letzter der Pflichtparameter; Optionen dürfen danebenstehen |
| `tags: List[String] = []` | überall: eine Option, die sich wiederholen lässt |

Mit `args: List[String]` lässt sich das Beispiel kompilieren.

<!-- en: b00b3a1a24 -->
## try/catch-Fehler

<!-- en: d68ad4965a -->
### `E0083`: Unerreichbare catch-Klausel

Eine spätere `catch`-Klausel fängt denselben Typ wie eine frühere oder einen Untertyp davon und wird nie ausgeführt: Die frühere behandelt ihn zuerst.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Setzen Sie den spezifischeren Typ nach vorn, oder entfernen Sie die unerreichbare Klausel. Die Alternativen einer einzelnen Mehrfachklausel (`catch e: A | B`) werden nicht miteinander verglichen.

<!-- en: d1efabd4d9 -->
## Fehler bei Erweiterungsmethoden

<!-- en: 33b32a0268 -->
### `E0084`: Doppelte Erweiterungsmethode

Ein `extension`-Block hat zwei Methoden mit demselben Namen und denselben Parametertypen.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Lösung: Entfernen Sie eine oder benennen Sie sie um. Methoden mit verschiedenen Parametertypen sind gewöhnliche Überladungen.

<!-- en: bfa6cf332b -->
### `E0102`: Doppelter `extension`-Block für denselben Empfängertyp

Eine Datei hat zwei `extension`-Blöcke für genau denselben Empfängertyp.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Lösung: Setzen Sie die Methoden in einen Block. `extension List[Int]` und `extension List[String]` sind verschiedene Typen und dürfen nebeneinander stehen.

<!-- en: e5ecf3c965 -->
### `E0103`: `foreach (a, b)` über Elemente, die sich nicht zerlegen lassen

`foreach (a, b) in xs` durchläuft die Einträge einer `Map` (oder jeder Klasse mit eigenem `entrySet()`). Bei allem anderen zerlegt es jedes Element wie `val (a, b) = p`: einen Record, eine `Map.Entry`, eine `List` oder ein Array. Elemente eines anderen Typs ergeben diesen Fehler.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Lösung: Geben Sie dem ganzen Element einen Namen.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`: Überschreiben ändert einen primitiven Rückgabetyp

Eine Methode oder der Accessor einer Record-Komponente überschreibt eine geerbte Methode mit einem anderen Rückgabetyp, und einer der beiden Typen ist primitiv. Auf der JVM ist das kein Überschreiben, ein Aufruf über den Obertyp würde also die geerbte Methode ausführen.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Lösung: Verwenden Sie den geerbten Typ (`area: JInteger`), oder benennen Sie die Komponente oder Methode um.

<!-- en: 1c11eaf1bd -->
### `E0105`: Vertragsklausel bei ausgeschalteten Verträgen

Das Programm hat eine Klausel `requires`, `ensures`, `invariant` oder `history` und wurde mit `--contracts off` kompiliert. Ein stillschweigend ignorierter Vertrag wäre irreführend, deshalb ist es ein Fehler.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Lösung: Kompilieren Sie mit `--contracts check` (dem Standard), oder entfernen Sie die Klausel.

<!-- en: fd5bfdefd8 -->
### `E0106`: Ein Vertrag, der nicht rein ist

Ein Vertragsausdruck ruft etwas auf, das Ein-/Ausgabe macht, in den Speicher schreibt oder für das die Effektanalyse nicht bürgen kann. Ein Vertrag sagt, was gilt; er darf nichts ändern. Eine Methode des Programms darf aufgerufen werden, wenn sie rein ist.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Lösung: Rufen Sie eine reine Methode auf (`xs.size`, `xs.get(0)`), oder nehmen Sie diese Arbeit aus dem Vertrag heraus.

<!-- en: b0cd559f54 -->
### `E0107`: `old(...)` an der falschen Stelle

`old(e)` ist der Wert von `e` beim Eintritt in eine Methode. Diese Bedeutung hat es nur in einem `ensures` oder `history`. In einem `requires` oder `invariant` gibt es keinen früheren Zustand, auf den man blicken könnte.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Lösung: Verwenden Sie den Wert in einem `requires` direkt, oder verschieben Sie die Bedingung in ein `ensures`.

In einem Lambda ist `old(...)` auch in einem `ensures` oder `history` E0107: Der Eintrittswert liegt im Frame der Methode, und ein Lambda kann ihn nicht lesen (es kann `result` und die Parameter erfassen, aber nicht `old(...)`). Übergeben Sie den Wert als Argument:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`: Ein `history`, das keine Quasiordnung ist

Ein `history` verbindet zwei Zustände eines Objekts. Es muss reflexiv (`h(a, a)` gilt) und transitiv sein, damit das Prüfen jedes einzelnen Aufrufs das ganze Leben des Objekts prüft. `n == old(n) + 1` ist keines von beiden; `n > old(n)` ist nicht reflexiv.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Lösung: Verwenden Sie `x >= old(x)`, `x <= old(x)` oder `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109`: Ein Schreibzugriff, der ein `history` verletzen kann

`history n >= old(n)` sagt, dass `n` nie kleiner wird. Eine Methode, die `n` verringert, kann das verletzen. Eine Methode, die `n` eine Konstante zuweist, während eine andere `n` erhöht, ebenfalls.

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

Lösung: Entfernen Sie den Schreibzugriff, oder schwächen Sie das history ab.

- Ein Schreibzugriff in einem Lambda zählt auch.
- Ein history einer Unterklasse bindet auch die Methoden, die sie erbt. Überschreiben Sie diese Methode, oder deklarieren Sie das history in der Oberklasse.
- Kann der Compiler nicht entscheiden, ob ein Schreibzugriff das history einhält, gibt er die Warnung `W0024` aus.
- Ein Schreibzugriff über ein anderes Objekt (`o.n = 0`) ist `E0110`.

<!-- en: cc05e7944c -->
### `E0110`: `invariant` oder `history` über ein veränderliches Objekt, oder sein Feld über ein anderes Objekt geschrieben

Eine Klausel darf nur Felder nennen, deren Typ primitiv, `String`, ein Enum oder ein Record ist. Eine `List` oder ein anderes Objekt kann sich ändern, ohne dass diese Klasse davon erfährt.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Lösung: Nennen Sie ein Feld eines dieser Typen, oder rufen Sie eine reine Methode auf, die das Objekt liest.

Ein Feld, das eine Klausel nennt, darf nur über `this` geschrieben werden (`n` oder `this.n`):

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

Lösung: Rufen Sie eine Methode des anderen Objekts auf, oder setzen Sie den Wert in einem Konstruktor (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111`: `invariant` oder `history` in einer Klasse mit Java-Oberklasse

Eine Java-Oberklasse kann Methoden haben, die den Zustand ändern, und der Compiler kann sie weder beweisen noch überwachen. Erweitern Sie nur `Object` oder eine Onion-Klasse.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`: Ein history, das beim Ausführen des Codes verletzt wird

Der Solver fand einen Zustand, in dem eine Methode ein `history` verletzt, und das Ausführen des kompilierten Codes ab diesem Zustand bestätigt es. `n = n + 1` mit `history n >= old(n)` scheitert bei `n = 2147483647`, wo `n + 1` zu einer negativen Zahl wird.

Lösung: Fügen Sie ein `invariant` oder `requires` hinzu, das diesen Zustand ausschließt, oder schwächen Sie das history ab. Ein Gegenbeispiel, das beim Ausführen nicht scheitert, bleibt die Warnung `W0021`.

<!-- en: f355a3fad5 -->
### `E0113`: Ein geschlossenes Prädikat, das falsch ist

Der Build führt jedes `static def` oder `def` auf oberster Ebene aus, das `Boolean` zurückgibt und `ensures result` deklariert. Es muss `true` zurückgeben. Hat es Parameter, muss das für jeden Stichprobenwert gelten.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Lösung: Berichtigen Sie den Ausdruck oder den Code, den er prüft.

Der Build führt kein Prädikat aus, das etwas ausgibt, Ein-/Ausgabe macht, etwas mit unbekannten Effekten aufruft oder länger als 10 Sekunden braucht. Stattdessen gibt er die Warnung `W0023` aus, die sagt, wo der Effekt liegt. Alles, was die Ausführung erreichen kann, zählt: Überschreibungen, statische Initialisierer und Methoden wie `toString`, die die Bibliothek aufruft.

<!-- en: 6faa6b6a0a -->
### `E0114`: Ein `Shape`, der den Hin- und Rückweg nicht besteht

Jeder `onion.Shape` hat einen Vertrag: `parse(print(v))` muss für jeden Wert, den der Shape ausgeben kann, gleich `v` sein. Der Build zieht Stichproben aus dem Werttyp und prüft das. Kommt ein Wert nicht gleich zurück, ist das E0114, mit dem Wert und den `--contract-seed` / `--contract-samples` zum Nachstellen.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Lösung: Überschreiben Sie `printable`, um zu sagen, welche Werte der Shape ausgeben kann, oder berichtigen Sie `print` / `parse`. Ein Shape mit `canPrint() == false` schuldet nichts. Ein Typ, aus dem keine Stichproben möglich sind, ergibt die Warnung `W0022`, nie ein stilles Bestehen.

<!-- en: 5d6c0701a7 -->
### `E0115`: `super`-Aufruf einer abstrakten Methode

`super.f()` führt den Rumpf der Oberklasse aus. Ist `f` dort abstrakt, oder lässt eine abstrakte Klasse, die ein Interface implementiert, sie offen, gibt es keinen Rumpf zum Ausführen. Ohne diesen Fehler ließ sich der Aufruf kompilieren und warf `AbstractMethodError`.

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

Lösung: Rufen Sie die Überschreibung auf `this` auf (`f()`), oder geben Sie der Methode der Oberklasse einen Rumpf.

<!-- en: 9c1a85e213 -->
### `E0116`: Nicht verwandte Standardimplementierungen für eine Methode

Eine Klasse erfüllt zwei Interfaces, die derselben Methode einen Rumpf geben, und keines erweitert das andere. Die JVM kann nicht wählen; vor diesem Fehler ließ sich der Aufruf kompilieren und warf `AbstractMethodError`. Auch Java lehnt eine solche Klasse ab.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Lösung: Überschreiben Sie die Methode in der Klasse (`override def g(): Int = 1`). Eine von einer Oberklasse geerbte Methode oder eine Standardimplementierung in einem Interface, das die anderen erweitert, löst das Problem ebenfalls.

<!-- en: ab9821e3d9 -->
## Deklarationsfehler

<!-- en: f3e4cdb6aa -->
### `E0007`: Doppelte lokale Variable

Dieselbe lokale Variable wurde im selben Gültigkeitsbereich zweimal deklariert.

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

Lösung: Benennen Sie eine der Variablen um, oder entfernen Sie die überflüssige Deklaration.

<!-- en: ca95c1581d -->
### `E0008`: Doppelte Klasse

Zwei Klassen (oder Interfaces, Records oder Enums) auf oberster Ebene haben denselben Namen.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Lösung: Benennen Sie eine der Deklarationen um oder entfernen Sie sie.

<!-- en: 9ffbc65ab5 -->
### `E0009`: Doppeltes Feld

Eine Klasse deklariert dasselbe Feld zweimal.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Lösung: Entfernen Sie das doppelte Feld, oder geben Sie ihm einen anderen Namen.

<!-- en: f23ac022c7 -->
### `E0010`: Doppelte Methode

Eine Klasse hat zwei Methoden mit demselben Namen und denselben Parametertypen.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Lösung: Benennen Sie eine um, oder geben Sie ihr andere Parametertypen.

Eine Record-Komponente hat bereits einen Accessor, daher kann ein Record keine parameterlose Methode mit diesem Namen definieren:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Ein Record hat auch `equals(Object)`, `hashCode()` und `toString()`. Eine öffentliche oder geschützte Instanzmethode ersetzt die erzeugte. Eine private oder `static`-Methode ist E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`: Doppelter Konstruktor

Zwei Konstruktoren einer Klasse haben dieselben Parametertypen, daher ist keiner eine gültige Überladung des anderen.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Lösung: Geben Sie einem andere Parametertypen, oder entfernen Sie den doppelten.

<!-- en: c148f3113b -->
### `E0026`: Doppelte erzeugte Methode

Eine Klausel wie `shape doc = json` erzeugt eine Methode mit ihrem Namen, hier `doc()`. Diesen Namen verwendet schon der Accessor einer Komponente oder eine andere Klausel.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Lösung: Benennen Sie die Klausel oder die Komponente um.

<!-- en: efb4c3767e -->
### `E0029`: Doppelter Typparameter

Derselbe Name steht zweimal in der Typparameterliste einer Klasse, eines Interface oder einer Methode.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Lösung: Geben Sie den Typparametern verschiedene Namen.

<!-- en: 662b63bee2 -->
### `E0051`: Rückgabetyp erforderlich

Eine Funktion auf oberster Ebene oder eine Erweiterungsmethode gibt keinen Rückgabetyp an, und der Compiler kann ihn nicht ableiten. Das passiert oft, wenn die Funktion sich selbst aufruft und noch kein typisierter Rumpf vorliegt, aus dem er sich ableiten ließe.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Lösung: Schreiben Sie den Rückgabetyp, zum Beispiel `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052`: Lambda-Parameter braucht einen Typ

Ein Lambda-Parameter hat keine Typangabe, und der Kontext liefert dem Compiler keinen Funktionstyp, aus dem er ihn ableiten könnte.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Lösung: Geben Sie den Typ des Parameters an (`(x: Int) -> x + 1`), oder verwenden Sie das Lambda dort, wo sein Zieltyp bekannt ist, zum Beispiel als Argument einer Methode mit einem Parameter vom Funktionstyp.

<!-- en: 58e1e5abe8 -->
### `E0053`: Zyklischer Typalias

Zwei oder mehr `type`-Aliase verweisen aufeinander, und das Auflösen eines davon würde nie enden.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Lösung: Brechen Sie den Zyklus auf, indem mindestens ein Alias auf einen konkreten Typ zeigt.

<!-- en: 0d11da177b -->
### `E0054`: Doppelter Typalias

Derselbe `type`-Alias wird im selben Gültigkeitsbereich zweimal deklariert.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Lösung: Benennen Sie eine der Deklarationen um oder entfernen Sie sie.

<!-- en: b1e2d4b6dd -->
### `E0055`: Funktion braucht einen Rumpf

Eine Funktion auf oberster Ebene wurde ohne Rumpf deklariert (weder `{ ... }` noch `= expr`). Anders als eine Methode einer Klasse kann sie nie abstrakt sein, braucht also immer eine Implementierung.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Lösung: Geben Sie der Funktion einen Rumpf.

<!-- en: 7a8cf9c07e -->
### `E0085`: Statische Methode ohne Rumpf

Eine `static`-Methode hat keinen Rumpf. Abstrakt kann sie auch nicht sein, denn eine statische Methode wird nie überschrieben.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Lösung: Fügen Sie einen Rumpf hinzu, oder entfernen Sie `static`, um eine abstrakte Instanzmethode zu deklarieren.

<!-- en: 5f469477f0 -->
### `E0120`: Ungültige Annotationsdeklaration

Eine `annotation`-Deklaration verlangt etwas, das eine Klassendatei nicht aufnehmen kann: eine Komponente eines anderen Typs, einen Standardwert, der kein Literal dieses Typs ist, oder einen unbekannten Namen in `on` oder `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Lösung: Verwenden Sie einen primitiven Typ, `String`, `Class`, ein Enum, eine Annotation oder ein Array davon, und als Standardwert ein Literal dieses Typs.

<!-- en: fb56dad59e -->
### `E0096`: Private abstrakte Methode

Eine abstrakte Methode (ein `def` ohne Rumpf) ist privat. Das gilt für jedes Mitglied vor einem `public:`/`protected:`-Abschnitt und für alles unter `private:`. Eine private Methode lässt sich nicht überschreiben, also könnte keine Unterklasse sie implementieren. Die JVM lehnt die Kombination `ACC_PRIVATE|ACC_ABSTRACT` ab.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Lösung: Deklarieren Sie sie unter `public:` oder `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097`: Doppelte `instance` für dasselbe (Trait, Typ)

Zwei `instance`-Deklarationen geben demselben Typ denselben Trait.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Lösung: Entfernen Sie eine, oder fassen Sie sie zusammen. Ein primitiver Typ und sein Wrapper (`Int` und `Integer`) zählen als derselbe Typ.

<!-- en: 5ac0e0255f -->
### `E0098`: Ein ADT-Enum mischt gemeinsame Parameter mit `case`-Fällen

Ein Enum mit `case`-Fällen hat auch eigene Parameter. In einem solchen Enum deklariert jeder Fall seine eigenen Felder.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Lösung: Verschieben Sie die gemeinsamen Daten in die Fälle, oder entfernen Sie das Schlüsselwort `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121`: Feld oder Konstruktor im Rumpf eines `case`-Enums

Der Rumpf eines Enums mit `case`-Fällen deklariert ein `val`, ein `var` oder ein `def this`. Ein solches Enum wird zu einem sealed-Interface, das nur Methoden enthält. Früher wurde ein solches Mitglied ohne Fehler verworfen.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Lösung: Machen Sie aus der Konstante ein `static def` (`static def pi(): Double = 3.14`), und legen Sie Daten eines Falls in den Fall selbst.

<!-- en: 60272777b2 -->
### `E0122`: Shape-Klausel, die ein Enum nicht haben kann

Ein Enum mit `case`-Fällen kann einen `json`-Shape haben. Der Schlüssel `type` enthält den Namen des Falls. Folgendes lässt sich so nicht ausdrücken:

- ein anderes Format, wie `shape doc = yaml` oder `shape line = re"..."`
- ein Enum ohne `case`-Fälle
- ein Enum mit Typparametern
- ein Fall mit einem Feld namens `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Lösung: Schreiben Sie `shape doc = json`. Bei einem Enum aus einfachen Konstanten lesen Sie einen `String` und verwenden `Color::valueOf(name)`. Benennen Sie das Feld namens `type` um.

<!-- en: 2e83a4d051 -->
### `E0123`: Die Verwendung passt nicht zur Syntax

Ein Teil der Verwendung hat den falschen Syntaxtyp oder die falsche Form.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Lösung: Schreiben Sie die Form, die die Meldung zeigt. Siehe [Makros](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124`: Syntax nicht importiert

Eine Verwendung wie `1s` oder `retry!(...)` hat keine importierte Syntax, oder sie steht in derselben Datei, die sie definiert.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Lösung: Fügen Sie die Zeile `import syntax` hinzu. Definieren Sie eine Syntax in einer anderen Datei als der, die sie verwendet.

<!-- en: 87417a6960 -->
### `E0125`: Falsches `import syntax`

Ein `import syntax` nennt ein Modul oder eine Syntax, die es nicht gibt, oder zwei Importe liefern dieselbe Form.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Lösung: Importieren Sie eine davon mit ihrem Namen. Ein Import mit Namen geht `.*` vor.

<!-- en: d072237a41 -->
### `E0126`: Syntaxdefinition, die nicht funktionieren kann

Das Muster ist nicht lesbar, oder die Vorlage würde auf den Code rund um die Verwendung wirken.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Lösung: Folgen Sie der Meldung. Die Regeln stehen unter [Makros](../guide/macros.md#rules-for-a-definition).

<!-- en: a89eddaeab -->
### `E0127`: Von der Syntax abgelehnte Verwendung

Die Definition lehnt diese Verwendung mit einer eigenen Meldung ab, geschrieben mit `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Lösung: Tun Sie, was die Meldung sagt.

<!-- en: ba259976ac -->
### `E0128`: Implementierung einer Interface-Methode ist nicht öffentlich

Eine Methode, die eine Interface-Methode implementiert, ist `protected` oder `internal`. Ein Aufruf über das Interface könnte sie nicht erreichen.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Lösung: Verschieben Sie die Methode in einen `public:`-Abschnitt, oder entfernen Sie `internal`. Eine abstrakte Klasse darf sie behalten, wenn jede konkrete Unterklasse sie mit einer öffentlichen überschreibt.

<!-- en: 9ba45f8e94 -->
### `E0129`: Ein als Wert verwendetes `match` hat keinen Standardfall

Das Ergebnis eines `match` wird verwendet (zugewiesen, zurückgegeben oder übergeben), aber es gibt kein `case _ =>`. Passte kein Fall, gäbe es keinen Wert.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Lösung: Fügen Sie `case _ => ...` hinzu. Ein `match` über einen sealed-Typ, das alle Fälle aufzählt, braucht ihn nicht (fehlt einer, ist es E0042).

Ein Record-Muster, das in eine Komponente hineinsieht, deckt nur die Werte ab, die es annimmt. Die Meldung nennt einen, der fehlt:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`: Ein Feld bleibt ohne Wert

Ein Konstruktor kann enden, ohne dem Feld einen Wert zu geben. Später würde es als `null` gelesen, bei einem `val` auch als `0`.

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

Geprüft wird jedes `val` und jedes `var`, dessen Typ kein `null` zulässt. Ein `static`-Feld braucht seinen Wert in der Deklaration.

Beheben Sie das auf eine dieser Arten:

- Geben Sie den Wert in der Deklaration an: `var name: String = ""`.
- Weisen Sie dem Feld auf jedem Weg durch jeden Konstruktor zu. Ein Weg, der eine Ausnahme wirft, zählt nicht.
- Deklarieren Sie den Typ als `T?`, wenn `null` wirklich ein Wert des Feldes ist.

<!-- en: fbd5976025 -->
### `E0099`: Homogenes Enum mit Typparametern

Ein homogenes Enum (ohne `case`-Fälle) deklariert Typparameter. Es wird zu einem `java.lang.Enum` kompiliert, das auf der JVM nicht generisch sein darf. Nur ein ADT-Enum kann das sein (mit `case`-Fällen; es wird zu einem sealed-Interface und Records).

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Lösung: Entfernen Sie die Typparameter, oder wechseln Sie zu einem ADT-Enum (`case`), wenn jeder Fall wirklich ein eigenes Typargument braucht.

<!-- en: 1f468a4d41 -->
### `E0100`: Alternativen, die in einem `case` einen Namen binden

Ein `case` trennt Muster mit `|`, und eines davon bindet einen Namen: ein Typ-, Destrukturierungs- oder Regex-Muster oder ein einfacher Name. Passte eine andere Alternative, hätte dieser Name keinen Wert.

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

Lösung: Schreiben Sie für jede ein eigenes `case`:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Einfache Werte (`case 1 | 2 | 3 =>`) sind in Ordnung.

<!-- en: ff76f126c4 -->
### `E0101`: Lambda hat eine falsche Anzahl von Parametern

Die Parameterzahl des Lambdas entspricht nicht dem erwarteten Funktionstyp. Die Meldung nennt beide Zahlen und den erwarteten Typ.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Lösung: Schreiben Sie das Lambda mit den Parametern, die der Funktionstyp nimmt: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069`: Lokales val braucht einen Anfangswert

Ein lokales `val` wurde ohne Anfangswert deklariert (kein `= expr`). Anders als einem `var` kann man ihm später nichts zuweisen, man läse also nur die Standard-Null der JVM: einen Fehler, keinen Wert.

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

Lösung: Geben Sie in der Deklaration einen Anfangswert an (`val x: String = ...`), oder verwenden Sie `var`, wenn wirklich erst später zugewiesen werden muss. Ein `val`-Feld, das im Konstruktor initialisiert wird, ist nicht betroffen.

<!-- en: a1d1642401 -->
## Konstruktorfehler

<!-- en: 99d650a73b -->
### `E0087`: Sekundärer Konstruktor muss an den primären delegieren

Die Klasse hat einen primären Konstruktor: eine Parameterliste oder Argumente bei `extends`. Ein `def this` der Klasse delegiert nicht an ihn. Nur der primäre ruft die Oberklasse auf und speichert die `val`/`var`-Parameter.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Lösung: Fügen Sie die Delegation hinzu: `def this(x: Int) : this(x, 0) { }`.

Ein einziges `def this { ... }` ohne Parameter ist erlaubt. Es läuft, nachdem die Felder gesetzt sind; ein zweites ist E0087.

<!-- en: f19b908d54 -->
### `E0088`: Zyklus in der Konstruktordelegation

Zwei oder mehr Konstruktoren delegieren im Kreis aneinander, und kein Weg erreicht einen, der die Oberklasse aufruft. Bei `new` wäre das ein `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Lösung: Lassen Sie einen Konstruktor im Kreis nicht delegieren (oder, wenn die Klasse einen primären hat, an diesen delegieren).

<!-- en: 37275f48d7 -->
### `E0089`: Konstruktor im Rumpf eines Records oder Enums

Ein Record oder Enum hat genau einen Konstruktor, der aus seiner Komponenten- oder Parameterliste entsteht. Sein Rumpf kann keinen weiteren deklarieren.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Lösung: Verwenden Sie eine statische Fabrikmethode (`static def of(a: Int): R = new R(a, 0)`). Um die Komponenten eines Records zu prüfen, schreiben Sie ein einziges `def this { ... }` ohne Parameter und ohne `return`.

<!-- en: d18f2f6611 -->
### `E0090`: `this` vor der Delegation an einen anderen Konstruktor

Die Argumente von `: this(...)` oder `extends B(...)` verwenden `this` oder ein Feld. In diesem Moment gibt es das Objekt noch nicht.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Lösung: Übergeben Sie einen Parameter oder eine Konstante. Ein Lambda darf dort `this` verwenden, weil es später läuft.

<!-- en: 1c587532f1 -->
## Kontrollflussfehler

<!-- en: 8b356543ec -->
### `E0048`: break außerhalb einer Schleife

Ein `break` (mit oder ohne Label) steht außerhalb jeder Schleife.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Lösung: Verwenden Sie `break` nur in einer `while`-, `for`- oder `foreach`-Schleife.

<!-- en: 2f5b35350f -->
### `E0049`: continue außerhalb einer Schleife

Ein `continue` (mit oder ohne Label) steht außerhalb jeder Schleife.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Lösung: Verwenden Sie `continue` nur in einer `while`-, `for`- oder `foreach`-Schleife.

<!-- en: 4ea1d1bd5b -->
### `E0050`: Keine aktuelle Instanz im statischen Kontext

`this` wurde in einer `static`-Methode verwendet, in der es keine Empfängerinstanz gibt.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Lösung: Entfernen Sie `static`, oder übergeben Sie die Instanz als Parameter.

Auch `super` in einer `extension`-Methode ist E0050, mit eigener Meldung: Der Empfänger ist `this`, rufen Sie die Methode also auf ihm auf.

<!-- en: 6545da5cd9 -->
### `E0117`: `self` ist abgeschafft

`self` war eine andere Schreibweise für `this`. Es ist abgeschafft (RFC #2788), daher ergibt jedes `self` diesen Fehler. Alle `self` einer Datei werden auf einmal gemeldet. In statischem Code ersetzt E0117 den Code E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Lösung: Schreiben Sie `this`. `onion migrate <path>` schreibt jedes `self` in den angegebenen Dateien um, auch die in `#{...}` innerhalb von Strings.

<!-- en: 346985323d -->
### `E0118`: Ein Schritt eines do-Blocks ist kein Wert der Monade

In einem `do[M]`-Block müssen die rechte Seite jedes `x <- e` und jede einzelne Anweisung ein Wert von `M` sein. Der Code ist derselbe, welchen Typ der Schritt auch hat (früher war ein `void`-Schritt E0040 und jeder andere Typ E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Auch ein Schritt einer anderen Monade ist E0118: Ein `do`-Block arbeitet in einer einzigen Monade.

Lösung: Verpacken Sie den Wert (`x <- Option::some(42)`), oder binden Sie einen gewöhnlichen Wert mit `val` außerhalb des Blocks. Einen Nebeneffekt setzen Sie in den `yield`-Block: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119`: `sum` braucht eine `Numeric`-Instanz für den Elementtyp

`sum` funktioniert für Listen, deren Elemente eine `Numeric`-Instanz haben: `Int`, `Long`, `Double`, `Float`, `BigInteger` und `BigDecimal`. Ein anderer Typ (`Short`, `Number`, ein eigener) ist E0119. Früher sprach die Meldung von einem nicht vorhandenen Typ namens `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Lösung: `xs.sumBy { x -> x.doubleValue() }` für eine Summe vom Typ `Double`, oder deklarieren Sie `instance Numeric[Short] { ... }` nach `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058`: Label nicht gefunden

Ein `break`/`continue` mit Label nennt eines, das zu keiner umgebenden Schleife gehört.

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

Lösung: Geben Sie der Zielschleife ein Label (`outer: foreach ... { break outer }`), oder berichtigen Sie die Schreibweise des Labels.

<!-- en: 166a136a77 -->
## Fehler beim Musterabgleich

<!-- en: 53afec7fee -->
### `E0042`: Unvollständiges match

Ein `match` über einen sealed-Typ deckt nicht alle Fälle ab.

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
### `E0043`: Unbekanntes benanntes Argument

Ein Aufruf verwendete `name = value` mit einem Namen, der zu keinem Parameter der Methode, des Konstruktors oder der Funktion passt.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Lösung: Vergleichen Sie die Schreibweise des Namens mit der Deklaration.

<!-- en: 31235725fc -->
### `E0044`: Doppeltes Argument

Derselbe Parameter erhielt in einem Aufruf zwei Werte, zum Beispiel durch ein benanntes Argument, das ein schon angegebenes wiederholt.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Lösung: Entfernen Sie das wiederholte Argument.

<!-- en: eca6d47e80 -->
### `E0045`: Positionsargument nach einem benannten Argument

Ein Aufruf setzt ein Positionsargument hinter ein benanntes. Ab dem ersten benannten Argument müssen alle folgenden benannt sein; sonst ist unklar, zu welchem Parameter das Positionsargument gehört.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Lösung: Benennen Sie alle übrigen Argumente, oder verschieben Sie die Positionsargumente nach vorn.

<!-- en: 82b28f7ae2 -->
### `E0046`: Falsche Anzahl von Namen bei der Destrukturierung

Eine Deklaration `val`/`var (a, b, ...)` (oder ein verschachteltes Muster) nennt eine andere Anzahl von Variablen, als der Record Komponenten hat.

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

Lösung: Geben Sie so viele Namen an, wie der Record Komponenten hat.

<!-- en: cfe613d755 -->
### `E0047`: Kein Record-Typ

`val`/`var (a, b, ...) = expr` wurde mit einem Wert verwendet, dessen Typ kein Record ist; es gibt keine Komponenten, die sich nach Position binden ließen.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Lösung: Destrukturieren Sie einen Record, oder binden Sie den ganzen Wert mit einem gewöhnlichen `val`/`var`.

<!-- en: 642ae5ef31 -->
### `E0059`: Ungültiges Regex-Literal

Ein Literal `re"..."` (allein stehend, in einem `match case` oder in einer Klausel `from re"..."`) ist kein korrekter regulärer Ausdruck. Es wird beim Kompilieren geprüft, ein falsches Muster wirft also nicht erst zur Laufzeit `PatternSyntaxException`.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Lösung: Berichtigen Sie das Muster.

<!-- en: ccfba498e0 -->
### `E0131` — Ungültiges Zeitdauer-Literal

Der Text eines Literals `duration"..."` ist keine Zeitdauer.

```onion
val limit = duration"5 minutes"   // E0131
```

Lösung: Schreiben Sie Zahlen mit den Einheiten `w`, `d`, `h`, `m`, `s` und `ms`, von groß nach klein: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060`: Fanggruppen passen nicht zu den Namen

Ein Muster `case re"..." (b1, b2, ...)` (oder eine Klausel `record ... from re"..."`) hat eine andere Anzahl von Namen oder Komponenten als Fanggruppen.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Lösung: Geben Sie so viele Namen (oder Record-Komponenten) an, wie das Muster Fanggruppen hat.

<!-- en: c5e26879b8 -->
## Parserfehler

Syntaxfehler tragen keinen `E`-Code; sie nennen das gefundene Token und die erwarteten.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Warnungen

Anders als `E`-Codes lassen `W`-Codes die Kompilierung standardmäßig nicht scheitern (`--warn error` macht sie zu Fehlern). Sie lassen sich einzeln mit `--Wno` abschalten (den `--Wno`-Namen jedes Codes finden Sie unter [Compiler-Werkzeuge](../tools/compiler.md#-wno-codes)).

Ein mit **(reserved)** (reserviert) markierter Code ist deklariert und kann bei `--Wno` genannt werden, aber noch keine Compilerphase gibt ihn aus. Er kann also in keinem Build-Protokoll erscheinen.

| Code | Bedeutung |
|------|---------|
| `W0001` | unbenutzte Variable |
| `W0002` | unbenutzter Import (reserviert) |
| `W0003` | unerreichbarer Code |
| `W0004` | veraltete Funktion (reserviert) |
| `W0005` | verdeckte Variable |
| `W0006` | unbenutzter Parameter |
| `W0007` | leerer Block (reserviert) |
| `W0008` | überflüssiger Cast (reserviert) |
| `W0009` | möglicher Zugriff auf null (reserviert) |
| `W0010` | unnötige Typumwandlung (reserviert) |
| `W0011` | ungeprüfter Cast: `e as D`, wo die Laufzeitprüfung die Typargumente von D (`o as List[String]`) oder eine Typvariable D (`o as T`) nicht prüfen kann. Keine Warnung gibt es für einen Cast zu einem Obertyp, für Argumente, die alle `Object` sind, und für einen Cast zu einem Untertyp, dessen Argumente aus der Quelle folgen (`ls as ArrayList[String]`) |
| `W0012` | null einem Typ zugewiesen, der nicht nullable ist |
| `W0013` | verdächtige Syntax bei der String-Interpolation |
| `W0014` | Anweisungen auf oberster Ebene ignoriert, weil ein main definiert ist |
| `W0015` | geboxter Plattformwert wird implizit in einen primitiven Wert umgewandelt, der nicht null sein kann |
| `W0016` | eine Annotation `@TailRecursive` ist vorhanden, aber die Methode oder ihre Gruppe wechselseitiger Rekursion ließ sich nicht optimieren |
| `W0017` | die Datei `META-INF/onion/effect-table.txt` eines Bibliotheks-Jars ist fehlerhaft und wurde ganz ignoriert (Jar und Zeile werden genannt) |
| `W0018` | die Effekttabelle eines Bibliotheks-Jars nennt Klassen, die nicht im Jar sind; diese Einträge wurden ignoriert |
| `W0019` | das Ergebnis einer unveränderlichen Builder-Methode (`Http.Request.header`, ...) wird als Anweisung verworfen, der Aufruf bewirkt also nichts. Dasselbe gilt für die geänderte Kopie eines `String`, einer `List`, eines Werts aus `java.time` oder eines `BigDecimal`: `xs.sort()` und `s.trim()` lassen `xs` und `s` unverändert |
| `W0020` | Name und Parameterzahl einer `extension`-Methode stimmen mit einem vorhandenen Mitglied überein (eigen oder geerbt); das vorhandene Mitglied gewinnt immer, die Erweiterungsmethode wird also nie aufgerufen |
| `W0021` | eine Methode kann ein `history` verletzen: Der Solver fand ein Gegenbeispiel (eine Warnung, weil es auf einem Ganzzahlüberlauf beruhen kann, den das Programm nie erreicht) |
| `W0022` | der Vertrag eines Shape wurde nicht geprüft: Aus seinem Werttyp lassen sich keine Stichproben ziehen |
| `W0023` | der Build hat ein Vertragsprädikat nicht ausgeführt: Seine Effekte gehen über `mutate` hinaus (es gibt etwas aus, macht Ein-/Ausgabe oder ruft etwas mit `unknown` auf), oder es war nach 10 Sekunden nicht fertig. Ebenso ein `Shape`, dessen Prüfung von Hin- und Rückweg (`E0114`) Code mit einem solchen Effekt ausführen würde oder nicht rechtzeitig fertig war |
| `W0024` | eine Methode schreibt ein Feld, das ein `history` nennt, und keine Prüfung hat geklärt, ob das history weiter gilt: Das Feld ist kein `Int`, der Solver bildet den Methodenrumpf nicht ab, der Schreibzugriff steht in einem Lambda, der Beweis braucht ein `invariant` der Klasse (beim Kompilieren ist noch keines bewiesen, ein Konstruktor könnte es also verletzen), oder das history hat nicht die Form `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Dort garantiert nichts das history |
| `W0025` | eine Überschreibung kann den geerbten Vertrag verletzen: Der Solver fand ein Gegenbeispiel (eine Warnung, weil es auf einem Ganzzahlüberlauf beruhen kann, den das Programm nie erreicht) |
| `W0026` | `--contracts runtime` setzt eine Vertragsklausel zur Laufzeit nicht durch, mit Angabe des Grundes (eine Warnung, damit eine unbewachte Klausel nie stillschweigend durchgeht) |
| `W0027` | der Vertrag einer Methode wird ohne Prüfung angenommen (`@Trusted`): Ihr Rumpf wird nicht geprüft, und Aufrufer verlassen sich darauf; jede Verwendung wird aufgezählt |
| `W0028` | eine Methode kann ihr `ensures` verletzen: Der Solver fand Werte, bei denen der Rumpf mit falscher Klausel endet |
| `W0030` | eine Methode ohne `override` unterscheidet sich von einer geerbten konkreten Methode nur durch ein `?` oder das Boxing (`dec(k: Int?)` neben `Base.dec(k: Int)`, oder umgekehrt). Das ist eine eigene Überladung, und ein Aufruf über den Basistyp führt die Basismethode aus. Eine Überschreibung verwendet genau die Parametertypen der Basis: Fügen Sie `override` mit diesen hinzu (`override def dec(k: Int)`), oder benennen Sie die Methode um, damit sie getrennt bleibt |
| `W0031` | ein Platzhalterimport (`import { totally.nonexistent.pkg.* }`) nennt ein Paket ohne Klassen im JDK, im Klassenpfad oder im Quellcode. Prüfen Sie die Schreibweise, oder fügen Sie das Jar zum Klassenpfad hinzu. |
| `W0032` | wird nicht mehr ausgegeben. Eine Klasse, die ein `val` auf oberster Ebene liest, findet es jetzt mit seinem Wert vor, egal in welcher Datei das Programm startet. |
| `W0033` | ein Funktionstyp steht an einer Typposition als `Function1[A, B]` (oder `Function0[R]`, `Function2[A, B, R]`, ...). Das ist derselbe Typ wie `A -> B`, `() -> R`, `(A, B) -> R`; schreiben Sie die Pfeilform. `onion migrate` schreibt alle Stellen um. Beim vollen Namen `onion.Function1[...]` und in einem `import` wird nichts gemeldet. |
| `W0034` | `split` eines `String` nimmt einen regulären Ausdruck und bekommt ein einzelnes Sonderzeichen: `path.split(".")` ergibt gar keine Teile, und `split("\|")` trennt zwischen je zwei Buchstaben. Um am Zeichen selbst zu trennen, schreiben Sie `path.split(re"\.")`; auch das ergibt eine `List`. |

<!-- en: bf2566f419 -->
## Alle Diagnosecodes

Die vorigen Abschnitte erklären mit Beispielen die Codes, denen Sie am ehesten begegnen. Diese Tabelle zählt alle `E`- und `I`-Codes auf, sodass Sie jeden Code aus einem Build-Protokoll nachschlagen können. Zu den `W`-Codes siehe [Warnungen](#warnings).

| Code | Bedeutung |
|------|---------|
| `I0000` | interner Compilerfehler: ein Fehler im Compiler, nicht in Ihrem Programm |
| `E0000` | Typ … erwartet, aber Typ … verwendet |
| `E0001` | Operator … ist auf Typ … nicht anwendbar |
| `E0002` | Variable nicht gefunden |
| `E0003` | Klasse nicht gefunden |
| `E0004` | Feld ….… nicht gefunden |
| `E0005` | keine anwendbare Methode ….…(…) gefunden |
| `E0006` | mehrdeutige Methode |
| `E0007` | lokale Variable … zweimal definiert |
| `E0008` | Klasse … zweimal definiert |
| `E0009` | Feld ….… zweimal definiert |
| `E0010` | Methode ….…(…) zweimal definiert |
| `E0011` | globale Variable … zweimal definiert |
| `E0012` | Funktion …(…) zweimal definiert |
| `E0013` | Methode ….…(…) ist aus Klasse … nicht zugänglich |
| `E0014` | Feld ….… ist aus Klasse … nicht zugänglich |
| `E0015` | Klasse … ist aus Klasse … nicht zugänglich |
| `E0016` | die Vererbungsbeziehungen mit … bilden einen Zyklus |
| `E0018` | Klasse … hat eine unzulässige Vererbung: … |
| `E0019` | Methode ….… kann nicht aufgerufen werden |
| `E0020` | diese Methode kann keinen Wert zurückgeben |
| `E0021` | kein anwendbarer Konstruktor …(…) gefunden |
| `E0022` | mehrdeutiger Konstruktor |
| `E0023` | ein Interface ist erforderlich, aber Typ … wurde verwendet |
| `E0025` | Konstruktor …(…) zweimal definiert |
| `E0026` | erzeugte Methode ….…(…) zweimal definiert |
| `E0027` | Boxing ist für Typ … nicht möglich |
| `E0028` | zuweisbares Ziel erforderlich |
| `E0029` | Typparameter … zweimal definiert |
| `E0030` | Typ … nimmt keine Typargumente an |
| `E0031` | Typ … erwartet … Typargument(e), erhielt aber … |
| `E0032` | Typargument … muss ein Referenztyp sein |
| `E0033` | Methode ….… nimmt keine Typargumente an |
| `E0034` | Methode ….… erwartet … Typargument(e), erhielt aber … |
| `E0035` | Konflikt der JVM-Signaturen nach der Löschung: ….…… |
| `E0036` | Zuweisung an val … nicht möglich |
| `E0037` | Klasse … muss die abstrakte Methode …(…) implementieren oder als abstract deklariert werden |
| `E0038` | abstrakte Klasse … kann nicht instanziiert werden |
| `E0039` | Methode …(…) kann die final-Methode aus … nicht überschreiben |
| `E0040` | Methode … kann nicht auf dem primitiven Typ … aufgerufen werden |
| `E0041` | Typ … ist kein zulässiges Aufrufziel |
| `E0042` | unvollständiges match |
| `E0043` | unbekannter Parametername: … |
| `E0044` | doppeltes Argument: … |
| `E0045` | ein Positionsargument ist nach einem benannten Argument nicht erlaubt |
| `E0046` | falsche Anzahl von Namen im Destrukturierungsmuster |
| `E0047` | … ist kein Record-Typ oder existiert nicht |
| `E0048` | break ist nur in einer Schleife erlaubt |
| `E0049` | continue ist nur in einer Schleife erlaubt |
| `E0050` | keine aktuelle Instanz im statischen Kontext |
| `E0051` | Methode … braucht einen Rückgabetyp |
| `E0052` | Lambda-Parameter … braucht einen Typ |
| `E0053` | zyklischer Typalias: … |
| `E0054` | doppelter Typalias: … |
| `E0055` | Funktion … braucht einen Rumpf |
| `E0057` | ein Wert des Typparameters … kann null sein; direkter Zugriff ist nicht möglich |
| `E0058` | keine umgebende Schleife definiert das Label … |
| `E0059` | ungültiges Regex-Literal: … |
| `E0060` | das Muster hat … Fanggruppe(n), angegeben wurden aber … Name(n) |
| `E0061` | Komponente … hat den Typ …, der sich aus einer `…`-Klausel nicht gewinnen lässt |
| `E0062` | Komponente … hat den Typ …, den derive! nicht serialisieren kann |
| `E0063` | unbekannter derive!-Marker: `…` |
| `E0066` | der Raw-Typ … ist nicht erlaubt; geben Sie die Typargumente an (z. B. |
| `E0067` | Methode … kann das Ende ihres Rumpfs erreichen, ohne … zurückzugeben |
| `E0068` | Methode …(…) ist mit override markiert, überschreibt aber keine Methode einer Basisklasse oder eines Interface von … |
| `E0069` | lokales val … muss bei der Deklaration initialisiert werden |
| `E0070` | ein Wert vom Typ … kann null sein; direkter Zugriff ist nicht möglich |
| `E0071` | … ist eine Variable, kein Typ |
| `E0072` | abstrakte Methode … darf keinen Rumpf haben (er würde stillschweigend ignoriert) |
| `E0073` | foreach kann eine Map (…) nicht direkt durchlaufen |
| `E0076` | unbekanntes Shape-Format: `…` |
| `E0077` | Tool `…` führt hier `…` aus (Aufruf von …), deklariert es aber nicht |
| `E0078` | Tool `…` deklariert die Berechtigung `…`, aber nichts in seinem Rumpf kann sie nutzen |
| `E0079` | Tool `…` hat eine ungültige Berechtigung `…`: … |
| `E0081` | der Tool-Parameter lässt sich nicht von der Kommandozeile umwandeln |
| `E0082` | doppelter Tool-Name: `…` |
| `E0083` | diese catch-Klausel für … wird nie erreicht: Eine frühere für … behandelt ihn schon |
| `E0084` | doppelte Erweiterungsmethode …(…) für … |
| `E0085` | statische Methode … muss einen Rumpf haben |
| `E0086` | doppelte Record-Komponente … in … |
| `E0087` | Klasse … hat einen primären Konstruktor, also muss jedes `def this` an ihn delegieren |
| `E0088` | die Konstruktordelegation in … erreicht nie einen Konstruktor, der die Oberklasse aufruft |
| `E0089` | ein Record oder Enum kann kein `def this` deklarieren: … hat schon seinen kanonischen Konstruktor |
| `E0090` | `this` wird in den Delegationsargumenten eines Konstruktors verwendet, bevor das Objekt … existiert |
| `E0091` | … ist eine Klasse, keine Variable |
| `E0092` | primitiver Typ … kann nicht mit `new` instanziiert werden |
| `E0093` | die Parameter `…` und `…` von `…` würden auf dieselbe Option `--…` antworten |
| `E0094` | Parameter `…` von `main` hat den Typ …, der sich nicht aus einem Argument lesen lässt |
| `E0095` | `main` hat einen String[]- oder List-Parameter `…` an einer nicht unterstützten Stelle |
| `E0096` | abstrakte Methode … darf nicht privat sein |
| `E0097` | Instanz … ist schon definiert (höchstens eine je (Trait, Typ)) |
| `E0098` | Enum … mischt gemeinsame Parameter mit `case`-Fällen |
| `E0099` | Enum … kann keine Typparameter haben |
| `E0100` | dieses `case` verbindet mit `,` mehr als ein Typ-, Destrukturierungs-, Regex- oder Namensmuster |
| `E0101` | dieses Lambda nimmt … Parameter, der erwartete Funktionstyp … nimmt aber … |
| `E0102` | es gibt schon einen extension-Block für … (fassen Sie die Methoden eines Typs in einem Block zusammen) |
| `E0103` | `foreach (a, b) in ...` durchläuft die Einträge einer Map oder zerlegt Elemente, die Records, Einträge, Listen oder Arrays sind, aber dies ist … |
| `E0104` | …(): … kann ….…(): … nicht überschreiben (ist einer der Rückgabetypen primitiv, müssen beide gleich sein) |
| `E0105` | die `…`-Klausel ist ein Vertrag, und Verträge sind ausgeschaltet (kompilieren Sie mit `--contracts check`) |
| `E0106` | dieser Vertrag ruft … auf, das … (ein Vertrag darf weder Ein-/Ausgabe machen noch in den Speicher schreiben) |
| `E0107` | `old(...)` ist nur in einem `ensures` oder `history` erlaubt |
| `E0108` | dieses `history` ist keine Quasiordnung: … ist nicht zugleich reflexiv und transitiv |
| `E0109` | dieser Schreibzugriff kann das history … von … verletzen |
| `E0110` | ein `invariant` oder `history` nennt ein Feld mit einem veränderlichen Objekt, oder dieses Feld wird über ein anderes Objekt geschrieben |
| `E0111` | eine Klasse mit einem `invariant` oder `history` erweitert eine Java-Klasse |
| `E0112` | diese Methode verletzt das history …, wenn sie ab … läuft |
| `E0113` | das geschlossene Prädikat … ist …, wenn der Build es ausführt |
| `E0114` | Shape … verletzt seinen Vertrag über Hin- und Rückweg |
| `E0115` | `super.…(...)` ruft eine abstrakte Methode von … auf |
| `E0116` | Klasse … erbt ein Standard-…(…) von jedem aus …, und keines überschreibt die anderen |
| `E0117` | `self` ist abgeschafft; schreiben Sie `this` |
| `E0118` | die rechte Seite von `<-` (oder eine Anweisung) in einem do-Block muss ein Wert der Monade sein, aber dies ist … |
| `E0119` | `sum` braucht eine `Numeric`-Instanz für den Elementtyp: Int, Long, Double, Float, BigInteger und BigDecimal gehen; für andere schreiben Sie `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | Annotation …: unbekanntes Ziel, unbekannte retention, oder ein nicht erlaubter Komponententyp oder Standardwert |
| `E0121` | Enum … hat `case`-Fälle, sein Rumpf kann also nur Methoden deklarieren |
| `E0122` | Enum … kann nur einen json-Shape haben |
| `E0123` | hier wurde … erwartet, aber dies ist …. Die Form ist: … |
| `E0124` | … ist nicht importiert; fügen Sie `import syntax { … }` hinzu |
| `E0125` | diese Syntax gibt es nicht zu importieren, oder … könnte … oder … sein |
| `E0126` | Syntaxdefinition: Das Muster oder die Vorlage kann nicht funktionieren |
| `E0127` | die Meldung, die eine Syntaxdefinition mit `error("...")` gibt |
| `E0128` | Methode …(…) von … implementiert eine Methode des Interface … und muss daher öffentlich sein |
| `E0129` | dieses `match` wird als Wert verwendet und braucht daher ein `case _ =>` |
| `E0130` | Feld … bleibt ohne Wert |
| `E0131` | „…“ ist keine Zeitdauer |

<!-- en: 73c9499ed9 -->
## Siehe auch

- [Sprachspezifikation](specification.md)
- [Standardbibliothek](stdlib.md)
