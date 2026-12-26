<!-- en: 1f23c807b4 -->
# Migrar para a 1.0

O Onion organiza sua sintaxe e sua biblioteca antes da 1.0, enquanto quebrar alguns poucos programas ainda custa pouco. Esta página lista cada uma dessas mudanças e o que escrever no lugar.

Depois da 1.0, o Onion mantém uma promessa: um programa que compila na 1.x continua compilando, e significa o mesmo, nas versões 1.x seguintes.

<!-- en: bb325f2331 -->
## Como atualizar

1. Execute `onion migrate src/ tests/`. Ele faz as edições da [primeira tabela](#what-onion-migrate-rewrites).
2. Compile. A maioria das outras mudanças são erros que dizem o que escrever. As tabelas abaixo as listam por assunto.
3. Leia [Mudanças sem erro](#changes-without-an-error). O compilador não aponta essas.
4. Recompile os arquivos de classe antigos. Um que chama um método da biblioteca removido ou alterado falha ao ser executado.

<!-- en: d3f715da7d -->
## O que `onion migrate` reescreve

| Antes | Agora |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| `case limit:`, para comparar com uma variável | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`, cujo fim é exclusivo |

- Ele também reescreve o código dentro de `#{...}`, e não mexe em comentários nem em texto comum.
- O que ele não consegue decidir fica como estava, e o comando informa a linha.
- `yield` agora é uma palavra reservada. Chame o método do Java como ``Thread::`yield`()``.
- À mão: `--law-seed` e `--law-samples` agora são `--contract-seed` e `--contract-samples`, e `--no-check-laws` é `--contracts off`.

<!-- en: ab70ec31e2 -->
## Números

| Antes | Agora | Escreva |
|---|---|---|
| `1 - 2147483648` | fora do intervalo; antes dava a volta | `1 - 2147483648L` |
| `-2147483648 as Long` | fora do intervalo, pois `as` tem precedência maior que `-` | `-2147483648L` |
| `val m: Byte = 255B` | fora do intervalo | `0b11111111B` |
| `val p: Short = 40000S` | fora do intervalo | `val p: Int = 40000` |
| `val n: Byte = -b`, com um `Byte` `b` | E0000: `-b` é um `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Antes | Agora | Escreva |
|---|---|---|
| `xs.add(null)`, com `xs: List[Int]` | E0000 | `List[Int?]` como tipo |
| `["a", null][0].length()` | E0070: a lista é uma `List[String?]` | `?.length()` |
| `total([1, null])`, com `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| `var name: String` que nenhum construtor define | E0130 | `var name: String = ""`, ou `String?` |

- `first`, `last`, `head`, `maxBy` e `minBy` de uma lista também podem dar null. Quando o valor existe com certeza, escreva `xs[0]` ou acrescente `!!`.
- `db.queryValue` é um `Object?`. Há mais chamadas assim no [guia de segurança contra null](../guide/null-safety.md#library-calls-that-can-return-null).

<!-- en: 3ffd2a33cc -->
## Tipos descobertos com mais exatidão

| Antes | Agora | Escreva |
|---|---|---|
| `val adj = [[1, 2], []]` e depois `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`, usado como `List[Object]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`, usado como `List[Object]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }` e depois um `TreeSet` em `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`, onde `other` é um `Option[String]` | E0000 nesse ramo | um mesmo tipo nos dois ramos |
| `val r: P[Object, Int] = p.copy(y = 3)`, com `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| `t = u` em uma classe genérica, com `t: T` e `u: U` | E0000 | `t = (u as T)`, se for mesmo um `T` |
| `get().toString()` em `class Mid[U] extends Box[U]` | E0057: `U` pode ser null | `get()?.toString()` |
| `val l = [t.due()]` depois de `if t.due() != null`, usado como `List[String?]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `val l = [k]` em `case k =>` depois de `case null =>`, usado como `List[Int?]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`, com outros valores em `W` | E0129, ou E0042 em um tipo selado | um caso para o resto, ou `case _ =>` |

<!-- en: e365a04b9a -->
## Classes, records e enums

| Antes | Agora | Escreva |
|---|---|---|
| `override def dec(k: Int?)` sobre `dec(k: Int)` | E0068 | os mesmos tipos de parâmetro da base |
| `def n(x: Int)` para um `n(x: JInteger)` abstrato | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: o valor padrão é verificado | um valor padrão do tipo certo |
| `new A(9)` ou `a.f(b = 3, a = 7)` em um membro `protected` | E0013, como ao passar todos os argumentos | o membro sob `public:` |
| `record R(hashCode: Long)`, e também `toString` e `getClass` | E0010 | outro nome |
| `def toString(): String?` em um record | E0000, ou E0104 para um `Int` | `def toString(): String` |
| `val unit: Int = 1` em um enum com casos `case` | E0121; antes era ignorado | `static def unit(): Int = 1` |
| duas `instance Show[Int]` em um programa, em quaisquer módulos | E0097 | só uma delas |
| `internal def helper()` no nível superior, chamada de outro módulo | E0005 ou E0013 | sem `internal` |

<!-- en: 797ea3ae40 -->
## Chamadas que servem a vários métodos

Uma chamada agora pode dar E0006, porque mais sobrecargas são consideradas, como em Java. Diga qual delas você quer.

| Antes | Agora | Escreva |
|---|---|---|
| `g("a")`, com `g(c: CharSequence)` e `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`, com `f(n: Long)` e dois `f(n: Int, ...)` com valores padrão | E0006 | `f(1L)` |
| `f(x = 1)`, com `f(x: Int)` e `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`, com uma sobrecarga para `Supplier` e outra para `Callable` | E0006 | um valor com tipo: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | os nomes reais dos parâmetros |
| `val n: List[String[]] = JList::of(sa)`, com `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Contratos e tools

| Antes | Agora | Escreva |
|---|---|---|
| `c.t = 5`, quando um `invariant` ou `history` da classe menciona `t` | E0110 | um método ou construtor dessa classe |
| `old(n)` dentro de um lambda de um `ensures` ou `history` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| uma `tool` cujo código chamado tem um efeito que `requires` não lista | E0077 | a capacidade que o erro informa |
| uma `tool` que lista uma capacidade que nada usa | E0078 | `requires` sem ela |

Uma `tool` agora também conta os métodos que sobrescrevem, os inicializadores estáticos e o `close()` de um `try (val r = ...)`.

<!-- en: 26d9fd6afe -->
## Biblioteca

| Antes | Agora |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| `pair[0]`, `pair[1]` de um `zip` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `xs.sum()` usado como `Double` | `(xs.sum() as Double)` |
| `sum` de uma `List[Short]` ou `List[Number]` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` e `Sets` não existem mais: citar um deles é E0003. Chamar um método em `null` lança uma exceção, enquanto essas classes liam uma coleção vazia.
- **Em Java:** leia `Http.Response` com `status()`, `body()` e `headers()`; seus campos são privados. `Result.Ok` e os outros records da biblioteca são classes comuns, então use `value()` no lugar de um padrão de record.

<!-- en: 85d398deea -->
## Mudanças sem erro

Estes programas ainda compilam e agora podem fazer outra coisa. Procure-os no seu código.

| Programa | Antes | Agora | Para o resultado antigo |
|---|---|---|---|
| `0x1B`: `B` é um dígito hexadecimal | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, pois inteiros são divididos | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: o final vazio é mantido | `Regex::split(s, ",", 0)`, ou `Strings::lines(s)` para linhas |
| `xs.take(2)`, `xs.map(f)` e similares | algumas não modificáveis, ou a própria `xs` | sempre uma lista nova que você pode alterar | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)` e depois `p as List` | uma lista | `ClassCastException` | `p as Pair` |
| `f("a")`, com `f(o: Object)` e `f[T](c: Comparable[T])` | o primeiro | o segundo | `f("a" as Object)` |
| `pick()` escrito acima de `pick()` e `pick(n: Int = 1)` | o primeiro | o segundo, como quando escrito abaixo | outro nome para um deles |
| `JList::of(sa).size()`, com três strings em `sa: String[]` | 1 | 3 | `JList::of[String[]](sa)` |
| `def dec(k: Int?)` ao lado de um `dec(k: Int)` herdado | uma sobrescrita | uma sobrecarga (W0030) | `override def dec(k: Int)` |
| `val m: Int = n` em `class C(n: Int) extends P(n + 1)`, onde `P` tem um campo `n` | o campo | o parâmetro | `this.n` |
| uma função local que chama outra local posterior com o nome de uma função externa | a externa | a local | outro nome para a local |
| `Server` depois de `import { geo.* }`, onde o módulo `geo` tem um `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | código de saída 0 | código de saída 1 | `void` como tipo de retorno |
| `name = "Alice"` em um arquivo `config` | as aspas são mantidas | `Alice` | `name = "\"Alice\""` |
| um documento `json`, `yaml` ou `config` sem uma chave cujo componente tem valor padrão | um defeito, ou `null` | o valor padrão | um componente sem valor padrão |
| `opts.intOption("count", 3)` para `--count abc` | 3 | `IllegalArgumentException` | um `catch` que dê 3 |
| um bloco `db.transaction` que retorna `Result.Err` | suas atualizações são mantidas | elas são desfeitas | atualizações fora da transação |
| um corpo de requisição acima de 10 MiB enviado ao `Server` | lido | recusado com 413 | `server.maxBodySize(...)` |
| `:id` em um caminho dado a `server.handle` | só ele mesmo | qualquer segmento | um caminho sem `:` |
