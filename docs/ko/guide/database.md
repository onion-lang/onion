<!-- en: d4817a5f70 -->
# 데이터베이스

`Db`는 JDBC 드라이버가 있는 모든 데이터베이스에서 SQL을 실행하고, 행을 레코드로 읽습니다. SQL은 직접 씁니다. 따로 배울 매핑 규칙은 없습니다.

<!-- en: 0e8cd5a2af -->
## 연결하기

사용하는 데이터베이스의 드라이버를 프로젝트에 추가하세요.

```console
$ onion add org.postgresql:postgresql
```

스크립트에서는 첫머리에 드라이버를 적습니다.

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| 데이터베이스 | 드라이버 | 주소 |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2(테스트용) | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## 읽고 쓰기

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

| 호출 | 반환값 |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | 첫 번째 행 또는 null |
| `query(sql, ...)`, `queryOne(sql, ...)` | `Map`으로 된 행. 내용을 미리 알 수 없는 SQL에 씁니다 |
| `queryValue(sql, ...)` | 첫 번째 행의 첫 번째 열 |
| `update(sql, ...)` | 바뀐 행의 수 |
| `insert(sql, ...)` | 생성된 키 |

- **열은 같은 이름의 구성 요소에 들어갑니다.** `created_at`은 `createdAt`에 들어갑니다.
- **NULL일 수 있는 열**에는 `?`가 붙은 구성 요소가 필요합니다. 그 밖의 곳에 NULL이 오면 오류가 나고, 오류가 열 이름을 알려 줍니다.
- **열이 없는 구성 요소**에는 기본값이 필요합니다: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## 값으로 SQL을 만들지 마세요

`?`를 쓰고 값을 넘기세요. 드라이버가 값을 SQL과 따로 보내므로 어떤 값도 문장을 바꿀 수 없습니다.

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

List는 길이와 상관없이 `in (?)`를 채웁니다. enum 상수는 이름으로 기록됩니다.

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

테이블이나 열의 이름은 `?`로 쓸 수 없습니다. 사용자가 이름을 고른다면 직접 만든 목록에서 찾으세요.

<!-- en: a2d6a1594e -->
## 트랜잭션

블록 안의 일은 모두 일어나거나 하나도 일어나지 않습니다.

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

- 블록이 끝나면 커밋하고, 예외를 던지면 롤백합니다.
- 호출은 블록이 반환한 값을 반환합니다: `val id = db.transaction { t -> t.insert("...") }`.
- `Result.Err`를 반환하는 블록도 롤백되며, 호출은 그 `Err`를 반환합니다.
- 블록 안의 모든 문장에는 블록이 받은 연결(여기서는 `t`)을 쓰세요.
- 짧게 유지하세요. 트랜잭션이 열려 있는 동안 다른 서비스를 호출하지 마세요.

<!-- en: 0307592cdc -->
## 스키마 바꾸기

마이그레이션은 테이블에 대한 변경 하나이며 Onion으로 씁니다. 프로젝트는 이것을 `db/migrate`에 두고, 데이터베이스마다 각각 한 번씩 실행합니다. Rails를 안다면 이미 아는 내용입니다.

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

데이터베이스를 지정한 다음, 아직 실행하지 않은 것을 실행하세요.

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| 명령 | 하는 일 |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | 새 마이그레이션을 씁니다 |
| `onion db:migrate` | 이 데이터베이스에서 아직 실행하지 않은 것을 실행합니다 |
| `onion db:rollback` | 마지막 것을 되돌립니다. `--steps 3`은 세 개를 되돌립니다 |
| `onion db:migrate:redo` | 마지막 것을 되돌리고 다시 실행합니다 |
| `onion db:migrate:status` | `up` 또는 `down`과 함께 목록을 보여 줍니다 |

- **앞으로 가는 방향만 쓰면 됩니다.** 롤백은 `change`에 있는 각 호출의 반대 동작을 마지막 것부터 실행합니다.
- **다른 사람이 이미 실행한 마이그레이션은 그대로 두세요.** 새로운 변경에는 새 마이그레이션을 쓰세요.
- **운영 환경에서는** 프로그램이 시작할 때 `db.migrate()`를 호출하거나, 배포할 때 `onion db:migrate`를 실행하세요. `onion package`로 만든 jar에는 마이그레이션이 들어 있습니다. PostgreSQL, MySQL, MariaDB, SQLite에서는 여러 서버가 동시에 시작해도 됩니다.

<!-- en: 56866c7454 -->
### 새 데이터베이스 시작하기

`onion db:migrate`는 `db/schema.on`도 씁니다. 모든 테이블의 현재 모습이 담긴 파일입니다. 커밋해 두세요. 새 데이터베이스는 예전 마이그레이션을 모두 실행하지 않고 이 파일 하나로 시작합니다.

필요한 행은 `db/seeds.on`에 넣습니다. 이 파일은 `onion generate seeds`가 만듭니다.

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce`는 앞에 적은 열로 행을 찾고, 없을 때만 추가합니다. 그래서 시드는 다시 실행해도 됩니다.

| 명령 | 하는 일 |
|---|---|
| `onion db:setup` | 테이블을 만든 다음 시드를 실행합니다 |
| `onion db:schema:load` | 테이블만 만듭니다 |
| `onion db:seed` | 시드만 실행합니다 |

테스트에서는 `db.loadSchema()`와 `db.seed()`로 같은 일을 합니다.

<!-- en: 32f2e2333d -->
### 반대 동작이 없는 변경

직접 쓴 SQL처럼 반대 동작이 없는 변경도 있습니다. `reversible`로 양쪽 방향을 모두 적으세요.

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

이 예제는 `db/migrate`가 없는 스크립트가 마이그레이션을 직접 담는 방법도 보여 줍니다. [레퍼런스](../reference/stdlib.md#schema-migrations)에 모든 호출이 있습니다.

<!-- en: df14f0a805 -->
## 서버에서 쓰기

연결 하나는 스레드 하나에 속합니다. 서버는 호출마다 연결을 빌려주는 풀을 씁니다.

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

- **크기**(여기서는 20)는 동시에 쓸 수 있는 연결의 최대 수입니다. 실행 중인 모든 프로그램의 연결을 합쳐도 데이터베이스가 허용하는 수보다 적어야 합니다.
- **모든 연결이 사용 중인 상태로** 30초가 지나면 호출이 실패합니다. 느린 쿼리가 있거나, 트랜잭션이 다른 무언가를 기다리고 있다는 신호입니다.
- **비밀번호**는 소스가 아니라 환경 변수에서 가져옵니다.

<!-- en: 05f5e171a1 -->
## 테스트하기

`UserStore`처럼 `Db.Session`을 받으세요. 연결과 풀은 모두 `Db.Session`이므로 테스트에서 메모리 데이터베이스를 넘길 수 있습니다.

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

- 이름 없는 `jdbc:h2:mem:`은 연결마다 비어 있는 새 데이터베이스입니다.
- H2는 `jdbc:h2:mem:;MODE=PostgreSQL`로 PostgreSQL의 SQL을 대부분 받아들이지만 전부는 아닙니다. CI에서는 실제 데이터베이스로도 테스트를 실행하고, 그 주소는 환경 변수에 두세요.

<!-- en: b01d515d8f -->
## 다음 단계

- [표준 라이브러리: Db](../reference/stdlib.md#db) - 모든 메서드와 구성 요소에 쓸 수 있는 타입
- [웹 앱](web-apps.md) - 재시작해도 유지되는 세션과 타입이 있는 API
