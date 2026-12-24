<!-- en: 1bbcc0bc8b -->
# Hallo Welt

Schreiben wir Ihr erstes Onion-Programm und führen es aus!

<!-- en: dc07e289ba -->
## Das klassische Hallo Welt

Legen Sie eine Datei namens `Hello.on` an:

```onion
println("Hello, World!")
```

Das war's! Diese eine Zeile ist ein vollständiges Onion-Programm.

<!-- en: 7f62667b08 -->
## Das Programm ausführen

Onion-Programme lassen sich auf zwei Arten ausführen:

<!-- en: 2e5fd3af08 -->
### Methode 1: direkt mit `onion`

Der Befehl `onion` kompiliert Ihr Programm im Speicher und führt es aus:

```bash
onion Hello.on
```

Ausgabe:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Methode 2: kompilieren mit `onionc`

Kompilieren Sie zu `.class`-Dateien und starten Sie mit Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Aus den Anweisungen von `Hello.on` wird die Klasse `HelloMain`. `onion.jar` liegt in dem Verzeichnis, in dem Onion installiert ist. Unter Windows schreiben Sie `;` statt `:`.

<!-- en: 34f9ce5e40 -->
## Den Code verstehen

```onion
println("Hello, World!")
```

- `println()` - Gibt einen Wert und einen Zeilenumbruch aus. Es ist die Kurzform von `IO::println()`
- `IO` - Das eingebaute Modul für Ein- und Ausgabe
- `::` - Ruft eine statische Methode auf, wie `.` in Java
- `"Hello, World!"` - Ein String-Literal

<!-- en: 45d2dd9add -->
## Weitere Beispiele

<!-- en: 0619721c19 -->
### Variablen verwenden

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Eingaben lesen

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Ausführen:
```bash
onion greeting.on
```

Ausgabe:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Mit einer Hauptklasse

Sie können Programme auch mit ausdrücklichen Klassendefinitionen schreiben:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Das entspricht dem üblichen Muster der main-Methode in Java.

<!-- en: 1af0271313 -->
## Kommandozeilenargumente

Die Argumente der Kommandozeile erhalten Sie über die Methode `main`:

```onion
class ArgsDemo {
  public:
    static def main(args: String[]): void {
      println("Number of arguments: " + args.length)
      for var i: Int = 0; i < args.length; i = i + 1 {
        println("Arg " + i + ": " + args[i])
      }
    }
}
```

Mit Argumenten ausführen:
```bash
onion ArgsDemo.on hello world 123
```

Ausgabe:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Nächste Schritte

Ihr erstes Onion-Programm steht. Weiter geht es mit:

- [Schnellstart](quick-start.md) - Das Wesentliche der Sprache lernen
- [Grundlegende Syntax](../guide/basic-syntax.md) - Variablen, Typen und Operatoren
