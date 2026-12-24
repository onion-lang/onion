<!-- en: 82bb94413a -->
# Web Uygulamaları

Onion, yalnızca standart kütüphaneyle tek sayfalık bir uygulamayı (SPA) ve arkasındaki JSON API'yi sunar. Sayfayı tarayıcı çizer. Sunucu record'larla çalışır.

HTML şablon dili yoktur. **Sözleşme record'dur:** geleni doğrular, gidene biçim verir ve sayfanın denetlendiği TypeScript tipi olur.

<!-- en: f333b4c26d -->
## Bir tane başlatma

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Bu; `src/app.on`'da bir API, `web/`'de bir sayfa ve bir test oluşturur. `onion init --web` aynısını bulunduğunuz dizinde yapar.

<!-- en: 18d775c8e1 -->
## Eksiksiz bir uygulama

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

Sunucu `/api/client.js`'i kendisi üretir; bu yüzden Node.js veya derleme adımı gerekmez. Canlı güncellemeleri ve sayfa içi yönlendirmesi olan daha büyük bir örnek: [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Yollar

Bir yol, metodu ve adresiyle başlar, sonra ne okuduğunu ve ne yanıtladığını söyler:

| Adım | Anlamı |
|---|---|
| `.takes(shape)` | gövde bu record'dur; işleyici onu ikinci parametresi olarak alır |
| `.returns(shape) { ... }` | bu record ile 200; `null` ise 404 |
| `.runs { ... }` | gövdesiz 204 |

- Shape'ler JSON shape'leridir: record içinde `shape doc = json`. `Todo::doc().list()` onların bir dizisidir.
- `case`'li bir enum'un da shape'i olabilir. İstemci, `type` ile ayırt edilen bir birleşim alır ([shape'ler](shapes.md#one-of-several)).
- `req.longParam("id")` adresten bir kimlik okur. Sayı olmayan metin 404'tür.
- `req.setCookie(Server::cookie("sid", token))` yanıta bir çerez koyar.
- `server.get(...)` gibi doğrudan sunucuya eklenen yollar API'nin yanında çalışır.

<!-- en: b23a1225ed -->
## Sorgu parametreleri

Onları, gövde okur gibi bir record okur:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Alanlar skalerdir veya skaler listesidir. Liste, birden çok kez geçen bir addır: `?tags=a&tags=b`.
- `T?` ve varsayılanı olan bir alan verilmeyebilir. Verilmeyen liste boştur.
- Uymayan, her yanlış parametreyi belirten bir 422'dir.
- Başka her yolda `req.params(Search::doc())` aynı record'u okur.

<!-- en: ca03361299 -->
## Hatalar

| Durum | Ne zaman |
|---|---|
| 400 | gövde JSON değil veya nesne değil |
| 403 | başka kaynaktan bir sayfa değişiklik istedi |
| 404 | böyle bir yol yok veya işleyici `null` döndürdü |
| 415 | gövde `application/json` olarak gönderilmedi |
| 422 | bir alan yanlış; her yanlış alan belirtilir |
| herhangi biri | işleyici `Server::failure(status, message)` fırlattı |

Yanıt problem JSON'dır (RFC 9457). İstemci onu `status`, `message` ve `errors` içeren bir `ApiError`'a çevirir.

Kendi kuralınız record'a yazılır. Oradan gelen `IllegalArgumentException`, iletisiyle birlikte bir 422'dir:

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
## Giriş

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

- `require(req)` oturumun tuttuğunu verir veya 401 yanıtlar. `find(req)` bunun yerine `null` verir.
- `Hash::password(text)`, yeni bir parola için saklanacak metni üretir. Bilerek yavaştır.
- Bilinmeyen bir ad için `checkPassword`'e `null` geçirin. Yanlış parola kadar sürer; böylece hangi adların var olduğunu kimse anlayamaz.
- Çerez, sayfa betiklerinden gizli, rastgele bir token tutar. HTTPS arkasında `Secure` olarak işaretlenir.
- Oturum, son kullanımından sonra iki hafta sürer. `lifetimeSeconds(n)` bunu değiştirir.

<!-- en: f364c74538 -->
### Denemeleri sınırlama

`take` bir deneme sayar. Fazlası, ne kadar bekleneceğini söyleyen bir 429'dur:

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

- Adres anahtarın parçasıdır; bu yüzden yabancı biri tahmin yürüterek bir kullanıcıyı dışarıda bırakamaz.
- Vekil sunucu arkasında `server.behindProxy(true)` çağırın. Yoksa her istemcinin adresi vekil sunucunun adresi olur.
- Sayım bellekte, her sunucuda ayrı ayrı tutulur.

<!-- en: 5ddebedd71 -->
### Oturumları yeniden başlatmadan sonra koruma

Oturumlar bellekte tutulur; bu yüzden yeniden başlatma herkesin oturumunu kapatır. Veritabanı onları korur:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- `onion_session` tablosu yoksa oluşturulur. Süresi dolmuş oturumlar silinir.
- Veritabanının sürücüsü, `Db`'nin her kullanımında olduğu gibi bir bağımlılıktır.
- `Sessions::database(db, User::doc())` metin yerine record tutar.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` istemciyi tipli bir modül olarak döndürür. Onu uygulamanın kaynaklarına yazın:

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

Onion record'undaki bir alanın adını değiştirin, dosyayı yeniden yazın; TypeScript derleyicisi sayfada değişecek her yeri listeler.

- **Geliştirirken** sayfayı Vite sunsun ve API çağrılarını iletsin: `vite.config.ts` içinde `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }`.
- `npm create vite@latest web -- --template react-ts`'ten sonra Vite'ın gereksindiği tek değişiklik bu proxy satırıdır. Çerezler ve gönderilen değişiklikler oradan geçer.
- **Canlı ortamda** onun derlediğini sunun: `server.spa("web/dist")`.
- `Long`, sayfada bir `number`'dır ve 2^53'e kadar kesindir.

<!-- en: 55837c9d2d -->
## Sayfayı sunma

`server.spa(directory)` uygulamanın dosyalarını, sayfanın kendi yönlendirdiği her adres için de `index.html`'i sunar. `/todos/7`'yi yeniden yüklemek çalışır.

- `index.html`'i yalnızca sayfa yüklemeleri alır. Eksik bir betik ve bilinmeyen bir API adresi yine 404'tür.
- `index.html`, `Cache-Control: no-cache` ile gönderilir; böylece yeni sürüm hemen görülür.
- Betikler ve stiller sıkıştırılmış gider; onlara zaten sahip olan tarayıcı 304 alır.

<!-- en: 15c32cc640 -->
## Değişiklikleri sayfaya gönderme

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Kimin dinleyebileceğine bir denetim karar verir: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Sorgu varsa denetim onu alır: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- WebSocket kullanır; bu yüzden uygulama istenen sayıda sekmede açık olabilir. Kopmadan sonra istemci yeniden bağlanır.
- Vekil sunucunun WebSocket geçirmediği yerde istemci onun yerine server-sent events kullanır. O zaman tarayıcı, düz HTTP üzerinden bir sunucuya tüm sekmeler birlikte en çok altı bağlantı açar. WebSocket'leri vekil sunucudan geçirin veya onun HTTP/2 konuşmasını sağlayın.
- Kopukluk sırasında gönderilen yeniden gönderilmez. Güncel durumu `onOpen` içinde yükleyin.
- Yetişemeyecek kadar yavaş bir sayfanın bağlantısı kesilir; diğerlerini asla bekletmez.
- Bağlantı koptuğunda, kullanıcıya bildirmek için `onLost` çağrılır.

<!-- en: c062207329 -->
### Odalar ve içindekiler

Tek bir akış çok sayıda odaya hizmet eder. Odayı adreste belirtin ve bir değeri kimin alacağını söyleyin:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` her kopmadan sonra da çalışır; bu yüzden durumunu orada alan bir sayfa başka istek gerektirmez.
- Hiçbir değişikliği kaçırmamak için `onOpen` içinde ve değişikliklerin yapılıp gönderildiği yerde aynı kilidi tutun.
- `page.request()`, sayfanın dinlemek için kullandığı istektir; çerezleri veya sorgusu için kullanılır.
- Kapatılan bir sayfa hemen fark edilir. Ağı kopan bir sayfa yarım dakika içinde fark edilir.

Birçok kişinin aynı anda düzenlediği bir hesap tablosu olan [`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet) bunun üzerine kuruludur.

<!-- en: e719608b03 -->
### Sayfadan gelen iletiler

Sayfa, denetlenen ve yanıtlanan `api.post` ile gönderir. Bir oyunun veya var olan bir istemcininki gibi kendi protokolünüz için yalın WebSocket vardır:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

Ayrıntılar [standart kütüphanedeki](../reference/stdlib.md#server) `Server` bölümündedir.

<!-- en: aa0502096b -->
## Süzgeçler

Süzgeç, günlük tutma veya erişim kuralları için her isteğin çevresinde çalışır:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

İlk eklenen süzgeç en dıştakidir.

<!-- en: c1a67834a5 -->
## Kaynaklar arası istekler

- **CSRF:** API, başka bir sitenin sayfasının yaptığı `POST`, `PUT`, `PATCH` veya `DELETE`'i reddeder. İsteğin nereden geldiğini tarayıcı söyler; bu yüzden token gerekmez.
- **CORS:** `api.allowOrigin("https://app.example.com")`, başka yerden sunulan bir uygulamaya izin verir. Sayfada `createClient({ baseUrl: "https://api.example.com" })` kullanın.
- Bu kurallar API'nin ön eki altındaki adresleri kapsar. Başka yerdeki yolları kapsamaz.
