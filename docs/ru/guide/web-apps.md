<!-- en: 82bb94413a -->
# Веб-приложения

Onion обслуживает одностраничное приложение (SPA) и JSON API для него с помощью одной лишь стандартной библиотеки. Страницу отображает браузер. Сервер имеет дело с записями.

Языка HTML-шаблонов нет. **Запись — это контракт:** она проверяет входящие данные, задаёт форму исходящих и становится типом TypeScript, по которому проверяется страница.

<!-- en: f333b4c26d -->
## Создать приложение

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Команда создаёт API в `src/app.on`, страницу в `web/` и тест. `onion init --web` делает то же самое в текущем каталоге.

<!-- en: 18d775c8e1 -->
## Полное приложение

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

Сервер сам создаёт `/api/client.js`, поэтому не нужны ни Node.js, ни шаг сборки. Более крупный пример с обновлениями в реальном времени и маршрутизацией на странице — [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Маршруты

Маршрут начинается с метода и пути, а затем говорит, что он читает и чем отвечает:

| Шаг | Значение |
|---|---|
| `.takes(shape)` | тело запроса — эта запись; обработчик получает её вторым параметром |
| `.returns(shape) { ... }` | 200 с этой записью; `null` — это 404 |
| `.runs { ... }` | 204 без тела |

- Здесь используются JSON shape: `shape doc = json` в записи. `Todo::doc().list()` — это массив таких записей.
- Перечисление с `case` тоже может иметь shape. Клиент получает объединение, варианты которого различаются по `type` ([Shape](shapes.md#one-of-several)).
- `req.longParam("id")` читает идентификатор из пути. Текст, который не является числом, даёт 404.
- `req.setCookie(Server::cookie("sid", token))` устанавливает cookie в ответе.
- Маршруты, добавленные прямо к серверу, например `server.get(...)`, работают рядом с API.

<!-- en: b23a1225ed -->
## Параметры запроса

Их читает запись — так же, как тело:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Поля — это скаляры или списки скаляров. Список — это имя, которое встречается несколько раз: `?tags=a&tags=b`.
- `T?` и поля со значением по умолчанию можно не указывать. Неуказанный список пуст.
- Неподходящие данные дают 422, где назван каждый неверный параметр.
- В любом другом маршруте ту же запись читает `req.params(Search::doc())`.

<!-- en: ca03361299 -->
## Ошибки

| Код | Когда |
|---|---|
| 400 | тело — не JSON или не объект |
| 403 | изменение запросила страница из другого источника |
| 404 | такого маршрута нет, или обработчик вернул `null` |
| 415 | тело отправлено не как `application/json` |
| 422 | неверно поле; названы все неверные поля |
| любой | обработчик выбросил `Server::failure(status, message)` |

Ответ приходит в формате problem JSON (RFC 9457). Клиент превращает его в `ApiError` с полями `status`, `message` и `errors`.

Собственное правило помещается в запись. `IllegalArgumentException` из неё становится 422 с её сообщением:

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
## Вход пользователей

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

- `require(req)` возвращает то, что хранит сессия, или отвечает 401. `find(req)` вместо этого возвращает `null`.
- `Hash::password(text)` создаёт текст, который нужно хранить для нового пароля. Он намеренно медленный.
- Для неизвестного имени передайте в `checkPassword` значение `null`. Проверка займёт столько же времени, сколько при неверном пароле, и никто не узнает, какие имена существуют.
- В cookie хранится случайный токен, недоступный скриптам страницы. При работе через HTTPS он помечается как `Secure`.
- Сессия живёт две недели с последнего использования. Изменить это можно через `lifetimeSeconds(n)`.

<!-- en: f364c74538 -->
### Ограничение числа попыток

`take` засчитывает попытку. Лишняя попытка даёт 429, где сказано, сколько ждать:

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

- Адрес входит в ключ, поэтому посторонний не сможет заблокировать пользователя, подбирая пароль.
- За прокси вызовите `server.behindProxy(true)`. Без этого у всех клиентов будет адрес прокси.
- Счёт хранится в памяти, у каждого сервера свой.

<!-- en: 5ddebedd71 -->
### Сохранение сессий при перезапуске

Сессии хранятся в памяти, поэтому после перезапуска всем придётся войти заново. База данных их сохраняет:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- Таблица `onion_session` создаётся, если её нет. Истёкшие сессии удаляются.
- Драйвер базы данных — это зависимость, как и при любом использовании `Db`.
- `Sessions::database(db, User::doc())` хранит запись, а не текст.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` возвращает клиент в виде типизированного модуля. Запишите его в исходный код приложения:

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

Переименуйте поле в записи Onion, запишите файл заново, и компилятор TypeScript перечислит все места страницы, которые нужно изменить.

- **При разработке** пусть Vite отдаёт страницу и передаёт вызовы API дальше: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` в `vite.config.ts`.
- После `npm create vite@latest web -- --template react-ts` эта строка с прокси — единственное изменение, которое нужно Vite. Cookie и отправленные сервером изменения проходят через него.
- **В рабочей среде** отдавайте то, что он собрал: `server.spa("web/dist")`.
- `Long` на странице — это `number`, точный до 2^53.

<!-- en: 55837c9d2d -->
## Как отдавать страницу

`server.spa(directory)` отдаёт файлы приложения, а для любого адреса, который страница обрабатывает сама, — `index.html`. Перезагрузка `/todos/7` работает.

- `index.html` отдаётся только при загрузке страницы. Отсутствующий скрипт и неизвестный путь API по-прежнему дают 404.
- `index.html` отправляется с `Cache-Control: no-cache`, поэтому новая версия видна сразу.
- Скрипты и стили отправляются сжатыми, а браузер, у которого они уже есть, получает 304.

<!-- en: 15c32cc640 -->
## Отправка изменений на страницу

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Кому разрешено слушать, решает проверка: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Если есть параметры запроса, проверка получает и их: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Используется WebSocket, поэтому приложение можно открыть в любом числе вкладок. После обрыва клиент подключается снова.
- Если прокси не пропускает WebSocket, клиент использует вместо него события, отправляемые сервером (SSE). Тогда по обычному HTTP браузер открывает к одному серверу не более шести соединений на все вкладки вместе. Разрешите WebSocket в прокси или включите в нём HTTP/2.
- То, что было отправлено во время обрыва, повторно не отправляется. Загружайте текущее состояние в `onOpen`.
- Страница, которая не успевает принимать данные, отключается и никогда не задерживает остальные.
- При обрыве соединения вызывается `onLost`, чтобы можно было сообщить пользователю.

<!-- en: c062207329 -->
### Комнаты и кто в них находится

Один канал обслуживает много комнат. Укажите комнату в пути и скажите, кто получает значение:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` выполняется и после каждого обрыва, поэтому странице, которая получает там своё состояние, другие запросы не нужны.
- Чтобы не потерять ни одного изменения, удерживайте одну и ту же блокировку в `onOpen` и там, где изменения вносятся и отправляются.
- `page.request()` — это запрос, с которым страница слушает; из него можно взять cookie или параметры.
- Закрытая страница обнаруживается сразу. Страница с пропавшей сетью — в течение полуминуты.

На этом построен [`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet) — электронная таблица, которую одновременно редактируют много людей.

<!-- en: e719608b03 -->
### Сообщения от страницы

Страница отправляет данные через `api.post`; они проверяются, и на них приходит ответ. Для собственного протокола, например игры или уже существующего клиента, есть обычный WebSocket:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

Подробности — в описании `Server` в [стандартной библиотеке](../reference/stdlib.md#server).

<!-- en: aa0502096b -->
## Фильтры

Фильтр выполняется вокруг каждого запроса — для журналирования или правил доступа:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Фильтр, добавленный первым, — самый внешний.

<!-- en: c1a67834a5 -->
## Запросы из других источников

- **CSRF:** API отвергает `POST`, `PUT`, `PATCH` и `DELETE` от страницы другого сайта. Браузер сообщает, откуда пришёл запрос, поэтому токен не нужен.
- **CORS:** `api.allowOrigin("https://app.example.com")` допускает приложение, размещённое в другом месте. На странице используйте `createClient({ baseUrl: "https://api.example.com" })`.
- Эти правила действуют для путей с префиксом API. На маршруты в других местах они не распространяются.
