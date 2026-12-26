<!-- en: 3e830ef17f -->
# Guide de développement

Comment modifier le compilateur, la bibliothèque ou la documentation, et comment vérifier la modification.

<!-- en: c6144136c5 -->
## Pour commencer

<!-- en: 7d19e7915b -->
### Prérequis

- JDK 17 ou ultérieur
- Git
- Un éditeur de texte. L'extension VS Code de `vscode-onion/` colore les fichiers `.on`

<!-- en: f915ecbf92 -->
### Cloner le dépôt

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Construire le projet

```bash
./build.on build
```

Cette commande télécharge les dépendances et construit le compilateur dans `target/standalone/dist`. Sous Windows, exécutez `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Compiler depuis les sources](building.md) énumère toutes les tâches.

<!-- en: 0beceb94d8 -->
## Structure du projet

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Déroulement du travail

<!-- en: 36218d9ec0 -->
### 1. Créer une branche

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Faire les modifications

Écrivez en Onion les modifications du compilateur et les tests. Ajoutez un test qui échoue sans votre modification.

<!-- en: febd6eea24 -->
### 3. Construire

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Exécuter les tests

Pendant le travail, [exécutez les suites concernées](building.md#one-suite). Avant d'ouvrir une PR, exécutez tout :

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Tester à la main

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Respecter le style

Suivez le code environnant : 2 espaces d'indentation et des lignes de 120 caractères au plus.

<!-- en: 4a5fb4daa1 -->
### 7. Valider les modifications

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Pousser la branche et créer la PR

```bash
git push origin feature/my-new-feature
```

Créez ensuite une Pull Request sur GitHub.

<!-- en: 93e0241dcd -->
## Tâches de développement courantes

<!-- en: 567ef6380b -->
### Modifier l'analyseur syntaxique

Modifiez le fichier qui contient la règle, dans `src/main/onion-late/onion/compiler/parser/`. Construisez ensuite, puis exécutez `FastPathParserParity_test.on` et `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Ajouter une fonctionnalité au langage

1. Modifiez le fichier de `parser/` qui contient la règle.
2. Modifiez `AST.on` et, si nécessaire, `TypedAST.on`.
3. Modifiez la vérification des types dans `Typing.on` et `typing/`.
4. Modifiez la génération de bytecode dans `backend/BytecodeGenerationPhase.on` et `backend/asm/`.
5. Ajoutez des tests et exécutez `./build.on test-bootstrap`.

Avant d'utiliser une nouvelle syntaxe dans le compilateur lui-même, construisez un compilateur qui la prend en charge et renouvelez le compilateur d'amorçage avec `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Ajouter un test

Créez `src/test/onion/tests/MyFeature_test.on`. La construction exécute tous les fichiers `*_test.on` de ce répertoire.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Construisez le compilateur, puis exécutez le test :

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Déboguer le compilateur

Regardez ce qu'une phase a produit :

| Commande | Ce qu'elle montre |
|---|---|
| `onionc --dump-ast file.on` | L'arbre après l'analyse syntaxique |
| `onionc --dump-typed-ast file.on` | Un résumé de l'arbre après la vérification des types |
| `onionc --profile-compile file.on` | Le temps pris par chaque phase |
| `javap -c -p Name.class` | Le bytecode |

Une erreur de code `I0000` est un bogue du compilateur. Son message nomme la phase qui a échoué.

Vous pouvez aussi attacher un débogueur JVM. Cette commande en attend un sur le port 5005 :

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Organisation du code

[Architecture du compilateur](../reference/compiler-architecture.md) parcourt les phases une à une et nomme les fichiers de chacune.

<!-- en: 966372983f -->
## Stratégie de test

Les tests sont des classes Onion fondées sur `onion.test.FunSuite`. Les classes auxiliaires de `src/test/onion/src` l'étendent :

| Étendez | Pour tester |
|---|---|
| `ShellSuite` | Ce qu'un programme renvoie (`runScript`) ou affiche (`captureScript`) |
| `CompilerSuite` | Les diagnostics : `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Un conseil dans les messages anglais et japonais |
| `CliSuite` | Un outil en ligne de commande |
| `CorpusSuite` | Des fichiers de ce dépôt, comme `run/` et `docs/` |

Les messages d'erreur suivent les paramètres régionaux, et la CI exécute la suite en anglais et en japonais. Vérifiez des codes d'erreur comme `E0000`, pas le texte du message.

L'exécution complète compile aussi les programmes d'exemple et les exemples de la documentation.

<!-- en: 060d66a4f3 -->
## Documentation

<!-- en: db6d50f783 -->
### Documentation du code

Utilisez des commentaires de documentation pour les API publiques d'Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Documentation pour les utilisateurs

Modifiez la page de `docs/` et la page japonaise de `docs/ja/` dans la même PR. Donnez un exemple de code là où il est utile ; les tests le compilent.

<!-- en: 966f6ea5e7 -->
### Traductions

Modifiez la page anglaise et la page japonaise, et ne touchez pas aux autres langues. Elles suivent l'anglais section par section :

- Chaque section traduite indique le texte anglais dont elle est issue : `<!-- en: 0123456789 -->`.
- Quand la section anglaise change, le site affiche à cet endroit le nouveau texte anglais.
- Une traduction n'est donc jamais périmée et ne bloque jamais votre PR.

Compilez une fois l'outil du site, puis utilisez sa commande `translate` :

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` marque chaque section à traduire avec `todo` : `<!-- en: 0123456789 todo -->`.
2. Traduisez le texte sous la marque, puis supprimez le mot `todo`. Conservez le reste de la marque.
3. Laissez tels quels le code, les liens et les niveaux de titre. Les commentaires du code peuvent être traduits. `site build` signale toute autre différence.

**Une nouvelle langue** demande trois choses : son code sous `translations` dans `docs/site.json`, un `docs/<code>/language.json` avec son nom, les mots des menus et les titres des pages, et un `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commits et Pull Requests

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) explique comment nommer un commit, ce qu'il faut à une Pull Request et ce qu'elle devient. Signalez un problème de sécurité comme l'indique [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), jamais dans une issue.

<!-- en: fe87a5f758 -->
## Publication d'une version

[RELEASING.md](../RELEASING.md) énumère les étapes.

<!-- en: 28b031ee7a -->
## Étapes suivantes

- [Compiler depuis les sources](building.md) - Instructions de construction détaillées
- [Architecture du compilateur](../reference/compiler-architecture.md) - L'intérieur du compilateur
- [Spécification du langage](../reference/specification.md) - Détails du langage
