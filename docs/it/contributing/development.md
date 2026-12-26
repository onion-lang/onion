<!-- en: 3e830ef17f -->
# Guida allo sviluppo

Come modificare il compilatore, la libreria o la documentazione, e come controllare la modifica.

<!-- en: c6144136c5 -->
## Per iniziare

<!-- en: 7d19e7915b -->
### Prerequisiti

- JDK 17 o successivo
- Git
- Un editor di testo. L'estensione per VS Code in `vscode-onion/` colora i file `.on`

<!-- en: f915ecbf92 -->
### Clonare il repository

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Costruire il progetto

```bash
./build.on build
```

Il comando scarica le dipendenze e costruisce il compilatore in `target/standalone/dist`. Su Windows, esegui `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Compilare dai sorgenti](building.md) elenca tutte le attività.

<!-- en: 0beceb94d8 -->
## Struttura del progetto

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
## Flusso di lavoro

<!-- en: 36218d9ec0 -->
### 1. Crea un branch per la modifica

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Fai le modifiche

Scrivi in Onion le modifiche al compilatore e i test. Aggiungi un test che fallisca senza la tua modifica.

<!-- en: febd6eea24 -->
### 3. Costruisci

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Esegui i test

Mentre lavori, [esegui le suite che hai toccato](building.md#one-suite). Prima di aprire una PR, esegui tutto:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Prova a mano

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Rispetta lo stile

Segui il codice circostante: 2 spazi di rientro e righe di 120 caratteri al massimo.

<!-- en: 4a5fb4daa1 -->
### 7. Registra le modifiche

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Invia il branch e crea la PR

```bash
git push origin feature/my-new-feature
```

Poi crea una Pull Request su GitHub.

<!-- en: 93e0241dcd -->
## Attività di sviluppo comuni

<!-- en: 567ef6380b -->
### Modificare il parser

Modifica il file che contiene la regola, in `src/main/onion-late/onion/compiler/parser/`. Poi costruisci ed esegui `FastPathParserParity_test.on` ed `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Aggiungere una funzionalità al linguaggio

1. Modifica il file di `parser/` che contiene la regola.
2. Modifica `AST.on` e, se serve, `TypedAST.on`.
3. Modifica il controllo dei tipi in `Typing.on` e `typing/`.
4. Modifica la generazione del bytecode in `backend/BytecodeGenerationPhase.on` e `backend/asm/`.
5. Aggiungi dei test ed esegui `./build.on test-bootstrap`.

Prima di usare una nuova sintassi nel compilatore stesso, costruisci un compilatore che la supporti e rinnova il seme con `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Aggiungere un test

Crea `src/test/onion/tests/MyFeature_test.on`. La build esegue tutti i file `*_test.on` di quella directory.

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

Costruisci il compilatore, poi esegui il test:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Fare il debug del compilatore

Guarda che cosa ha prodotto una fase:

| Comando | Che cosa mostra |
|---|---|
| `onionc --dump-ast file.on` | L'albero dopo l'analisi sintattica |
| `onionc --dump-typed-ast file.on` | Un riassunto dell'albero dopo il controllo dei tipi |
| `onionc --profile-compile file.on` | Il tempo impiegato da ogni fase |
| `javap -c -p Name.class` | Il bytecode |

Un errore con il codice `I0000` è un bug del compilatore. Il messaggio indica la fase che è fallita.

Puoi anche collegare un debugger per la JVM. Questo comando ne attende uno sulla porta 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Organizzazione del codice

[Architettura del compilatore](../reference/compiler-architecture.md) percorre le fasi una per una e indica i file di ciascuna.

<!-- en: 966372983f -->
## Strategia di test

I test sono classi Onion basate su `onion.test.FunSuite`. Le classi di supporto in `src/test/onion/src` la estendono:

| Estendi | Per provare |
|---|---|
| `ShellSuite` | Ciò che un programma restituisce (`runScript`) o stampa (`captureScript`) |
| `CompilerSuite` | La diagnostica: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Un suggerimento nei messaggi in inglese e in giapponese |
| `CliSuite` | Uno strumento da riga di comando |
| `CorpusSuite` | I file di questo repository, come `run/` e `docs/` |

I messaggi di errore seguono le impostazioni locali, e la CI esegue la suite in inglese e in giapponese. Controlla codici di errore come `E0000`, non il testo del messaggio.

L'esecuzione completa compila anche i programmi di esempio e gli esempi della documentazione.

<!-- en: 060d66a4f3 -->
## Documentazione

<!-- en: db6d50f783 -->
### Documentazione del codice

Usa commenti di documentazione per le API pubbliche di Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Documentazione per gli utenti

Modifica la pagina in `docs/` e la pagina giapponese in `docs/ja/` nella stessa PR. Metti un esempio di codice dove è utile; i test lo compilano.

<!-- en: 966f6ea5e7 -->
### Traduzioni

Modifica la pagina inglese e quella giapponese, e lascia stare le altre lingue. Queste seguono l'inglese sezione per sezione:

- Ogni sezione tradotta indica il testo inglese da cui deriva: `<!-- en: 0123456789 -->`.
- Quando la sezione inglese cambia, il sito mostra in quel punto il nuovo testo inglese.
- Così una traduzione non è mai superata e non blocca mai la tua PR.

Compila una volta lo strumento del sito, poi usa il suo comando `translate`:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` contrassegna con `todo` ogni sezione da tradurre: `<!-- en: 0123456789 todo -->`.
2. Traduci il testo sotto il contrassegno, poi elimina la parola `todo`. Conserva il resto del contrassegno.
3. Lascia come sono il codice, i link e i livelli dei titoli. I commenti nel codice si possono tradurre. `site build` segnala ogni altra differenza.

**Una nuova lingua** richiede tre cose: il suo codice sotto `translations` in `docs/site.json`, un `docs/<code>/language.json` con il nome, le parole dei menu e i titoli delle pagine, e un `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commit e Pull Request

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) spiega come dare il nome a un commit, che cosa serve a una Pull Request e che cosa succede dopo. Segnala un problema di sicurezza come indica [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), mai in una issue.

<!-- en: fe87a5f758 -->
## Procedura di rilascio

[RELEASING.md](../RELEASING.md) elenca i passi.

<!-- en: 28b031ee7a -->
## Prossimi passi

- [Compilare dai sorgenti](building.md) - Istruzioni di build dettagliate
- [Architettura del compilatore](../reference/compiler-architecture.md) - L'interno del compilatore
- [Specifica del linguaggio](../reference/specification.md) - Dettagli del linguaggio
