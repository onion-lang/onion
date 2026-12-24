<!-- en: d4817a5f70 -->
# Database

`Db` esegue SQL su qualsiasi database che abbia un driver JDBC e legge le righe in record. L'SQL lo scrivi tu; non c'è alcuna mappatura da imparare.

<!-- en: 0e8cd5a2af -->
## Connettersi

Aggiungi al progetto il driver del tuo database:

```console
$ onion add org.postgresql:postgresql
```

Uno script lo nomina nelle prime righe:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Database | Driver | Indirizzo |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, per i test | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Leggere e scrivere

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

| Chiamata | Restituisce |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | la prima riga, o null |
| `query(sql, ...)`, `queryOne(sql, ...)` | le righe come `Map`, per SQL che non conosci in anticipo |
| `queryValue(sql, ...)` | la prima colonna della prima riga |
| `update(sql, ...)` | quante righe sono cambiate |
| `insert(sql, ...)` | la chiave generata |

- **Una colonna riempie il componente con lo stesso nome.** `created_at` riempie `createdAt`.
- **Una colonna che può essere NULL** richiede un componente con `?`. Un NULL altrove è un errore che nomina la colonna.
- **Un componente senza colonna** richiede un valore predefinito: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Non costruire mai SQL con i valori

Scrivi `?` e passa il valore. Il driver lo invia separato dall'SQL, quindi nessun valore può cambiare l'istruzione:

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

Una List riempie `in (?)`, qualunque sia la sua lunghezza. Una costante enum viene scritta con il suo nome:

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

Il nome di una tabella o colonna non può essere un `?`. Se lo sceglie un utente, cercalo in un tuo elenco.

<!-- en: a2d6a1594e -->
## Transazioni

Nel blocco avviene tutto, oppure niente:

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

- Viene confermata quando il blocco termina e annullata quando lancia un'eccezione.
- La chiamata restituisce ciò che restituisce il blocco: `val id = db.transaction { t -> t.insert("...") }`.
- Anche un blocco che restituisce un `Result.Err` viene annullato, e la chiamata restituisce quell'`Err`.
- Per ogni istruzione nel blocco usa la connessione che il blocco riceve, qui `t`.
- Tienila breve. Non chiamare un altro servizio mentre una transazione è aperta.

<!-- en: 0307592cdc -->
## Modificare lo schema

Una migrazione è una singola modifica delle tabelle, scritta in Onion. Un progetto le tiene in `db/migrate`, e ogni database esegue ciascuna una volta. Se conosci Rails, le conosci già.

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

Di' quale database, poi esegui ciò che gli manca:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Comando | Che cosa fa |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | scrive una nuova migrazione |
| `onion db:migrate` | esegue quelle che mancano a questo database |
| `onion db:rollback` | annulla l'ultima; `--steps 3` ne annulla tre |
| `onion db:migrate:redo` | annulla l'ultima e la esegue di nuovo |
| `onion db:migrate:status` | le elenca, con `up` o `down` |

- **Scrivi solo la direzione in avanti.** Un rollback esegue l'opposto di ogni chiamata in `change`, a partire dall'ultima.
- **Una migrazione che altri hanno eseguito resta com'è.** Per una nuova modifica scrivine una nuova.
- **In produzione**, chiama `db.migrate()` all'avvio del programma, oppure esegui `onion db:migrate` durante il deploy. Un jar creato da `onion package` contiene le migrazioni. Su PostgreSQL, MySQL, MariaDB e SQLite più server possono avviarsi insieme.

<!-- en: 56866c7454 -->
### Creare un nuovo database

`onion db:migrate` scrive anche `db/schema.on`: tutte le tabelle come sono ora. Fanne il commit. Un nuovo database parte da questo solo file, senza eseguire ogni vecchia migrazione.

Le righe di cui ha bisogno vanno in `db/seeds.on`, creato da `onion generate seeds`:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` cerca una riga con le prime colonne e ne aggiunge una solo se non c'è. I seed si possono quindi rieseguire.

| Comando | Che cosa fa |
|---|---|
| `onion db:setup` | crea le tabelle, poi esegue i seed |
| `onion db:schema:load` | crea solo le tabelle |
| `onion db:seed` | esegue solo i seed |

Un test fa lo stesso con `db.loadSchema()` e `db.seed()`.

<!-- en: 32f2e2333d -->
### Modifiche senza opposto

Alcune modifiche non hanno un opposto, come l'SQL scritto da te. Indica entrambe le direzioni con `reversible`:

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

Questo mostra anche come uno script, che non ha `db/migrate`, contenga da sé le proprie migrazioni. [Il riferimento](../reference/stdlib.md#schema-migrations) elenca tutte le chiamate.

<!-- en: df14f0a805 -->
## In un server

Una connessione appartiene a un solo thread. Un server usa un pool, che ne presta una per ogni chiamata:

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

- **La dimensione**, qui 20, è il massimo di connessioni contemporanee. Tutte le copie del tuo programma, insieme, devono restare sotto ciò che il database consente.
- **Quando sono tutte occupate** per 30 secondi, una chiamata fallisce. È segno di una query lenta, o di una transazione che aspetta qualcos'altro.
- **La password** viene dall'ambiente, non dal sorgente.

<!-- en: 05f5e171a1 -->
## Provarlo con i test

Ricevi una `Db.Session`, come fa `UserStore`. Lo sono sia una connessione sia un pool, quindi un test può passare un database in memoria:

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

- `jdbc:h2:mem:` senza un nome è un nuovo database vuoto per ogni connessione.
- H2 accetta gran parte dell'SQL di PostgreSQL con `jdbc:h2:mem:;MODE=PostgreSQL`, ma non tutto. Esegui i test anche sul database vero in CI, con il suo indirizzo in una variabile d'ambiente.

<!-- en: b01d515d8f -->
## Prossimi passi

- [Libreria standard: Db](../reference/stdlib.md#db) - Tutti i metodi e i tipi che un componente può avere
- [Applicazioni web](web-apps.md) - Sessioni che sopravvivono a un riavvio, e API tipizzate
