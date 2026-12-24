<!-- en: 1bbcc0bc8b -->
# Bonjour, monde

Écrivons et exécutons votre premier programme Onion !

<!-- en: dc07e289ba -->
## Le classique Bonjour, monde

Créez un fichier nommé `Hello.on` :

```onion
println("Hello, World!")
```

C'est tout ! Cette seule ligne est un programme Onion complet.

<!-- en: 7f62667b08 -->
## Exécuter le programme

Il y a deux façons d'exécuter un programme Onion :

<!-- en: 2e5fd3af08 -->
### Méthode 1 : exécution directe avec `onion`

La commande `onion` compile et exécute votre programme en mémoire :

```bash
onion Hello.on
```

Résultat :
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Méthode 2 : compilation avec `onionc`

Compilez en fichiers `.class`, puis exécutez avec Java :

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Les instructions de `Hello.on` deviennent la classe `HelloMain`. `onion.jar` se trouve dans le répertoire où Onion est installé. Sous Windows, écrivez `;` au lieu de `:`.

<!-- en: 34f9ce5e40 -->
## Comprendre le code

```onion
println("Hello, World!")
```

- `println()` - Affiche une valeur et un saut de ligne. C'est la forme courte de `IO::println()`
- `IO` - Le module intégré d'entrées-sorties
- `::` - Appelle une méthode statique, comme `.` en Java
- `"Hello, World!"` - Un littéral de chaîne

<!-- en: 45d2dd9add -->
## Autres exemples

<!-- en: 0619721c19 -->
### Utiliser des variables

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Lire une saisie

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Exécutez-le :
```bash
onion greeting.on
```

Résultat :
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Avec une classe principale

Vous pouvez aussi écrire des programmes avec des définitions de classe explicites :

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

On retrouve ici la forme traditionnelle de la méthode main de Java.

<!-- en: 1af0271313 -->
## Arguments de la ligne de commande

La méthode `main` reçoit les arguments de la ligne de commande :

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

Exécutez avec des arguments :
```bash
onion ArgsDemo.on hello world 123
```

Résultat :
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Étapes suivantes

Vous avez écrit votre premier programme Onion. Continuez avec :

- [Démarrage rapide](quick-start.md) - Découvrir l'essentiel du langage
- [Syntaxe de base](../guide/basic-syntax.md) - Variables, types et opérateurs
