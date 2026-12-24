<!-- en: d4817a5f70 -->
# Basis Data

`Db` menjalankan SQL pada basis data apa pun yang memiliki driver JDBC, dan membaca baris menjadi record. Anda sendiri yang menulis SQL-nya; tidak ada pemetaan yang harus dipelajari.

<!-- en: 0e8cd5a2af -->
## Menghubungkan

Tambahkan driver basis data Anda ke proyek:

```console
$ onion add org.postgresql:postgresql
```

Skrip menyebutkannya di baris-baris pertama:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Basis data | Driver | Alamat |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, untuk pengujian | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Membaca dan menulis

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

| Pemanggilan | Mengembalikan |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | baris pertama, atau null |
| `query(sql, ...)`, `queryOne(sql, ...)` | baris sebagai `Map`, untuk SQL yang tidak Anda ketahui sebelumnya |
| `queryValue(sql, ...)` | kolom pertama dari baris pertama |
| `update(sql, ...)` | berapa baris yang berubah |
| `insert(sql, ...)` | kunci yang dihasilkan |

- **Kolom mengisi komponen dengan nama yang sama.** `created_at` mengisi `createdAt`.
- **Kolom yang dapat bernilai NULL** memerlukan komponen dengan `?`. NULL di tempat lain adalah kesalahan yang menyebutkan kolomnya.
- **Komponen tanpa kolom** memerlukan nilai bawaan: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Jangan pernah menyusun SQL dari nilai

Tulis `?` dan berikan nilainya. Driver mengirimkannya terpisah dari SQL, sehingga tidak ada nilai yang dapat mengubah pernyataannya:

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

List mengisi `in (?)`, berapa pun panjangnya. Konstanta enum ditulis dengan namanya:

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

Nama tabel atau kolom tidak dapat berupa `?`. Jika pengguna yang memilihnya, carilah dalam daftar milik Anda sendiri.

<!-- en: a2d6a1594e -->
## Transaksi

Semua yang ada di dalam blok terjadi, atau tidak satu pun:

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

- Transaksi di-commit saat blok berakhir dan di-rollback saat blok melempar exception.
- Pemanggilan mengembalikan apa yang dikembalikan blok: `val id = db.transaction { t -> t.insert("...") }`.
- Blok yang mengembalikan `Result.Err` juga di-rollback, dan pemanggilannya mengembalikan `Err` tersebut.
- Untuk setiap pernyataan di dalam blok, gunakan koneksi yang diterima blok, di sini `t`.
- Buatlah tetap singkat. Jangan memanggil layanan lain selagi transaksi terbuka.

<!-- en: 0307592cdc -->
## Mengubah skema

Migrasi adalah satu perubahan pada tabel, ditulis dalam Onion. Proyek menyimpannya di `db/migrate`, dan setiap basis data menjalankan masing-masing satu kali. Jika Anda mengenal Rails, Anda sudah mengenal ini.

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

Sebutkan basis datanya, lalu jalankan yang belum dimilikinya:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Perintah | Yang dilakukan |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | menulis migrasi baru |
| `onion db:migrate` | menjalankan yang belum dimiliki basis data ini |
| `onion db:rollback` | membatalkan yang terakhir; `--steps 3` membatalkan tiga |
| `onion db:migrate:redo` | membatalkan yang terakhir dan menjalankannya lagi |
| `onion db:migrate:status` | menampilkan daftarnya, dengan `up` atau `down` |

- **Anda hanya menulis arah maju.** Rollback menjalankan kebalikan dari setiap pemanggilan di `change`, dimulai dari yang terakhir.
- **Migrasi yang sudah dijalankan orang lain dibiarkan apa adanya.** Tulislah yang baru untuk perubahan baru.
- **Di produksi**, panggil `db.migrate()` saat program dimulai, atau jalankan `onion db:migrate` saat deploy. Jar yang dibuat `onion package` memuat migrasinya. Di PostgreSQL, MySQL, MariaDB, dan SQLite, beberapa server boleh dimulai bersamaan.

<!-- en: 56866c7454 -->
### Memulai basis data baru

`onion db:migrate` juga menulis `db/schema.on`: semua tabel dalam keadaannya sekarang. Commit berkas itu. Basis data baru dimulai dari satu berkas ini, tanpa menjalankan setiap migrasi lama.

Baris yang dibutuhkannya ditulis di `db/seeds.on`, yang dibuat oleh `onion generate seeds`:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` mencari baris berdasarkan kolom-kolom pertama dan menambahkannya hanya jika belum ada. Karena itu, seed dapat dijalankan lagi.

| Perintah | Yang dilakukan |
|---|---|
| `onion db:setup` | membuat tabel, lalu menjalankan seed |
| `onion db:schema:load` | hanya membuat tabel |
| `onion db:seed` | hanya menjalankan seed |

Pengujian melakukan hal yang sama dengan `db.loadSchema()` dan `db.seed()`.

<!-- en: 32f2e2333d -->
### Perubahan tanpa kebalikan

Sebagian perubahan tidak memiliki kebalikan, misalnya SQL yang Anda tulis sendiri. Sebutkan kedua arahnya dengan `reversible`:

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

Ini juga menunjukkan bagaimana skrip, yang tidak memiliki `db/migrate`, menyimpan sendiri migrasinya. [Referensi](../reference/stdlib.md#schema-migrations) memuat daftar semua pemanggilan.

<!-- en: df14f0a805 -->
## Di dalam server

Satu koneksi dimiliki satu thread. Server menggunakan pool, yang meminjamkan satu koneksi untuk setiap pemanggilan:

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

- **Ukurannya**, di sini 20, adalah jumlah koneksi terbanyak pada satu waktu. Semua salinan program Anda, jika dijumlahkan, harus tetap di bawah batas yang diizinkan basis data.
- **Jika semuanya terpakai** selama 30 detik, pemanggilan gagal. Itu tanda adanya kueri yang lambat, atau transaksi yang menunggu hal lain.
- **Kata sandi** berasal dari lingkungan, bukan dari kode sumber.

<!-- en: 05f5e171a1 -->
## Mengujinya

Terimalah `Db.Session`, seperti `UserStore`. Koneksi maupun pool adalah session, sehingga pengujian dapat memberikan basis data di memori:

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

- `jdbc:h2:mem:` tanpa nama adalah basis data baru yang kosong untuk setiap koneksi.
- H2 menerima sebagian besar SQL PostgreSQL dengan `jdbc:h2:mem:;MODE=PostgreSQL`, tetapi tidak semuanya. Jalankan juga pengujian Anda pada basis data sungguhan di CI, dengan alamatnya di variabel lingkungan.

<!-- en: b01d515d8f -->
## Langkah Berikutnya

- [Pustaka Standar: Db](../reference/stdlib.md#db) - Semua metode, dan tipe yang dapat dimiliki komponen
- [Aplikasi Web](web-apps.md) - Sesi yang bertahan setelah dimulai ulang, dan API bertipe
