<!-- en: d4817a5f70 -->
# 資料庫

`Db` 可以在任何具有 JDBC 驅動程式的資料庫上執行 SQL，並把列讀成記錄。SQL 由您撰寫，沒有需要學習的對應機制。

<!-- en: 0e8cd5a2af -->
## 連線

將資料庫的驅動程式加入專案：

```console
$ onion add org.postgresql:postgresql
```

腳本則在開頭幾行指明：

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| 資料庫 | 驅動程式 | 位址 |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2，供測試使用 | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## 讀取與寫入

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

| 呼叫 | 回傳 |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | 第一列，或 null |
| `query(sql, ...)`, `queryOne(sql, ...)` | 以 `Map` 表示的列，用於事先不知道內容的 SQL |
| `queryValue(sql, ...)` | 第一列的第一欄 |
| `update(sql, ...)` | 變更了多少列 |
| `insert(sql, ...)` | 產生的鍵 |

- **欄會填入同名的組成部分。**`created_at` 填入 `createdAt`。
- **可能為 NULL 的欄**需要帶有 `?` 的組成部分。其他地方出現 NULL 就是錯誤，並會指出該欄。
- **沒有對應欄的組成部分**需要預設值：`tags: List[String] = []`。

<!-- en: 0b5edb2ef6 -->
## 絕不要用值拼接 SQL

請寫 `?` 並傳入值。驅動程式會將它與 SQL 分開傳送，因此任何值都無法改變陳述式：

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

List 可以填入 `in (?)`，長度不限。enum 常數以其名稱寫入：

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

資料表或欄的名稱不能是 `?`。如果由使用者選擇，請在您自己的清單中查找。

<!-- en: a2d6a1594e -->
## 交易

區塊中的一切要麼全部發生，要麼全部不發生：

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

- 區塊結束時提交，擲出例外時復原。
- 呼叫會回傳區塊所回傳的內容：`val id = db.transaction { t -> t.insert("...") }`。
- 回傳 `Result.Err` 的區塊也會復原，而呼叫會回傳該 `Err`。
- 區塊中的每個陳述式都請使用區塊收到的連線，這裡是 `t`。
- 請保持簡短。交易開啟期間不要呼叫其他服務。

<!-- en: 0307592cdc -->
## 變更結構

migration 是對資料表的一次變更，以 Onion 撰寫。專案把它們放在 `db/migrate`，每個資料庫會各執行一次。如果您熟悉 Rails，就已經知道這些了。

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

先說明是哪個資料庫，再執行它尚未執行過的部分：

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| 命令 | 作用 |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | 寫出新的 migration |
| `onion db:migrate` | 執行這個資料庫尚未執行過的部分 |
| `onion db:rollback` | 撤回最後一個；`--steps 3` 撤回三個 |
| `onion db:migrate:redo` | 撤回最後一個並重新執行 |
| `onion db:migrate:status` | 列出它們，並標明 `up` 或 `down` |

- **您只要寫前進的方向。**回復時會執行 `change` 中每個呼叫的相反動作，從最後一個開始。
- **其他人已經執行過的 migration 應保持原樣。**新的變更請寫新的 migration。
- **在正式環境中**，請在程式啟動時呼叫 `db.migrate()`，或在部署時執行 `onion db:migrate`。`onion package` 產生的 jar 內含 migration。在 PostgreSQL、MySQL、MariaDB 與 SQLite 上，可以有多台伺服器同時啟動。

<!-- en: 56866c7454 -->
### 建立新的資料庫

`onion db:migrate` 也會寫出 `db/schema.on`，其中是所有資料表目前的樣子。請提交它。新的資料庫就從這一個檔案開始，不必執行每個舊的 migration。

它所需要的列放在 `db/seeds.on` 中，由 `onion generate seeds` 建立：

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` 以前幾欄尋找列，只有找不到時才新增。因此 seeds 可以重複執行。

| 命令 | 作用 |
|---|---|
| `onion db:setup` | 建立資料表，然後執行 seeds |
| `onion db:schema:load` | 只建立資料表 |
| `onion db:seed` | 只執行 seeds |

測試可以用 `db.loadSchema()` 與 `db.seed()` 做同樣的事。

<!-- en: 32f2e2333d -->
### 沒有相反動作的變更

有些變更沒有相反動作，例如您自己的 SQL。請用 `reversible` 說明兩個方向：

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

這裡也展示了沒有 `db/migrate` 的腳本如何自己存放 migration。[參考文件](../reference/stdlib.md#schema-migrations)列出所有呼叫。

<!-- en: df14f0a805 -->
## 在伺服器中

一個連線屬於一個執行緒。伺服器使用連線池，為每次呼叫借出一個：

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

- **大小**（這裡是 20）是同時連線的上限。您程式的所有副本加起來，必須低於資料庫允許的數量。
- **當全部都在使用中**達 30 秒時，呼叫會失敗。這表示有緩慢的查詢，或有交易在等待其他事情。
- **密碼**來自環境，而不是原始碼。

<!-- en: 05f5e171a1 -->
## 進行測試

像 `UserStore` 一樣接受 `Db.Session`。連線與連線池都是它，因此測試可以傳入記憶體中的資料庫：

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

- 沒有名稱的 `jdbc:h2:mem:` 會為每個連線提供新的空資料庫。
- 使用 `jdbc:h2:mem:;MODE=PostgreSQL` 時，H2 接受大部分的 PostgreSQL SQL，但不是全部。請在 CI 中也對真正的資料庫執行測試，並以環境變數提供其位址。

<!-- en: b01d515d8f -->
## 下一步

- [標準函式庫：Db](../reference/stdlib.md#db) - 所有方法，以及組成部分可用的型別
- [網頁應用程式](web-apps.md) - 重新啟動後仍保留的工作階段，以及具型別的 API
