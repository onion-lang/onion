<!-- en: d4817a5f70 -->
# Базы данных

`Db` выполняет SQL в любой базе данных, для которой есть драйвер JDBC, и читает строки в записи (record). SQL пишете вы; изучать правила отображения не нужно.

<!-- en: 0e8cd5a2af -->
## Подключение

Добавьте в проект драйвер своей базы данных:

```console
$ onion add org.postgresql:postgresql
```

Скрипт указывает его в первых строках:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| База данных | Драйвер | Адрес |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, для тестов | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Чтение и запись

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

| Вызов | Возвращает |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | первую строку или null |
| `query(sql, ...)`, `queryOne(sql, ...)` | строки в виде `Map` — для SQL, который заранее неизвестен |
| `queryValue(sql, ...)` | первый столбец первой строки |
| `update(sql, ...)` | сколько строк изменилось |
| `insert(sql, ...)` | сгенерированный ключ |

- **Столбец заполняет одноимённый компонент.** `created_at` заполняет `createdAt`.
- **Столбцу, который может быть NULL,** нужен компонент с `?`. NULL в любом другом месте — ошибка, в которой назван столбец.
- **Компоненту без столбца** нужно значение по умолчанию: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Никогда не собирайте SQL из значений

Пишите `?` и передавайте значение. Драйвер отправляет его отдельно от SQL, поэтому никакое значение не может изменить запрос:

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

List заполняет `in (?)` при любой длине. Константа enum записывается по имени:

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

Имя таблицы или столбца нельзя заменить на `?`. Если его выбирает пользователь, ищите его в собственном списке.

<!-- en: a2d6a1594e -->
## Транзакции

Выполняется либо всё, что есть в блоке, либо ничего:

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

- В конце блока транзакция фиксируется, а при исключении откатывается.
- Вызов возвращает то, что возвращает блок: `val id = db.transaction { t -> t.insert("...") }`.
- Блок, который возвращает `Result.Err`, тоже откатывается, и вызов возвращает этот `Err`.
- Для каждого запроса в блоке используйте переданное ему соединение, здесь `t`.
- Блок должен быть коротким. Не обращайтесь к другим сервисам, пока транзакция открыта.

<!-- en: 0307592cdc -->
## Изменение схемы

Миграция — это одно изменение таблиц, написанное на Onion. Проект хранит их в `db/migrate`, и каждая база данных выполняет каждую из них один раз. Если вы знаете Rails, всё это вам уже знакомо.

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

Укажите базу данных и выполните то, чего в ней ещё не было:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Команда | Что делает |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | записывает новую миграцию |
| `onion db:migrate` | выполняет те, которых в этой базе данных ещё не было |
| `onion db:rollback` | отменяет последнюю; `--steps 3` отменяет три |
| `onion db:migrate:redo` | отменяет последнюю и выполняет её снова |
| `onion db:migrate:status` | выводит их список с пометкой `up` или `down` |

- **Вы пишете только путь вперёд.** Откат выполняет действие, обратное каждому вызову в `change`, начиная с последнего.
- **Миграцию, которую уже выполнили другие, не меняйте.** Для нового изменения напишите новую.
- **В продакшене** вызывайте `db.migrate()` при запуске программы или выполняйте `onion db:migrate` при развёртывании. Jar, созданный командой `onion package`, содержит миграции. На PostgreSQL, MySQL, MariaDB и SQLite несколько серверов могут запускаться одновременно.

<!-- en: 56866c7454 -->
### Новая база данных

`onion db:migrate` записывает и `db/schema.on`: все таблицы в их текущем виде. Добавьте этот файл в репозиторий. Новая база данных начинается с него одного, без выполнения всех старых миграций.

Нужные ей строки помещаются в `db/seeds.on`, который создаёт `onion generate seeds`:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` ищет строку по первым столбцам и добавляет её, только если такой нет. Поэтому начальные данные можно загружать повторно.

| Команда | Что делает |
|---|---|
| `onion db:setup` | создаёт таблицы, затем загружает начальные данные |
| `onion db:schema:load` | только создаёт таблицы |
| `onion db:seed` | только загружает начальные данные |

В тесте то же самое делают `db.loadSchema()` и `db.seed()`.

<!-- en: 32f2e2333d -->
### Изменения без обратного действия

У некоторых изменений нет обратного действия, например у вашего собственного SQL. Опишите оба направления с помощью `reversible`:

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

Здесь также видно, как скрипт, у которого нет `db/migrate`, хранит миграции в самом себе. Все вызовы перечислены в [справочнике](../reference/stdlib.md#schema-migrations).

<!-- en: df14f0a805 -->
## В сервере

Соединение принадлежит одному потоку. Сервер использует пул, который выдаёт соединение на каждый вызов:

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

- **Размер,** здесь 20, — это наибольшее число одновременных соединений. У всех копий вашей программы вместе их должно быть меньше, чем допускает база данных.
- **Если все заняты** в течение 30 секунд, вызов завершается ошибкой. Это признак медленного запроса или транзакции, которая ждёт чего-то ещё.
- **Пароль** берётся из окружения, а не из исходного кода.

<!-- en: 05f5e171a1 -->
## Тестирование

Принимайте `Db.Session`, как это делает `UserStore`. Им является и соединение, и пул, поэтому тест может передать базу данных в памяти:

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

- `jdbc:h2:mem:` без имени — это новая пустая база данных для каждого соединения.
- С `jdbc:h2:mem:;MODE=PostgreSQL` H2 принимает большую часть SQL из PostgreSQL, но не весь. Запускайте тесты в CI и с настоящей базой данных, а её адрес храните в переменной окружения.

<!-- en: b01d515d8f -->
## Что дальше

- [Стандартная библиотека: Db](../reference/stdlib.md#db) - все методы и типы, которые может иметь компонент
- [Веб-приложения](web-apps.md) - сессии, которые переживают перезапуск, и типизированные API
