<!-- en: 82bb94413a -->
# Applications web

Onion sert une application monopage (SPA) et l'API JSON qui l'alimente avec la seule bibliothèque standard. Le navigateur affiche la page. Le serveur manipule des enregistrements.

Il n'y a pas de langage de gabarits HTML. **L'enregistrement est le contrat :** il valide ce qui entre, met en forme ce qui sort et devient le type TypeScript avec lequel la page est vérifiée.

<!-- en: f333b4c26d -->
## En créer une

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Cela crée une API dans `src/app.on`, une page dans `web/` et un test. `onion init --web` fait de même dans le répertoire courant.

<!-- en: 18d775c8e1 -->
## Une application complète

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

Le serveur produit lui-même `/api/client.js` ; il ne faut donc ni Node.js ni étape de construction. Un exemple plus grand, avec mises à jour en direct et routage dans la page, se trouve dans [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Routes

Une route commence par sa méthode et son chemin, puis dit ce qu'elle lit et ce qu'elle répond :

| Étape | Signification |
|---|---|
| `.takes(shape)` | le corps est cet enregistrement ; le gestionnaire le reçoit en second paramètre |
| `.returns(shape) { ... }` | 200 avec cet enregistrement ; `null` donne 404 |
| `.runs { ... }` | 204 sans corps |

- Les shapes sont des shapes JSON : `shape doc = json` dans un enregistrement. `Todo::doc().list()` en est un tableau.
- Une énumération avec des `case` peut aussi en avoir un. Le client reçoit une union, distinguée par `type` ([shapes](shapes.md#one-of-several)).
- `req.longParam("id")` lit un identifiant dans le chemin. Un texte qui n'est pas un nombre donne 404.
- `req.setCookie(Server::cookie("sid", token))` place un cookie dans la réponse.
- Les routes ajoutées directement au serveur, comme `server.get(...)`, fonctionnent à côté de l'API.

<!-- en: b23a1225ed -->
## Paramètres de requête

Un enregistrement les lit, comme on lit un corps :

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Les champs sont des scalaires ou des listes de scalaires. Une liste est un nom présent plusieurs fois : `?tags=a&tags=b`.
- `T?` et les champs ayant une valeur par défaut peuvent être omis. Une liste omise est vide.
- Ce qui ne convient pas donne 422, avec le nom de chaque paramètre erroné.
- Dans toute autre route, `req.params(Search::doc())` lit le même enregistrement.

<!-- en: ca03361299 -->
## Erreurs

| Statut | Quand |
|---|---|
| 400 | le corps n'est pas du JSON, ou n'est pas un objet |
| 403 | une page d'une autre origine a demandé une modification |
| 404 | cette route n'existe pas, ou le gestionnaire a renvoyé `null` |
| 415 | le corps n'est pas envoyé en `application/json` |
| 422 | un champ est erroné ; tous les champs erronés sont nommés |
| au choix | le gestionnaire a levé `Server::failure(status, message)` |

La réponse est au format problem JSON (RFC 9457). Le client en fait une `ApiError` avec `status`, `message` et `errors`.

Une règle à vous se place dans l'enregistrement. Une `IllegalArgumentException` qui en provient donne 422 avec son message :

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
## Connexion des utilisateurs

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

- `require(req)` donne ce que contient la session, ou répond 401. `find(req)` donne `null` à la place.
- `Hash::password(text)` produit le texte à conserver pour un nouveau mot de passe. Il est lent, et c'est voulu.
- Pour un nom inconnu, passez `null` à `checkPassword`. Cela prend autant de temps qu'un mauvais mot de passe ; personne ne peut donc savoir quels noms existent.
- Le cookie contient un jeton aléatoire, caché aux scripts de la page. Derrière HTTPS, il est marqué `Secure`.
- Une session dure deux semaines après sa dernière utilisation. `lifetimeSeconds(n)` change cette durée.

<!-- en: f364c74538 -->
### Limiter les tentatives

`take` compte une tentative. Une de trop donne 429, avec le temps d'attente :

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

- L'adresse fait partie de la clé ; un inconnu ne peut donc pas bloquer un utilisateur en essayant des mots de passe.
- Derrière un proxy, appelez `server.behindProxy(true)`. Sans cela, tous les clients ont l'adresse du proxy.
- Le compte est gardé en mémoire, par chaque serveur de son côté.

<!-- en: 5ddebedd71 -->
### Garder les sessions après un redémarrage

Les sessions sont gardées en mémoire ; un redémarrage déconnecte donc tout le monde. Une base de données les conserve :

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- La table `onion_session` est créée si elle n'existe pas. Les sessions expirées sont supprimées.
- Le pilote de la base de données est une dépendance, comme pour toute utilisation de `Db`.
- `Sessions::database(db, User::doc())` conserve un enregistrement au lieu d'un texte.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` renvoie le client sous forme de module typé. Écrivez-le dans les sources de l'application :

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

Renommez un champ dans l'enregistrement Onion, réécrivez le fichier, et le compilateur TypeScript énumère chaque endroit de la page à modifier.

- **En développement**, laissez Vite servir la page et transmettre les appels à l'API : `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` dans `vite.config.ts`.
- Après `npm create vite@latest web -- --template react-ts`, cette ligne de proxy est la seule modification dont Vite a besoin. Les cookies et les modifications poussées passent par lui.
- **En production**, servez ce qu'il a construit : `server.spa("web/dist")`.
- Un `Long` est un `number` dans la page, exact jusqu'à 2^53.

<!-- en: 55837c9d2d -->
## Servir la page

`server.spa(directory)` sert les fichiers de l'application, et `index.html` pour toute adresse que la page route elle-même. Recharger `/todos/7` fonctionne.

- Seul le chargement d'une page reçoit `index.html`. Un script manquant et un chemin d'API inconnu donnent toujours 404.
- `index.html` est envoyé avec `Cache-Control: no-cache` ; une nouvelle version est donc visible aussitôt.
- Les scripts et les styles partent compressés, et un navigateur qui les a déjà reçoit 304.

<!-- en: 15c32cc640 -->
## Pousser des modifications vers la page

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Une vérification décide qui peut écouter : `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Avec des paramètres de requête, la vérification les reçoit : `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Elle utilise un WebSocket ; une application peut donc être ouverte dans autant d'onglets que l'on veut. Le client se reconnecte après une coupure.
- Quand un proxy ne laisse pas passer les WebSockets, le client utilise à la place des événements envoyés par le serveur (SSE). En HTTP simple, un navigateur n'ouvre alors que six connexions au plus vers un même serveur, tous onglets confondus. Laissez passer les WebSockets dans le proxy, ou faites-lui parler HTTP/2.
- Ce qui a été envoyé pendant une coupure n'est pas renvoyé. Chargez l'état actuel dans `onOpen`.
- Une page trop lente pour suivre est déconnectée, et ne retarde jamais les autres.
- `onLost` est appelé quand la connexion est coupée, pour prévenir l'utilisateur.

<!-- en: c062207329 -->
### Des salons, et qui s'y trouve

Un même flux sert de nombreux salons. Nommez le salon dans le chemin, et dites qui reçoit une valeur :

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` s'exécute aussi après chaque coupure ; une page qui y reçoit son état n'a donc besoin d'aucune autre requête.
- Pour ne perdre aucune modification, prenez le même verrou dans `onOpen` et là où les modifications sont faites et envoyées.
- `page.request()` est la requête avec laquelle la page écoute, pour ses cookies ou ses paramètres.
- Une page fermée est remarquée aussitôt. Une page dont le réseau est coupé est remarquée en moins d'une demi-minute.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), un tableur que de nombreuses personnes modifient en même temps, est construit là-dessus.

<!-- en: e719608b03 -->
### Messages venant de la page

Une page envoie avec `api.post`, qui est vérifié et reçoit une réponse. Pour un protocole à vous, comme celui d'un jeu ou d'un client existant, il y a le WebSocket brut :

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

`Server`, dans la [bibliothèque standard](../reference/stdlib.md#server), donne les détails.

<!-- en: aa0502096b -->
## Filtres

Un filtre s'exécute autour de chaque requête, pour la journalisation ou les règles d'accès :

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Le premier filtre ajouté est le plus extérieur.

<!-- en: c1a67834a5 -->
## Requêtes d'autres origines

- **CSRF :** l'API refuse un `POST`, `PUT`, `PATCH` ou `DELETE` émis par la page d'un autre site. Le navigateur indique d'où vient une requête ; aucun jeton n'est donc nécessaire.
- **CORS :** `api.allowOrigin("https://app.example.com")` admet une application servie d'ailleurs. Dans la page, utilisez `createClient({ baseUrl: "https://api.example.com" })`.
- Ces règles couvrent les chemins sous le préfixe de l'API. Elles ne couvrent pas les routes situées ailleurs.
