# Web Apps

Onion serves a single-page app (SPA) and the JSON API behind it, with nothing but the standard
library. The browser renders the page. The server deals in records.

There is no HTML template language. **The record is the contract:** it validates what comes in,
shapes what goes out, and becomes the TypeScript type the page is checked against.

## Start one

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

This makes an API in `src/app.on`, a page in `web/` and a test. `onion init --web` does the same in
the current directory.

## A complete app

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

The server makes `/api/client.js` itself, so this needs no Node.js and no build step.
A larger example, with live updates and routing in the page, is
[`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

## Routes

A route starts with its method and path, then says what it reads and answers:

| Step | Meaning |
|---|---|
| `.takes(shape)` | the body is this record; the handler gets it as its second parameter |
| `.returns(shape) { ... }` | 200 with this record; `null` is a 404 |
| `.runs { ... }` | 204 with no body |

- Shapes are JSON shapes: `shape doc = json` in a record. `Todo::doc().list()` is an array of them.
- An enum with `case`s can have one too. The client gets a union, told apart by `type` ([shapes](shapes.md#one-of-several)).
- `req.longParam("id")` reads an id from the path. Text that is not a number is a 404.
- `req.setCookie(Server::cookie("sid", token))` sets a cookie on the answer.
- Routes added directly to the server, such as `server.get(...)`, work beside the API.

## Query parameters

A record reads them, as one reads a body:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- The fields are scalars, or lists of them. A list is a name that stands several times: `?tags=a&tags=b`.
- `T?` and a field with a default may be left out. A list that is left out is empty.
- What does not fit is a 422 that names each wrong parameter.
- In any other route, `req.params(Search::doc())` reads the same record.

## Errors

| Status | When |
|---|---|
| 400 | the body is not JSON, or not an object |
| 403 | a page of another origin asked for a change |
| 404 | no such route, or the handler returned `null` |
| 415 | the body is not sent as `application/json` |
| 422 | a field is wrong; every wrong field is named |
| any | the handler threw `Server::failure(status, message)` |

The answer is problem JSON (RFC 9457). The client turns it into an `ApiError` with `status`,
`message` and `errors`.

A rule of your own goes in the record. An `IllegalArgumentException` from it is a 422 with its
message:

```onion
record Draft(title: String) {
  shape doc = json
public:
  def this {
    if title.isBlank() { throw new IllegalArgumentException("a todo needs a title") }
  }
}
```

## Login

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

- `require(req)` gives what the session holds, or answers 401. `find(req)` gives `null` instead.
- `Hash::password(text)` makes the text to keep for a new password. It is slow on purpose.
- For an unknown name, pass `null` to `checkPassword`. It takes as long as a wrong password, so
  nobody can tell which names exist.
- The cookie holds a random token, hidden from page scripts. Behind HTTPS it is marked `Secure`.
- A session lasts two weeks from its last use. `lifetimeSeconds(n)` changes that.

### Limit the attempts

`take` counts an attempt. One too many is a 429 that says how long to wait:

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

- The address is part of the key, so a stranger cannot lock a user out by guessing.
- Behind a proxy, call `server.behindProxy(true)`. Without it every client has the proxy's address.
- The count is kept in memory, by each server on its own.

### Keep sessions over a restart

Sessions are kept in memory, so a restart signs everyone out. A database keeps them:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- The table `onion_session` is made when it is not there. Expired sessions are deleted.
- The database's driver is a dependency, as for any use of `Db`.
- `Sessions::database(db, User::doc())` keeps a record instead of a text.

## TypeScript, React, Vue, Vite

`api.typescript()` returns the client as a typed module. Write it into the app's sources:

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

Rename a field in the Onion record, write the file again, and the TypeScript compiler lists
every place in the page to change.

- **In development**, let Vite serve the page and pass API calls on:
  `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` in `vite.config.ts`.
- After `npm create vite@latest web -- --template react-ts`, that proxy line is the only change
  Vite needs. Cookies and pushed changes pass through it.
- **In production**, serve what it built: `server.spa("web/dist")`.
- A `Long` is a `number` in the page, which is exact up to 2^53.

## OpenAPI

`api.openapi(title, version)` describes the same routes as an OpenAPI 3.1 document. A page that shows the API,
a client in another language, or a gateway reads it:

```onion
server.get("/openapi.json") { req -> Server::json(api.openapi("Todos", "1.0")) }
```

- Each record and each enum is a schema under its own name.
- `Search::doc().describe("text", "Words to look for")` puts a description in the document.
- An error is described as the problem JSON that the server sends.
- Everything that can reach the address reads the whole API. Add a check when it is not public.

## Serving the page

`server.spa(directory)` serves the app's files, and `index.html` for any address the page routes
by itself. Reloading `/todos/7` works.

- Only a page load gets `index.html`. A missing script and an unknown API path are still 404.
- `index.html` is sent with `Cache-Control: no-cache`, so a new release is seen at once.
- Scripts and styles go out compressed, and a browser that has them already gets a 304.

## Pushing changes to the page

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

A check decides who may listen: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`.
With a query, the check receives it: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- It uses a WebSocket, so an app may be open in any number of tabs. The client connects again after a break.
- Where a proxy lets no WebSocket through, the client uses server-sent events instead. Then a browser
  opens at most six connections to one server over plain HTTP, all tabs together. Let WebSockets
  through the proxy, or have it speak HTTP/2.
- What was sent during a break is not sent again. Load the current state in `onOpen`.
- A page too slow to keep up is disconnected, and never holds up the others.
- `onLost` is called when the connection breaks, to tell the user.

### Rooms, and who is there

One feed serves many rooms. Name the room in the path, and say who gets a value:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` also runs after each break, so a page that receives its state there needs no other request.
- To lose no change, hold the same lock in `onOpen` and where changes are made and sent.
- `page.request()` is the request the page listens with, for its cookies or its query.
- A page that was closed is noticed at once. One whose network broke is noticed within half a minute.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), a spreadsheet that
many people edit at once, is built on this.

### Messages from the page

A page sends with `api.post`, which is checked and answered. For a protocol of your own, such as a
game's or an existing client's, there is the bare WebSocket:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

`Server` in the [standard library](../reference/stdlib.md#server) has the details.

## Filters

A filter runs around every request, for logging or access rules:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

The first filter added is the outermost.

## Cross-origin requests

- **CSRF:** the API refuses a `POST`, `PUT`, `PATCH` or `DELETE` that another site's page makes.
  The browser says where a request comes from, so no token is needed.
- **CORS:** `api.allowOrigin("https://app.example.com")` admits an app served from elsewhere. In
  the page, use `createClient({ baseUrl: "https://api.example.com" })`.
- These rules cover the paths under the API's prefix. They do not cover routes elsewhere.
