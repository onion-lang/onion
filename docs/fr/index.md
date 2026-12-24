<!-- en: 1466db9c49 -->
# Le langage de programmation Onion

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Des scripts qui deviennent des programmes.** Onion est un langage à typage statique qui s'exécute sur la JVM et appelle Java directement.

- **Commencez avec un seul fichier.** `onion hello.on` vérifie les types puis l'exécute. Un `main` typé est déjà une ligne de commande avec `--help`.
- **Faites-en un projet.** `onion init` ajoute un manifeste et des tests, et `onion add` apporte des bibliothèques Maven. Le langage reste le même.
- **Livrez-le.** [`onion package`](tools/project-cli.md#onion-package) produit un seul jar, qui n'a besoin que de Java.

<!-- en: 31c2a15e2b -->
## Points forts

- **Typage statique** - Les erreurs sont détectées à la compilation, avec une inférence de types locale
- **Sûreté face à null** - Types nullables (`T?`), appels sûrs (`?.`) et indexation sûre (`?[]`), Elvis (`?:`), assertion de non-nullité (`!!`), conversions intelligentes et génériques qui distinguent les types nullables
- **Types de données** - Enregistrements (génériques, déstructurables), enums porteurs de données et filtrage par motif, avec contrôle d'exhaustivité sur les hiérarchies scellées
- **Enregistrements bidirectionnels** - Une seule déclaration `record ... from re"..." derive!(Json, Yaml)` fournit la lecture et l'écriture, y compris en JSON et YAML, dans les *deux* sens
- **Spécifications à la compilation** - Le compilateur exécute les prédicats `ensures result` pendant la compilation. Des invariants comme `parse∘format == id` sont donc vérifiés par la machine
- **Classes concises** - Constructeurs primaires : `class Point(val x: Int, val y: Int)`
- **Classes de types** - `trait` / `instance`, avec passage de dictionnaires pour les génériques contraints (`sum[T: Numeric]`)
- **Orienté objet** - Classes, héritage, interfaces et surcharge de méthodes
- **Éléments fonctionnels** - Expressions lambda, fermetures et fonctions de première classe
- **Composition monadique** - Notation do pour les types Option, Result et Future
- **Programmation asynchrone** - Type Future intégré, avec des combinateurs fonctionnels
- **Interopérabilité avec Java** - Accès direct aux bibliothèques et frameworks Java
- **Cible JVM** - Compile vers un bytecode JVM efficace
- **Syntaxe concise** - Un code clair et lisible, avec les lambdas en fin d'appel

<!-- en: a82f5f74c7 -->
## Exemple rapide

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Premiers pas

- [Guide d'installation](getting-started/installation.md) - Installer Onion sur votre système
- [Tutoriel Bonjour, monde](getting-started/hello-world.md) - Votre premier programme Onion
- [Démarrage rapide](getting-started/quick-start.md) - L'essentiel du langage
- Vous venez de [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) ou [Python](guide/from-python.md) - Ce qui s'écrit autrement

<!-- en: 19d98fe2b1 -->
## Guide du langage

- [Vue d'ensemble](guide/overview.md) - Philosophie et conception du langage
- [Syntaxe de base](guide/basic-syntax.md) - Variables, opérateurs et expressions
- [Variables et types](guide/variables-and-types.md) - Système de types et annotations de type
- [Sûreté face à null](guide/null-safety.md) - Types nullables (`T?`) et opérateur d'appel sûr (`?.`)
- [Structures de contrôle](guide/control-flow.md) - if, while, for, foreach, match et notation do
- [Fonctions](guide/functions.md) - Définition de fonctions et expressions lambda
- [Expressions lambda](guide/lambda-expressions.md) - Fermetures et lambda en fin d'appel
- [Classes et objets](guide/classes-and-objects.md) - Programmation orientée objet
- [Héritage](guide/inheritance.md) - Sous-classes et implémentation d'interfaces
- [Collections](guide/collections.md) - Listes, tables associatives et opérations en chaîne intégrées
- [Classes de types](guide/type-classes.md) - `trait`, `instance` et génériques contraints
- [Interopérabilité avec Java](guide/java-interop.md) - Utiliser des bibliothèques Java
- [Shapes](guide/shapes.md) - Des frontières nommées : lire, écrire, et connaître toutes les raisons d'un échec de lecture
- [Scripts](guide/scripting.md) - Littéraux re""/file"", derive!, vérifications à la compilation, pipelines et ligne de commande automatique

<!-- en: 88af174a84 -->
## Travailler avec Onion

- [Tests](guide/testing.md) - Tests, doublures, serveurs et règles vérifiées à la compilation
- [Débogage](guide/debugging.md) - Rapports d'erreur, points d'arrêt et programmes qui se bloquent
- [Bases de données](guide/database.md) - Des enregistrements depuis SQL, transactions, pools et tests
- [En production](guide/production.md) - Docker, réglages, journaux, métriques, contrôles de santé et arrêt propre
- [Guide de style](guide/style.md) - Noms, mise en forme et choix entre plusieurs écritures

<!-- en: 43798aeac5 -->
## Exemples

- [Vue d'ensemble](examples/overview.md) - Recueil de programmes d'exemple
- [Programmes de base](examples/basic.md) - Bonjour, monde ; tableaux, boucles, entrées-sorties
- [Exemples orientés objet](examples/oop.md) - Classes, héritage, interfaces, délégation
- [Programmation fonctionnelle](examples/functional.md) - Lambdas, fermetures, récursion, notation do, Future
- [Scripts et ligne de commande](examples/scripting.md) - Arguments, exécution de processus, fichiers
- [JSON et HTTP](examples/json-http.md) - Lecture de JSON/YAML, bases du client HTTP
- [Asynchronisme et concurrence](examples/async.md) - Futures, composition asynchrone, notation do
- [Gestion des erreurs](examples/error-handling.md) - Option, Result, techniques de validation

<!-- en: e584aa913b -->
## Outils

- [Compilateur (onionc)](tools/compiler.md) - Compile les fichiers source Onion en fichiers .class
- [Lanceur de scripts (onion)](tools/script-runner.md) - Exécute directement les scripts Onion (compilation et exécution)
- [CLI de projet (onion new/build/run/test/clean)](tools/project-cli.md) - Projets à plusieurs fichiers, où la convention prime sur la configuration
- [REPL](tools/repl.md) - Console interactive pour expérimenter
- [Intégration continue](tools/github-actions.md) - Installer Onion dans GitHub Actions et vérifier chaque push

<!-- en: 7fb9521d8b -->
## Référence

- [Spécification du langage](reference/specification.md) - Spécification complète d'Onion
- [Bibliothèque standard](reference/stdlib.md) - IO, Option, Result, Future, etc.
- [Architecture du compilateur](reference/compiler-architecture.md) - Comment fonctionne le compilateur
- [Codes d'erreur](reference/error-codes.md) - Erreurs de compilation courantes et corrections
- [Effets](reference/effects.md) - Le vocabulaire des effets, leur table et `--effects`
- [Dans le compilateur](compiler/tail-call-optimization.md) - Optimisation des appels terminaux

<!-- en: f6a55f6c84 -->
## Contribuer

- [Guide de développement](contributing/development.md) - Comment contribuer à Onion
- [Compiler depuis les sources](contributing/building.md) - Construire le compilateur depuis les sources
- [Publication](RELEASING.md) - Processus de publication des versions

<!-- en: bc9b663c75 -->
## Notes de conception

- [Classes de types](design/type-classes.md) - `trait`/`instance`, cohérence et passage de dictionnaires
- [Conception des génériques](GENERICS_DESIGN.md) - Génériques fondés sur l'effacement de types
- [Niveau de qualité](quality-bar.md) - Indicateurs mesurables de qualité pratique

<!-- en: 8aff2b2923 -->
## Histoire du projet

Onion est né en Java en 2005. Aujourd'hui, le compilateur, les outils, les tests et le système de build sont écrits en Onion, et le compilateur compile ses propres sources. La bibliothèque d'exécution est elle aussi en Onion.

1. **Analyse syntaxique** - L'analyseur d'Onion, écrit à la main, produit un AST non typé.
2. **Réécriture** - Normalisation et transformation de l'AST
3. **Vérification des types** - Inférence de types, résolution des noms et des surcharges, construction de l'AST typé
4. **Optimisation des appels terminaux** - Transforme la récursion directe en boucles
5. **Optimisation de la récursion mutuelle** - Transforme les groupes `@TailRecursive` en machines à états
6. **Génération de code** - Produit le bytecode directement depuis l'AST typé, avec ASM
7. **Vérification des contrats** - Exécute des contrôles, comme les prédicats échantillonnés, sur les classes générées

<!-- en: dbec3506a8 -->
## Communauté

- [Dépôt GitHub](https://github.com/onion-lang/onion)
- [Suivi des tickets](https://github.com/onion-lang/onion/issues)
- [Guide de contribution](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Licence

Onion est un logiciel libre. Voir [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) pour les détails.

Ce logiciel inclut des logiciels développés par l'[Apache Software Foundation](http://www.apache.org/).
