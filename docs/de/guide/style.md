<!-- en: 58be0c6754 -->
# Stilrichtlinien

Wie Sie Onion so schreiben, dass andere es auf Anhieb lesen können. Um die Abstände kümmert sich `onion fmt`. Alles Übrige steht hier.

<!-- en: da5e860cd5 -->
## Namen

| Was | Wie | Beispiel |
|---|---|---|
| Klasse, Record, Interface, Enum, Trait | `UpperCamelCase`, ein Substantiv | `OrderStore` |
| Funktion, Methode, Variable, Parameter | `lowerCamelCase` | `findOrder`, `lineCount` |
| Konstante (`static val`), Enum-Konstante | `UPPER_CASE` | `MAX_RETRIES` |
| Typparameter | ein Großbuchstabe | `T`, `K`, `V` |
| Modul | Kleinbuchstaben, mit Punkten | `shop.orders` |
| Datei | Kleinbuchstaben; nach dem Inhalt, nicht eine Datei pro Klasse | `orders.on` |
| Testdatei | derselbe Name mit `_test` | `orders_test.on` |

- Eine Funktion, die mit Ja oder Nein antwortet, liest sich wie eine Frage: `isEmpty`, `hasNext`.
- In einem Muster führt ein kleiner Anfangsbuchstabe einen neuen Namen ein, ein großer vergleicht. Halten Sie sich daher an diese Regeln, sonst tut `case limit =>` nicht, wonach es aussieht.

<!-- en: 26de7d6002 -->
## Layout

- Rücken Sie um 2 Leerzeichen ein. Halten Sie Zeilen bei höchstens 120 Zeichen.
- Lassen Sie Semikolons weg.
- Setzen Sie `public:` und `private:` auf die Ebene der Klasse. Member vor dem ersten sind privat.
- Schreiben Sie nach `=` einen einzigen kurzen Ausdruck. Verwenden Sie für alles Längere geschweifte Klammern.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Die einfache Form wählen

| Situation | Schreiben Sie |
|---|---|
| Ein Wert, der sich nicht ändert | `val`. Verwenden Sie `var` nur, wenn Sie erneut zuweisen |
| Der Typ geht aus der rechten Seite hervor | `val name = "ann"`, ohne den Typ |
| Eine öffentliche Funktion | Immer ihre Parametertypen und ihren Rückgabetyp |
| Daten | Ein `record`, keine Klasse mit Feldern |
| Eine von mehreren Arten | Ein `sealed interface` oder ein `enum` mit `case`, dazu `match` |
| Aus einer Liste eine andere machen | `map`, `filter`, `fold` |
| Für jedes Element etwas tun | `foreach` |
| Eine Hilfsfunktion, die keinen Zustand braucht | Eine Funktion auf oberster Ebene, keine Klasse aus `static`-Methoden |
| Text mit Werten darin | `"#{name}: #{count}"`, nicht `+` |

<!-- en: 7fff87fb20 -->
## Fehlende Werte und Fehler

| Situation | Schreiben Sie |
|---|---|
| Ein Wert darf fehlen, und der Aufrufer weiß, warum | Geben Sie `T?` zurück |
| Der Aufrufer muss wissen, was schiefging | Geben Sie `Result[T, E]` zurück |
| Etwas von außen einlesen | Ein Shape, das ein `Outcome` mit allen Gründen liefert |
| Das Programm selbst ist falsch oder kann nicht weiterlaufen | `throw` |

- Verwenden Sie `!!` nur dort, wo Sie sagen können, warum der Wert da ist. Meist ist `?:`, `?.` oder `if x != null` besser.
- Fangen Sie die Exception ab, die Sie behandeln können. Ein `catch e: Exception` gehört an den Rand des Programms, wo es protokolliert wird.
- Lassen Sie ein `catch` nie leer.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Projekte

- **Beginnen Sie jede Datei mit einem `module`,** sobald das Projekt mehr als ein paar davon hat. Zwei Dateien mit einer Klasse gleichen Namens kommen sich dann nicht in die Quere.
- **Teilen Sie nach Thema auf:** `shop.orders`, `shop.billing`. Nicht nach Art, wie `models` und `utils`.
- **Übergeben Sie, was eine Klasse braucht,** ihrem Konstruktor: die Datenbank, die Uhr. Tests können es dann [ersetzen](testing.md#replace-what-a-test-cannot-use).
- **Halten Sie `src/main.on` kurz.** Es liest die Einstellungen, setzt die Teile zusammen und startet sie.
- **`internal`** verbirgt ein Member oder eine Klasse vor anderen Modulen.

<!-- en: 06d4d2e255 -->
## Kommentare

- Sagen Sie warum, nicht was. Das Was sagt der Code.
- `/** ... */` vor einer öffentlichen Klasse oder Funktion ist ihre Dokumentation. `onion doc` und der Editor zeigen sie. Der erste Satz sollte für sich allein stehen können.

<!-- en: 9a5adedeaa -->
## Die Werkzeuge prüfen lassen

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Beheben Sie eine Warnung, statt sie zu verstecken. Wo sie falsch ist, schalten Sie mit `--Wno` und ihrem Code nur diese eine Art ab.

<!-- en: 7cbbafe8aa -->
## Nächste Schritte

- [Testen](testing.md)
- [Null-Sicherheit](null-safety.md)
- [Klassen und Objekte](classes-and-objects.md)
