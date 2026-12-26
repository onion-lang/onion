<!-- en: 4e04d60125 -->
# CLI di progetto

Il comando `onion` crea, compila, esegue, testa e condivide progetti. Un progetto è una directory con un `onion.toml`, i sorgenti in `src/` e i test in `tests/`. Non c'è altro da configurare.

Un singolo file non ha bisogno di un progetto: `onion file.on` [lo esegue](script-runner.md).

<!-- en: 3513672f8c -->
## Avvio rapido

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` crea:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

Tutto ciò che viene generato sta in `hello/target/`, che `onion clean` rimuove. Non viene inizializzato alcun repository Git e nessun percorso esistente viene mai sovrascritto.

Il manifesto generato:

```toml
[package]
name = "hello"
version = "0.1.0"
```

Il programma generato:

```onion
def main(): void {
  println("Hello, hello!")
}
```

Il test generato:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Comandi

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` elenca tutti i comandi, ciascuno con una riga di spiegazione. `onion help <command>`, oppure `onion <command> --help`, mostra come si scrive e che cosa significano le sue opzioni:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Un comando scritto male riceve un suggerimento e termina con `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

Quello che segue `--` appartiene al programma: `onion run -- --help` mostra l'aiuto del programma stesso.

<!-- en: 1f5f4633be -->
### `onion init`

Trasforma la directory corrente in un progetto:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **Il nome** è quello della directory, con gli altri caratteri trasformati in `-`. `onion init <name>` lo imposta.
- **Nulla di ciò che esiste viene cambiato.** `src/main.on` viene scritto solo se `src/` non contiene file `.on`, e `tests/main_test.on` solo se `tests/` non contiene test.
- **I file `.on` fuori da `src/`** vengono elencati, non spostati. Sposta tu quelli che appartengono al progetto.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Crea invece un'applicazione web: un'API JSON tipizzata, una pagina che la usa e un test. Vedi [Applicazioni web](../guide/web-apps.md).

- `onion init --web` la crea nella directory corrente.
- Si rifiuta, senza scrivere nulla, se `src/`, `tests/` o `web/` esiste già.

<!-- en: 9b0bc14b4d -->
### Quando `onion run` fallisce

Un'eccezione che nessuno ha catturato viene segnalata con il file, la riga e le chiamate che hanno portato lì. Il codice di uscita è `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` aggiunge lo stack trace di Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Esegue solo i test il cui nome contiene uno dei testi indicati:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **Si cerca** nel nome che `onion test` stampa: `<file> / <suite> / <test>`. Maiuscole e minuscole sono diverse.
- **Il percorso di un file** esegue l'intero file: `onion test math_test`.
- **I file senza suite** vengono eseguiti solo se il loro percorso corrisponde.
- **Nessuna corrispondenza è un errore**, con codice di uscita `1`, così un nome sbagliato non sembra un successo.
- Tutti i file di test vengono comunque compilati. Uno che non compila viene solo segnalato, a meno che il suo percorso corrisponda.
- Un file che dichiara una suite viene avviato per trovarne i test, quindi il suo codice di primo livello viene eseguito.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Scrive i risultati come JUnit XML, così che la CI possa mostrare quali test sono falliti:

```bash
onion test --report-xml target/test-reports/junit.xml
```

Il riepilogo e il codice di uscita restano gli stessi. Un rapporto che non si può scrivere è un errore a sé.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Mostra quali righe di `src/` sono state eseguite dai test:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| File | Per |
|---|---|
| `target/coverage/index.html` | Le persone: la percentuale di ogni file e il suo sorgente, con le righe eseguite e quelle non eseguite |
| `target/coverage/cobertura.xml` | La CI: il formato Cobertura, letto da GitLab, Jenkins, Azure DevOps e Codecov |

- **Contano solo le righe con codice.** Una riga vuota, un commento o una graffa di chiusura non sono né eseguiti né non eseguiti.
- **Una riga conta come eseguita quando una qualsiasi parte del suo codice è stata eseguita.** `if a { b() } else { c() }` su una sola riga non dice quale ramo è stato eseguito.
- **Con nomi di test** il rapporto copre solo quei test. Ogni esecuzione sostituisce il rapporto.
- **Non misurati:** i test stessi, le dipendenze, gli inizializzatori dei campi e i programmi che un test avvia come altro processo.
- Il codice di uscita dice ancora soltanto se i test sono passati.

<!-- en: 44bb7890e0 -->
### `onion check`

Trova errori e avvisi senza eseguire nulla:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **In un progetto** controlla ogni file sotto `src/` e `tests/`. `onion build` non compila i test.
- **Con dei percorsi** controlla quegli script e quelle directory. Il file di un progetto viene controllato con l'intero progetto, uno script da solo.
- **Il tuo codice non viene eseguito,** e nulla viene scritto nel progetto. Non vengono valutati nemmeno i predicati dei contratti che una compilazione valuta: `onion build` può ancora segnalare `E0113`. Fanno eccezione gli altri progetti Onion da cui dipende per percorso o git: vengono compilati prima, come in una compilazione.
- **Il codice di uscita** è `1` quando c'è un errore. `--deny-warnings` lo rende `1` anche per un avviso.
- **`--hook`** è per un agente di programmazione, dopo una modifica: [Onion con un agente IA](ai-agents.md#checking-from-another-agent).

| `--format` | Per |
|---|---|
| `text` | Persone. È il valore predefinito |
| `json` | Programmi: `diagnostics` contiene file, posizione, gravità, codice e messaggio di ciascuno |
| `github` | GitHub Actions, che mostra ogni messaggio sulla sua riga della pull request |

<!-- en: bc6826affa -->
### `onion debug`

Esegue il progetto (`onion debug run`), i suoi test (`onion debug test <name>`) o uno script, e riporta le variabili in corrispondenza di eccezioni, righe e funzioni. Vedi [Debug](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Dice che cosa significa il codice di un errore o di un avviso, dalla documentazione della versione installata:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Non serve la rete. Con impostazioni locali giapponesi il testo è in giapponese.

<!-- en: 600cb420d4 -->
### `onion mcp`

Avvia un server Model Context Protocol, così che un agente IA possa controllare ed eseguire codice Onion e consultare informazioni. Vedi [Onion con un agente IA](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Trova librerie Onion in un elenco pubblico e stampa il comando che aggiunge ciascuna:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Ogni parola deve corrispondere** al nome, alla descrizione o all'indirizzo. Maiuscole e minuscole sono equivalenti. Senza parole viene stampato l'intero elenco.
- **Sono elencate solo librerie Onion.** Per quelle Java, cerca su [central.sonatype.com](https://central.sonatype.com).
- **Per aggiungere la tua libreria**, apri una pull request che aggiunge poche righe a [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Deve essere su Maven Central, oppure in un repository git con un tag di versione. Essere in elenco non è una revisione del codice.

<!-- en: 43cd83827d -->
### `onion add`

Aggiunge una dipendenza a `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Senza una versione** prende la più recente che non sia una pre-release, dai repository del progetto e poi da Maven Central. `group:artifact:version` ne indica una.
- **Prima controlla.** Una libreria che non si può risolvere non cambia nulla.
- **Una libreria già presente** riceve la nuova versione, al suo posto.
- **`--test`** la aggiunge [solo per i test](#test-dependencies).
- **`--path <dir>`** aggiunge [un altro progetto Onion](#another-project-by-path) con il suo nome.
- **`--git <url>`** aggiunge [un progetto Onion in un repository git](#a-project-from-git) con il suo nome. Prende il tag di versione più recente, come `v1.2.0`; `--tag` e `--rev` ne indicano uno.
- **Il resto del file resta com'è**, commenti compresi.

`onion.lock` viene aggiornato dal prossimo `build`, `run` o `test`.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` elenca le dipendenze che hanno una versione più recente. `update` prende quelle che non dovrebbero rompere il tuo codice:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatibile** significa stesso primo numero: da 2.10 a 2.15. Prima della 1.0 significa stessi primi due numeri: da 0.4.1 a 0.4.9. È una convenzione; una libreria potrebbe non rispettarla, quindi esegui i test.
- **`--major`** prende la versione più recente qualunque sia il suo numero.
- **I nomi** limitano l'aggiornamento: `onion update gson`. Scrivi `group:artifact` quando due librerie hanno lo stesso nome breve.
- **Tutto o niente.** Se le nuove versioni non si possono risolvere insieme, `onion.toml` resta com'era.
- **Una dipendenza git** passa a un tag di versione più recente. Una con `rev`, e una con `path`, non viene toccata.
- **Le pre-release vengono saltate**, a meno che tu non ne usi già una. Una variante resta se stessa: `-jre` non diventa mai `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Toglie dipendenze da `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Cambiano le tabelle di un database un passo alla volta. La [guida ai database](../guide/database.md#change-the-schema) mostra come usarli e il [riferimento](../reference/stdlib.md#schema-migrations) che cosa può dire una migrazione.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **Il nome dice che cosa scrivere.** `Create<Table>`, `Add<What>To<Table>` e `Remove<What>From<Table>` usano le colonne. Qualsiasi altro nome dà un `change` vuoto.
- **Una colonna** è `<name>:<type>`. `!` dopo il tipo vieta NULL. `:index` o `:uniq` alla fine aggiunge un indice. I tipi sono `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` e `references`.
- **Il nome del file** è l'ora UTC più il nome della classe. La compilazione fallisce se la classe ha un altro nome.
- **Il database** è `--database <url>`, altrimenti `DATABASE_URL`. Entrambi accettano un indirizzo JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` o `sqlite:<file>`. Il suo driver deve essere in `[dependencies]`.
- `db:migrate --to <version>` va avanti o indietro fino a una versione. `--to 0` annulla tutto.
- `db:rollback` e `db:migrate:redo` accettano `--steps <n>`.
- **`db/schema.on`** viene scritto dopo ciascuno di questi tre quando le tabelle sono cambiate. `--no-dump` non lo tocca, per un server che non ha l'albero dei sorgenti. `db:schema:dump` lo scrive in qualsiasi momento.
- `db:schema:load` crea le tabelle di `db/schema.on` in un database vuoto. `db:seed` esegue `db/seeds.on`, creato da `onion generate seeds`. `db:setup` fa entrambe le cose.
- `--verbose` aggiunge a un errore lo stack trace di Java.

<!-- en: 6ad80e04ef -->
### `onion package`

Scrive il progetto come un unico jar che si esegue con il solo Java, versione 17 o successiva. Lì non serve installare Onion:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **Il file** è `target/<name>-<version>.jar`. `-o <file.jar>` lo scrive altrove, rispetto alla directory corrente.
- **Il jar contiene** le classi del progetto, le dipendenze risolte e la libreria di runtime di Onion. Il compilatore resta fuori.
- **Avvia ciò che avvia `onion run`**, quindi il progetto deve avere esattamente un [punto di ingresso](#entrypoint-convention). Gli argomenti vanno direttamente al programma: `java -jar app.jar --help`.
- **Il codice di uscita** è `1` quando `main` restituisce un numero diverso da zero o lancia un'eccezione. Un'eccezione non catturata stampa lo stack trace di Java.
- **Gli stessi input danno gli stessi byte.** Le voci hanno ora e ordine fissi.

I jar delle dipendenze vengono fusi nell'unico jar:

| In più di un jar | Che cosa succede |
|---|---|
| `META-INF/services/*` | Gli elenchi dei provider vengono uniti |
| Qualsiasi altro file | Vince il primo, nell'ordine del classpath |
| La firma, il manifesto o il `module-info.class` di un jar | Escluso |

<!-- en: bfd8c085e9 -->
#### Un programma nativo

`onion package --native` scrive un unico file eseguibile che non ha bisogno di Java e si avvia in pochi millisecondi:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Serve `native-image` di [GraalVM](https://www.graalvm.org/downloads/) per JDK 21 o successivo. Onion cerca in `GRAALVM_HOME`, poi in `JAVA_HOME`, poi nel `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Funziona su | Qualsiasi sistema con Java 17 | Il sistema e il processore su cui è stato compilato |
| Avvio | Circa 0,1 secondi o più | Pochi millisecondi |
| Calcoli lunghi | Più veloce: la JVM ottimizza durante l'esecuzione | Spesso più lento |
| Adatto a | Server, elaborazioni di dati | Strumenti da riga di comando, piccoli container |

**Una libreria che trova le classi per nome può fallire durante l'esecuzione.** Molte librerie includono gli elenchi di cui `native-image` ha bisogno. Per una che non li include, vedi [la sua guida](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). La libreria di Onion, i record e JSON non richiedono nulla.

<!-- en: f17562d822 -->
### `onion publish`

Mette una libreria su Maven Central, dove chiunque può aggiungerla con `onion add group:name`. Per condividerne una senza un account basta [un repository git](#a-project-from-git).

**Una volta sola:**

1. Accedi a [central.sonatype.com](https://central.sonatype.com) e verifica un namespace. L'accesso con GitHub ti dà `io.github.<user>`.
2. Crea un token utente su [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Imposta `CENTRAL_USERNAME` e `CENTRAL_PASSWORD` con le sue due metà.
3. Crea una chiave GPG con `gpg --gen-key` e invia la metà pubblica a un server di chiavi: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. `gpg` chiede la passphrase; imposta `PGP_PASSPHRASE` dove non può farlo, come nella CI.
4. Descrivi la libreria in `onion.toml`. Tutte le chiavi sono obbligatorie:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**Per ogni versione:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Una release è permanente.** Non si può né modificare né eliminare. Perciò `onion publish` si ferma prima dell'ultimo passo, e sei tu a premere Publish sulla pagina. `--release` fa anche quello.
- **`--dry-run`** non richiede né account né chiave. `target/publish` è poi un repository Maven: indica il suo URL `file:` in [`[[repositories]]`](#repositories) di un altro progetto per provare la libreria.
- **Che cosa viene pubblicato:** le classi, un POM con le dipendenze, i sorgenti e le pagine create da `onion doc`. Chi usa la libreria può chiamarne per nome le funzioni di primo livello.
- **Ogni file ha bisogno di un `module`.** Senza, una classe potrebbe entrare in conflitto con quella di un'altra libreria.
- **Il programma del progetto resta fuori:** il file che `onion run` avvia. La libreria non deve usarlo.
- **Anche le dipendenze devono essere pubblicate.** Le dipendenze `path` e `git` e gli snapshot vengono rifiutati.

<!-- en: db99ae7e8c -->
### `onion fmt`

Riordina gli spazi. In un progetto formatta tutto ciò che sta sotto `src/` e `tests/`:

```bash
onion fmt
```

Con dei percorsi formatta quei file e quelle directory, anche fuori da un progetto:

```bash
onion fmt scripts/
```

`--check` non scrive nulla, elenca i file che cambierebbero e termina con `1` se ce ne sono. Usalo nella CI:

```bash
onion fmt --check
```

| Che cosa cambia | Prima | Dopo |
|---|---|---|
| Uno spazio prima di una virgola o di un punto | `f(a , b)` | `f(a, b)` |
| Uno spazio dopo un segno meno | `f(- 1)` | `f(-1)` |
| Una riga a capo mancante alla fine del file |  | aggiunta |

Tutto il resto rimane identico, byte per byte:

- **L'indentazione.** Una riga può continuare quella sopra senza parentesi, quindi l'indentazione giusta non si può dedurre dalle graffe.
- **Le interruzioni di riga.** Un'interruzione di riga può chiudere un'istruzione, quindi spostarla potrebbe cambiare il programma.
- **Gli spazi intorno alle parentesi.** Spesso allineano delle colonne.

Prima di scrivere un file, controlla che il nuovo testo abbia gli stessi token e commenti del vecchio. In caso contrario il file resta com'era e il comando segnala un bug.

<!-- en: c649cc5f66 -->
### `onion migrate`

Riscrive il codice accettato da un Onion più vecchio, così che compili oggi. Modifica i file sul posto e stampa ogni modifica:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| Che cosa | Prima | Dopo |
|---|---|---|
| Pattern matching | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| L'oggetto stesso | `self` | `this` |
| Un tipo funzione | `Function1[Int, Int]` | `Int -> Int` |
| Il valore finale di un blocco `do` | `ret a + b` | `yield a + b` |
| Un intero casuale | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| La `law` di un record | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Un `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Indica insieme i file di uno stesso programma:** `onion migrate src/ tests/`. Migra uno alla volta gli script non collegati. In una directory vengono cercati i file `.on`.
- **`--check`** non scrive nulla, stampa ciò che cambierebbe e termina con `1` se qualcosa cambierebbe.
- **Cambia solo il codice.** Stringhe, commenti e spazi restano come sono. Viene cambiato anche il codice dentro `#{...}` in una stringa.
- **Decide il compilatore.** Quando una vecchia parola come `ret` o `self` potrebbe essere un tuo nome, il file viene cambiato solo se non compila così com'è e compila dopo la modifica.
- **Non tira a indovinare.** Ciò che non può decidere viene stampato con la riga e l'errore del compilatore, e il file resta com'era. In quel caso il codice di uscita è `1`. Correggi quell'errore, o cambia la riga a mano.
- **`-classpath <path>`** indica le classi che vengono da altrove, come il jar di una libreria.

[Migrazione alla 1.0](../migration/pre-1.0.md) spiega ogni cambiamento, compresi quelli senza riscrittura automatica.

<!-- en: 535f6fe38b -->
### `onion doc`

Scrive la documentazione dell'API in HTML. In un progetto documenta `src/` in `target/doc`:

```bash
onion doc
```

`-d <dir>` scrive altrove. Con dei file sorgente funziona anche fuori da un progetto:

```bash
onion doc -d api src/main.on src/util.on
```

Le pagine mostrano i commenti `/** … */` di classi, interfacce, record, enum e metodi.

<!-- en: 41bb212611 -->
### Dove funzionano i comandi, e codici di uscita

I comandi di progetto cercano `onion.toml` nella directory corrente e poi in ciascuna di quelle superiori. Quindi funzionano anche da `src/` o da qualsiasi altra directory del progetto.

| Codice di uscita | Significato |
|---|---|
| `0` | Tutto a posto |
| `1` | Il progetto, il manifesto, la compilazione, un test o il programma ha fallito |
| `2` | La riga di comando è sbagliata |

<!-- en: 7cea14741c -->
## Manifesto

`onion.toml` richiede `[package]` con due chiavi:

- `name`: una lettera, poi lettere, cifre, `_` e `-`.
- `version`: una versione [SemVer 2.0](https://semver.org/spec/v2.0.0.html), come `0.1.0`.

Una chiave o una tabella che Onion non conosce è un errore, così una scritta male non passa inosservata.

<!-- en: 08007a2308 -->
### `[dependencies]`

Librerie da Maven, una per riga, come `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Metti il nome tra virgolette,** perché contiene i due punti.
- **Le versioni sono esatte.** Un intervallo (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` e `latest.*` sono errori. Una versione `-SNAPSHOT` è accettata.
- **Le librerie di cui una libreria ha bisogno** arrivano insieme, sia in compilazione sia in esecuzione.
- **Una libreria che non si trova** fa fallire la compilazione, con un messaggio che la nomina.

Un singolo script scrive invece `//> using dep "group:artifact:version"` all'inizio: vedi [Esecuzione di script](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Librerie usate solo dai test, scritte come in `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` scrive la voce per te.

- **`onion test` e `onion check`** le usano per i file in `tests/`, e così fa l'editor.
- **`build`, `run`, `package` e `publish`** le ignorano. Non vengono scaricate, non sono nel jar del pacchetto e non vengono richieste a chi usa la tua libreria.
- **Vincono le versioni del programma.** Quando entrambi hanno bisogno di una libreria, i test vengono eseguiti con la versione con cui viene eseguito il programma. La prima esecuzione stampa una nota quando non è quella che hai scritto.
- **`onion.lock` le fissa** in una parte a sé, `[test]`. Un cambiamento in `[dependencies]` elimina quella parte, quindi esegui `onion test` prima di fare il commit del file.
- Una libreria in entrambe le tabelle è un errore. Lo è anche un progetto per percorso o git: scrivilo in `[dependencies]`.

<!-- en: bc5451d4ac -->
### Un altro progetto per percorso

`[dependencies]` può anche indicare un altro progetto Onion con la sua directory:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

La chiave è il `name` nell'`onion.toml` di quel progetto. Il percorso è relativo all'`onion.toml` di questo progetto.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **Che cosa puoi usare:** le sue classi, e le sue funzioni di primo livello per nome. Le funzioni del suo programma (il file che `onion run` avvierebbe) restano fuori.
- **Quando viene compilato:** `build`, `run`, `test` e `package` lo compilano per primo, come farebbe `onion build` nella sua directory. Una modifica lì ricompila anche questo progetto.
- **Le sue dipendenze arrivano insieme**, sia i percorsi sia le coordinate Maven. L'`onion.lock` di questo progetto registra quelle Maven. Quando due progetti chiedono versioni diverse di una libreria, si usa la più recente.
- **I nomi delle classi devono essere diversi.** Una classe presente in entrambi i progetti è un errore che la nomina. Il codice di primo livello di un file conta come una classe: `util.on` in entrambi i progetti entra in conflitto come `utilMain`. Rinominane uno, o comincialo con `module <name>`. Due programmi `src/main.on` vanno bene, purché nient'altro usi quello della libreria.
- I progetti che dipendono l'uno dall'altro in cerchio sono un errore.

<!-- en: 78750e408d -->
### Un progetto da git

Anche un progetto Onion in un repository git può essere una dipendenza. Nessuno deve pubblicarlo da qualche parte:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Si usa come [un progetto indicato per percorso](#another-project-by-path). Per condividere una libreria in questo modo, fanne il push con il suo `onion.toml` alla radice del repository e metti un tag al commit.

- **`tag` o `rev`:** indicane uno. `rev` è un commit completo, 40 cifre esadecimali. Un branch non è accettato, perché si sposta.
- **L'URL** è `https://`, `ssh://`, `git@host:path` o `file://`. I repository privati funzionano con le tue chiavi ssh e il tuo credential helper di git. Una password nell'URL viene rifiutata.
- **`onion.lock` registra il commit** di ogni tag. Un tag spostato in seguito non cambia nulla finché non elimini `onion.lock`.
- **Il comando `git` deve essere installato.** Viene usato solo per un commit che questa macchina non ha ancora. I file sono conservati nella directory della cache di Onion, quindi `onion clean` non fa scaricare di nuovo.
- **Due librerie che chiedono versioni diverse** di una terza sono un errore. Aggiungi quella da usare alle tue `[dependencies]`; vince la tua voce. Può anche essere un `path`, per provare una tua modifica.
- Una libreria può indicare altri progetti per percorso solo all'interno del proprio repository. I sottomoduli git non vengono scaricati e i link simbolici non vengono seguiti.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Altri repository Maven. Vengono cercati nell'ordine in cui sono scritti, **prima** di Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

L'URL è assoluto e comincia con `http`, `https` o `file`. Scrivi un `[[repositories]]` per ciascuno.

<!-- en: 8794df4ab6 -->
### Dove sono conservate le librerie

Le librerie scaricate sono conservate in `ivy/` sotto la directory della cache di Onion, e tutti i progetti le usano. `ONION_CACHE_DIR` sposta quella directory. Una libreria da un repository `file` viene usata dove si trova.

<!-- en: 59a8163c6b -->
### `onion.lock`

Una compilazione scrive `onion.lock` accanto a `onion.toml`. **Fanne il commit**, e tutti compileranno con le stesse librerie.

- **Registra** la versione e lo SHA-256 di ogni libreria, comprese quelle di cui le tue librerie hanno bisogno.
- **Viene riscritto** quando cambi una versione in `[dependencies]` o un repository. Cambiare l'ordine delle righe non conta.
- **Per una [dipendenza git](#a-project-from-git)** contiene il commit a cui il tag corrispondeva.
- **`onion clean` non lo tocca.**
- **La rete non serve** una volta che una compilazione ha trovato le librerie, finché il lock non cambia, manca il file di una libreria o esegui `onion clean`.

La compilazione si ferma quando il contenuto di un file non è quello che dice il lock:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Si ferma anche quando le versioni sono diverse:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Disposizione dei sorgenti

| File | Sono |
|---|---|
| `src/**/*.on` | Il programma. Ne serve almeno uno |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Anch'esso parte del programma: [il database](../guide/database.md) |
| `tests/**/*_test.on` | I test. Possono anche non esserci |

I link simbolici non vengono seguiti.

<!-- en: d647ebb9d6 -->
## Cache di compilazione

`onion build` compila il progetto una volta e conserva il risultato in `target/`. Lo usano anche `run` e `test`:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Tutto viene ricompilato** quando cambia un sorgente, `onion.toml`, una libreria, la versione di Java o Onion stesso. Per questo non serve mai `onion clean`.
- **Una compilazione che fallisce** conserva le classi dell'ultima riuscita.

<!-- en: 11ca4b4626 -->
## Convenzione del punto di ingresso

`onion run` avvia l'unico file di `src/` che è un programma:

1. `src/main.on`, quando ha un'istruzione al primo livello, come `println("hi")` o `val n = 1`.
2. Un file che dichiara una funzione di primo livello `main`.
3. Un file che dichiara un `tool` di primo livello e non ha né un `main` né un'istruzione al primo livello.

Se non c'è un file del genere, o ce n'è più di uno, si ferma e dice che cosa ha trovato.

Gli argomenti dopo `--` vanno al programma. Un [tool](../guide/tools.md) risponde quindi come in uno script:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

La riga di utilizzo mostra il nome del progetto.

<!-- en: 58c0e45301 -->
## Test

<!-- en: 4448331518 -->
### Test con nome in Onion

Salva questo come `tests/math_test.on` ed esegui `onion test`. La libreria standard include `onion.test.FunSuite`. Non serve alcun framework di test esterno.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

Il costruttore registra i casi. `run()` li esegue nell'ordine in cui sono dichiarati. Un'asserzione fallita non impedisce l'esecuzione del caso successivo. Ogni caso ha il proprio risultato nel terminale e in `--report-xml`. Il file condivide un'unica cattura dell'output, mostrata una volta in caso di fallimento o con `--verbose`.

- `assert(condition)` accetta un messaggio facoltativo. `fail(message)` fallisce subito.
- `assertEquals(actual, expected)` e `assertNotEquals(actual, expected)` confrontano i valori, array compresi.
- `intercept(ExceptionType::class) { ... }` restituisce l'eccezione corrispondente. Un'eccezione diversa, o nessuna eccezione, fa fallire il test.
- Ridefinisci `beforeAll()`, `beforeEach()`, `afterEach()` o `afterAll()` per la preparazione e la pulizia. La pulizia viene eseguita anche in caso di fallimento.
- `evaluate()` restituisce i singoli esiti senza stampare. Per la CLI usa `run()`.
- Esegui un file da solo con `onion tests/math_test.on`. Lancia il primo fallimento dopo che tutti i casi sono stati eseguiti.
- Un fallimento mostra il messaggio e la riga nel tuo sorgente. Passa `--stacktrace` a `onion` per la traccia completa della JVM.

<!-- en: 893f229005 -->
### Test basati su file

Un file di test non ha bisogno di una suite. Passa quando arriva alla fine:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Un test chiama per nome le classi e le funzioni di primo livello del progetto:

- Una funzione dichiarata dal file di test prevale su quella del progetto.
- Quando due file del progetto dichiarano una funzione adatta, la chiamata è E0005.
- Le istruzioni di primo livello del progetto non vengono eseguite in un test. Una funzione chiamata che legge un `var` di primo livello trova quindi `0`, `false` o `null`. Lo stesso vale per una che legge un `val`, a meno che il suo valore sia una costante come `val limit = 10`.
- Un test non vede le funzioni di un altro file di test.

I file vengono eseguiti uno dopo l'altro, nell'ordine dei nomi. Uno che fallisce non ferma gli altri. Ciò che un test stampa viene mostrato quando fallisce, o con `--verbose`. Un fallimento indica la riga:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Pulizia

`onion clean` elimina la directory `target/` del progetto e nient'altro:

```text
$ onion clean
Cleaned target
```

Si rifiuta quando `target` è un link simbolico.

<!-- en: de49c232a8 -->
## Compatibilità con script e REPL

Il nome di un comando conta solo come primo argomento, scritto esattamente. `onion build.on` esegue lo script `build.on`, e `onion repl` avvia la [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Rimandato

Un progetto non può ancora fare queste cose:

- più moduli o un workspace in un solo progetto; usa invece [un percorso](#another-project-by-path)
- directory diverse da `src/` e `tests/`
- compilare solo i file cambiati
- rieseguire a ogni modifica di un file; uno script può farlo, con `onion --watch`
- script o hook in `onion.toml`

<!-- en: 1c65830e39 -->
## Prossimi passi

- [Esecuzione di script (onion)](script-runner.md) - Eseguire direttamente un singolo file Onion
- [Compilatore (onionc)](compiler.md) - Compilare in file di classe
- [Shell REPL](repl.md) - Programmazione interattiva
