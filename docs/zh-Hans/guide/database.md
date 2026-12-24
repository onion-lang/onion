<!-- en: d4817a5f70 -->
# 数据库

`Db` 可以在任何有 JDBC 驱动的数据库上执行 SQL，并把行读成记录。SQL 由你来写，不需要学习任何映射规则。

<!-- en: 0e8cd5a2af -->
## 连接

把你所用数据库的驱动添加到项目中：

```console
$ onion add org.postgresql:postgresql
```

脚本则在最开头的几行中写明驱动：

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| 数据库 | 驱动 | 地址 |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2，用于测试 | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## 读取与写入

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

| 调用 | 返回 |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | 第一行，或 null |
| `query(sql, ...)`, `queryOne(sql, ...)` | 以 `Map` 表示的行，用于事先不知道内容的 SQL |
| `queryValue(sql, ...)` | 第一行的第一列 |
| `update(sql, ...)` | 改变了多少行 |
| `insert(sql, ...)` | 生成的键 |

- **列会填入同名的组件。**`created_at` 填入 `createdAt`。
- **可能为 NULL 的列**需要带 `?` 的组件。其他地方出现 NULL 就是错误，错误信息会指出列名。
- **没有对应列的组件**需要默认值：`tags: List[String] = []`。

<!-- en: 0b5edb2ef6 -->
## 绝不要用值拼接 SQL

写 `?` 并传入值。驱动会把值与 SQL 分开发送，所以任何值都无法改变语句：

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

List 可以填充 `in (?)`，长度不限。枚举常量按其名称写入：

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

表名和列名不能写成 `?`。如果由用户选择，请在你自己的列表中查找。

<!-- en: a2d6a1594e -->
## 事务

块中的操作要么全部生效，要么全都不生效：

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

- 块结束时提交，抛出异常时回滚。
- 调用返回块所返回的值：`val id = db.transaction { t -> t.insert("...") }`。
- 返回 `Result.Err` 的代码块也会回滚，调用返回该 `Err`。
- 块中的每条语句都要使用传给块的连接，这里是 `t`。
- 保持简短。事务打开期间不要调用其他服务。

<!-- en: 0307592cdc -->
## 修改表结构

迁移（migration）是对表的一次修改，用 Onion 编写。项目把它们放在 `db/migrate` 中，每个数据库对每个迁移只执行一次。如果你了解 Rails，那你已经会了。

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

指定数据库，然后执行它还没有执行过的迁移：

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
| `onion generate migration AddAgeToUsers age:integer` | 写出一个新的迁移 |
| `onion db:migrate` | 执行这个数据库还没有执行过的迁移 |
| `onion db:rollback` | 撤销最后一个；`--steps 3` 撤销三个 |
| `onion db:migrate:redo` | 撤销最后一个并重新执行 |
| `onion db:migrate:status` | 列出所有迁移，并标明 `up` 或 `down` |

- **你只需要写前进的方向。**回滚时会从最后一个开始，依次执行 `change` 中每个调用的相反操作。
- **别人已经执行过的迁移要保持原样。**新的修改请写新的迁移。
- **在生产环境中**，在程序启动时调用 `db.migrate()`，或在部署时运行 `onion db:migrate`。用 `onion package` 生成的 jar 中包含迁移。在 PostgreSQL、MySQL、MariaDB 和 SQLite 上，多台服务器可以同时启动。

<!-- en: 56866c7454 -->
### 建立新数据库

`onion db:migrate` 还会写出 `db/schema.on`，其中是所有表的当前状态。请提交这个文件。新数据库从这一个文件开始，不必执行每一个旧迁移。

它所需要的行写在 `db/seeds.on` 中，由 `onion generate seeds` 创建：

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` 按前面的列查找行，只有找不到时才添加。所以种子数据可以重复执行。

| 命令 | 作用 |
|---|---|
| `onion db:setup` | 创建表，然后执行种子数据 |
| `onion db:schema:load` | 只创建表 |
| `onion db:seed` | 只执行种子数据 |

在测试中，用 `db.loadSchema()` 和 `db.seed()` 可以做到同样的事。

<!-- en: 32f2e2333d -->
### 没有相反操作的修改

有些修改没有相反的操作，例如你自己写的 SQL。用 `reversible` 写明两个方向：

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

这个例子也展示了没有 `db/migrate` 的脚本如何自己保存迁移。[参考](../reference/stdlib.md#schema-migrations)列出了所有调用。

<!-- en: df14f0a805 -->
## 在服务器中

一个连接只属于一个线程。服务器使用连接池，每次调用时借出一个连接：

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

- **大小**（这里是 20）是同时存在的连接数的上限。你的程序的所有副本加起来，必须低于数据库允许的数量。
- **当所有连接都被占用**达到 30 秒时，调用会失败。这说明有查询很慢，或者有事务在等待别的东西。
- **密码**来自环境变量，而不是源代码。

<!-- en: 05f5e171a1 -->
## 测试

像 `UserStore` 那样接收 `Db.Session`。连接和连接池都是 `Db.Session`，所以测试可以传入内存中的数据库：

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

- 不带名称的 `jdbc:h2:mem:` 会为每个连接创建一个新的空数据库。
- 使用 `jdbc:h2:mem:;MODE=PostgreSQL` 时，H2 能接受大部分 PostgreSQL 的 SQL，但不是全部。请在 CI 中也用真正的数据库运行测试，并把它的地址放在环境变量里。

<!-- en: b01d515d8f -->
## 下一步

- [标准库：Db](../reference/stdlib.md#db) - 每个方法，以及组件可以使用的类型
- [Web 应用](web-apps.md) - 重启后仍然有效的会话，以及带类型的 API
