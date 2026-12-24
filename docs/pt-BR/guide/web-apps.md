<!-- en: 82bb94413a -->
# Aplicações web

O Onion serve uma aplicação de página única (SPA) e a API JSON por trás dela sem nada além da biblioteca padrão. O navegador desenha a página. O servidor lida com registros.

Não há linguagem de templates HTML. **O registro é o contrato:** ele valida o que entra, dá forma ao que sai e se torna o tipo TypeScript com que a página é verificada.

<!-- en: f333b4c26d -->
## Criar uma

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Isso cria uma API em `src/app.on`, uma página em `web/` e um teste. `onion init --web` faz o mesmo no diretório atual.

<!-- en: 18d775c8e1 -->
## Uma aplicação completa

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

O próprio servidor gera `/api/client.js`, então não é preciso Node.js nem uma etapa de build. Um exemplo maior, com atualizações ao vivo e rotas na página, está em [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Rotas

Uma rota começa com seu método e caminho e depois diz o que lê e o que responde:

| Etapa | Significado |
|---|---|
| `.takes(shape)` | o corpo é este registro; o handler o recebe como segundo parâmetro |
| `.returns(shape) { ... }` | 200 com este registro; `null` é um 404 |
| `.runs { ... }` | 204 sem corpo |

- Os shapes são shapes JSON: `shape doc = json` em um registro. `Todo::doc().list()` é um array deles.
- Uma enumeração com `case` também pode ter um. O cliente recebe uma união, distinguida por `type` ([shapes](shapes.md#one-of-several)).
- `req.longParam("id")` lê um id do caminho. Um texto que não é número é um 404.
- `req.setCookie(Server::cookie("sid", token))` define um cookie na resposta.
- Rotas adicionadas diretamente ao servidor, como `server.get(...)`, funcionam ao lado da API.

<!-- en: b23a1225ed -->
## Parâmetros de consulta

Um registro os lê, do mesmo jeito que se lê um corpo:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Os campos são escalares ou listas de escalares. Uma lista é um nome que aparece várias vezes: `?tags=a&tags=b`.
- `T?` e campos com valor padrão podem ser omitidos. Uma lista omitida fica vazia.
- O que não se encaixa é um 422 que cita cada parâmetro errado.
- Em qualquer outra rota, `req.params(Search::doc())` lê o mesmo registro.

<!-- en: ca03361299 -->
## Erros

| Status | Quando |
|---|---|
| 400 | o corpo não é JSON, ou não é um objeto |
| 403 | uma página de outra origem pediu uma alteração |
| 404 | não existe essa rota, ou o handler devolveu `null` |
| 415 | o corpo não foi enviado como `application/json` |
| 422 | um campo está errado; todos os campos errados são citados |
| qualquer um | o handler lançou `Server::failure(status, message)` |

A resposta é problem JSON (RFC 9457). O cliente a transforma em um `ApiError` com `status`, `message` e `errors`.

Uma regra sua fica no registro. Uma `IllegalArgumentException` lançada nele é um 422 com a mensagem dela:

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

- `require(req)` dá o que a sessão guarda, ou responde 401. `find(req)` dá `null` em vez disso.
- `Hash::password(text)` cria o texto a guardar para uma senha nova. É lento de propósito.
- Para um nome desconhecido, passe `null` a `checkPassword`. Demora o mesmo que uma senha errada, então ninguém consegue saber quais nomes existem.
- O cookie contém um token aleatório, escondido dos scripts da página. Com HTTPS, ele é marcado como `Secure`.
- Uma sessão dura duas semanas desde o último uso. `lifetimeSeconds(n)` muda isso.

<!-- en: f364c74538 -->
### Limitar as tentativas

`take` conta uma tentativa. Uma a mais é um 429 que diz quanto tempo esperar:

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

- O endereço faz parte da chave, então um estranho não consegue bloquear um usuário tentando adivinhar a senha.
- Atrás de um proxy, chame `server.behindProxy(true)`. Sem isso, todos os clientes têm o endereço do proxy.
- A contagem fica na memória, e cada servidor mantém a sua.

<!-- en: 5ddebedd71 -->
### Manter as sessões após reiniciar

As sessões ficam na memória, então reiniciar desconecta todo mundo. Um banco de dados as mantém:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- A tabela `onion_session` é criada quando não existe. Sessões expiradas são apagadas.
- O driver do banco de dados é uma dependência, como em qualquer uso de `Db`.
- `Sessions::database(db, User::doc())` guarda um registro em vez de um texto.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` devolve o cliente como um módulo tipado. Grave-o no código-fonte da aplicação:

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

Renomeie um campo no registro em Onion, grave o arquivo de novo, e o compilador TypeScript lista cada lugar da página que precisa mudar.

- **Durante o desenvolvimento**, deixe o Vite servir a página e repassar as chamadas à API: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` em `vite.config.ts`.
- Depois de `npm create vite@latest web -- --template react-ts`, essa linha de proxy é a única mudança de que o Vite precisa. Os cookies e as alterações enviadas passam por ele.
- **Em produção**, sirva o que ele construiu: `server.spa("web/dist")`.
- Um `Long` é um `number` na página, exato até 2^53.

<!-- en: 55837c9d2d -->
## Servir a página

`server.spa(directory)` serve os arquivos da aplicação, e `index.html` para qualquer endereço cuja rota a página resolve sozinha. Recarregar `/todos/7` funciona.

- Só o carregamento de uma página recebe `index.html`. Um script ausente e um caminho desconhecido da API continuam sendo 404.
- `index.html` é enviado com `Cache-Control: no-cache`, então uma versão nova aparece na hora.
- Scripts e estilos são enviados comprimidos, e um navegador que já os tem recebe um 304.

<!-- en: 15c32cc640 -->
## Enviar alterações para a página

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Uma verificação decide quem pode escutar: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Com uma consulta, a verificação a recebe: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Ela usa um WebSocket, então a aplicação pode ficar aberta em quantas abas você quiser. O cliente se reconecta depois de uma queda.
- Quando um proxy não deixa passar WebSockets, o cliente usa eventos enviados pelo servidor (SSE). Nesse caso, com HTTP simples, um navegador abre no máximo seis conexões com um servidor, somando todas as abas. Deixe os WebSockets passarem pelo proxy, ou faça-o falar HTTP/2.
- O que foi enviado durante uma queda não é enviado de novo. Carregue o estado atual em `onOpen`.
- Uma página lenta demais para acompanhar é desconectada e nunca atrasa as outras.
- `onLost` é chamado quando a conexão cai, para avisar o usuário.

<!-- en: c062207329 -->
### Salas, e quem está nelas

Um único canal atende muitas salas. Cite a sala no caminho e diga quem recebe um valor:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` também é executado depois de cada queda, então uma página que recebe seu estado ali não precisa de outra requisição.
- Para não perder nenhuma alteração, segure a mesma trava em `onOpen` e onde as alterações são feitas e enviadas.
- `page.request()` é a requisição com que a página escuta, para obter seus cookies ou sua consulta.
- Uma página fechada é percebida na hora. Uma cuja rede caiu é percebida em até meio minuto.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), uma planilha que muitas pessoas editam ao mesmo tempo, foi feita com isso.

<!-- en: e719608b03 -->
### Mensagens vindas da página

Uma página envia com `api.post`, que é verificado e respondido. Para um protocolo próprio, como o de um jogo ou o de um cliente existente, há o WebSocket puro:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

`Server`, na [biblioteca padrão](../reference/stdlib.md#server), traz os detalhes.

<!-- en: aa0502096b -->
## Filtros

Um filtro é executado em torno de cada requisição, para registros de log ou regras de acesso:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

O primeiro filtro adicionado é o mais externo.

<!-- en: c1a67834a5 -->
## Requisições de outras origens

- **CSRF:** a API recusa um `POST`, `PUT`, `PATCH` ou `DELETE` feito pela página de outro site. O navegador informa de onde vem uma requisição, então nenhum token é necessário.
- **CORS:** `api.allowOrigin("https://app.example.com")` admite uma aplicação servida de outro lugar. Na página, use `createClient({ baseUrl: "https://api.example.com" })`.
- Estas regras valem para os caminhos sob o prefixo da API. Não valem para rotas em outros lugares.
