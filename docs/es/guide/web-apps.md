<!-- en: 82bb94413a -->
# Aplicaciones web

Onion sirve una aplicación de una sola página (SPA) y la API JSON que tiene detrás sin nada más que la biblioteca estándar. El navegador dibuja la página. El servidor trabaja con registros.

No hay lenguaje de plantillas HTML. **El registro es el contrato:** valida lo que entra, da forma a lo que sale y se convierte en el tipo de TypeScript con el que se comprueba la página.

<!-- en: f333b4c26d -->
## Crear una

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Esto crea una API en `src/app.on`, una página en `web/` y una prueba. `onion init --web` hace lo mismo en el directorio actual.

<!-- en: 18d775c8e1 -->
## Una aplicación completa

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

El propio servidor genera `/api/client.js`, así que no hacen falta Node.js ni un paso de compilación. Hay un ejemplo más grande, con actualizaciones en vivo y rutas en la página, en [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Rutas

Una ruta empieza por su método y su dirección, y después dice qué lee y qué responde:

| Paso | Significado |
|---|---|
| `.takes(shape)` | el cuerpo es este registro; el manejador lo recibe como segundo parámetro |
| `.returns(shape) { ... }` | 200 con este registro; `null` es un 404 |
| `.runs { ... }` | 204 sin cuerpo |

- Los shapes son shapes JSON: `shape doc = json` en un registro. `Todo::doc().list()` es un array de ellos.
- Una enumeración con `case` también puede tener uno. El cliente recibe una unión que se distingue por `type` ([shapes](shapes.md#one-of-several)).
- `req.longParam("id")` lee un id de la dirección. Un texto que no es un número es un 404.
- `req.setCookie(Server::cookie("sid", token))` pone una cookie en la respuesta.
- Las rutas añadidas directamente al servidor, como `server.get(...)`, conviven con la API.

<!-- en: b23a1225ed -->
## Parámetros de consulta

Los lee un registro, igual que se lee un cuerpo:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Los campos son escalares o listas de escalares. Una lista es un nombre que aparece varias veces: `?tags=a&tags=b`.
- `T?` y los campos con valor por defecto se pueden omitir. Una lista omitida está vacía.
- Lo que no encaja es un 422 que nombra cada parámetro incorrecto.
- En cualquier otra ruta, `req.params(Search::doc())` lee el mismo registro.

<!-- en: ca03361299 -->
## Errores

| Estado | Cuándo |
|---|---|
| 400 | el cuerpo no es JSON, o no es un objeto |
| 403 | una página de otro origen pidió un cambio |
| 404 | no existe esa ruta, o el manejador devolvió `null` |
| 415 | el cuerpo no se envió como `application/json` |
| 422 | un campo es incorrecto; se nombran todos los campos incorrectos |
| cualquiera | el manejador lanzó `Server::failure(status, message)` |

La respuesta es problem JSON (RFC 9457). El cliente la convierte en un `ApiError` con `status`, `message` y `errors`.

Tus propias reglas van en el registro. Una `IllegalArgumentException` lanzada en él es un 422 con su mensaje:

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
## Inicio de sesión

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

- `require(req)` da lo que guarda la sesión, o responde 401. `find(req)` da `null` en su lugar.
- `Hash::password(text)` crea el texto que se guarda para una contraseña nueva. Es lento a propósito.
- Para un nombre desconocido, pasa `null` a `checkPassword`. Tarda lo mismo que con una contraseña incorrecta, así que nadie puede saber qué nombres existen.
- La cookie contiene un token aleatorio, oculto para los scripts de la página. Con HTTPS se marca como `Secure`.
- Una sesión dura dos semanas desde su último uso. `lifetimeSeconds(n)` lo cambia.

<!-- en: f364c74538 -->
### Limitar los intentos

`take` cuenta un intento. Uno de más es un 429 que dice cuánto hay que esperar:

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

- La dirección forma parte de la clave, así que un desconocido no puede bloquear a un usuario probando contraseñas.
- Detrás de un proxy, llama a `server.behindProxy(true)`. Sin ello, todos los clientes tienen la dirección del proxy.
- La cuenta se guarda en memoria, y cada servidor lleva la suya.

<!-- en: 5ddebedd71 -->
### Conservar las sesiones tras un reinicio

Las sesiones se guardan en memoria, así que un reinicio cierra la sesión de todos. Una base de datos las conserva:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- La tabla `onion_session` se crea si no existe. Las sesiones caducadas se borran.
- El controlador de la base de datos es una dependencia, como en cualquier uso de `Db`.
- `Sessions::database(db, User::doc())` guarda un registro en lugar de un texto.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` devuelve el cliente como un módulo con tipos. Escríbelo en el código fuente de la aplicación:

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

Cambia el nombre de un campo en el registro de Onion, vuelve a escribir el archivo, y el compilador de TypeScript enumera cada lugar de la página que hay que cambiar.

- **Durante el desarrollo**, deja que Vite sirva la página y reenvíe las llamadas a la API: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` en `vite.config.ts`.
- Después de `npm create vite@latest web -- --template react-ts`, esa línea del proxy es el único cambio que necesita Vite. Las cookies y los cambios enviados pasan por él.
- **En producción**, sirve lo que ha construido: `server.spa("web/dist")`.
- Un `Long` es un `number` en la página, exacto hasta 2^53.

<!-- en: 55837c9d2d -->
## Servir la página

`server.spa(directory)` sirve los archivos de la aplicación, e `index.html` para cualquier dirección que la página gestione por sí misma. Recargar `/todos/7` funciona.

- Solo la carga de una página recibe `index.html`. Un script que falta y una dirección desconocida de la API siguen siendo 404.
- `index.html` se envía con `Cache-Control: no-cache`, así que una versión nueva se ve al momento.
- Los scripts y estilos se envían comprimidos, y un navegador que ya los tiene recibe un 304.

<!-- en: 15c32cc640 -->
## Enviar cambios a la página

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Una comprobación decide quién puede escuchar: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Si hay consulta, la comprobación la recibe: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Usa un WebSocket, así que la aplicación puede estar abierta en cualquier número de pestañas. El cliente vuelve a conectarse tras un corte.
- Si un proxy no deja pasar WebSockets, el cliente usa en su lugar eventos enviados por el servidor (SSE). Entonces, con HTTP simple, un navegador abre como máximo seis conexiones a un servidor, sumando todas las pestañas. Deja pasar los WebSockets por el proxy, o haz que hable HTTP/2.
- Lo que se envió durante un corte no se vuelve a enviar. Carga el estado actual en `onOpen`.
- Una página demasiado lenta para seguir el ritmo se desconecta, y nunca retrasa a las demás.
- `onLost` se llama cuando se corta la conexión, para avisar al usuario.

<!-- en: c062207329 -->
### Salas, y quién está en ellas

Un mismo canal sirve para muchas salas. Nombra la sala en la dirección y di quién recibe un valor:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` también se ejecuta después de cada corte, así que una página que recibe ahí su estado no necesita más peticiones.
- Para no perder ningún cambio, toma el mismo cerrojo en `onOpen` y donde se hacen y envían los cambios.
- `page.request()` es la petición con la que escucha la página, por si necesitas sus cookies o su consulta.
- Una página cerrada se detecta al momento. Una cuya red se cortó se detecta en menos de medio minuto.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), una hoja de cálculo que muchas personas editan a la vez, está hecha con esto.

<!-- en: e719608b03 -->
### Mensajes desde la página

Una página envía con `api.post`, que se comprueba y recibe respuesta. Para un protocolo propio, como el de un juego o el de un cliente ya existente, está el WebSocket a secas:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

`Server`, en la [biblioteca estándar](../reference/stdlib.md#server), tiene los detalles.

<!-- en: aa0502096b -->
## Filtros

Un filtro se ejecuta alrededor de cada petición, para registros o reglas de acceso:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

El primer filtro añadido es el más externo.

<!-- en: c1a67834a5 -->
## Peticiones de otros orígenes

- **CSRF:** la API rechaza un `POST`, `PUT`, `PATCH` o `DELETE` que haga la página de otro sitio. El navegador dice de dónde viene una petición, así que no hace falta ningún token.
- **CORS:** `api.allowOrigin("https://app.example.com")` admite una aplicación servida desde otro lugar. En la página, usa `createClient({ baseUrl: "https://api.example.com" })`.
- Estas reglas cubren las direcciones bajo el prefijo de la API. No cubren las rutas de otros lugares.
