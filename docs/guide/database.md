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
- **A component without a column** needs a default value: `tags: List[String] = []`.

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

A List fills `in (?)`, whatever its length. An enum constant is written by its name:

<!-- onion-example: run -->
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
- The call returns what the block returns: `val id = db.transaction { t -> t.insert("...") }`.
- A block that returns a `Result.Err` is rolled back too, and the call returns that `Err`.
- Use the connection the block is given, here `t`, for every statement in it.
- Keep it short. Do not call another service while a transaction is open.

## Change the schema

A migration is one change of the tables, written in Onion. A project keeps them in `db/migrate`, and each
database runs each of them once. If you know Rails, you know this already.

```console
$ onion generate migration CreateUsers name:string! email:string:uniq
Created db/migrate/20261223093000_create_users.on
```

<!-- onion-example: compile -->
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

Say which database, then run what it has not had:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Command | What it does |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | writes a new migration |
| `onion db:migrate` | runs the ones this database has not had |
| `onion db:rollback` | takes back the last one; `--steps 3` takes back three |
| `onion db:migrate:redo` | takes back the last one and runs it again |
| `onion db:migrate:status` | lists them, with `up` or `down` |

- **You write only the way forward.** A rollback runs the opposite of each call in `change`, last one first.
- **A migration that others have run stays as it is.** Write a new one for a new change.
- **In production**, call `db.migrate()` when the program starts, or run `onion db:migrate` when you deploy.
  A jar from `onion package` has the migrations in it. Several servers may start at once on PostgreSQL,
  MySQL, MariaDB and SQLite.

### Start a new database

`onion db:migrate` also writes `db/schema.on`: all the tables as they are now. Commit it. A new database starts
from this one file, without running every old migration.

The rows it needs go into `db/seeds.on`, which `onion generate seeds` creates:

<!-- onion-example: compile -->
```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` looks for a row with the first columns, and adds one only if there is none. So the seeds may run again.

| Command | What it does |
|---|---|
| `onion db:setup` | makes the tables, then runs the seeds |
| `onion db:schema:load` | makes the tables only |
| `onion db:seed` | runs the seeds only |

A test does the same with `db.loadSchema()` and `db.seed()`.

### Changes without an opposite

Some changes have no opposite, such as SQL of your own. Say both ways with `reversible`:

<!-- onion-example: run -->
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
<!-- onion-output: stdout -->
```text
[20261223093000_create_users]
admin
[20261223093000_create_users]
```

This also shows how a script, which has no `db/migrate`, holds its migrations itself.
[The reference](../reference/stdlib.md#schema-migrations) lists every call.

## In a server

A server uses a pool, which lends a connection out for each call. A single connection does one thing at a
time, so its threads wait for each other:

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
