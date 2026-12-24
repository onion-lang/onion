<!-- en: d4817a5f70 -->
# Datenbanken

`Db` führt SQL auf jeder Datenbank aus, für die es einen JDBC-Treiber gibt, und liest Zeilen in Records ein. Das SQL schreiben Sie; ein Mapping müssen Sie nicht lernen.

<!-- en: 0e8cd5a2af -->
## Verbinden

Fügen Sie dem Projekt den Treiber Ihrer Datenbank hinzu:

```console
$ onion add org.postgresql:postgresql
```

Ein Skript nennt ihn in seinen ersten Zeilen:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Datenbank | Treiber | Adresse |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, für Tests | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Lesen und schreiben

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

| Aufruf | Liefert |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | die erste Zeile oder null |
| `query(sql, ...)`, `queryOne(sql, ...)` | Zeilen als `Map`, für SQL, das Sie vorher nicht kennen |
| `queryValue(sql, ...)` | die erste Spalte der ersten Zeile |
| `update(sql, ...)` | wie viele Zeilen sich geändert haben |
| `insert(sql, ...)` | den erzeugten Schlüssel |

- **Eine Spalte füllt die Komponente gleichen Namens.** `created_at` füllt `createdAt`.
- **Eine Spalte, die NULL sein darf,** braucht eine Komponente mit `?`. Ein NULL an anderer Stelle ist ein Fehler, der die Spalte nennt.
- **Eine Komponente ohne Spalte** braucht einen Standardwert: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Bauen Sie SQL nie aus Werten zusammen

Schreiben Sie `?` und übergeben Sie den Wert. Der Treiber schickt ihn getrennt vom SQL, daher kann kein Wert die Anweisung verändern:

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

Eine List füllt `in (?)`, egal wie lang sie ist. Eine Enum-Konstante wird mit ihrem Namen geschrieben:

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

Ein Tabellen- oder Spaltenname kann kein `?` sein. Wenn ein Benutzer ihn wählt, schlagen Sie ihn in einer eigenen Liste nach.

<!-- en: a2d6a1594e -->
## Transaktionen

Alles im Block geschieht, oder nichts davon:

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

- Am Ende des Blocks wird bestätigt (Commit), bei einer Exception zurückgerollt.
- Der Aufruf liefert, was der Block liefert: `val id = db.transaction { t -> t.insert("...") }`.
- Ein Block, der ein `Result.Err` zurückgibt, wird ebenfalls zurückgerollt, und der Aufruf gibt dieses `Err` zurück.
- Verwenden Sie für jede Anweisung im Block die übergebene Verbindung, hier `t`.
- Halten Sie ihn kurz. Rufen Sie keinen anderen Dienst auf, solange eine Transaktion offen ist.

<!-- en: 0307592cdc -->
## Das Schema ändern

Eine Migration ist eine einzelne Änderung der Tabellen, geschrieben in Onion. Ein Projekt bewahrt sie in `db/migrate` auf, und jede Datenbank führt jede davon einmal aus. Wenn Sie Rails kennen, kennen Sie das schon.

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

Geben Sie die Datenbank an und führen Sie aus, was sie noch nicht bekommen hat:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Befehl | Wirkung |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | schreibt eine neue Migration |
| `onion db:migrate` | führt die aus, die diese Datenbank noch nicht bekommen hat |
| `onion db:rollback` | nimmt die letzte zurück; `--steps 3` nimmt drei zurück |
| `onion db:migrate:redo` | nimmt die letzte zurück und führt sie erneut aus |
| `onion db:migrate:status` | listet sie auf, mit `up` oder `down` |

- **Sie schreiben nur den Hinweg.** Ein Rollback führt zu jedem Aufruf in `change` das Gegenteil aus, den letzten zuerst.
- **Eine Migration, die andere schon ausgeführt haben, bleibt, wie sie ist.** Schreiben Sie für eine neue Änderung eine neue.
- **Im Produktivbetrieb** rufen Sie beim Programmstart `db.migrate()` auf oder führen beim Deployment `onion db:migrate` aus. Ein Jar aus `onion package` enthält die Migrationen. Auf PostgreSQL, MySQL, MariaDB und SQLite dürfen mehrere Server gleichzeitig starten.

<!-- en: 56866c7454 -->
### Eine neue Datenbank anlegen

`onion db:migrate` schreibt auch `db/schema.on`: alle Tabellen in ihrem jetzigen Zustand. Nehmen Sie die Datei ins Repository auf. Eine neue Datenbank beginnt mit dieser einen Datei, ohne jede alte Migration auszuführen.

Die Zeilen, die sie braucht, kommen in `db/seeds.on`, das `onion generate seeds` anlegt:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` sucht eine Zeile anhand der ersten Spalten und fügt nur dann eine hinzu, wenn es keine gibt. Die Startdaten dürfen also erneut laufen.

| Befehl | Wirkung |
|---|---|
| `onion db:setup` | legt die Tabellen an und lädt dann die Startdaten |
| `onion db:schema:load` | legt nur die Tabellen an |
| `onion db:seed` | lädt nur die Startdaten |

Ein Test tut dasselbe mit `db.loadSchema()` und `db.seed()`.

<!-- en: 32f2e2333d -->
### Änderungen ohne Gegenteil

Manche Änderungen haben kein Gegenteil, etwa Ihr eigenes SQL. Geben Sie mit `reversible` beide Richtungen an:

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

Das Beispiel zeigt auch, wie ein Skript, das kein `db/migrate` hat, seine Migrationen selbst enthält. [Die Referenz](../reference/stdlib.md#schema-migrations) führt alle Aufrufe auf.

<!-- en: df14f0a805 -->
## In einem Server

Eine Verbindung gehört zu einem Thread. Ein Server verwendet einen Pool, der für jeden Aufruf eine verleiht:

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

- **Die Größe,** hier 20, ist die Höchstzahl gleichzeitiger Verbindungen. Alle Kopien Ihres Programms zusammen müssen unter dem bleiben, was die Datenbank erlaubt.
- **Wenn alle belegt sind,** und das 30 Sekunden lang, schlägt ein Aufruf fehl. Das deutet auf eine langsame Abfrage hin oder auf eine Transaktion, die auf etwas anderes wartet.
- **Das Passwort** kommt aus der Umgebung, nicht aus dem Quelltext.

<!-- en: 05f5e171a1 -->
## Testen

Nehmen Sie eine `Db.Session` entgegen, wie `UserStore` es tut. Sowohl eine Verbindung als auch ein Pool ist eine, daher kann ein Test eine Datenbank im Speicher übergeben:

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

- `jdbc:h2:mem:` ohne Namen ist für jede Verbindung eine neue, leere Datenbank.
- H2 akzeptiert mit `jdbc:h2:mem:;MODE=PostgreSQL` das meiste SQL von PostgreSQL, aber nicht alles. Lassen Sie Ihre Tests in der CI auch gegen die echte Datenbank laufen, mit deren Adresse in einer Umgebungsvariablen.

<!-- en: b01d515d8f -->
## Nächste Schritte

- [Standardbibliothek: Db](../reference/stdlib.md#db) - Alle Methoden und die Typen, die eine Komponente haben darf
- [Webanwendungen](web-apps.md) - Sitzungen, die einen Neustart überstehen, und typisierte APIs
