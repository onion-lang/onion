<!-- en: d4817a5f70 -->
# Bancos de dados

`Db` executa SQL em qualquer banco de dados que tenha um driver JDBC e lê as linhas como registros. O SQL é você quem escreve; não há mapeamento para aprender.

<!-- en: 0e8cd5a2af -->
## Conectar

Acrescente ao projeto o driver do seu banco de dados:

```console
$ onion add org.postgresql:postgresql
```

Um script o cita nas primeiras linhas:

```onion
//> using dep "org.postgresql:postgresql:42.7.15"

import { onion.Db }

val db = Db::connect("jdbc:postgresql://localhost/app", "app", "secret")
println(db.queryValue("select count(*) from users"))
db.close()
```

| Banco de dados | Driver | Endereço |
|---|---|---|
| PostgreSQL | `org.postgresql:postgresql` | `jdbc:postgresql://host/database` |
| MySQL | `com.mysql:mysql-connector-j` | `jdbc:mysql://host/database` |
| SQLite | `org.xerial:sqlite-jdbc` | `jdbc:sqlite:file.db` |
| H2, para testes | `com.h2database:h2` | `jdbc:h2:mem:name` |

<!-- en: a42fbfa521 -->
## Ler e gravar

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

| Chamada | Devolve |
|---|---|
| `queryAs(User::class, sql, ...)` | a `List[User]` |
| `queryOneAs(User::class, sql, ...)` | a primeira linha, ou null |
| `query(sql, ...)`, `queryOne(sql, ...)` | linhas como `Map`, para SQL que você não conhece de antemão |
| `queryValue(sql, ...)` | a primeira coluna da primeira linha |
| `update(sql, ...)` | quantas linhas mudaram |
| `insert(sql, ...)` | a chave gerada |

- **Uma coluna preenche o componente de mesmo nome.** `created_at` preenche `createdAt`.
- **Uma coluna que pode ser NULL** precisa de um componente com `?`. Um NULL em qualquer outro lugar é um erro que cita a coluna.
- **Um componente sem coluna** precisa de um valor padrão: `tags: List[String] = []`.

<!-- en: 0b5edb2ef6 -->
## Nunca monte SQL com valores

Escreva `?` e passe o valor. O driver o envia separado do SQL, então nenhum valor consegue mudar o comando:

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

Uma List preenche `in (?)`, seja qual for o tamanho. Uma constante de enum é gravada pelo nome:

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

O nome de uma tabela ou coluna não pode ser um `?`. Se um usuário o escolhe, procure-o em uma lista sua.

<!-- en: a2d6a1594e -->
## Transações

Tudo o que está no bloco acontece, ou nada acontece:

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

- Ela é confirmada quando o bloco termina e desfeita quando ele lança uma exceção.
- A chamada devolve o que o bloco devolve: `val id = db.transaction { t -> t.insert("...") }`.
- Um bloco que devolve um `Result.Err` também é desfeito, e a chamada devolve esse `Err`.
- Use a conexão que o bloco recebe, aqui `t`, em todos os comandos dele.
- Seja breve. Não chame outro serviço enquanto uma transação estiver aberta.

<!-- en: 0307592cdc -->
## Mudar o esquema

Uma migração é uma mudança nas tabelas, escrita em Onion. Um projeto as guarda em `db/migrate`, e cada banco de dados executa cada uma uma única vez. Se você conhece Rails, já sabe isto.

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

Diga qual é o banco de dados e execute o que ele ainda não recebeu:

```console
$ export DATABASE_URL=postgres://app:secret@localhost/app
$ onion db:migrate
== 20261223093000 CreateUsers: migrating ==
-- createTable("users")
   -> 0.0060s
== 20261223093000 CreateUsers: migrated (0.0121s) ==
```

| Comando | O que faz |
|---|---|
| `onion generate migration AddAgeToUsers age:integer` | grava uma migração nova |
| `onion db:migrate` | executa as que este banco de dados ainda não recebeu |
| `onion db:rollback` | desfaz a última; `--steps 3` desfaz três |
| `onion db:migrate:redo` | desfaz a última e a executa de novo |
| `onion db:migrate:status` | lista todas, com `up` ou `down` |

- **Você só escreve o caminho de ida.** Ao desfazer, é executado o oposto de cada chamada de `change`, começando pela última.
- **Uma migração que outros já executaram fica como está.** Para uma mudança nova, escreva outra.
- **Em produção**, chame `db.migrate()` quando o programa inicia, ou execute `onion db:migrate` ao implantar. Um jar feito com `onion package` traz as migrações dentro. Vários servidores podem iniciar ao mesmo tempo no PostgreSQL, MySQL, MariaDB e SQLite.

<!-- en: 56866c7454 -->
### Começar um banco de dados novo

`onion db:migrate` também grava `db/schema.on`: todas as tabelas como estão agora. Inclua-o no repositório. Um banco de dados novo parte desse único arquivo, sem executar todas as migrações antigas.

As linhas de que ele precisa ficam em `db/seeds.on`, criado por `onion generate seeds`:

```onion
class DbSeeds extends Seeds {
public:
  override def run(): void {
    insertOnce("roles", ["name": "admin"])
    insertOnce("users", ["email": "admin@example.com"], ["name": "Admin"])
  }
}
```

`insertOnce` procura uma linha com as primeiras colunas e só acrescenta uma se não houver. Por isso os dados iniciais podem ser executados de novo.

| Comando | O que faz |
|---|---|
| `onion db:setup` | cria as tabelas e depois carrega os dados iniciais |
| `onion db:schema:load` | só cria as tabelas |
| `onion db:seed` | só carrega os dados iniciais |

Um teste faz o mesmo com `db.loadSchema()` e `db.seed()`.

<!-- en: 32f2e2333d -->
### Mudanças sem oposto

Algumas mudanças não têm oposto, como o SQL que você mesmo escreve. Informe os dois sentidos com `reversible`:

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

Isto também mostra como um script, que não tem `db/migrate`, contém ele próprio as suas migrações. [A referência](../reference/stdlib.md#schema-migrations) lista todas as chamadas.

<!-- en: df14f0a805 -->
## Em um servidor

Uma conexão pertence a uma thread. Um servidor usa um pool, que empresta uma a cada chamada:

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

- **O tamanho**, aqui 20, é o máximo de conexões ao mesmo tempo. Juntas, todas as cópias do seu programa precisam ficar abaixo do que o banco de dados permite.
- **Quando todas estão em uso** por 30 segundos, a chamada falha. É sinal de uma consulta lenta, ou de uma transação que espera por outra coisa.
- **A senha** vem do ambiente, não do código-fonte.

<!-- en: 05f5e171a1 -->
## Testar

Receba um `Db.Session`, como faz `UserStore`. Tanto uma conexão quanto um pool são um, então um teste pode passar um banco de dados em memória:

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

- `jdbc:h2:mem:` sem nome é um banco de dados novo e vazio para cada conexão.
- O H2 aceita a maior parte do SQL do PostgreSQL com `jdbc:h2:mem:;MODE=PostgreSQL`, mas não tudo. Execute os testes também com o banco de dados real no CI, com o endereço em uma variável de ambiente.

<!-- en: b01d515d8f -->
## Próximos passos

- [Biblioteca padrão: Db](../reference/stdlib.md#db) - Todos os métodos e os tipos que um componente pode ter
- [Aplicações web](web-apps.md) - Sessões que sobrevivem a um reinício e APIs com tipos
