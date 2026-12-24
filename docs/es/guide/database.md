<!-- en: d4817a5f70 -->
# Bases de datos

`Db` ejecuta SQL en cualquier base de datos que tenga un controlador JDBC y lee las filas como registros. El SQL lo escribes tú; no hay ningún mapeo que aprender.

<!-- en: 0e8cd5a2af -->
## Conectar

Añade al proyecto el controlador de tu base de datos:

```console
$ onion add org.postgresql:postgresql
```

Un script lo nombra en sus primeras líneas:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Base de datos | Controlador | Dirección |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, para pruebas | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Leer y escribir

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

| Llamada | Devuelve |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | la primera fila, o null |
| `query(sql, ...)`, `queryOne(sql, ...)` | filas como `Map`, para SQL que no conoces de antemano |
| `queryValue(sql, ...)` | la primera columna de la primera fila |
| `update(sql, ...)` | cuántas filas cambiaron |
| `insert(sql, ...)` | la clave generada |

- **Una columna rellena el componente del mismo nombre.** `created_at` rellena `createdAt`.
- **Una columna que puede ser NULL** necesita un componente con `?`. Un NULL en cualquier otro sitio es un error que nombra la columna.
- **Un componente sin columna** necesita un valor predeterminado: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Nunca construyas SQL con valores

Escribe `?` y pasa el valor. El controlador lo envía aparte del SQL, así que ningún valor puede cambiar la sentencia:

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

Una List rellena `in (?)`, sea cual sea su longitud. Una constante de enum se escribe con su nombre:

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

El nombre de una tabla o columna no puede ser un `?`. Si lo elige un usuario, búscalo en una lista tuya.

<!-- en: a2d6a1594e -->
## Transacciones

Todo lo que hay en el bloque ocurre, o no ocurre nada:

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

- Se confirma cuando termina el bloque y se deshace cuando lanza una excepción.
- La llamada devuelve lo que devuelve el bloque: `val id = db.transaction { t -> t.insert("...") }`.
- Un bloque que devuelve un `Result.Err` también se deshace, y la llamada devuelve ese `Err`.
- Usa la conexión que recibe el bloque, aquí `t`, para todas sus sentencias.
- Que sea breve. No llames a otro servicio mientras haya una transacción abierta.

<!-- en: 0307592cdc -->
## Cambiar el esquema

Una migración es un cambio de las tablas, escrito en Onion. Un proyecto las guarda en `db/migrate`, y cada base de datos ejecuta cada una una sola vez. Si conoces Rails, esto ya lo sabes.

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

Indica qué base de datos y ejecuta lo que aún no ha recibido:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Comando | Qué hace |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | escribe una migración nueva |
| `onion db:migrate` | ejecuta las que esta base de datos aún no ha recibido |
| `onion db:rollback` | deshace la última; `--steps 3` deshace tres |
| `onion db:migrate:redo` | deshace la última y la ejecuta otra vez |
| `onion db:migrate:status` | las lista, con `up` o `down` |

- **Solo escribes el camino de ida.** Al deshacer se ejecuta lo contrario de cada llamada de `change`, empezando por la última.
- **Una migración que otros ya han ejecutado se queda como está.** Para un cambio nuevo, escribe una nueva.
- **En producción**, llama a `db.migrate()` cuando arranca el programa, o ejecuta `onion db:migrate` al desplegar. Un jar creado con `onion package` lleva dentro las migraciones. Varios servidores pueden arrancar a la vez en PostgreSQL, MySQL, MariaDB y SQLite.

<!-- en: 56866c7454 -->
### Empezar una base de datos nueva

`onion db:migrate` también escribe `db/schema.on`: todas las tablas tal como están ahora. Inclúyelo en el repositorio. Una base de datos nueva parte de este único archivo, sin ejecutar todas las migraciones antiguas.

Las filas que necesita van en `db/seeds.on`, que crea `onion generate seeds`:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` busca una fila con las primeras columnas y añade una solo si no existe. Por eso los datos iniciales se pueden ejecutar otra vez.

| Comando | Qué hace |
|---|---|
| `onion db:setup` | crea las tablas y luego carga los datos iniciales |
| `onion db:schema:load` | solo crea las tablas |
| `onion db:seed` | solo carga los datos iniciales |

Una prueba hace lo mismo con `db.loadSchema()` y `db.seed()`.

<!-- en: 32f2e2333d -->
### Cambios sin contrario

Algunos cambios no tienen contrario, como el SQL que escribes tú. Indica ambos sentidos con `reversible`:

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

Esto también muestra cómo un script, que no tiene `db/migrate`, contiene él mismo sus migraciones. [La referencia](../reference/stdlib.md#schema-migrations) enumera todas las llamadas.

<!-- en: df14f0a805 -->
## En un servidor

Una conexión pertenece a un hilo. Un servidor usa un pool, que presta una para cada llamada:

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

- **El tamaño**, aquí 20, es el máximo de conexiones simultáneas. Todas las copias de tu programa juntas deben quedar por debajo de lo que permite la base de datos.
- **Cuando todas están en uso** durante 30 segundos, la llamada falla. Es señal de una consulta lenta, o de una transacción que espera otra cosa.
- **La contraseña** viene del entorno, no del código fuente.

<!-- en: 05f5e171a1 -->
## Probarlo

Recibe un `Db.Session`, como hace `UserStore`. Tanto una conexión como un pool lo son, así que una prueba puede pasar una base de datos en memoria:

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

- `jdbc:h2:mem:` sin nombre es una base de datos nueva y vacía para cada conexión.
- H2 acepta la mayor parte del SQL de PostgreSQL con `jdbc:h2:mem:;MODE=PostgreSQL`, pero no todo. Ejecuta las pruebas también en CI con la base de datos real, con su dirección en una variable de entorno.

<!-- en: b01d515d8f -->
## Próximos pasos

- [Biblioteca estándar: Db](../reference/stdlib.md#db) - Todos los métodos y los tipos que puede tener un componente
- [Aplicaciones web](web-apps.md) - Sesiones que sobreviven a un reinicio y API con tipos
