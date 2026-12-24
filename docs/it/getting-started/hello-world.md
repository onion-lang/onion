<!-- en: 1bbcc0bc8b -->
# Hello World

Scriviamo ed eseguiamo il tuo primo programma Onion!

<!-- en: dc07e289ba -->
## Il classico Hello World

Crea un file chiamato `Hello.on`:

```onion
println("Hello, World!")
```

Tutto qui! Questa sola riga è un programma Onion completo.

<!-- en: 7f62667b08 -->
## Eseguire il programma

Ci sono due modi per eseguire i programmi Onion:

<!-- en: 2e5fd3af08 -->
### Metodo 1: esecuzione diretta con `onion`

Il comando `onion` compila ed esegue il programma in memoria:

```bash
onion Hello.on
```

Output:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Metodo 2: compilazione con `onionc`

Compila in file `.class` ed esegui con Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Le istruzioni di `Hello.on` diventano la classe `HelloMain`. `onion.jar` è nella cartella in cui è installato Onion. Su Windows scrivi `;` al posto di `:`.

<!-- en: 34f9ce5e40 -->
## Capire il codice

```onion
println("Hello, World!")
```

- `println()` - Stampa un valore e va a capo. È la forma breve di `IO::println()`
- `IO` - Il modulo di I/O integrato
- `::` - Chiama un metodo statico, come `.` in Java
- `"Hello, World!"` - Un letterale stringa

<!-- en: 45d2dd9add -->
## Altri esempi

<!-- en: 0619721c19 -->
### Usare le variabili

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Leggere l'input dell'utente

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Eseguilo:
```bash
onion greeting.on
```

Output:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Con una classe principale

Puoi anche scrivere programmi con definizioni di classe esplicite:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Questo segue lo schema tradizionale del metodo main di Java.

<!-- en: 1af0271313 -->
## Argomenti da riga di comando

Accedi agli argomenti da riga di comando tramite il metodo `main`:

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

Esegui con argomenti:
```bash
onion ArgsDemo.on hello world 123
```

Output:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Passi successivi

Ora che hai scritto il tuo primo programma Onion, continua con:

- [Guida di avvio rapido](quick-start.md) - Impara le funzioni essenziali del linguaggio
- [Sintassi di base](../guide/basic-syntax.md) - Variabili, tipi e operatori
