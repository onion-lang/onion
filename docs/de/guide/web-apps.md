<!-- en: 82bb94413a -->
# Webanwendungen

Onion liefert eine Single-Page-Anwendung (SPA) und die JSON-API dahinter allein mit der Standardbibliothek aus. Die Seite stellt der Browser dar. Der Server arbeitet mit Records.

Eine HTML-Vorlagensprache gibt es nicht. **Der Record ist der Vertrag:** Er prüft, was hereinkommt, formt, was hinausgeht, und wird zu dem TypeScript-Typ, gegen den die Seite geprüft wird.

<!-- en: f333b4c26d -->
## Eine Anwendung anlegen

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Das erzeugt eine API in `src/app.on`, eine Seite in `web/` und einen Test. `onion init --web` tut dasselbe im aktuellen Verzeichnis.

<!-- en: 18d775c8e1 -->
## Eine vollständige Anwendung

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

Der Server erzeugt `/api/client.js` selbst, daher braucht es weder Node.js noch einen Build-Schritt. Ein größeres Beispiel mit Live-Aktualisierung und Routing in der Seite ist [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Routen

Eine Route beginnt mit Methode und Pfad und sagt dann, was sie liest und was sie antwortet:

| Schritt | Bedeutung |
|---|---|
| `.takes(shape)` | der Rumpf der Anfrage ist dieser Record; der Handler erhält ihn als zweiten Parameter |
| `.returns(shape) { ... }` | 200 mit diesem Record; `null` ist ein 404 |
| `.runs { ... }` | 204 ohne Rumpf |

- Die Shapes sind JSON-Shapes: `shape doc = json` in einem Record. `Todo::doc().list()` ist ein Array davon.
- Auch ein Enum mit `case` kann einen haben. Der Client erhält eine Union, die sich über `type` unterscheiden lässt ([Shapes](shapes.md#one-of-several)).
- `req.longParam("id")` liest eine ID aus dem Pfad. Text, der keine Zahl ist, ergibt 404.
- `req.setCookie(Server::cookie("sid", token))` setzt ein Cookie in der Antwort.
- Routen, die direkt am Server hinzugefügt werden, etwa mit `server.get(...)`, funktionieren neben der API.

<!-- en: b23a1225ed -->
## Query-Parameter

Ein Record liest sie, genau wie er einen Rumpf liest:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Die Felder sind Skalare oder Listen davon. Eine Liste ist ein Name, der mehrmals vorkommt: `?tags=a&tags=b`.
- `T?` und Felder mit Vorgabewert dürfen fehlen. Eine fehlende Liste ist leer.
- Was nicht passt, ist ein 422, das jeden falschen Parameter nennt.
- In jeder anderen Route liest `req.params(Search::doc())` denselben Record.

<!-- en: ca03361299 -->
## Fehler

| Status | Wann |
|---|---|
| 400 | der Rumpf ist kein JSON oder kein Objekt |
| 403 | eine Seite anderer Herkunft wollte etwas ändern |
| 404 | keine solche Route, oder der Handler lieferte `null` |
| 415 | der Rumpf wurde nicht als `application/json` gesendet |
| 422 | ein Feld ist falsch; jedes falsche Feld wird genannt |
| beliebig | der Handler warf `Server::failure(status, message)` |

Die Antwort ist Problem-JSON (RFC 9457). Der Client macht daraus einen `ApiError` mit `status`, `message` und `errors`.

Eine eigene Regel gehört in den Record. Eine `IllegalArgumentException` daraus wird zu einem 422 mit deren Meldung:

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
## Anmeldung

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

- `require(req)` liefert, was die Sitzung enthält, oder antwortet mit 401. `find(req)` liefert stattdessen `null`.
- `Hash::password(text)` erzeugt den Text, den Sie für ein neues Passwort speichern. Es ist absichtlich langsam.
- Übergeben Sie `checkPassword` bei einem unbekannten Namen `null`. Das dauert so lange wie bei einem falschen Passwort, sodass niemand erkennen kann, welche Namen es gibt.
- Das Cookie enthält ein zufälliges Token, das Skripte der Seite nicht sehen können. Hinter HTTPS wird es als `Secure` markiert.
- Eine Sitzung hält zwei Wochen ab der letzten Verwendung. `lifetimeSeconds(n)` ändert das.

<!-- en: f364c74538 -->
### Versuche begrenzen

`take` zählt einen Versuch. Einer zu viel ergibt ein 429, das sagt, wie lange zu warten ist:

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

- Die Adresse ist Teil des Schlüssels, daher kann kein Fremder einen Benutzer durch Raten aussperren.
- Rufen Sie hinter einem Proxy `server.behindProxy(true)` auf. Sonst hat jeder Client die Adresse des Proxys.
- Gezählt wird im Arbeitsspeicher, von jedem Server für sich.

<!-- en: 5ddebedd71 -->
### Sitzungen über einen Neustart hinweg behalten

Sitzungen liegen im Arbeitsspeicher, ein Neustart meldet also alle ab. Eine Datenbank behält sie:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- Die Tabelle `onion_session` wird angelegt, wenn sie fehlt. Abgelaufene Sitzungen werden gelöscht.
- Der Treiber der Datenbank ist eine Abhängigkeit, wie bei jeder Verwendung von `Db`.
- `Sessions::database(db, User::doc())` speichert einen Record statt eines Textes.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` liefert den Client als typisiertes Modul. Schreiben Sie es in den Quelltext der Anwendung:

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

Benennen Sie ein Feld im Onion-Record um und schreiben Sie die Datei neu, dann zählt der TypeScript-Compiler jede Stelle der Seite auf, die zu ändern ist.

- **Während der Entwicklung** lassen Sie Vite die Seite ausliefern und API-Aufrufe weiterleiten: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` in `vite.config.ts`.
- Nach `npm create vite@latest web -- --template react-ts` ist diese Proxy-Zeile die einzige Änderung, die Vite braucht. Cookies und gesendete Änderungen gehen hindurch.
- **Im Produktivbetrieb** liefern Sie aus, was gebaut wurde: `server.spa("web/dist")`.
- Ein `Long` ist in der Seite ein `number` und bis 2^53 genau.

<!-- en: 55837c9d2d -->
## Die Seite ausliefern

`server.spa(directory)` liefert die Dateien der Anwendung aus und `index.html` für jede Adresse, die die Seite selbst verarbeitet. `/todos/7` neu zu laden funktioniert.

- Nur das Laden einer Seite erhält `index.html`. Ein fehlendes Skript und ein unbekannter API-Pfad ergeben weiterhin 404.
- `index.html` wird mit `Cache-Control: no-cache` gesendet, eine neue Version ist also sofort zu sehen.
- Skripte und Stylesheets werden komprimiert gesendet, und ein Browser, der sie schon hat, erhält ein 304.

<!-- en: 15c32cc640 -->
## Änderungen an die Seite senden

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Eine Prüfung entscheidet, wer mithören darf: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Gibt es Query-Parameter, erhält die Prüfung auch diese: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Verwendet wird ein WebSocket, daher darf eine Anwendung in beliebig vielen Tabs offen sein. Nach einer Unterbrechung verbindet sich der Client neu.
- Lässt ein Proxy keinen WebSocket durch, verwendet der Client stattdessen Server-Sent Events. Dann öffnet ein Browser über einfaches HTTP höchstens sechs Verbindungen zu einem Server, alle Tabs zusammengenommen. Lassen Sie WebSockets durch den Proxy, oder lassen Sie ihn HTTP/2 sprechen.
- Was während einer Unterbrechung gesendet wurde, wird nicht noch einmal gesendet. Laden Sie den aktuellen Stand in `onOpen`.
- Eine Seite, die nicht mithalten kann, wird getrennt und hält die anderen nie auf.
- `onLost` wird aufgerufen, wenn die Verbindung abbricht, damit Sie den Benutzer informieren können.

<!-- en: c062207329 -->
### Räume, und wer darin ist

Ein Feed bedient viele Räume. Nennen Sie den Raum im Pfad, und sagen Sie, wer einen Wert erhält:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` läuft auch nach jeder Unterbrechung, daher braucht eine Seite, die dort ihren Stand erhält, keine weitere Anfrage.
- Damit keine Änderung verloren geht, halten Sie dieselbe Sperre in `onOpen` und dort, wo Änderungen vorgenommen und gesendet werden.
- `page.request()` ist die Anfrage, mit der die Seite mithört, falls Sie ihre Cookies oder Query-Parameter brauchen.
- Eine geschlossene Seite wird sofort bemerkt. Eine Seite mit abgebrochenem Netz wird innerhalb einer halben Minute bemerkt.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), eine Tabellenkalkulation, die viele gleichzeitig bearbeiten, baut darauf auf.

<!-- en: e719608b03 -->
### Nachrichten von der Seite

Eine Seite sendet mit `api.post`; das wird geprüft und beantwortet. Für ein eigenes Protokoll, etwa das eines Spiels oder eines vorhandenen Clients, gibt es den reinen WebSocket:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

Einzelheiten stehen bei `Server` in der [Standardbibliothek](../reference/stdlib.md#server).

<!-- en: aa0502096b -->
## Filter

Ein Filter läuft um jede Anfrage herum, für Protokollierung oder Zugriffsregeln:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Der zuerst hinzugefügte Filter liegt ganz außen.

<!-- en: c1a67834a5 -->
## Anfragen anderer Herkunft

- **CSRF:** Die API weist ein `POST`, `PUT`, `PATCH` oder `DELETE` zurück, das von der Seite einer anderen Website kommt. Der Browser sagt, woher eine Anfrage stammt, daher ist kein Token nötig.
- **CORS:** `api.allowOrigin("https://app.example.com")` lässt eine Anwendung zu, die anderswo ausgeliefert wird. Verwenden Sie in der Seite `createClient({ baseUrl: "https://api.example.com" })`.
- Diese Regeln gelten für die Pfade unter dem Präfix der API. Für Routen an anderer Stelle gelten sie nicht.
