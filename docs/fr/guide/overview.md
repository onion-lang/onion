<!-- en: cc47cf2bc1 -->
# Vue d'ensemble du langage

**Des scripts qui deviennent des programmes.** Onion est un langage à typage statique qui s'exécute sur la JVM et appelle Java directement.

Si vous avez déjà écrit du Java, du Kotlin ou du Scala, l'essentiel de cette page vous semblera familier : classes, interfaces, génériques et lambdas fonctionnent comme vous l'attendez. Cette page parcourt rapidement ce terrain pour vous amener à ce qui est différent.

<!-- en: a4292f086d -->
## À quoi sert Onion

Onion est fait pour les programmes qui commencent petits et ne le resteront peut-être pas. Le langage est le même à toutes les tailles :

| Étape | Ce que vous faites | Ce que vous obtenez |
|---|---|---|
| Script | `onion report.on` | Un fichier aux types vérifiés ; un `main` typé lui donne des options et `--help` |
| Projet | `onion init`, `onion test`, `onion add` | Plusieurs fichiers, des tests, des bibliothèques Maven |
| Publication | `onion package` | Un jar qui s'exécute avec Java seul |

Voir [Scripts](scripting.md) pour la première étape et la [CLI de projet](../tools/project-cli.md) pour les deux autres.

<!-- en: 161115a6e2 -->
## Lire des données externes

Les scripts comme les services lisent du texte venu de l'extérieur. La plupart des langages vous remettent une `String` à la frontière (une ligne de journal, un corps JSON, un argument de ligne de commande) et vous laissent le reste. Onion vous demande de décrire cette frontière une seule fois, et tire de cette description la lecture, l'écriture, le signalement des échecs et la CLI.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Un journal de mille lignes dont cinq sont abîmées vous donne 995 enregistrements **et** les cinq lignes illisibles. La plupart des outils vous donnent 995 enregistrements, sans rien dire de l'existence des cinq autres.

Cette idée est présentée dans [Shapes](shapes.md). Tout ce qui suit relève du langage ordinaire.

<!-- en: acae06ca32 -->
## Objectifs de conception

1. **Un seul langage à toutes les tailles** - un script devient un projet sans être réécrit
2. **Sûreté du typage statique** - les erreurs sont détectées à la compilation, et le code reste concis
3. **Des frontières honnêtes** - un échec de lecture de données externes est une valeur qui dit où et pourquoi
4. **Interopérabilité avec Java** - utilisez n'importe quelle bibliothèque Java sans adaptateur
5. **Vérifié à la compilation** - les prédicats marqués `ensures result` s'exécutent pendant la compilation
6. **Performances de la JVM** - un environnement d'exécution éprouvé, sans autre machine virtuelle à installer

<!-- en: 151398199e -->
## Caractéristiques du langage

<!-- en: aafcba754a -->
### Typage statique

Chaque variable et chaque expression a un type connu à la compilation :

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

Le système de types comprend :
- Types primitifs : `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Types référence : classes et interfaces
- Types tableau : `Type[]`
- Type nul : traitement particulier des valeurs `null`
- Type vide : `Nothing` pour les expressions qui ne rendent jamais la main

<!-- en: 1c93b55d80 -->
### Orienté objet

Onion prend pleinement en charge la programmation orientée objet :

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

Fonctionnalités :
- **Classes** - Encapsulation des données et du comportement
- **Héritage** - Héritage simple des classes, implémentation de plusieurs interfaces
- **Polymorphisme** - Redéfinition et surcharge des méthodes
- **Contrôle d'accès** - Visibilité publique ou privée
- **Interfaces** - Contrats abstraits

<!-- en: 9a23d6d805 -->
### Éléments fonctionnels

Bien qu'il soit avant tout orienté objet, Onion offre des fonctionnalités de programmation fonctionnelle :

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

Fonctionnalités :
- **Expressions lambda** - Fonctions anonymes avec la syntaxe `(params) -> { body }`
- **Fermetures** - Fonctions qui capturent les variables de la portée englobante
- **Fonctions de première classe** - Fonctions utilisées comme valeurs grâce aux interfaces `Function0` à `Function10`

<!-- en: cfb1f49d72 -->
### La JVM pour cible

Onion compile directement en bytecode JVM :

- Les fichiers `.class` compilés sont des classes JVM ordinaires
- Ils peuvent être réunis dans un JAR avec des classes Java
- Ils héritent des performances de la JVM
- Tout l'écosystème Java est accessible

<!-- en: fe13ae686a -->
### Interopérabilité avec Java

Un accès direct et sans friction à Java :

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

Points clés :
- Importez des classes Java avec `import { }`
- Créez des objets Java avec `new`
- Appelez les méthodes Java normalement
- Implémentez des interfaces Java
- Étendez des classes Java
- Utilisez `::` pour accéder aux méthodes statiques

<!-- en: 497e26b67d -->
## Modèle de compilation

Le compilateur Onion suit une architecture en plusieurs phases :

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
### Modes de compilation

1. **Compilation de fichiers** (`onionc`) - Produit des fichiers `.class`
2. **Exécution de scripts** (`onion`) - Compile en mémoire et exécute aussitôt
3. **REPL interactif** (`onion repl`) - Évalue des expressions de façon interactive

<!-- en: 05a2f2643c -->
## Aperçu de la syntaxe

<!-- en: 9ef152a93b -->
### Champs avec `val` / `var`

Déclarez les champs avec `val` (immuable) ou `var` (modifiable) et accédez-y par `this.field` :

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
### Annotations de type avec `:`

Les types s'écrivent après un deux-points. Les déclarations locales peuvent omettre le type quand une valeur initiale est donnée :

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Accès statique avec `::`

Les méthodes et champs statiques utilisent `::` :

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

Les importations statiques par défaut rendent certains membres de classe accessibles sans `::` (par exemple `println("Hello")`, qui vient de `onion.IO`). Cet ensemble est volontairement restreint : des fonctions utilitaires pures, et `onion.IO` comme seule exception pour la console. Une ligne qui a des effets se reconnaît donc au premier coup d'œil : `Files::readText`, `Http::get`, `DateTime::now` et `System::exit` doivent être écrits avec leur classe, ou importés explicitement avec `import { onion.Files::* }` (une classe entière) ou `import { java.lang.System::exit }` (un seul membre). La liste se trouve dans `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Conversion de type avec `as`

Les conversions de type utilisent l'opérateur `as` :

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Filtrage par motif avec `match`

Un filtrage par motif dans le style de switch :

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
## Quelles différences avec Java ?

| Fonctionnalité | Java | Onion |
|---------|------|-------|
| Déclaration de champ | `Type field` | `val/var field: Type` |
| Déclaration de variable | `Type variable` | `val/var variable[: Type] = value` |
| Accès statique | `Class.method()` | `Class::method()` |
| Conversion de type | `(Type) value` | `value as Type` |
| Syntaxe des lambdas | `(x) -> x + 1` | `x -> x + 1` |
| Filtrage par motif | `switch` (Java 14+) | `match` |
| Ajout à une liste | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Limites actuelles

1. **Robustesse** - Le compilateur s'impose de ne jamais planter ni mal compiler, à l'aide d'un fuzzer par mutation, d'un corpus de cas reproduisant des plantages et de tests de justesse du code généré ; si vous rencontrez malgré tout un plantage ou une mauvaise compilation, signalez-le avec un exemple minimal
2. **Génériques à effacement de types** - Aucune information de type à l'exécution ; les arguments de type sont invariants (ni variance ni jokers)
3. **Optimisation des appels terminaux** - Couvre l'autorécursion directe et mutuelle, pas le style général par passage de continuation
4. **Diagnostics** - Certaines erreurs sont signalées dans une phase plus tardive que l'idéal

Les exemples du répertoire `run/` sont vérifiés : ils compilent et s'exécutent correctement.

<!-- en: 09b2a7b422 -->
## Étapes suivantes

- [Syntaxe de base](basic-syntax.md) - Apprendre les fondamentaux
- [Classes et objets](classes-and-objects.md) - Programmation orientée objet
- [Interopérabilité avec Java](java-interop.md) - Travailler avec des bibliothèques Java
