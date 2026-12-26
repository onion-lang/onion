<!-- en: 2fb110bd4e -->
# Server di linguaggio (`onion-lsp`)

Il server di linguaggio di Onion fornisce funzionalità da IDE per i file `.on`. È usato dall'estensione per VSCode (`vscode-onion/`) e si può integrare con qualsiasi editor che supporti il Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Avviare il server

```bash
onion-lsp
```

Il server comunica su stdin/stdout tramite LSP.

<!-- en: 417a3a7431 -->
## Funzionalità supportate

| Funzionalità | Descrizione |
|---------|-------------|
| Diagnostica | Errori e avvisi di compilazione mentre scrivi, per l'intero progetto |
| Informazioni al passaggio del mouse | La dichiarazione, il tipo inferito e il commento di documentazione di un nome; documentazione per parole chiave e tipi predefiniti |
| Vai alla definizione | Salta a ciò a cui un nome si riferisce, in qualsiasi file del progetto |
| Trova riferimenti | Ogni uso di un nome nel progetto, test compresi |
| Evidenziazioni | Gli altri usi, nel file, del nome sotto il cursore |
| Completamento del codice | I membri dopo `.`, `?.` e `::`; altrove parole chiave, elementi predefiniti, moduli e simboli definiti dall'utente |
| Simboli del documento | Vista a struttura di classi, interfacce, metodi, enum, record e campi |
| Simboli dell'area di lavoro | Cerca simboli nei documenti aperti e nei loro progetti |
| Aiuto sulla firma | Le firme dei metodi mentre scrivi una chiamata |
| Rinomina simbolo | Rinomina ciò su cui si trova il cursore, in tutti i file del progetto |
| Correzioni rapide | Correzioni per un errore, come l'aggiunta di un import |
| Suggerimenti inline | Tipi inferiti e nomi dei parametri, mostrati nel testo |
| Formattazione | Normalizza gli spazi, con la stessa implementazione di `onion fmt` |
| Token semantici | Colora ogni identificatore in base a come lo dichiara il documento |

<!-- en: c9dce5a45a -->
### Diagnostica del progetto

Un file che ha un `onion.toml` in una directory superiore viene controllato insieme a tutti i file sotto `src/`, come li compila `onion build`. Non occorre prima salvare o compilare nulla.

- Un documento aperto nell'editor conta con il suo testo non salvato, file nuovi compresi.
- Quando rinomini un metodo in un file, i file che usano ancora il vecchio nome mostrano l'errore. Vale anche per i file che non hai aperto.
- I file chiusi mostrano solo gli errori. Quelli aperti mostrano anche gli avvisi.
- Finché un file non supera il parsing, mostra i suoi errori di sintassi. Gli altri file continuano a usare la sua ultima versione valida.
- Un file sotto `tests/` viene controllato rispetto a `src/` finché è aperto.

Il controllo avviene in background, quindi la scrittura non viene mai rallentata.

<!-- en: e590ca1843 -->
### Completamento dei membri

Dopo `.`, `?.` o `::` l'elenco contiene i membri di ciò che precede, e nient'altro.

| Scrivi | Ottieni |
|---|---|
| `s.` con una `String` | i suoi metodi e i metodi di estensione per `String` |
| `xs.map { x -> x.` | i membri del tipo dell'elemento |
| `this.` | anche i membri privati |
| `IO::`, `Color::` | metodi statici, campi statici, costanti di enum |

- I tipi vengono dal compilatore, quindi contano l'inferenza e i controlli su null.
- Ogni voce mostra i parametri e il tipo: `map((Int) -> U): List[U]`.
- Un metodo sovraccaricato compare una volta sola, con il numero degli altri overload.
- La riga può essere incompleta, e così i blocchi che la circondano.
- Quando il tipo è sconosciuto, l'elenco ripiega sui metodi e sui campi dichiarati dai documenti aperti.

<!-- en: 013fe79784 -->
### Definizione e informazioni al passaggio del mouse

Entrambe chiedono al compilatore a che cosa si riferisce un nome, invece di cercare la stessa parola.

- `a.run()` porta al `run` della classe di `a`, e all'overload scelto dagli argomenti.
- Una variabile locale, un parametro o un parametro di tipo porta alla dichiarazione del proprio ambito.
- In un progetto, la definizione può trovarsi in un file che non hai aperto.
- Il nome di una libreria non ha una definizione a cui saltare. Il passaggio del mouse ne mostra la firma.
- Su una variabile dichiarata senza tipo, il passaggio del mouse mostra il tipo inferito dal compilatore.
- Il passaggio del mouse mostra il commento `/** … */` sopra una classe, un metodo o un campo.

Nel codice che il compilatore non sa ancora risolvere, entrambe ripiegano sulle dichiarazioni con lo stesso nome.

<!-- en: 4d595d9cc9 -->
### Riferimenti

Trova riferimenti elenca i punti che nominano la stessa cosa, non la stessa parola.

- Cerca in `src/` e `tests/`, aperti o no. Per uno script cerca nello script.
- Il metodo di un'interfaccia, i metodi che lo implementano e i loro override contano come uno solo.
- Commenti e stringhe restano fuori; il codice in un'interpolazione `#{ … }` conta.

<!-- en: 5a79cc8bb9 -->
### Rinomina

La rinomina cambia un nome ovunque si riferisca alla stessa cosa, in ogni file del progetto, test compresi.

- Un'altra variabile, un altro campo o metodo con lo stesso nome conserva il suo.
- Il metodo di un'interfaccia viene rinominato insieme alle sue implementazioni e ai suoi override.
- Commenti e stringhe restano come sono. Il codice in un'interpolazione `#{ … }` viene rinominato.
- Una parola riservata viene scritta tra apici inversi: `` `class` ``.

**Il risultato viene compilato prima che tu lo veda.** Ogni nome deve ancora significare quello che significava. Altrimenti la rinomina viene rifiutata, e il messaggio dice perché:

| Rifiutata quando | Esempio |
|---|---|
| il nuovo nome è in conflitto, o verrebbe catturato | rinominare `a` in `b` dove `b` è un parametro |
| una libreria dichiara il nome, o un metodo che esso ridefinisce | `toString` |
| un file non supera il parsing | correggi prima l'errore di sintassi |
| del codice con errori usa il nome in un modo sconosciuto | correggi prima l'errore |

La rinomina non vede i nomi fuori dal codice. Controlla tu questi: una chiave JSON o YAML che `derive!` prende dal componente di un record, e un flag da riga di comando preso da un parametro.

<!-- en: c61ecfbc0d -->
### Correzioni rapide

Metti il cursore su un errore e apri la lampadina (`Ctrl+.` in VS Code).

| Errore | Correzione |
|---|---|
| un nome scritto male | cambiarlo nel nome simile indicato dal messaggio |
| E0003, un tipo sconosciuto | importarlo dal progetto, dalle sue dipendenze, dalla libreria standard o dal JDK |
| `readText(p)`, non importato automaticamente | scrivere `Files::readText(p)` |
| E0070, un valore che può essere null | `?.`, `?[` o `!!` |
| E0042, un `match` a cui mancano dei casi | aggiungere i casi |
| E0067, un'ultima espressione che non viene restituita | aggiungere `return` |
| E0037, metodi astratti non implementati | scriverli, con i loro tipi e import |

- Un import va nell'`import { … }` del file in ordine alfabetico, o ne inizia uno.
- Una classe ha una correzione di import per ogni pacchetto che contiene quel nome. I pacchetti più comuni vengono prima.
- I casi e i metodi aggiunti lanciano `UnsupportedOperationException` finché non li scrivi.

<!-- en: ea6c7a9559 -->
### Suggerimenti inline

L'editor mostra ciò che il codice lascia sottinteso. Il testo grigio non fa parte del file.

| Scrivi | Vedi |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Un tipo che la riga mostra già non riceve suggerimenti: `val n = 1`, `val b = new StringBuilder()`.
- Solo gli argomenti letterali ricevono il nome del parametro. Un nome di una sola lettera viene omesso.
- Lo stesso vale per il nome di un unico parametro, a meno che il letterale sia `true`, `false` o `null`.
- Un numero proveniente da una mappa o da un metodo Java appare come `Int`, anche se può essere null.

Per disattivarli in VS Code, imposta `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Token semantici

La colorazione propria di un editor si basa sull'aspetto di una parola, quindi `Greeter`, `greet` e `count` sembrano uguali. Il server colora ogni nome in base a come lo dichiara il documento: classe, interfaccia, enum, record, metodo, campo o variabile locale.

- **Un nome di cui non è sicuro mantiene il colore dell'editor.** Vale anche per una parola che è una parola chiave solo in alcuni punti, come `conforms`.
- **Il tuo tema deve supportarlo.** In VS Code, `"editor.semanticHighlighting.enabled": true` lo attiva per qualsiasi tema.

<!-- en: d3d3738f47 -->
### Formattazione

L'editor formatta un file esattamente come `onion fmt`, quindi l'editor e un controllo in CI sono sempre d'accordo.

- Compatta la punteggiatura. Non reindenta, non sposta interruzioni di riga e non tocca le tabulazioni. [Perché](project-cli.md#onion-fmt)
- Prima di cambiare il file, controlla che il nuovo testo abbia gli stessi token del vecchio. In caso contrario il file resta com'è.

<!-- en: 16588c2b2a -->
### Classpath e dipendenze degli script (`//> using`)

Un file che ha un `onion.toml` in una directory superiore viene convalidato come lo compila `onion build`: con gli altri sorgenti del progetto e le dipendenze dichiarate in `onion.toml`. Un file che non ce l'ha è uno script a sé, convalidato rispetto a `.` più i jar a cui si risolvono le sue [direttive `//> using dep`](script-runner.md): lo stesso parser, risolutore e cache di `onion script.on` e `onionc`, così l'editor vede il classpath che vede un'esecuzione.

- **Un download non blocca mai l'editor.** Finché le librerie non sono arrivate, una nota sulle righe delle direttive lo dice, e gli errori dello script vengono trattenuti. Poi il file viene controllato di nuovo.
- **Una direttiva malformata** è un errore alla sua riga e colonna, con il messaggio che stampano `onion` e `onionc`. Il resto del file viene comunque convalidato, rispetto ai jar risolti l'ultima volta dallo script.
- **Una dipendenza che non si può risolvere** è un errore sulle righe delle direttive con il messaggio del risolutore, e il file viene convalidato senza di essa. Il fallimento viene ricordato invece di essere ritentato a ogni tasto; salvare il file fa ritentare.
- **Dentro un progetto le direttive non vengono usate**, come non le usa `onion build`; un avviso sulle righe delle direttive dice di dichiarare la dipendenza in `onion.toml`. (`onion file.on` e `onionc file.on` le leggono comunque quando ricevono direttamente il file.)

<!-- en: f0f09cdc5b -->
## Debug

`onion-lsp --debug-adapter` è un debugger per gli editor. Parla il [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) su stdin/stdout. Richiede un JDK; un runtime Java senza il modulo `jdk.jdi` non basta.

| Puoi | Note |
|---------|-------|
| Fermarti a una riga | anche solo quando vale una condizione (`count > 10`), o per scrivere un messaggio (`count is {count}`) senza fermarti |
| Fermarti a un'eccezione | una non catturata, per impostazione predefinita; anche quelle catturate, se lo chiedi |
| Procedere passo per passo | oltre, dentro e fuori. La libreria standard e le classi di Java vengono attraversate, ma non una lambda che esse chiamano |
| Guardare le variabili | record, liste e mappe mostrano il loro contenuto. Una lambda mostra anche le variabili che condivide con il metodo che la circonda |
| Valutare un'espressione | nell'elenco delle espressioni osservate, al passaggio del mouse o nella console: campi, chiamate di metodi, operatori, indici, `new`. Non le lambda |

Una configurazione `launch` accetta queste chiavi:

| Chiave | Valore |
|-----|-------|
| `program` | lo script da eseguire |
| `command` | `"run"` o `"test"` al posto di `program`: esegue il progetto, o i suoi test |
| `args` | gli argomenti, come lista |
| `cwd` | la directory in cui eseguire; per impostazione predefinita quella dello script |
| `env` | le variabili d'ambiente |
| `classpath` | voci aggiuntive del classpath per uno script, come lista |
| `vmArgs` | opzioni per Java, come lista |
| `console` | `"internalConsole"` mostra l'output nel debugger. Per impostazione predefinita, un editor che ne è capace apre un terminale, dove il programma può anche leggere l'input |

Una configurazione `attach` accetta `host` (`127.0.0.1`), `port` (`5005`) e `cwd`, la directory del progetto. Avvia il programma in modo che [aspetti un debugger](../guide/debugging.md#with-jdb). Quando ti scolleghi, prosegue.

Per esempio, in Neovim con [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Supporto dei simboli

Il server di linguaggio indicizza i seguenti simboli dei documenti aperti:

- Classi, interfacce, enum e record
- Metodi (`def`)
- Campi a livello di classe (`val` / `var`)
- Argomenti dei metodi e variabili locali

Servono per il completamento, i simboli del documento e i simboli dell'area di lavoro. Questi ultimi comprendono anche le classi, i metodi e i campi degli altri file del progetto di un documento aperto.

<!-- en: 9caa180455 -->
## Integrazione con VSCode

Installa l'[estensione Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Avvia `onion-lsp` quando apri un file `.on`, ed esegue il debug del file quando premi F5: `src/` di un progetto come `onion run`, i suoi `tests/` come `onion test`, e qualsiasi altro file come script. [Installazione](../getting-started/installation.md#visual-studio-code) dice come ottenerla.
