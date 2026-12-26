# データベース

`Db` は、JDBC ドライバのあるどのデータベースでも SQL を実行し、行をレコードに読み込みます。SQL は自分で
書きます。覚えるべき対応付けの規則はありません。

## 接続する

データベースのドライバをプロジェクトに追加します。

```console
$ onion add org.postgresql:postgresql
```

スクリプトでは、先頭の行に書きます。

<!-- onion-example: fragment reason="Needs a PostgreSQL server" -->
```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| データベース | ドライバ | アドレス |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2（テスト用） | `com.h2database:h2` | `jdbc:h2:mem:name` |

## 読み書きする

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

| 呼び出し | 返すもの |
|---|---|
| `queryAs(User::class, sql, ...)` | `List[User]` |
| `queryOneAs(User::class, sql, ...)` | 最初の行、または null |
| `query(sql, ...)`、`queryOne(sql, ...)` | 行を表す `Map`。前もって形の分からない SQL に使います |
| `queryValue(sql, ...)` | 最初の行の最初の列 |
| `update(sql, ...)` | 変わった行の数 |
| `insert(sql, ...)` | 生成されたキー |

- **列は、同じ名前の要素に入ります。** `created_at` は `createdAt` に入ります。
- **NULL になりうる列**には、`?` の付いた要素が要ります。それ以外の所に NULL が来ると、列の名前を示す
  エラーになります。
- **列のない要素**には、既定値が要ります。例：`tags: List[String] = []`

## 値から SQL を組み立てない

`?` と書いて値を渡します。ドライバは値を SQL と別に送るので、どんな値も文を変えられません。

<!-- onion-example: run -->
```onion
import { onion.Db }

val db = Db::connect("jdbc:h2:mem:")
db.update("create table users(name varchar)")

val name = "x'); drop table users; --"
db.update("insert into users values (?)", name)       // 正しい
println(db.queryValue("select count(*) from users"))
// db.update("insert into users values ('#{name}')")  // 誤り: 値が SQL になる
db.close()
```
<!-- onion-output: stdout -->
```text
1
```

List は、長さに関係なく `in (?)` に渡せます。enum の定数は、名前で書き込みます。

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

表や列の名前は `?` にできません。利用者に選ばせるときは、自分で用意した一覧から引いてください。

## トランザクション

ブロックの中の処理は、すべて行われるか、一つも行われないかのどちらかです。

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

- ブロックが終わると確定し、例外が出ると取り消します。
- ブロックの結果がそのまま返ります。例: `val id = db.transaction { t -> t.insert("...") }`
- ブロックが `Result.Err` を返したときも取り消し、その `Err` を返します。
- 中の文にはすべて、ブロックに渡された接続（ここでは `t`）を使います。
- 短く済ませます。トランザクションの途中で、ほかのサービスを呼ばないでください。

## テーブルの構造を変える

マイグレーションは、テーブルの構造の変更1つを Onion で書いたものです。プロジェクトでは `db/migrate` に
置きます。どのデータベースでも、それぞれ1回だけ実行します。Rails を知っていれば、使い方は同じです。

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

データベースを指定して、まだ実行していないものを実行します。

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| コマンド | すること |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | 新しいマイグレーションを書き出します |
| `onion db:migrate` | このデータベースでまだ実行していないものを実行します |
| `onion db:rollback` | 最後の1つを元に戻します。`--steps 3` なら3つ戻します |
| `onion db:migrate:redo` | 最後の1つを元に戻し、もう一度実行します |
| `onion db:migrate:status` | 一覧を `up` か `down` を付けて表示します |

- **書くのは進む向きだけです。** ロールバック（元に戻すこと）は、`change` の中の呼び出しを後ろから順に、
  それぞれ逆の操作で実行します。
- **ほかの人が実行したマイグレーションは変えません。** 新しい変更は新しいマイグレーションに書きます。
- **本番環境**では、プログラムの起動時に `db.migrate()` を呼ぶか、配備のときに `onion db:migrate` を実行します。
  `onion package` の jar にはマイグレーションも入ります。PostgreSQL、MySQL、MariaDB、SQLite では、
  複数のサーバーが同時に起動してもかまいません。

### 新しいデータベースを作る

`onion db:migrate` は `db/schema.on` も書き出します。今のテーブルすべてを書いたファイルです。コミットして
ください。新しいデータベースは、このファイル1つから作れます。古いマイグレーションを順に実行する必要は
ありません。

最初から必要な行は `db/seeds.on` に書きます。`onion generate seeds` で作れます。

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

`insertOnce` は、最初に渡した列の値を持つ行を探し、ないときだけ加えます。そのため、何度実行してもかまいません。

| コマンド | すること |
|---|---|
| `onion db:setup` | テーブルを作り、`db/seeds.on` を実行します |
| `onion db:schema:load` | テーブルだけを作ります |
| `onion db:seed` | `db/seeds.on` だけを実行します |

テストでは、`db.loadSchema()` と `db.seed()` で同じことができます。

### 逆の操作がない変更

自分で書いた SQL のように、逆の操作が決まらない変更もあります。`reversible` で両方の向きを書きます。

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

スクリプトには `db/migrate` がないので、この例のようにマイグレーションを自分で持ちます。
すべての呼び出しは[リファレンス](../reference/stdlib.md#スキーマのマイグレーション)にあります。

## サーバーで使う

サーバーではプールを使います。呼び出しごとに接続を貸し出します。接続が一つだけだと、一度に一つのことしか
できないため、スレッドが互いに待ちます。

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

- **大きさ**（ここでは 20）は、同時に使う接続の上限です。動かしているプログラム全部の合計が、データベースの
  許す数を超えないようにします。
- **すべてが 30 秒間ふさがったまま**だと、呼び出しは失敗します。遅い問い合わせか、ほかのものを待っている
  トランザクションがある印です。
- **パスワード**は、ソースではなく環境変数から取ります。

## テストする

`UserStore` のように `Db.Session` を受け取ります。接続もプールも `Db.Session` なので、テストではメモリ上の
データベースを渡せます。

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

- 名前の無い `jdbc:h2:mem:` は、接続ごとに新しい空のデータベースです。
- `jdbc:h2:mem:;MODE=PostgreSQL` とすると、H2 は PostgreSQL の SQL の多くを受け付けます。ただし全部では
  ありません。CI では、アドレスを環境変数で渡して、本物のデータベースでもテストしてください。

## 次のステップ

- [標準ライブラリの Db](../reference/stdlib.md) - すべてのメソッドと、要素に使える型
- [Webアプリ](web-apps.md) - 再起動しても残るセッションと、型の付いた API
