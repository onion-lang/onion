<!-- en: b887ec83ad -->
# Aufbau des Compilers

Der Onion-Compiler verwandelt `.on`-Dateien in sieben Phasen in JVM-Bytecode. Er ist in Onion geschrieben.

<!-- en: c2585966fd -->
## Überblick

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

`pipeline/PipelineRunner.on` führt die Phasen der Reihe nach aus. Eine Phase, die Fehler findet, beendet die Kompilierung. Eine Phase, die abstürzt, wird als `I0000` mit dem Namen der Phase gemeldet.

Um die Dauer jeder Phase zu sehen, kompilieren Sie mit `--profile-compile`.

<!-- en: 88821731d4 -->
## Wo der Quellcode liegt

Der Compiler liegt in zwei Quellbäumen, weil der [Build](../contributing/building.md#how-the-build-works) den einen vor dem anderen kompiliert:

| Quellbaum | Was er enthält |
|---|---|
| `src/main/onion/onion/compiler/` | Den Scanner, beide Syntaxbäume, die Klassensuche, Fehlerwerte |
| `src/main/onion-late/onion/compiler/` | Die Phasen selbst |

Die folgenden Pfade beginnen bei `onion/compiler/` in einem der beiden.

<!-- en: 9fd482972c -->
## Phase 1: Parsen

Der Parser ist ein handgeschriebener rekursiver Abstieg. Er liest die Tokens von `parser/OnionScanner.on` und baut den untypisierten AST auf, der in `AST.on` definiert ist.

Die Grammatik ist auf die Dateien in `parser/` verteilt:

| Datei | Was sie parst |
|---|---|
| `TypeParser.on` | Typen und Parameter |
| `LiteralParser.on` | Zahlen und Zeichenketten |
| `ExpressionParser.on` | Operatoren, Aufrufe, Lambdas |
| `StatementParser.on` | Blöcke, Kontrollfluss, Muster |
| `DeclarationParser.on` | Funktionen, Typen, Member |
| `OnionFastParser.on` | Die ganze Datei und ihre Importe |

Scheitert der Parser, führt `OnionSourceParsing.on` ihn im Wiederherstellungsmodus noch einmal aus. Dieser Lauf sammelt mehrere Syntaxfehler statt nur des ersten.

<!-- en: 9676dbb48f -->
## Phase 2: Umschreiben

`rewrite/OnionRewriting.on` verwandelt bequeme Syntax in einfachere, noch bevor Typen bekannt sind:

| Geschrieben | Umgewandelt in |
|---|---|
| `main` mit Parametern, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Trait-Instanzen | `TraitRewriting.on` |
| Ein `enum` mit `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Phase 3: Typisierung

`typing/TypingRun.on` geht in vier Durchgängen über alle Dateien:

1. `OnionHeaderPass.on` registriert die Klassen, Interfaces, Records, Enums und Aliasse.
2. `OnionOutlinePass.on` löst Member, Obertypen und Typparameter auf.
3. `TypingBodyPass.on` prüft die Rümpfe von Methoden und Konstruktoren und leitet Typen her.
4. `OnionDuplicationPass.on` findet doppelte Member und Methoden, die durch die Typlöschung gleich werden.

Danach prüft es Effekte und Verträge. Das Ergebnis ist der typisierte AST, definiert in `TypedAST.on`: Jeder Ausdruck hat einen Typ, und jeder Name verweist auf das, was er bedeutet.

Wichtige Dateien in `typing/`:

| Datei | Was sie tut |
|---|---|
| `OnionExpressionDispatch.on` | Leitet jede Art von Ausdruck an den Code weiter, der sie typisiert |
| `OnionNameResolution.on` | Findet den Typ, den ein Name bedeutet |
| `MethodResolution.on` | Wählt zwischen Überladungen |
| `GenericMethodTypeArguments.on` | Leitet die Typargumente eines Aufrufs her |
| `OnionMethodCalls.on` | Typisiert Methodenaufrufe |

Klassen werden über `ClassTable.on` gesucht, lokale Variablen über `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Phase 4: Optimierung von Endaufrufen

`optimization/OnionTailCallOptimization.on` macht aus einer Methode, die sich in Endposition selbst aufruft, eine Schleife. Nichts darf die Methode überschreiben können: Sie ist private, static oder final oder gehört zu einer Klasse, die nichts erweitern kann.

<!-- en: 2afd6b3975 -->
## Phase 5: Optimierung wechselseitiger Rekursion

`optimization/OnionMutualRecursionOptimization.on` macht aus einer Gruppe von `@TailRecursive`-Methoden, die einander aufrufen, eine einzige Schleife. Erfüllt eine Gruppe die Bedingungen nicht, warnt es mit `W0016`.

<!-- en: 1b7f753a7e -->
## Phase 6: Codeerzeugung

`backend/asm/OnionCodeGeneration.on` schreibt die Klassendateien mit der Bibliothek [ASM](https://asm.ow2.io/). Sie laufen ab Java 17.

| Datei in `backend/asm/` | Was sie tut |
|---|---|
| `OnionCodeVisitor.on` | Leitet jeden Knoten des typisierten AST an den Code weiter, der ihn ausgibt |
| `MethodEmitter.on` | Schreibt eine Methode |
| `OnionLocalSlots.on` | Weist lokalen Variablen ihre Slots zu |
| `AsmUtil.on` | Bildet Onion-Typen auf JVM-Typen ab |

<!-- en: 4a30e2176c -->
## Phase 7: Vertragsprüfungen

`verification/OnionContractChecks.on` führt Teile des gerade kompilierten Programms aus:

- ein Gegenbeispiel zu einer `history`-Klausel;
- ein Prädikat mit `ensures result`, auf Stichprobenwerten;
- jeden `Shape`: Was er ausgibt, muss sich wieder als derselbe Wert einlesen lassen.

Nur Code ohne Wirkung nach außen wird ausgeführt.

<!-- en: 162a4d4b9f -->
## Ergebnisse und Fehler

`OnionCompiler.on` ist der Zugang für die Werkzeuge. `compile` gibt ein `CompilationOutcome` zurück:

- `Success(classes)`: die Klassendateien im Speicher;
- `Failure(errors)`: eine Liste von `CompileError`.

`compileDetailed` liefert auch die Warnungen, die Zeiten und die Bäume.

`CompilationReporter.on` gibt einen Fehler mit seinem Code, seiner Stelle und oft einem Hinweis aus:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Fehlercodes](error-codes.md) erklärt jeden Code.

<!-- en: dc785b21c2 -->
## Die Werkzeuge

Die Befehle teilen sich den Compiler. Ihre Einstiegspunkte liegen in `src/main/onion-late/onion/tools/`:

| Befehl | Datei |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, das ein Skript über `OnionScriptRunner.on` ausführt |
| `onion repl` | `Repl.on` |

`onion` behält die Klassen eines Skripts im Speicher und lädt sie über `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Selbstkompilierung

Ein Compiler, der in seiner eigenen Sprache geschrieben ist, braucht zum Start eine ältere Kopie seiner selbst. Diese Kopie ist der Seed, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` prüft, ob der neue Compiler seine eigenen Klassendateien Byte für Byte reproduziert.

<!-- en: 83ffe8871c -->
## Nächste Schritte

- [Sprachspezifikation](specification.md) - Einzelheiten der Sprache
- [Aus dem Quellcode bauen](../contributing/building.md) - Den Compiler bauen
- [Entwicklungsleitfaden](../contributing/development.md) - Den Compiler ändern
