<!-- en: 82bb94413a -->
# Aplikasi Web

Onion menyajikan aplikasi satu halaman (SPA) dan API JSON di belakangnya hanya dengan pustaka standar. Peramban menggambar halamannya. Server bekerja dengan record.

Tidak ada bahasa templat HTML. **Record adalah kontraknya:** ia memvalidasi yang masuk, membentuk yang keluar, dan menjadi tipe TypeScript yang dipakai untuk memeriksa halaman.

<!-- en: f333b4c26d -->
## Memulai aplikasi

```bash
onion new --web shop
cd shop
onion run                  # http://localhost:8080/
onion test
```

Ini membuat API di `src/app.on`, halaman di `web/`, dan sebuah pengujian. `onion init --web` melakukan hal yang sama di direktori saat ini.

<!-- en: 18d775c8e1 -->
## Aplikasi lengkap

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

Server membuat sendiri `/api/client.js`, sehingga tidak diperlukan Node.js maupun langkah build. Contoh yang lebih besar, dengan pembaruan langsung dan perutean di dalam halaman, adalah [`dogfood/todo-spa`](https://github.com/onion-lang/onion/tree/main/dogfood/todo-spa).

<!-- en: 8a8269d096 -->
## Rute

Rute dimulai dengan metode dan path, lalu menyebutkan apa yang dibaca dan apa yang dijawabnya:

| Langkah | Arti |
|---|---|
| `.takes(shape)` | body-nya adalah record ini; handler menerimanya sebagai parameter kedua |
| `.returns(shape) { ... }` | 200 dengan record ini; `null` adalah 404 |
| `.runs { ... }` | 204 tanpa body |

- Shape-nya adalah shape JSON: `shape doc = json` di dalam record. `Todo::doc().list()` adalah array-nya.
- Enum dengan `case` juga dapat memiliki shape. Klien mendapat union yang dibedakan oleh `type` ([shape](shapes.md#one-of-several)).
- `req.longParam("id")` membaca id dari path. Teks yang bukan angka adalah 404.
- `req.setCookie(Server::cookie("sid", token))` menetapkan cookie pada jawaban.
- Rute yang ditambahkan langsung ke server, seperti `server.get(...)`, bekerja berdampingan dengan API.

<!-- en: b23a1225ed -->
## Parameter kueri

Record membacanya, sama seperti membaca body:

```onion
record Search(text: String, page: Int?, tags: List[String]) { shape doc = json }

api.get("/todos").query(Search::doc()).returns(Todo::doc().list()) { req, search ->
  store.find(search.text(), search.page() ?: 1, search.tags())
}
```

```javascript
await api.get("/todos", { query: { text: "milk", tags: ["home", "today"] } });
```

- Field-nya berupa skalar atau daftar skalar. Daftar adalah nama yang muncul beberapa kali: `?tags=a&tags=b`.
- `T?` dan field dengan nilai bawaan boleh tidak disertakan. Daftar yang tidak disertakan adalah kosong.
- Yang tidak cocok adalah 422 yang menyebutkan setiap parameter yang salah.
- Di rute lain mana pun, `req.params(Search::doc())` membaca record yang sama.

<!-- en: ca03361299 -->
## Kesalahan

| Status | Kapan |
|---|---|
| 400 | body bukan JSON, atau bukan objek |
| 403 | halaman dari origin lain meminta perubahan |
| 404 | rutenya tidak ada, atau handler mengembalikan `null` |
| 415 | body tidak dikirim sebagai `application/json` |
| 422 | ada field yang salah; setiap field yang salah disebutkan |
| apa pun | handler melempar `Server::failure(status, message)` |

Jawabannya adalah problem JSON (RFC 9457). Klien mengubahnya menjadi `ApiError` dengan `status`, `message`, dan `errors`.

Aturan Anda sendiri ditulis di record. `IllegalArgumentException` dari sana menjadi 422 dengan pesannya:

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

- `require(req)` memberikan isi sesi, atau menjawab 401. `find(req)` memberikan `null` sebagai gantinya.
- `Hash::password(text)` membuat teks yang disimpan untuk kata sandi baru. Ia sengaja dibuat lambat.
- Untuk nama yang tidak dikenal, berikan `null` kepada `checkPassword`. Waktunya sama dengan kata sandi yang salah, sehingga tidak ada yang dapat mengetahui nama mana yang ada.
- Cookie menyimpan token acak yang tersembunyi dari skrip halaman. Di belakang HTTPS, ia ditandai `Secure`.
- Sesi berlaku dua minggu sejak terakhir digunakan. `lifetimeSeconds(n)` mengubahnya.

<!-- en: f364c74538 -->
### Membatasi percobaan

`take` menghitung satu percobaan. Jika terlalu banyak, hasilnya 429 yang menyebutkan berapa lama harus menunggu:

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

- Alamat adalah bagian dari kunci, sehingga orang asing tidak dapat mengunci pengguna dengan menebak-nebak.
- Di belakang proxy, panggil `server.behindProxy(true)`. Jika tidak, setiap klien beralamat sama dengan proxy.
- Hitungannya disimpan di memori, oleh masing-masing server sendiri.

<!-- en: 5ddebedd71 -->
### Mempertahankan sesi setelah dimulai ulang

Sesi disimpan di memori, sehingga memulai ulang membuat semua orang keluar. Basis data mempertahankannya:

```onion
val logins = new Sessions[String](Sessions::database(Db::pool("jdbc:h2:./app")))
```

- Tabel `onion_session` dibuat jika belum ada. Sesi yang kedaluwarsa dihapus.
- Driver basis data adalah dependensi, seperti pada setiap penggunaan `Db`.
- `Sessions::database(db, User::doc())` menyimpan record, bukan teks.

<!-- en: 78fe28a5fb -->
## TypeScript, React, Vue, Vite

`api.typescript()` mengembalikan klien sebagai modul bertipe. Tulislah ke dalam kode sumber aplikasi:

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

Ganti nama field di record Onion, tulis ulang berkasnya, dan kompilator TypeScript menampilkan setiap tempat di halaman yang perlu diubah.

- **Saat mengembangkan**, biarkan Vite menyajikan halaman dan meneruskan pemanggilan API: `server: { proxy: { "/api": { target: "http://localhost:8080", ws: true } } }` di `vite.config.ts`.
- Setelah `npm create vite@latest web -- --template react-ts`, baris proxy itu adalah satu-satunya perubahan yang diperlukan Vite. Cookie dan perubahan yang didorong melewatinya.
- **Di produksi**, sajikan hasil build-nya: `server.spa("web/dist")`.
- `Long` adalah `number` di halaman, tepat hingga 2^53.

<!-- en: 55837c9d2d -->
## Menyajikan halaman

`server.spa(directory)` menyajikan berkas aplikasi, dan `index.html` untuk setiap alamat yang dirutekan sendiri oleh halaman. Memuat ulang `/todos/7` tetap berfungsi.

- Hanya pemuatan halaman yang mendapat `index.html`. Skrip yang hilang dan path API yang tidak dikenal tetap 404.
- `index.html` dikirim dengan `Cache-Control: no-cache`, sehingga versi baru langsung terlihat.
- Skrip dan style dikirim terkompresi, dan peramban yang sudah memilikinya mendapat 304.

<!-- en: 15c32cc640 -->
## Mendorong perubahan ke halaman

```onion
val changes = api.events("/changes", Todo::doc())
changes.send(todo)               // to every page listening
```

Sebuah pemeriksaan memutuskan siapa yang boleh mendengarkan: `api.events("/changes", Todo::doc()) { req -> logins.require(req) }`. Jika ada kueri, pemeriksaan itu menerimanya: `api.events("/changes", Todo::doc(), Search::doc()) { req, search -> ... }`.

```javascript
const stop = api.subscribe("/changes", (todo) => show(todo), {
  onOpen: async () => showAll(await api.get("/todos")),
});
```

- Ini menggunakan WebSocket, sehingga aplikasi boleh dibuka di berapa pun tab. Klien terhubung kembali setelah terputus.
- Jika proxy tidak meneruskan WebSocket, klien menggunakan server-sent events sebagai gantinya. Dalam hal itu, peramban membuka paling banyak enam koneksi ke satu server lewat HTTP biasa, untuk semua tab bersama-sama. Biarkan WebSocket melewati proxy, atau buat proxy berbicara HTTP/2.
- Yang dikirim selama terputus tidak dikirim ulang. Muat keadaan terkini di `onOpen`.
- Halaman yang terlalu lambat untuk mengikuti akan diputus, dan tidak pernah menahan yang lain.
- `onLost` dipanggil saat koneksi terputus, untuk memberi tahu pengguna.

<!-- en: c062207329 -->
### Ruang, dan siapa yang ada di dalamnya

Satu feed melayani banyak ruang. Sebutkan ruangnya di path, dan tentukan siapa yang mendapat suatu nilai:

```onion
val changes = api.events("/rooms/:id/changes", Change::doc())
changes.onOpen { page -> page.send(stateOf(page.param("id"))) }      // to this page only
changes.onClose { page -> println("left " + page.param("id")) }
changes.send(change) { page -> page.param("id") == room }
```

- `onOpen` juga berjalan setelah setiap pemutusan, sehingga halaman yang menerima keadaannya di sana tidak memerlukan permintaan lain.
- Agar tidak ada perubahan yang terlewat, pegang kunci yang sama di `onOpen` dan di tempat perubahan dibuat dan dikirim.
- `page.request()` adalah permintaan yang dipakai halaman untuk mendengarkan, untuk cookie atau kuerinya.
- Halaman yang ditutup langsung diketahui. Halaman yang jaringannya putus diketahui dalam setengah menit.

[`dogfood/sheet`](https://github.com/onion-lang/onion/tree/main/dogfood/sheet), lembar kerja yang disunting banyak orang sekaligus, dibangun di atas ini.

<!-- en: e719608b03 -->
### Pesan dari halaman

Halaman mengirim dengan `api.post`, yang diperiksa dan dijawab. Untuk protokol Anda sendiri, seperti milik gim atau klien yang sudah ada, tersedia WebSocket biasa:

```onion
server.webSocket("/rooms/:id") { socket ->
  val room = rooms.find(socket.param("id"))
  room.add(socket)
  socket.onText { text -> room.tell(text) }
  socket.onClose { room.remove(socket) }
}
```

Rinciannya ada di `Server` dalam [pustaka standar](../reference/stdlib.md#server).

<!-- en: aa0502096b -->
## Filter

Filter berjalan di sekeliling setiap permintaan, untuk pencatatan log atau aturan akses:

```onion
server.use { req, next ->
  if req.path().startsWith("/api/admin") && !isAdmin(req) {
    throw Server::failure(403, "admins only")
  }
  next.handle(req)
}
```

Filter yang pertama ditambahkan adalah yang terluar.

<!-- en: c1a67834a5 -->
## Permintaan lintas origin

- **CSRF:** API menolak `POST`, `PUT`, `PATCH`, atau `DELETE` yang dibuat oleh halaman situs lain. Peramban menyebutkan asal permintaan, sehingga token tidak diperlukan.
- **CORS:** `api.allowOrigin("https://app.example.com")` mengizinkan aplikasi yang disajikan dari tempat lain. Di halaman, gunakan `createClient({ baseUrl: "https://api.example.com" })`.
- Aturan ini mencakup path di bawah awalan API. Aturan ini tidak mencakup rute di tempat lain.
