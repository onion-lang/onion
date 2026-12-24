<!-- en: d4817a5f70 -->
# Veritabanları

`Db`, JDBC sürücüsü olan her veritabanında SQL çalıştırır ve satırları record'lara okur. SQL'i siz yazarsınız; öğrenilecek bir eşleme yoktur.

<!-- en: 0e8cd5a2af -->
## Bağlanma

Veritabanınızın sürücüsünü projeye ekleyin:

```console
$ onion add org.postgresql:postgresql
```

Betik onu ilk satırlarında belirtir:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Veritabanı | Sürücü | Adres |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, testler için | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Okuma ve yazma

```onion
import { onion.Db }

record User(id: Long, name: String, age: Int?)

val db = Db::connect("jdbc:h2:mem:")
db.update("create table users(id identity primary key, name varchar not null, age int)")

val id = db.insert("insert into users(name, age) values (?, ?)", "ann", 31)
db.update("insert into users(name) values (?)", "bob")

val ann: User? = db.queryOneAs(User::class, "select * from users where id = ?", id)
println(ann?.name() ?: "nobody")

foreach u in db.queryAs(User::class, "select * from users order by id") {
  println("#{u.name()}: #{u.age()?.toString() ?: "age unknown"}")
}
db.close()
```
```text
ann
ann: 31
bob: age unknown
```

| Çağrı | Döndürdüğü |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | ilk satır veya null |
| `query(sql, ...)`, `queryOne(sql, ...)` | önceden bilmediğiniz SQL için `Map` olarak satırlar |
| `queryValue(sql, ...)` | ilk satırın ilk sütunu |
| `update(sql, ...)` | kaç satırın değiştiği |
| `insert(sql, ...)` | üretilen anahtar |

- **Sütun, aynı adlı bileşeni doldurur.** `created_at`, `createdAt`'i doldurur.
- **NULL olabilen bir sütun**, `?`'li bir bileşen ister. Başka yerdeki NULL, sütunu belirten bir hatadır.
- **Sütunu olmayan bir bileşen** varsayılan değer ister: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## SQL'i asla değerlerden kurmayın

`?` yazın ve değeri geçirin. Sürücü onu SQL'den ayrı gönderir; bu yüzden hiçbir değer deyimi değiştiremez:

```onion
import { onion.Db }

val db = Db::connect("jdbc:h2:mem:")
db.update("create table users(name varchar)")

val name = "x'); drop table users; --"
db.update("insert into users values (?)", name)       // right
println(db.queryValue("select count(*) from users"))
// db.update("insert into users values ('#{name}')")  // wrong: the value becomes SQL
db.close()
```
```text
1
```

Bir List, uzunluğu ne olursa olsun `in (?)`'i doldurur. Enum sabiti adıyla yazılır:

```onion
import { onion.Db }

enum Status { OPEN, PAID, SHIPPED }

val db = Db::connect("jdbc:h2:mem:")
db.update("create table orders(id int, status varchar(10))")
db.update("insert into orders values (?, ?)", 1, Status::OPEN)
db.update("insert into orders values (?, ?)", 2, Status::SHIPPED)

val wanted = [Status::OPEN, Status::PAID]
println(db.queryValue("select count(*) from orders where status in (?)", wanted))
db.close()
```
```text
1
```

Tablo veya sütun adı `?` olamaz. Kullanıcı seçiyorsa onu kendi listenizde arayın.

<!-- en: a2d6a1594e -->
## İşlemler (transaction)

Bloktaki her şey olur veya hiçbiri olmaz:

```onion
import { onion.Db }

val db = Db::connect("jdbc:h2:mem:")
db.update("create table account(id int primary key, balance int check (balance >= 0))")
db.update("insert into account values (1, 50), (2, 0)")

def move(db: Db.Session, amount: Int): void {
  db.transaction { t ->
    t.update("update account set balance = balance + ? where id = 2", amount)
    t.update("update account set balance = balance - ? where id = 1", amount)
  }
}

move(db, 30)
try { move(db, 30) } catch e: RuntimeException { println("refused") }
println(db.query("select balance from account order by id").map { row -> row["balance"] })
db.close()
```
```text
refused
[20, 30]
```

- Blok bitince onaylanır, istisna fırlatınca geri alınır.
- Çağrı, bloğun döndürdüğünü döndürür: `val id = db.transaction { t -> t.insert("...") }`.
- `Result.Err` döndüren bir blok da geri alınır ve çağrı o `Err`'i döndürür.
- Bloktaki her deyim için bloğa verilen bağlantıyı, burada `t`'yi kullanın.
- Kısa tutun. İşlem açıkken başka bir hizmeti çağırmayın.

<!-- en: 0307592cdc -->
## Şemayı değiştirme

Migration, tablolarda Onion ile yazılmış tek bir değişikliktir. Proje onları `db/migrate`'te tutar ve her veritabanı her birini bir kez çalıştırır. Rails biliyorsanız bunu zaten biliyorsunuz.

```console
$ onion generate migration CreateUsers name:string! email:string:uniq
Created db/migrate/20261223093000_create_users.on
```

```onion
class CreateUsers extends Migration {
public:
  override def change(): void {
    createTable("users") { t ->
      t.string("name", nullable = false)
      t.string("email", unique = true)
      t.timestamps()
    }
  }
}
```

Hangi veritabanı olduğunu söyleyin, sonra ona henüz uygulanmayanları çalıştırın:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Komut | Yaptığı |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | yeni bir migration yazar |
| `onion db:migrate` | bu veritabanına uygulanmamış olanları çalıştırır |
| `onion db:rollback` | sonuncuyu geri alır; `--steps 3` üçünü geri alır |
| `onion db:migrate:redo` | sonuncuyu geri alıp yeniden çalıştırır |
| `onion db:migrate:status` | onları `up` veya `down` ile listeler |

- **Yalnızca ileri yönü yazarsınız.** Geri alma, `change` içindeki her çağrının tersini sondan başlayarak çalıştırır.
- **Başkalarının çalıştırdığı bir migration olduğu gibi kalır.** Yeni bir değişiklik için yenisini yazın.
- **Canlı ortamda**, program başlarken `db.migrate()` çağırın veya dağıtımda `onion db:migrate` çalıştırın. `onion package`'ın ürettiği jar migration'ları içerir. PostgreSQL, MySQL, MariaDB ve SQLite'ta birden çok sunucu aynı anda başlayabilir.

<!-- en: 56866c7454 -->
### Yeni bir veritabanı başlatma

`onion db:migrate` ayrıca `db/schema.on`'u yazar: tüm tabloların şimdiki hali. Onu commit edin. Yeni bir veritabanı, her eski migration'ı çalıştırmadan bu tek dosyadan başlar.

Gereksindiği satırlar, `onion generate seeds`'in oluşturduğu `db/seeds.on`'a yazılır:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce`, ilk sütunlarla bir satır arar ve yalnızca yoksa ekler. Bu yüzden seed'ler yeniden çalıştırılabilir.

| Komut | Yaptığı |
|---|---|
| `onion db:setup` | tabloları oluşturur, sonra seed'leri çalıştırır |
| `onion db:schema:load` | yalnızca tabloları oluşturur |
| `onion db:seed` | yalnızca seed'leri çalıştırır |

Test aynısını `db.loadSchema()` ve `db.seed()` ile yapar.

<!-- en: 32f2e2333d -->
### Tersi olmayan değişiklikler

Kendi yazdığınız SQL gibi bazı değişikliklerin tersi yoktur. İki yönü de `reversible` ile belirtin:

```onion
import { onion.Db }

class CreateUsers extends Migration {
public:
  override def change(): void {
    createTable("users") { t -> t.string("name") }
    reversible { dir ->
      dir.up { execute("insert into users(name) values ('admin')") }
      dir.down { execute("delete from users") }
    }
  }
}

val db = Db::connect("jdbc:h2:mem:")
val migrations = new Migrations(db, ["20261223093000_create_users": new CreateUsers()])
println(migrations.migrate())
println(db.queryValue("select name from users"))
println(migrations.rollback())
db.close()
```
```text
[20261223093000_create_users]
admin
[20261223093000_create_users]
```

Bu, `db/migrate`'i olmayan bir betiğin migration'larını nasıl kendi içinde tuttuğunu da gösterir. [Başvuru](../reference/stdlib.md#schema-migrations) her çağrıyı listeler.

<!-- en: df14f0a805 -->
## Bir sunucuda

Bağlantı tek bir iş parçacığına aittir. Sunucu, her çağrı için bir bağlantı ödünç veren bir havuz kullanır:

```onion
import {
  onion.Db
  onion.Server
}

record User(id: Long, name: String) { shape doc = json }

class UserStore(session: Db.Session) {
  val db: Db.Session = session
public:
  def find(id: Long): User? = db.queryOneAs(User::class, "select id, name from users where id = ?", id)
}

def main(): void {
  val url = Config::getEnv("DB_URL", "jdbc:postgresql://localhost/app")
  val pool = Db::pool(url, Config::getEnv("DB_USER", "app"), Config::getEnv("DB_PASSWORD", ""), 20)
  val users = new UserStore(pool)

  val server = Server::start(8080)
  server.api("/api").get("/users/:id").returns(User::doc()) { req -> users.find(req.longParam("id")) }
  server.await()
}
```

- **Boyut**, burada 20, aynı anda en çok kaç bağlantı olacağıdır. Programınızın tüm kopyaları birlikte, veritabanının izin verdiğinin altında kalmalıdır.
- **Hepsi 30 saniye boyunca kullanımdaysa** çağrı başarısız olur. Bu, yavaş bir sorgunun veya başka bir şeyi bekleyen bir işlemin belirtisidir.
- **Parola** kaynaktan değil, ortamdan gelir.

<!-- en: 05f5e171a1 -->
## Test etme

`UserStore` gibi bir `Db.Session` alın. Bağlantı da havuz da birer oturumdur; bu yüzden test, bellekteki bir veritabanını geçirebilir:

```onion
import {
  onion.Db
  onion.test.FunSuite
}

class UserStore(session: Db.Session) {
  val db: Db.Session = session
public:
  def add(name: String): Long = db.insert("insert into users(name) values (?)", name)
  def count(): Long = db.queryValue("select count(*) from users") as JLong
}

class UserStoreSuite extends FunSuite {
  var db: Db.Conn = Db::connect("jdbc:h2:mem:")
public:
  override def beforeEach(): void {
    db = Db::connect("jdbc:h2:mem:")
    db.update("create table users(id identity primary key, name varchar not null)")
  }
  override def afterEach(): void { db.close() }

  def this {
    test("counts what was added") {
      val store = new UserStore(db)
      store.add("ann")
      assertEquals(store.count(), 1L)
    }
  }
}

new UserStoreSuite().run()
```

- Adı olmayan `jdbc:h2:mem:`, her bağlantı için yeni ve boş bir veritabanıdır.
- H2, `jdbc:h2:mem:;MODE=PostgreSQL` ile PostgreSQL SQL'inin çoğunu kabul eder, ama hepsini değil. Testlerinizi CI'da, adresi bir ortam değişkeninde olan gerçek veritabanında da çalıştırın.

<!-- en: b01d515d8f -->
## Sonraki Adımlar

- [Standart Kütüphane: Db](../reference/stdlib.md#db) - Her metot ve bir bileşenin alabileceği tipler
- [Web Uygulamaları](web-apps.md) - Yeniden başlatmadan sonra da süren oturumlar ve tipli API'ler
