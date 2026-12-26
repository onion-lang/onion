<!-- en: b887ec83ad -->
# Architecture du compilateur

Le compilateur Onion transforme les fichiers `.on` en bytecode JVM en sept phases. Il est écrit en Onion.

<!-- en: c2585966fd -->
## Vue d'ensemble

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` exécute les phases dans l'ordre. Une phase qui trouve des erreurs arrête la compilation. Une phase qui plante est signalée par `I0000`, avec le nom de la phase.

Pour voir le temps que prend chaque phase, compilez avec `--profile-compile`.

<!-- en: 88821731d4 -->
## Où se trouvent les sources

Le compilateur est réparti en deux arborescences, car la [construction](../contributing/building.md#how-the-build-works) compile l'une avant l'autre :

| Arborescence | Ce qu'elle contient |
|---|---|
| `src/main/onion/onion/compiler/` | L'analyseur lexical, les deux arbres syntaxiques, la recherche des classes, les valeurs d'erreur |
| `src/main/onion-late/onion/compiler/` | Les phases elles-mêmes |

Les chemins ci-dessous partent de `onion/compiler/` dans l'une des deux.

<!-- en: 9fd482972c -->
## Phase 1 : analyse syntaxique

L'analyseur est écrit à la main, par descente récursive. Il lit les jetons de `parser/OnionScanner.on` et construit l'AST non typé, défini dans `AST.on`.

La grammaire est répartie entre les fichiers de `parser/` :

| Fichier | Ce qu'il analyse |
|---|---|
| `TypeParser.on` | Types et paramètres |
| `LiteralParser.on` | Nombres et chaînes |
| `ExpressionParser.on` | Opérateurs, appels, lambdas |
| `StatementParser.on` | Blocs, flux de contrôle, motifs |
| `DeclarationParser.on` | Fonctions, types, membres |
| `OnionFastParser.on` | Le fichier entier et ses importations |

Quand l'analyseur échoue, `OnionSourceParsing.on` le relance en mode de récupération. Ce passage recueille plusieurs erreurs de syntaxe au lieu de la première seulement.

<!-- en: 9676dbb48f -->
## Phase 2 : réécriture

`rewrite/OnionRewriting.on` transforme la syntaxe commode en une syntaxe plus simple, avant que les types soient connus :

| Ce qui est écrit | Fichier qui le transforme |
|---|---|
| `main` avec paramètres, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Instances de traits | `TraitRewriting.on` |
| Un `enum` avec `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Phase 3 : typage

`typing/TypingRun.on` effectue quatre passes sur tous les fichiers :

1. `OnionHeaderPass.on` enregistre les classes, interfaces, records, énumérations et alias.
2. `OnionOutlinePass.on` résout les membres, les supertypes et les paramètres de type.
3. `TypingBodyPass.on` vérifie le corps des méthodes et des constructeurs, et infère les types.
4. `OnionDuplicationPass.on` trouve les membres en double et les méthodes que l'effacement des types rend identiques.

Il vérifie ensuite les effets et les contrats. Le résultat est l'AST typé, défini dans `TypedAST.on` : chaque expression a un type et chaque nom désigne ce qu'il signifie.

Fichiers à connaître dans `typing/` :

| Fichier | Ce qu'elle fait |
|---|---|
| `OnionExpressionDispatch.on` | Envoie chaque sorte d'expression au code qui la type |
| `OnionNameResolution.on` | Trouve le type que désigne un nom |
| `MethodResolution.on` | Choisit entre les surcharges |
| `GenericMethodTypeArguments.on` | Infère les arguments de type d'un appel |
| `OnionMethodCalls.on` | Type les appels de méthodes |

Les classes se cherchent avec `ClassTable.on`, les variables locales avec `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Phase 4 : optimisation des appels terminaux

`optimization/OnionTailCallOptimization.on` transforme en boucle une méthode qui s'appelle elle-même en position terminale. Rien ne doit pouvoir redéfinir cette méthode : elle est private, static, final, ou appartient à une classe que rien ne peut étendre.

<!-- en: 2afd6b3975 -->
## Phase 5 : optimisation de la récursion mutuelle

`optimization/OnionMutualRecursionOptimization.on` transforme en une seule boucle un groupe de méthodes `@TailRecursive` qui s'appellent les unes les autres. Il émet l'avertissement `W0016` quand un groupe ne remplit pas les conditions.

<!-- en: 1b7f753a7e -->
## Phase 6 : génération de code

`backend/asm/OnionCodeGeneration.on` écrit les fichiers de classe avec la bibliothèque [ASM](https://asm.ow2.io/). Ils fonctionnent avec Java 17 ou ultérieur.

| Fichier dans `backend/asm/` | Ce qu'elle fait |
|---|---|
| `OnionCodeVisitor.on` | Envoie chaque nœud de l'AST typé au code qui l'émet |
| `MethodEmitter.on` | Écrit une méthode |
| `OnionLocalSlots.on` | Attribue leurs emplacements aux variables locales |
| `AsmUtil.on` | Fait correspondre les types d'Onion à ceux de la JVM |

<!-- en: 4a30e2176c -->
## Phase 7 : vérification des contrats

`verification/OnionContractChecks.on` exécute des parties du programme qu'il vient de compiler :

- un contre-exemple d'une clause `history` ;
- un prédicat avec `ensures result`, sur des valeurs d'échantillon ;
- chaque `Shape` : ce qu'il écrit doit se relire comme la même valeur.

Seul le code sans effets extérieurs est exécuté.

<!-- en: 162a4d4b9f -->
## Résultats et erreurs

`OnionCompiler.on` est la porte d'entrée des outils. `compile` renvoie un `CompilationOutcome` :

- `Success(classes)` : les fichiers de classe, en mémoire ;
- `Failure(errors)` : une liste de `CompileError`.

`compileDetailed` donne aussi les avertissements, les temps et les arbres.

`CompilationReporter.on` affiche une erreur avec son code, son emplacement et souvent un conseil :

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Codes d'erreur](error-codes.md) explique chaque code.

<!-- en: dc785b21c2 -->
## Les outils

Les commandes partagent le compilateur. Leurs points d'entrée se trouvent dans `src/main/onion-late/onion/tools/` :

| Commande | Fichier |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, qui exécute un script au moyen de `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` garde en mémoire les classes d'un script et les charge avec `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Auto-hébergement

Un compilateur écrit dans son propre langage a besoin d'une copie plus ancienne de lui-même pour démarrer. Cette copie est le compilateur d'amorçage, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` vérifie que le nouveau compilateur reproduit ses propres fichiers de classe octet pour octet.

<!-- en: 83ffe8871c -->
## Étapes suivantes

- [Spécification du langage](specification.md) - Détails du langage
- [Compiler depuis les sources](../contributing/building.md) - Construire le compilateur
- [Guide de développement](../contributing/development.md) - Modifier le compilateur
