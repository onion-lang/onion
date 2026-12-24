<!-- en: 69d107ead3 -->
# Vue d'ensemble des exemples

Ce chapitre propose des exemples pratiques de programmes Onion qui illustrent diverses fonctionnalités du langage et des modèles de programmation.

<!-- en: 2a2ceffcb7 -->
## Programmes d'exemple

Tous les exemples se trouvent dans le répertoire `run/` du dépôt Onion.

<!-- en: 19d2911712 -->
### Programmes de base

- [Hello World](basic.md#hello-world) - Affichage simple
- [Tableaux](basic.md#arrays) - Manipuler des tableaux
- [Saisie utilisateur](basic.md#user-input) - Lire une saisie

<!-- en: 08d4ee40f5 -->
### Exemples orientés objet

- [Classes et objets](oop.md#classes-and-objects) - Bases de la programmation objet
- [Héritage](oop.md#inheritance) - Étendre des classes
- [Interfaces](oop.md#interfaces) - Implémenter des interfaces

<!-- en: 84f18d4ab0 -->
### Programmation fonctionnelle

- [Expressions lambda](functional.md#lambda-expressions) - Fonctions anonymes
- [Fermetures](functional.md#closures) - Capturer des variables
- [Récursivité](functional.md#recursion) - Algorithmes récursifs

<!-- en: 27c761c8b3 -->
### Cas pratiques

- [Scripts et ligne de commande](scripting.md) - Arguments, exécution de processus, lecture et écriture de fichiers
- [JSON et HTTP](json-http.md) - Analyse de JSON/YAML, bases du client HTTP
- [Asynchronisme et concurrence](async.md) - Futures, composition asynchrone, notation do
- [Gestion des erreurs](error-handling.md) - Option, Result, modèles de validation

<!-- en: cc749e2e5d -->
## Exécuter les exemples

<!-- en: 428f5d09ae -->
### Avec le lanceur de scripts

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Compiler et exécuter

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Les instructions de `Hello.on` deviennent la classe `HelloMain`. `onion.jar` se trouve dans le répertoire où Onion est installé. Sous Windows, écrivez `;` au lieu de `:`.

<!-- en: 1a6edeabfd -->
## Index des exemples

| Fichier | Description | Sujets abordés |
|------|-------------|----------------|
| `Hello.on` | Hello World | Entrées-sorties de base |
| `Array.on` | Opérations sur les tableaux | Tableaux, boucles |
| `StringCat.on` | Concaténation de chaînes | Chaînes, tableaux |
| `ReadLine.on` | Saisie utilisateur | Entrées-sorties, chaînes |
| `List.on` | Listes dynamiques | ArrayList, opérateur `<<` |
| `Foreach.on` | Boucle foreach | Itération, collections |
| `Match.on` | Filtrage par motif | Expression `match` |
| `LineFilter.on` | Filtrage avec des lambdas | Lambdas, fermetures |
| `LineCounter.on` | Traitement de fichiers | Récursivité, entrées-sorties |
| `Factorial.on` | Récursivité | Fonctions récursives |
| `Primes.on` | Crible d'Ératosthène et factorisation | Tableaux de booléens, boucles for/while |
| `Delegation.on` | Modèle de délégation | Interfaces, forward |
| `Calculator.on` | Calculatrice graphique | Swing, gestion d'événements |
| `Bean.on` | Modèle JavaBean | Sérialisation, getters/setters |
| `OrderReport.on` | Un flux de données plus grand | Enregistrements, énumérations, opérations enchaînées sur les collections |
| `DeptReport.on` | Regroupement et agrégation de CSV | Csv, enregistrements, `groupBy`, Stats |
| `ExprEval.on` | Évaluateur d'expressions | Interfaces, polymorphisme |
| `AdtExpr.on` | Évaluateur d'expressions sous forme d'énumération ADT | `case` d'une `enum`, `match`, exhaustivité |
| `StatsApp.on` | Traitement statistique | Génériques, méthodes d'extension |
| `TodoManager.on` | Gestionnaire de tâches | Enregistrements, énumérations, méthodes d'extension |
| `ShapeProcessor.on` | Formes géométriques | Héritage, méthodes d'extension |
| `TextAnalyzer.on` | Statistiques de texte | Méthodes d'extension de String/List |
| `WordStats.on` | Statistiques de fréquence des mots | Chaînes, `countBy`, enregistrements |
| `LogSummary.on` | Analyse de journaux à partir d'un shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | Ligne de commande et fichier de configuration | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | Client JSON et HTTP | Http, Json, enregistrements |
| `AsyncDownloader.on` | Futures concurrents | Future, notation do |
| `ShellPipeline.on` | Pipeline de processus du shell | Proc, lecture et écriture de fichiers |
| `ResultValidation.on` | Validation avec erreurs | Option, Result |
| `StaticImports.on` | Importation de méthodes statiques | `import { Class::method }` |
| `UnitConverter.on` | Convertisseur d'unités en ligne de commande | Méthodes d'extension, Args |
| `SetOperations.on` | Algèbre des ensembles | Méthodes de `Set` (union, intersection, différence) |
| `PrimitivePredicate.on` | Filtrage avec un prédicat de type primitif | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Interfaces fonctionnelles Java avec des types primitifs | `Predicate`, `Supplier`, `Function` avec des arguments de type primitifs |
| `SortWithPrimitiveComparator.on` | Tri avec un comparateur de type primitif | `java.util.Comparator[Int]`, pont pour les lambdas primitives |
| `CollectionUtilities.on` | Utilitaires pour maps et listes | Méthodes de `Map` (`mapValues`), tri personnalisé |
| `FizzBuzz.on` | Le classique FizzBuzz | Boucles, modulo, conditions |
| `Fibonacci.on` | Fibonacci récursif et itératif | Récursivité, boucles, `Timing` |
| `DataClass.on` | Démonstration de `equals`/`hashCode`/`copy` sur les enregistrements | Enregistrements, `toString`, `copy` |
| `Bidirectional.on` | Un enregistrement, toutes les directions | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Lecture des en-têtes CSV et agrégation | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Analyse manuelle des arguments | `onion.Args` |
| `FileWordCounter.on` | Nombre de mots d'un fichier | Lecture de fichiers, `BufferedReader` |
| `Generics.on` | Classe générique Box | Classes génériques, paramètres de type |
| `PairSample.on` | Classe générique Pair | Classes génériques, plusieurs paramètres de type |
| `Extension.on` | Méthodes d'extension sur un type intégré | Blocs `extension` |
| `NullSafety.on` | Types nullables et navigation sûre | `T?`, opérateur d'appel sûr `?.` |
| `ValVarInference.on` | Inférence de types avec `val`/`var` | Inférence locale de types, mutable et immuable |
| `PrimitivePrint.on` | Afficher des valeurs primitives | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Paramètres de type fonction | Types fonction, lambdas |
| `JavaCollectionsSample.on` | Interopérabilité avec les collections Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Interopérabilité avec les génériques Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Jeu du nombre à deviner | `BufferedReader`, flux de contrôle |
| `TodoApp.on` | Liste de tâches interactive dans le terminal | `ArrayList`, entrées-sorties console |
| `HttpJsonClient.on` | Client HTTP et JSON | `onion.Http` |
| `RegexLogParser.on` | Analyse de lignes de journal | Motifs d'expression régulière `re"..."` dans `match` |
| `RecordLaws.on` | Règles d'un enregistrement, vérifiées à la compilation | `ensures result` sur une `static def` |
| `SchemePrefix.on` | Littéraux préfixés définis par l'utilisateur | Littéraux de chaîne bruts `prefix"..."` |
| `ShapeFirst.on` | Visite guidée des scripts à partir de shapes | `re"..."`, enchaînement, notation do, ligne de commande automatique |
| `FixedWidthDemo.on` | Instance de `Shape` écrite par l'utilisateur | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML nommé sur un enregistrement | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Modification de configuration sans perte | Lens, `Residue`, conservation des commentaires et de l'ordre |
| `BrokenLogDemo.on` | Analyse de journaux avec échecs partiels | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | Programme en ligne de commande dérivé d'une déclaration `tool` | `tool`, capacités, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Compression et extraction zip, aller-retour gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Parcours d'apprentissage

<!-- en: 352073fab0 -->
### Débutant

1. Commencez par `Hello.on` - Syntaxe de base
2. Essayez `Array.on` - Structures de données
3. Explorez `Foreach.on` - Itération

<!-- en: 339f59edb9 -->
### Intermédiaire

1. Étudiez `Factorial.on` - Récursivité
2. Apprenez avec `LineFilter.on` - Lambdas
3. Lisez `Bean.on` - Modèles orientés objet
4. Essayez `UnitConverter.on` - Méthodes d'extension et arguments

<!-- en: 750008ab2d -->
### Avancé

1. Analysez `Calculator.on` - Programmation d'interfaces graphiques
2. Comprenez `Delegation.on` - Patrons de conception
3. Examinez `LineCounter.on` - Traitement de fichiers

<!-- en: 5c60492c7e -->
### Pratique

1. `ConfigApp.on` - Créez un chargeur de configuration piloté en ligne de commande
2. `JsonApiClient.on` - Analysez du JSON et appelez des API HTTP
3. `AsyncDownloader.on` - Exécutez des tâches en parallèle
4. `ShellPipeline.on` - Orchestrez des commandes shell
5. `ResultValidation.on` - Traitez les erreurs de façon fonctionnelle

<!-- en: f428f63719 -->
## Étapes suivantes

- [Programmes de base](basic.md) - Programmes simples
- [Exemples orientés objet](oop.md) - Code orienté objet
- [Programmation fonctionnelle](functional.md) - Programmation fonctionnelle
- [Scripts et ligne de commande](scripting.md) - Ligne de commande et automatisation de processus
- [JSON et HTTP](json-http.md) - Réseau et formats de données
- [Asynchronisme et concurrence](async.md) - Programmation concurrente
- [Gestion des erreurs](error-handling.md) - Validation et erreurs
