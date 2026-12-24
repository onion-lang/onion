<!-- en: d4817a5f70 -->
# Cơ sở dữ liệu

`Db` chạy SQL trên mọi cơ sở dữ liệu có driver JDBC và đọc các hàng thành record. Bạn tự viết SQL; không có cơ chế ánh xạ nào phải học.

<!-- en: 0e8cd5a2af -->
## Kết nối

Thêm driver của cơ sở dữ liệu vào dự án:

```console
$ onion add org.postgresql:postgresql
```

Script thì nêu nó ở những dòng đầu tiên:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Cơ sở dữ liệu | Driver | Địa chỉ |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, dùng cho kiểm thử | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Đọc và ghi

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

| Lời gọi | Trả về |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | hàng đầu tiên, hoặc null |
| `query(sql, ...)`, `queryOne(sql, ...)` | các hàng dưới dạng `Map`, cho SQL mà bạn không biết trước |
| `queryValue(sql, ...)` | cột đầu tiên của hàng đầu tiên |
| `update(sql, ...)` | số hàng đã thay đổi |
| `insert(sql, ...)` | khóa được sinh ra |

- **Một cột điền vào thành phần cùng tên.** `created_at` điền vào `createdAt`.
- **Cột có thể là NULL** cần một thành phần có `?`. NULL ở nơi khác là lỗi có nêu tên cột.
- **Thành phần không có cột** cần giá trị mặc định: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Đừng bao giờ ghép giá trị vào SQL

Hãy viết `?` và truyền giá trị. Driver gửi nó tách riêng khỏi SQL, nên không giá trị nào có thể thay đổi câu lệnh:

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

Một List điền vào `in (?)`, dài bao nhiêu cũng được. Hằng enum được ghi bằng tên của nó:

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

Tên bảng hoặc tên cột không thể là `?`. Nếu người dùng chọn nó, hãy tra trong danh sách của chính bạn.

<!-- en: a2d6a1594e -->
## Giao dịch

Mọi thứ trong khối đều xảy ra, hoặc không gì xảy ra cả:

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

- Giao dịch được commit khi khối kết thúc và rollback khi khối ném ngoại lệ.
- Lời gọi trả về thứ mà khối trả về: `val id = db.transaction { t -> t.insert("...") }`.
- Khối trả về `Result.Err` cũng bị rollback, và lời gọi trả về `Err` đó.
- Với mọi câu lệnh trong khối, hãy dùng kết nối mà khối nhận được, ở đây là `t`.
- Hãy giữ giao dịch ngắn. Đừng gọi dịch vụ khác khi giao dịch đang mở.

<!-- en: 0307592cdc -->
## Thay đổi schema

Migration là một thay đổi đối với các bảng, viết bằng Onion. Dự án giữ chúng trong `db/migrate`, và mỗi cơ sở dữ liệu chạy mỗi cái một lần. Nếu bạn biết Rails thì bạn đã biết những thứ này.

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

Cho biết là cơ sở dữ liệu nào, rồi chạy những gì nó chưa có:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Lệnh | Tác dụng |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | viết một migration mới |
| `onion db:migrate` | chạy những cái mà cơ sở dữ liệu này chưa có |
| `onion db:rollback` | hoàn tác cái cuối cùng; `--steps 3` hoàn tác ba cái |
| `onion db:migrate:redo` | hoàn tác cái cuối cùng rồi chạy lại nó |
| `onion db:migrate:status` | liệt kê chúng, kèm `up` hoặc `down` |

- **Bạn chỉ viết chiều tiến.** Khi rollback, thao tác ngược của từng lời gọi trong `change` được chạy, bắt đầu từ lời gọi cuối.
- **Migration mà người khác đã chạy thì giữ nguyên.** Hãy viết cái mới cho thay đổi mới.
- **Trên môi trường thật**, hãy gọi `db.migrate()` khi chương trình khởi động, hoặc chạy `onion db:migrate` khi triển khai. Jar do `onion package` tạo ra có chứa các migration. Trên PostgreSQL, MySQL, MariaDB và SQLite, nhiều máy chủ có thể khởi động cùng lúc.

<!-- en: 56866c7454 -->
### Tạo cơ sở dữ liệu mới

`onion db:migrate` cũng ghi `db/schema.on`: mọi bảng như hiện tại. Hãy commit nó. Cơ sở dữ liệu mới bắt đầu từ một tệp này mà không phải chạy mọi migration cũ.

Các hàng mà nó cần nằm trong `db/seeds.on`, do `onion generate seeds` tạo ra:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` tìm một hàng theo các cột đầu tiên và chỉ thêm khi chưa có. Vì vậy seed có thể chạy lại.

| Lệnh | Tác dụng |
|---|---|
| `onion db:setup` | tạo các bảng, rồi chạy seed |
| `onion db:schema:load` | chỉ tạo các bảng |
| `onion db:seed` | chỉ chạy seed |

Bài kiểm thử làm điều tương tự bằng `db.loadSchema()` và `db.seed()`.

<!-- en: 32f2e2333d -->
### Thay đổi không có thao tác ngược

Một số thay đổi không có thao tác ngược, chẳng hạn SQL do bạn tự viết. Hãy nêu cả hai chiều bằng `reversible`:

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

Đoạn này cũng cho thấy một script, vốn không có `db/migrate`, tự chứa các migration của mình như thế nào. [Tài liệu tham khảo](../reference/stdlib.md#schema-migrations) liệt kê mọi lời gọi.

<!-- en: df14f0a805 -->
## Trong máy chủ

Một kết nối thuộc về một luồng. Máy chủ dùng một pool, cho mượn một kết nối cho mỗi lời gọi:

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

- **Kích thước**, ở đây là 20, là số kết nối tối đa cùng lúc. Tất cả bản sao của chương trình cộng lại phải dưới mức mà cơ sở dữ liệu cho phép.
- **Khi tất cả đều đang được dùng** suốt 30 giây, lời gọi sẽ thất bại. Đó là dấu hiệu của truy vấn chậm, hoặc của giao dịch đang chờ thứ khác.
- **Mật khẩu** đến từ môi trường, không phải từ mã nguồn.

<!-- en: 05f5e171a1 -->
## Kiểm thử

Hãy nhận một `Db.Session`, như `UserStore`. Cả kết nối lẫn pool đều là session, nên bài kiểm thử có thể truyền vào cơ sở dữ liệu trong bộ nhớ:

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

- `jdbc:h2:mem:` không có tên là một cơ sở dữ liệu mới, trống, cho mỗi kết nối.
- H2 chấp nhận phần lớn SQL của PostgreSQL với `jdbc:h2:mem:;MODE=PostgreSQL`, nhưng không phải tất cả. Hãy chạy bài kiểm thử cả với cơ sở dữ liệu thật trong CI, địa chỉ đặt trong một biến môi trường.

<!-- en: b01d515d8f -->
## Bước tiếp theo

- [Thư viện chuẩn: Db](../reference/stdlib.md#db) - Mọi phương thức, và các kiểu mà một thành phần có thể có
- [Ứng dụng web](web-apps.md) - Phiên vẫn còn sau khi khởi động lại, và API có kiểu
