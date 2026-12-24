<!-- en: d4817a5f70 -->
# Bases de données

`Db` exécute du SQL sur toute base de données qui possède un pilote JDBC, et lit les lignes sous forme d'enregistrements. C'est vous qui écrivez le SQL ; il n'y a aucun mapping à apprendre.

<!-- en: 0e8cd5a2af -->
## Se connecter

Ajoutez au projet le pilote de votre base de données :

```console
$ onion add org.postgresql:postgresql
```

Un script le nomme dans ses premières lignes :

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Base de données | Pilote | Adresse |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, pour les tests | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Lire et écrire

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

| Appel | Renvoie |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | la première ligne, ou null |
| `query(sql, ...)`, `queryOne(sql, ...)` | des lignes sous forme de `Map`, pour du SQL que vous ne connaissez pas d'avance |
| `queryValue(sql, ...)` | la première colonne de la première ligne |
| `update(sql, ...)` | le nombre de lignes modifiées |
| `insert(sql, ...)` | la clé générée |

- **Une colonne remplit le composant du même nom.** `created_at` remplit `createdAt`.
- **Une colonne qui peut être NULL** exige un composant avec `?`. Un NULL ailleurs est une erreur qui nomme la colonne.
- **Un composant sans colonne** a besoin d'une valeur par défaut : `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Ne construisez jamais du SQL à partir de valeurs

Écrivez `?` et passez la valeur. Le pilote l'envoie séparément du SQL ; aucune valeur ne peut donc changer l'instruction :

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

Une List remplit `in (?)`, quelle que soit sa longueur. Une constante d'enum est écrite par son nom :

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

Un nom de table ou de colonne ne peut pas être un `?`. Si un utilisateur le choisit, cherchez-le dans une liste à vous.

<!-- en: a2d6a1594e -->
## Transactions

Tout ce qui est dans le bloc a lieu, ou rien :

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

- Elle est validée à la fin du bloc et annulée quand il lève une exception.
- L'appel renvoie ce que renvoie le bloc : `val id = db.transaction { t -> t.insert("...") }`.
- Un bloc qui renvoie un `Result.Err` est annulé lui aussi, et l'appel renvoie cet `Err`.
- Utilisez la connexion que reçoit le bloc, ici `t`, pour toutes ses instructions.
- Restez bref. N'appelez pas un autre service pendant qu'une transaction est ouverte.

<!-- en: 0307592cdc -->
## Modifier le schéma

Une migration est une modification des tables, écrite en Onion. Un projet les garde dans `db/migrate`, et chaque base de données exécute chacune une seule fois. Si vous connaissez Rails, vous savez déjà tout cela.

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

Indiquez la base de données, puis exécutez ce qu'elle n'a pas encore reçu :

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Commande | Effet |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | écrit une nouvelle migration |
| `onion db:migrate` | exécute celles que cette base de données n'a pas encore reçues |
| `onion db:rollback` | annule la dernière ; `--steps 3` en annule trois |
| `onion db:migrate:redo` | annule la dernière et l'exécute à nouveau |
| `onion db:migrate:status` | les liste, avec `up` ou `down` |

- **Vous n'écrivez que le sens aller.** Une annulation exécute l'inverse de chaque appel de `change`, en commençant par le dernier.
- **Une migration que d'autres ont exécutée reste telle quelle.** Pour une nouvelle modification, écrivez-en une nouvelle.
- **En production**, appelez `db.migrate()` au démarrage du programme, ou lancez `onion db:migrate` lors du déploiement. Un jar créé par `onion package` contient les migrations. Plusieurs serveurs peuvent démarrer en même temps sur PostgreSQL, MySQL, MariaDB et SQLite.

<!-- en: 56866c7454 -->
### Démarrer une nouvelle base de données

`onion db:migrate` écrit aussi `db/schema.on` : toutes les tables dans leur état actuel. Ajoutez-le au dépôt. Une nouvelle base de données part de ce seul fichier, sans exécuter toutes les anciennes migrations.

Les lignes dont elle a besoin vont dans `db/seeds.on`, que crée `onion generate seeds` :

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` cherche une ligne d'après les premières colonnes, et n'en ajoute une que s'il n'y en a pas. Les données initiales peuvent donc être relancées.

| Commande | Effet |
|---|---|
| `onion db:setup` | crée les tables, puis charge les données initiales |
| `onion db:schema:load` | crée seulement les tables |
| `onion db:seed` | charge seulement les données initiales |

Un test fait de même avec `db.loadSchema()` et `db.seed()`.

<!-- en: 32f2e2333d -->
### Modifications sans inverse

Certaines modifications n'ont pas d'inverse, comme votre propre SQL. Indiquez les deux sens avec `reversible` :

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

Cet exemple montre aussi comment un script, qui n'a pas de `db/migrate`, contient lui-même ses migrations. [La référence](../reference/stdlib.md#schema-migrations) liste tous les appels.

<!-- en: df14f0a805 -->
## Dans un serveur

Une connexion appartient à un seul thread. Un serveur utilise un pool, qui en prête une à chaque appel :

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

- **La taille**, ici 20, est le nombre maximal de connexions simultanées. Toutes les copies de votre programme réunies doivent rester sous la limite de la base de données.
- **Quand toutes sont occupées** pendant 30 secondes, l'appel échoue. C'est le signe d'une requête lente, ou d'une transaction qui attend autre chose.
- **Le mot de passe** vient de l'environnement, pas du code source.

<!-- en: 05f5e171a1 -->
## Tester

Recevez un `Db.Session`, comme le fait `UserStore`. Une connexion et un pool en sont tous deux ; un test peut donc passer une base de données en mémoire :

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

- `jdbc:h2:mem:` sans nom est une nouvelle base de données vide pour chaque connexion.
- Avec `jdbc:h2:mem:;MODE=PostgreSQL`, H2 accepte la plupart du SQL de PostgreSQL, mais pas tout. Dans la CI, lancez aussi vos tests sur la vraie base de données, avec son adresse dans une variable d'environnement.

<!-- en: b01d515d8f -->
## Étapes suivantes

- [Bibliothèque standard : Db](../reference/stdlib.md#db) - Toutes les méthodes et les types qu'un composant peut avoir
- [Applications web](web-apps.md) - Des sessions qui survivent à un redémarrage, et des API typées
