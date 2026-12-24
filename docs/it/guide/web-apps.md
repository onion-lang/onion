<!-- en: 82bb94413a -->
# Applicazioni web

Onion serve un'applicazione a pagina singola (SPA) e la sua API JSON con la sola libreria standard. Il browser disegna la pagina. Il server lavora con i record.

Non c'è un linguaggio di template HTML. **Il record è il contratto:** convalida ciò che entra, dà forma a ciò che esce e diventa il tipo TypeScript con cui la pagina viene controllata.

<!-- en: f333b4c26d -->
## Crearne una

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Crea un'API in `src/app.on`, una pagina in `web/` e un test. `onion init --web` fa lo stesso nella directory corrente.

<!-- en: 18d775c8e1 -->
## Un'applicazione completa

**`todos.on`**

```onion
import {
  onion.Server
  java.util.concurrent.ConcurrentSkipListMap
  java.util.concurrent.atomic.AtomicLong
}

record Todo(id: Long, title: String) { shape doc = json }
record Draft(title: String) { shape doc = json }

val todos = new ConcurrentSkipListMap[Long, Todo]()
val ids = new AtomicLong()

val server = Server::start("localhost", 8080)
val api = server.api("/api")

api.get("/todos").returns(Todo::doc().list()) { req -> todos.values().toList }

api.post("/todos").takes(Draft::doc()).returns(Todo::doc()) { req, draft ->
  val todo = new Todo(ids.incrementAndGet(), draft.title())
  todos.put(todo.id(), todo)
  todo
}

api.delete("/todos/:id").runs { req ->
  if todos.remove(req.longParam("id")) == null { throw Server::failure(404, "no such todo") }
}

server.spa("web")
server.await()
```

**`web/index.html`**

```html
<!doctype html>
<ul id="list"></ul>
<script type="module">
  import { api } from "/api/client.js";
  await api.post("/todos", { body: { title: "milk" } });
  const todos = await api.get("/todos");
  document.querySelector("#list").append(...todos.map((todo) => {
    const item = document.createElement("li");
    item.textContent = todo.title;
    return item;
  }));
</script>
```

Il server genera da sé `/api/client.js`, quindi non servono Node.js né una fase di build. Un esempio più grande, con aggiornamenti in tempo reale e routing nella pagina, è [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Route

Una route inizia con metodo e percorso, poi dice che cosa legge e che cosa risponde:

| Passo | Significato |
|---|---|
| `.takes(shape)` | il corpo è questo record; l'handler lo riceve come secondo parametro |
| `.returns(shape) { ... }` | 200 con questo record; `null` è un 404 |
| `.runs { ... }` | 204 senza corpo |

- Le shape sono shape JSON: `shape doc = json` in un record. `Todo::doc().list()` ne è un array.
- Può averne una anche un enum con dei `case`. Il client riceve un'unione, distinta da `type` ([shape](shapes.md#one-of-several)).
- `req.longParam("id")` legge un id dal percorso. Un testo che non è un numero è un 404.
- `req.setCookie(Server::cookie("sid", token))` imposta un cookie nella risposta.
- Le route aggiunte direttamente al server, come `server.get(...)`, funzionano accanto all'API.

<!-- en: b23a1225ed -->
## Parametri di query

Li legge un record, come si legge un corpo:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- I campi sono scalari o liste di scalari. Una lista è un nome che compare più volte: `?tags=a&tags=b`.
- Un `T?` e un campo con valore predefinito si possono omettere. Una lista omessa è vuota.
- Ciò che non corrisponde è un 422 che nomina ogni parametro errato.
- In qualsiasi altra route, `req.params(Search::doc())` legge lo stesso record.

<!-- en: ca03361299 -->
## Errori

| Stato | Quando |
|---|---|
| 400 | il corpo non è JSON, o non è un oggetto |
| 403 | una pagina di un'altra origine ha chiesto una modifica |
| 404 | la route non esiste, o l'handler ha restituito `null` |
| 415 | il corpo non è inviato come `application/json` |
| 422 | un campo è errato; ogni campo errato viene nominato |
| qualsiasi | l'handler ha lanciato `Server::failure(status, message)` |

La risposta è problem JSON (RFC 9457). Il client la trasforma in un `ApiError` con `status`, `message` ed `errors`.

Una regola tua va nel record. Una `IllegalArgumentException` lanciata da lì è un 422 con il suo messaggio:

```onion
record Draft(title: String) {
  shape doc = json
public:
  def this {
    if title.isBlank() { throw new IllegalArgumentException("a todo needs a title") }
  }
}
```

<!-- en: f32d196144 -->
## Accesso

```onion
record Login(name: String, password: String) { shape doc = json }
record User(name: String) { shape doc = json }

val logins = new Sessions[String]()          // a session holds the user's name

api.post("/login").takes(Login::doc()).returns(User::doc()) { req, login ->
  if !Hash::checkPassword(login.password(), store.passwordOf(login.name())) {
    throw Server::failure(401, "wrong name or password")
  }
  logins.start(req, login.name())
  new User(login.name())
}
api.get("/me").returns(User::doc()) { req -> new User(logins.require(req)) }
api.post("/logout").runs { req -> logins.end(req) }
```

- `require(req)` dà ciò che la sessione contiene, oppure risponde 401. `find(req)` dà invece `null`.
- `Hash::password(text)` crea il testo da conservare per una nuova password. È lento di proposito.
- Per un nome sconosciuto, passa `null` a `checkPassword`. Impiega quanto una password sbagliata, così nessuno può capire quali nomi esistono.
- Il cookie contiene un token casuale, nascosto agli script della pagina. Dietro HTTPS è marcato `Secure`.
- Una sessione dura due settimane dall'ultimo uso. `lifetimeSeconds(n)` cambia la durata.

<!-- en: f364c74538 -->
### Limitare i tentativi

`take` conta un tentativo. Uno di troppo è un 429 che dice quanto attendere:

```onion
val tries = new RateLimit(10, 900L)          // 10 times in 15 minutes

api.post("/login").takes(Login::doc()).returns(User::doc()) { req, login ->
  val who = req.clientAddress() + " " + login.name()
  tries.take(who)
  if !Hash::checkPassword(login.password(), store.passwordOf(login.name())) {
    throw Server::failure(401, "wrong name or password")
  }
  tries.clear(who)
  logins.start(req, login.name())
  new User(login.name())
}
```

- L'indirizzo fa parte della chiave, quindi un estraneo non può bloccare un utente tirando a indovinare.
- Dietro un proxy, chiama `server.behindProxy(true)`. Altrimenti ogni client ha l'indirizzo del proxy.
- Il conteggio è tenuto in memoria, da ogni server per conto proprio.

<!-- en: 5ddebedd71 -->
### Conservare le sessioni dopo un riavvio

Le sessioni sono tenute in memoria, quindi un riavvio disconnette tutti. Un database le conserva:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- La tabella `onion_session` viene creata se non c'è. Le sessioni scadute vengono eliminate.
- Il driver del database è una dipendenza, come per ogni uso di `Db`.
- `Sessions::database(db, User::doc())` conserva un record invece di un testo.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` restituisce il client come modulo tipizzato. Scrivilo tra i sorgenti dell'applicazione:

```onion
Files::writeText("web/src/api.ts", api.typescript())
```

```javascript
import { api } from "./api";

const todos = await api.get("/todos");                       // Todo[]
await api.post("/todos", { body: { title: "milk" } });       // checked against Draft
await api.delete("/todos/:id", { params: { id: 3 } });
await api.get("/todo");                                      // does not compile
```

Rinomina un campo nel record Onion, scrivi di nuovo il file, e il compilatore TypeScript elenca ogni punto della pagina da cambiare.

- **Durante lo sviluppo**, lascia che Vite serva la pagina e inoltri le chiamate all'API: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` in `vite.config.ts`.
- Dopo `npm create vite@latest web -- --template react-ts`, quella riga di proxy è l'unica modifica necessaria a Vite. Vi passano i cookie e le modifiche inviate dal server.
- **In produzione**, servi ciò che ha costruito: `server.spa("web/dist")`.
- Nella pagina un `Long` è un `number`, esatto fino a 2^53.

<!-- en: 55837c9d2d -->
## Servire la pagina

`server.spa(directory)` serve i file dell'applicazione, e `index.html` per ogni indirizzo che la pagina gestisce da sé. Ricaricare `/todos/7` funziona.

- Solo il caricamento di una pagina riceve `index.html`. Uno script mancante e un percorso API sconosciuto restano 404.
- `index.html` viene inviato con `Cache-Control: no-cache`, quindi una nuova versione si vede subito.
- Script e stili sono inviati compressi, e un browser che li ha già riceve un 304.

<!-- en: 15c32cc640 -->
## Inviare modifiche alla pagina

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Un controllo decide chi può ascoltare: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Con una query, il controllo la riceve: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Usa un WebSocket, quindi un'applicazione può essere aperta in un numero qualsiasi di schede. Dopo un'interruzione il client si riconnette.
- Dove un proxy non lascia passare i WebSocket, il client usa i server-sent events. In quel caso un browser apre al massimo sei connessioni verso un server con HTTP semplice, sommando tutte le schede. Lascia passare i WebSocket dal proxy, oppure fagli usare HTTP/2.
- Ciò che è stato inviato durante un'interruzione non viene rinviato. Carica lo stato attuale in `onOpen`.
- Una pagina troppo lenta per tenere il passo viene disconnessa e non rallenta mai le altre.
- `onLost` viene chiamato quando la connessione si interrompe, per avvisare l'utente.

<!-- en: c062207329 -->
### Stanze, e chi c'è

Un solo feed serve molte stanze. Indica la stanza nel percorso e di' chi riceve un valore:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` viene eseguito anche dopo ogni interruzione, quindi una pagina che lì riceve il proprio stato non ha bisogno di altre richieste.
- Per non perdere modifiche, tieni lo stesso lock in `onOpen` e dove le modifiche vengono fatte e inviate.
- `page.request()` è la richiesta con cui la pagina ascolta, per i suoi cookie o la sua query.
- Una pagina chiusa viene notata subito. Una la cui rete si è interrotta viene notata entro mezzo minuto.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), un foglio di calcolo che molte persone modificano insieme, si basa su questo.

<!-- en: e719608b03 -->
### Messaggi dalla pagina

Una pagina invia con `api.post`, che viene controllato e riceve risposta. Per un protocollo tuo, come quello di un gioco o di un client esistente, c'è il semplice WebSocket:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

`Server` nella [libreria standard](../reference/stdlib.md#server) contiene i dettagli.

<!-- en: aa0502096b -->
## Filtri

Un filtro viene eseguito attorno a ogni richiesta, per log o regole di accesso:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Il primo filtro aggiunto è il più esterno.

<!-- en: c1a67834a5 -->
## Richieste tra origini diverse

- **CSRF:** l'API rifiuta un `POST`, `PUT`, `PATCH` o `DELETE` fatto dalla pagina di un altro sito. Il browser dice da dove viene una richiesta, quindi non serve un token.
- **CORS:** `api.allowOrigin("https://app.example.com")` ammette un'applicazione servita da altrove. Nella pagina, usa `createClient({ baseUrl: "https://api.example.com" })`.
- Queste regole coprono i percorsi sotto il prefisso dell'API. Non coprono le route altrove.
