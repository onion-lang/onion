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
- 中の文にはすべて、ブロックに渡された接続（ここでは `t`）を使います。
- 短く済ませます。トランザクションの途中で、ほかのサービスを呼ばないでください。

## サーバーで使う

一つの接続は、一つのスレッドだけで使います。サーバーではプールを使います。呼び出しごとに接続を貸し出します。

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
