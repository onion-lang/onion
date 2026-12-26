<!-- en: 58942a6267 -->
# Effetti

Un effetto è qualcosa che una chiamata può fare al mondo fuori dal programma, come leggere un file o usare la rete. Il compilatore ricava gli effetti di ogni metodo, e `--effects` li stampa:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` compila e stampa. `onion --effects` stampa, e poi esegue lo script.

Questa pagina elenca gli effetti, dice da dove vengono, e che cosa l'analisi promette e non promette. Un `tool` li usa per dichiarare che cosa può fare: vedi la [guida ai tool](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Il vocabolario

Un metodo ha un insieme di effetti. L'insieme vuoto viene stampato come `pure`.

| Effetto | Che cosa può fare la chiamata |
|---|---|
| `read` | Leggere il file system |
| `write` | Scrivere sul file system. `Files::copy` ha sia `read` sia `write` |
| `net` | Usare la rete, in entrambe le direzioni |
| `exec` | Avviare, sostituire o terminare un processo: `Proc::run`, e anche `System::exit` |
| `env` | Leggere l'ambiente del processo: variabili d'ambiente, proprietà di sistema, directory di lavoro, statistiche della JVM |
| `clock` | Leggere l'orologio o attendere: `DateTime::now`, `Timing::sleep` |
| `rand` | Attingere a una fonte casuale |
| `console` | Usare stdin, stdout o stderr |
| `unknown` | Qualsiasi cosa: il compilatore non ha informazioni su questa chiamata |

Un metodo Java che nessuno ha classificato è `unknown`, non `pure`. Un `tool` che fa una chiamata del genere deve ammettere `unknown` esplicitamente.

Un altro effetto, `mutate`, è interno. Significa che la chiamata scrive memoria che le sopravvive: un campo, l'elemento di un array, una collezione, uno `StringBuilder`. Riguarda lo stato del programma stesso, quindi un `tool` non lo dichiara mai (`requires { mutate }` è E0079). L'espressione di un [contratto](specification.md) deve esserne priva.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Un costruttore che riempie il proprio `this` non muta nulla, perché nessun altro possiede ancora l'oggetto. Quindi `new Counter(1)` è `pure`.

<!-- en: 69fa931ead -->
## Da dove vengono le informazioni

Il compilatore include una tabella, `onion/effect-table.txt`. Ogni riga classifica un metodo, o un'intera classe con `*`. Una riga per un metodo prevale su quella per la sua classe:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

La tabella copre:

- **La libreria standard, per intero.** Le classi con effetti sono `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` e `ToolCli`. Tra i metodi di estensione predefiniti, `getOrPut` su una `Map` (`onion.prelude.Extension$Map_K_V`) è `mutate`.
- **I valori e le collezioni comuni del JDK**, e `java.time`, i cui metodi `now` sono `clock`.
- **L'accesso ai file del JDK**: gli stream di file e `File` in `java.io`, e `java.nio.file.Files`. I wrapper come `BufferedReader` restano `unknown`, perché possono avvolgere un socket o `System.in`.
- **Chiamate note del JDK che hanno effetti**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`, e `PrintStream`, il tipo di `System::out`.

Per le classi che contengono stato modificabile, come `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` e `StringJoiner`, il valore predefinito è `mutate`. Sono elencati come `pure` solo i metodi di cui si sa che non toccano l'oggetto, e così i costruttori. Perciò un metodo aggiunto da un JDK successivo non è mai `pure` per sbaglio.

La tabella conosce i tipi, non gli oggetti. Un `PrintStream` conta come `console` anche quando scrive su un file. Quando questo è importante, usa `Files` e `IO`.

<!-- en: da175cbc5d -->
## Le librerie possono classificare le proprie chiamate

Il jar di una libreria può portare una propria tabella, nello stesso formato, in:

```text
META-INF/onion/effect-table.txt
```

Il compilatore la legge da ogni jar nel classpath di compilazione: `-classpath`, le righe `//> using dep` di uno script e le `[dependencies]` di un progetto. Un `tool` che chiama la libreria dichiara allora gli effetti reali, come `requires { net, env }`, invece di `unknown`.

Un effetto può nominare un operando fisso, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- L'operando è tutto ciò che va dal primo `:` alla `,` successiva, senza gli spazi intorno.
- Non può essere vuoto, e `pure` e `unknown` non ne accettano.
- `--plan` lo mostra, e `--contract` lo elenca in `staticOperands`, per ogni chiamata di quel metodo. Si aggiunge agli operandi letti dalla chiamata stessa (vedi [Operandi scritti nel sorgente](../guide/tools.md#operands-the-source-spells-out)).

Il compilatore applica queste regole alla tabella di una libreria:

- **Solo le proprie classi.** Una riga conta solo se il file della classe è nello stesso jar. Le altre righe vengono ignorate, con un avviso per jar, **W0018**.
- **La tabella predefinita prevale per `onion.*` e `java.*`.** Una libreria può comunque classificare una classe `onion.*` che la tabella predefinita non copre, come `onion.llm.Llm`.
- **Il primo jar nel classpath possiede una classe.** Quando due jar classificano la stessa classe, contano solo le righe del primo.
- **Una tabella malformata viene ignorata per intero.** L'avviso **W0017** nomina il jar e la riga. Le chiamate al jar tornano a essere `unknown`, quindi un `tool` che lo usa fallisce con E0077.

Il compilatore legge queste tabelle solo per un programma che dichiara un `tool`, o con `--effects`. Non guarda nelle directory del classpath. `--Wno W0017,W0018` disattiva entrambi gli avvisi.

<!-- en: 3b1b297eb1 -->
## Come si calcola l'insieme di un metodo

Il compilatore guarda ogni chiamata nel corpo e ne unisce gli effetti:

- Una chiamata a una libreria prende i suoi effetti dalla tabella.
- Una chiamata a un metodo o costruttore del tuo programma prende gli effetti calcolati per quello, attraverso qualsiasi numero di chiamate, ricorsione compresa.
- Una chiamata che nessuno dei due spiega è `unknown`.

Due casi possono sorprenderti:

- **Una lambda** conta per il metodo che la crea, non per quello che la chiama.
- **Un argomento predefinito** conta per ogni chiamante che lo omette. Con `def f(n: Long = System::currentTimeMillis())`, `f` è `pure` e chi chiama `f()` ha `clock`.

Il risultato dice che cosa un metodo *può* fare, non che cosa farà in una singola esecuzione. Un ramo che non viene mai eseguito conta comunque. La domanda è «che cosa permetto quando lo eseguo?», quindi un effetto in più è innocuo e uno mancante no.

<!-- en: 5e3e6e11ef -->
## Che cosa non promette

- **Non è una sandbox.** Nulla impedisce a un programma di essere eseguito. Gli effetti servono perché tu, o un `tool`, possiate decidere se deve esserlo.
- **Reflection, class loader e codice nativo non vengono seguiti.** La chiamata che li raggiunge è `unknown`.
- **La tabella descrive la libreria standard così come viene fornita.** Se fornisci una tua classe di nome `onion.Files`, è ancora la tabella a rispondere per essa.
- **Gli operandi sono incompleti.** `--plan` mostra anche gli operandi che riesce a leggere nel sorgente: l'host di un URL letterale, un comando `Proc`, il nome dato a `System::getenv`, un percorso letterale. Un operando che non è un letterale viene stampato come `(operand not statically known)`, e non viene mai indovinato.
