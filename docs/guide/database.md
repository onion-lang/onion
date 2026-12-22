# Databases

`Db` runs SQL on any database that has a JDBC driver, and reads rows into records. You write the SQL;
there is no mapping to learn.

## Connect

Add the driver of your database to the project:

```console
$ onion add org.postgresql:postgresql
```

A script names it in its first lines:

<!-- onion-example: fragment reason="Needs a PostgreSQL server" -->
```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Database | Driver | Address |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, for tests | `com.h2database:h2` | `jdbc:h2:mem:name` |

## Read and write

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
ann
ann: 31
bob: age unknown
```

| Call | Returns |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | the first row, or null |
| `query(sql, ...)`, `queryOne(sql, ...)` | rows as `Map`s, for SQL you do not know in advance |
| `queryValue(sql, ...)` | the first column of the first row |
| `update(sql, ...)` | how many rows changed |
| `insert(sql, ...)` | the generated key |

- **A column fills the component of the same name.** `created_at` fills `createdAt`.
- **A column that may be NULL** needs a component with `?`. A NULL anywhere else is an error that names
  the column.

## Never build SQL from values

Write `?` and pass the value. The driver sends it apart from the SQL, so no value can change the
statement:

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
1
```

A table or column name cannot be a `?`. If a user chooses it, look it up in a list of your own.

## Transactions

Everything in the block happens, or nothing does:

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
refused
[20, 30]
```

- It commits when the block ends, and rolls back when it throws.
- Use the connection the block is given, here `t`, for every statement in it.
- Keep it short. Do not call another service while a transaction is open.

## In a server

A connection belongs to one thread. A server uses a pool, which lends one out for each call:

<!-- onion-example: compile -->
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

- **The size**, here 20, is the most connections at once. Together, all copies of your program must stay
  below what the database allows.
- **When all are in use** for 30 seconds, a call fails. That is a sign of a slow query, or of a transaction
  that waits for something else.
- **The password** comes from the environment, not from the source.

## Test it

Take a `Db.Session`, as `UserStore` does. A connection and a pool are both one, so a test can pass a
database in memory:

<!-- onion-example: compile -->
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

- `jdbc:h2:mem:` without a name is a new, empty database for every connection.
- H2 accepts most PostgreSQL SQL with `jdbc:h2:mem:;MODE=PostgreSQL`, but not all of it. Run your suite
  against the real database in CI too, with its address in an environment variable.

## Next Steps

- [Standard Library: Db](../reference/stdlib.md#db) - Every method and the types a component may have
- [Web Apps](web-apps.md) - Sessions that survive a restart, and typed APIs
