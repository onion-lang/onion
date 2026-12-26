<!-- en: a8d8d8ed39 -->
# Segurança contra null

Onion oferece recursos de segurança contra null inspirados no Kotlin, que ajudam você a evitar `NullPointerException` já na compilação.

<!-- en: 13e59bea01 -->
## Tipos anuláveis

Por padrão, os tipos em Onion não podem conter `null`. Para permitir `null`, use o sufixo `?`:

```onion
// Non-nullable: not meant to hold null
val name: String = "Alice"
// val name: String = null  // W0012 warning — see "Null Literal Checking" below

// Nullable: can be null
val maybeName: String? = null  // OK
val anotherName: String? = "Bob"  // Also OK
```

Atribuir o literal `null` a um tipo não anulável é um **aviso**, não um erro, para que `null` continue utilizável onde é código JVM comum, como `val anything: Object = null`. A seção [Verificação do literal null](#null-literal-checking-w0012) explica o motivo e como transformar o aviso em erro na sua própria compilação.

<!-- en: c8678c83ac -->
### Compatibilidade de tipos

- De `T` para `T?` é permitido (alargamento)
- De `T?` para `T` **não** é permitido (exige tratamento explícito)

```onion
val s: String = "hello"
val nullable: String? = s  // OK: String → String?

val maybeS: String? = "world"
// val nonNull: String = maybeS  // Compile error: String? → String
```

<!-- en: 9b752e24eb -->
## Operador de chamada segura (`?.`)

O operador de chamada segura permite acessar com segurança métodos ou propriedades de um valor anulável. Se o alvo for `null`, a expressão inteira retorna `null` em vez de lançar uma exceção.

<!-- en: 71bac31eb8 -->
### Uso básico

```onion
val s: String? = null
val upper: Object? = s?.toUpperCase()  // Returns null, no exception!

val s2: String? = "hello"
val upper2: Object? = s2?.toUpperCase()  // Returns "HELLO"
```

<!-- en: 80bcb9f4c4 -->
### Chamadas de método com argumentos

```onion
val s: String? = "hello world"
val sub: Object? = s?.substring(0, 5)  // Returns "hello"

val nullS: String? = null
val nullSub: Object? = nullS?.substring(0, 5)  // Returns null
```

<!-- en: 6b8bf7b61a -->
### Chamada segura em tipos não anuláveis

Você também pode usar `?.` em tipos não anuláveis (embora seja menos útil, já que eles não podem ser `null`):

```onion
val s: String = "hello"
val upper: Object? = s?.toUpperCase()  // Works, returns "HELLO"
```

<!-- en: 1923018995 -->
## Combinando com o operador Elvis (`?:`)

O operador de chamada segura combina muito bem com o operador Elvis para fornecer valores padrão:

```onion
val name: String? = null

// If name is null, use "unknown"
val displayName: String = name ?: "unknown"

// Chain safe call with Elvis
val s: String? = null
val upper: String = s?.toUpperCase() ?: "DEFAULT"  // Returns "DEFAULT"

val s2: String? = "hello"
val upper2: String = s2?.toUpperCase() ?: "DEFAULT"  // Returns "HELLO"
```

<!-- en: e455a1c483 -->
### Elvis com primitivos anuláveis

O operador Elvis também funciona com tipos *primitivos* anuláveis. O resultado é um primitivo desempacotado, então pode ser atribuído diretamente a um `Int`, `Long`, `Double` etc. não anulável:

```onion
val n: Int? = null
val v: Int = n ?: -1        // -1

val m: Int? = 42
val w: Int = m ?: -1        // 42
```

Isso combina naturalmente com uma chamada segura a um método que retorna um primitivo: a chamada produz um `Integer?` empacotado, e `?:` fornece o primitivo alternativo quando o receptor é `null`:

```onion
val s: String? = null
val len: Int = s?.length() ?: -1    // -1 (s is null)

val s2: String? = "hello"
val len2: Int = s2?.length() ?: -1  // 5
```

<!-- en: a7cf810943 -->
### Um valor alternativo de outro tipo

O valor e a alternativa ficam com o tipo que compartilham:

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Square(side: Int) conforms Shape

val circles: Map[String, Circle] = [:]
val shape: Shape = circles["a"] ?: new Square(2)

val found: Option[Circle] = Option::none()
val other: Shape = found.getOrElse(new Square(2))
```

- `orElse`, `orElseGet`, `recover` e `recoverWith` fazem o mesmo em um `Option`, um `Result`, um `Outcome` ou um `Future`.
- Um literal vazio assume o tipo do valor: `m[key] ?: []` em um `Map[String, List[Int]]` é uma `List[Int]`.
- Dois tipos que só compartilham `Object` são um erro: E0001 para `?:`, E0005 para um método.

<!-- en: 68d181a7ae -->
### Elvis com uma expressão de controle à direita

O lado direito de `?:` pode ser qualquer expressão, inclusive expressões de controle de fluxo como `throw` e `return`. Isso faz de `?:` uma forma concisa de falhar ou sair cedo quando falta um valor:

```onion
def firstName(s: String?): String {
  // If s is null, throw instead of producing a value
  val name: String = s ?: throw new RuntimeException("nil")
  return name
}

def lenOrDefault(s: String?, default: Int): Int {
  // If s is null, return early from the method
  val v: String = s ?: return default
  return v.length()
}
```

Em um laço, `continue` pula um valor ausente e `break` encerra o laço:

```onion
def total(prices: List[Int?]): Int {
  var sum = 0
  foreach p in prices {
    val price = p ?: continue
    sum += price
  }
  return sum
}
```

<!-- en: 52352b7af3 -->
## Verificando null com `if`

Você pode verificar `null` com instruções `if` comuns:

```onion
val name: String? = getUserName()

if name != null {
  // Inside this block, we know name is not null
  println("Hello, " + name)
} else {
  println("Hello, guest")
}
```

<!-- en: b2942c4ee0 -->
### Condições negadas

`!(cond)` troca o ramo em que o tipo é estreitado, o que é útil para sair cedo:

```onion
def f(s: String?): String {
  if !(s != null) {
    return "nil"
  } else {
    return "n" + s.length()   // s narrowed to String here
  }
}

if !(o is String) { return "not a string" }
```

<!-- en: 6b01bf0b7b -->
### Conversão inteligente de campos anuláveis

Uma verificação de null estreita não só variáveis locais, mas também campos anuláveis imutáveis (`val`). Dentro de um bloco `if field != null { ... }`, um campo `val` do tipo `T?` é tratado como `T`, então você pode chamar métodos nele diretamente:

```onion
class Person {
  val name: String?
public:
  def this(name: String?) { this.name = name }
  def nameLength(): Int {
    if name != null {
      return name.length()   // name narrowed to String here
    } else {
      return -1
    }
  }
}

println(new Person("Alice").nameLength())  // 5
println(new Person(null).nameLength())     // -1
```

Um campo mutável (`var`) **não** é estreitado, porque o valor poderia mudar entre a verificação e o uso (E0041 se você tentar). Copie-o antes para um `val` local; variáveis locais sempre são estreitadas:

```onion
class Counter {
  var label: String?
public:
  def this(label: String?) { this.label = label }
  def show(): Int {
    val l = label            // snapshot into a local val
    if l != null {
      return l.length()      // l narrowed to String
    } else {
      return -1
    }
  }
}

println(new Counter("hi").show())   // 2
println(new Counter(null).show())   // -1
```

Uma variável **local** mutável (`var`) também é estreitada, desde que não seja reatribuída entre a verificação e o uso. Assim, um `var` atribuído uma única vez, ou reatribuído só em outro lugar, ainda é estreitado onde importa:

```onion
def firstNonEmpty(lines: List[String]): String {
  var found: String? = null
  foreach line: String in lines {
    if found == null && line.length() > 0 {
      found = line
    }
  }
  if found != null {
    return found            // found (a var) narrowed to String here
  }
  return "(none)"
}
```

Dentro do ramo verificado, o estreitamento dura até a variável ser reatribuída. Uma instrução que possa reatribuí-la (um `if` aninhado, um laço) encerra o estreitamento para o que vem depois:

```onion
var shortest: String? = null
foreach s: String in words {
  if shortest == null {
    shortest = s
  } else {
    if shortest.length() > s.length() { shortest = s }   // narrowed in the condition
    // shortest is String? again here: the `if` above may have reassigned it
  }
}
```

Isso também cobre o laço de leitura usual `while (line = next()) != null { ... }`, em que `line` está estreitada no início do corpo. Uma reatribuição *depois* do uso não desfaz o estreitamento, mas um `var` capturado por uma closure continua anulável dentro dela, já que a closure pode rodar depois que a variável mudou.

<!-- en: 8944988a39 -->
### Verificar um valor dentro de outro

Uma verificação também vale para um componente de um registro e para um campo `val`, alcançados por valores que não podem mudar:

```onion
record Address(city: String?)
record User(name: String, address: Address?)

def label(u: User): String {
  if u.address()?.city() != null {
    return u.address().city().toUpperCase()   // neither is null here
  }
  return "unknown"
}

println(label(new User("Ann", new Address("Oslo"))))   // OSLO
println(label(new User("Bob", null)))                  // unknown
```

- `x?.a() != null` indica que `x` também não é null.
- `is` funciona do mesmo jeito: depois de `if e.left() is Num`, `e.left()` é um `Num`.
- O caminho começa em uma variável local que nunca é reatribuída, em `this` ou em um `val` de nível superior.
- Um `var` no caminho, ou um método que você escreveu, encerra o caminho, já que a segunda leitura pode ser diferente. Guarde o valor em um `val` e verifique esse `val`.

<!-- en: 4078164b5b -->
### Onde uma verificação de null estreita o tipo

Uma verificação de null estreita o tipo onde quer que o fluxo de controle garanta que o valor não é null, não só no ramo `then` de um `if`. Todos estes estreitam `x`:

```onion
if x != null && x.length() > 0 { ... }   // right operand of && (x is non-null there)
val ok = x == null || x.length() == 0    // right operand of || (x is non-null when the left is false)
while x != null { x.length() }           // while body (runs only when x != null)
for var i: Int = 0; x != null; i = i + 1 { x.length() }   // for body, same reason
v match { case s if s != null => s.length() ... }        // a case body, guarded by its `if`
```

O estreitamento em `while`/`for` acompanha o fluxo, então o laço típico que avança um ponteiro funciona: um uso *antes* do avanço está estreitado, e a reatribuição desfaz isso a partir daquele ponto:

```onion
var cur: Node? = head
while cur != null {
  visit(cur.value)   // cur narrowed to Node here
  cur = cur.next     // advance; narrowing cleared past this point
}
```

Proteger com `if x == null || cond { return }` estreita `x` no caminho que continua, de modo que, depois desse retorno antecipado, `x` não é null.

<!-- en: 80f3035ead -->
## Tipo de retorno das chamadas seguras

O tipo de retorno de uma chamada segura é sempre anulável (`T?`), pois ela pode retornar `null` quando o alvo é `null`:

```onion
val s: String? = "hello"

// toUpperCase() returns String, but s?.toUpperCase() returns String?
val upper: Object? = s?.toUpperCase()
```

Tipos de retorno primitivos são empacotados (por exemplo, `Int` vira `Integer?`):

```onion
val s: String? = "hello"
val len: Object? = s?.length()  // Returns boxed Integer (5), not primitive int
```

<!-- en: b60765a699 -->
## Exemplo completo

```onion
class Main {
public:
  static def main(args: String[]): void {
    // Nullable type declaration
    val maybeString: String? = null
    println("maybeString is null: " + (maybeString == null))

    val definiteString: String? = "hello"
    println("definiteString is null: " + (definiteString == null))

    // Safe call returns nullable result
    val upper: Object? = definiteString?.toUpperCase()
    if upper != null {
      println("Upper: " + upper)
    }

    // Safe call on null returns null
    val nullResult: Object? = maybeString?.toUpperCase()
    if nullResult == null {
      println("nullResult is null as expected")
    }

    // Safe call with arguments
    val sub: Object? = definiteString?.substring(0, 3)
    if sub != null {
      println("Substring: " + sub)
    }
  }
}
```

Saída:
```
maybeString is null: true
definiteString is null: false
Upper: HELLO
nullResult is null as expected
Substring: hel
```

<!-- en: 91bed560e6 -->
## Boas práticas

1. **Prefira tipos não anuláveis** - Use `T?` só quando `null` for um valor com significado
2. **Use `?.` para encadear** - Evite verificações de null aninhadas com cadeias de chamadas seguras
3. **Forneça padrões com `?:`** - Use o operador Elvis para dar valores padrão sensatos
4. **Verifique cedo** - Valide entradas anuláveis nas fronteiras das funções

<!-- en: 8795fd3e66 -->
## Comparação com outras linguagens

| Recurso | Onion | Kotlin | Java |
|---------|-------|--------|------|
| Tipo anulável | `T?` | `T?` | `@Nullable T` |
| Chamada segura | `?.` | `?.` | N/A |
| Indexação segura | `?[i]` | N/A | N/A |
| Operador Elvis | `?:` | `?:` | N/A |
| Asserção de não null | `!!` | `!!` | N/A |

<!-- en: c277914bf8 -->
## Verificação do literal null (W0012)

Atribuir o literal `null` a um tipo não anulável gera um aviso:

```onion
val s: String = null     // W0012: declare as String? or avoid null
val ok: String? = null   // fine
```

O aviso cobre declarações, atribuições, argumentos e retornos. Transforme-o em erro com `--warn error` ou desative-o com `--Wno null-to-non-nullable`.

As APIs do Java não são verificadas, porque o compilador não sabe se elas admitem null:

- Um valor retornado por um método Java.
- Um argumento `null` para um método Java: `String::format("%s", null)` e `Http::encodeUrl(null)` não geram aviso.
- Exceto quando o parâmetro é o argumento de tipo do próprio receptor: `xs.add(null)` em uma `List[String]` gera aviso, porque foi você quem escolheu `String` ali. Quando esse argumento de tipo é um primitivo, é um erro (E0000), não um aviso: `xs.add(null)` em uma `List[Int]`, `f(null)` em um `(Int) -> T`. Um `Int` nunca é null; para guardar `null`, escreva o argumento de tipo como `Int?` (`List[Int?]`).

Um método escrito em Onion gera aviso, mesmo quando foi compilado à parte (os `tests/` de um projeto chamando `src/`, ou o jar de uma biblioteca Onion).

<!-- en: db52893ae6 -->
### Por que um aviso e não um erro

Sabe-se estaticamente que o valor escrito aqui é `null`, então desreferenciá-lo depois é um `NullPointerException` garantido, e um erro pareceria claramente melhor. É um aviso porque `null` também é um valor *legítimo* em vários lugares cobertos pela mesma verificação:

- `val anything: Object = null`, que é código JVM comum.
- Um campo ou variável local cujo tipo é uma variável de tipo sem limite `T`, em que `null` é o único valor disponível sem uma instância (veja a issue #283).

Transformar isso em erro foi tentado e rejeitado: quebrou 23 testes em 12 suítes, quase todos usos legítimos como os acima, e não NPEs latentes. Se o seu código não tem esses casos, `--warn error` dá o comportamento estrito à sua compilação sem impô-lo à interoperabilidade com Java.

Se você quer rigor só onde mais importa, não use `null` em *declarações* não anuláveis (`val s: String = null`), pois é essa forma que depois vira um NPE inesperado, e reserve-o para argumentos de APIs cuja documentação diz que o aceitam.

<!-- en: 9114c028bc -->
## `==` em tipos anuláveis é igualdade de valor segura contra null

`==` é **igualdade de valor** (equivalente a `java.util.Objects.equals`) mesmo quando um operando é estaticamente anulável. Se ambos são null, são iguais; se só um é null, são diferentes; nos demais casos, são comparados com `equals`. **Não é preciso verificar null antes:**

```onion
def compute(): String? = null

class Test {
public:
  static def main(args: String[]): void {
    val a: String? = compute()
    if a == "expected" { println("match") } else { println("no match") }
  }
}
```

Saída:
```
no match
```

O mesmo vale quando o tipo não tem `?`. Um `Map` dá `null` para uma chave ausente, e um método Java também pode dar:

```onion
val ages: Map[String, Int] = ["ann": 30]
println(ages["bob"] == 30)        // false
println(ages["bob"] != 30)        // true
```

Use `===` quando precisar de identidade de referência em vez de igualdade de valor.

<!-- en: 8ead6d8f65 -->
## Indexação segura (`?[]`) e asserção de não null (`!!`)

`xs?[i]` indexa um receptor anulável: null quando `xs` é null; caso contrário, o elemento (alargado para anulável). Funciona com arrays, `List` e mapas, e se encadeia com `?.`:

```onion
val xs: List[String]? = loadOrNull()
val first = xs?[0]
val rest = xs?[1..]       // a slice works the same way
val len = names?[0]?.length()
```

`expr!!` afirma que o valor não é null: o tipo estático perde um nível de anulabilidade, e um `NullPointerException` é lançado naquele ponto se o valor for mesmo null. Prefira `?.`, `?:` ou verificações de null; use `!!` quando você souber mais do que o sistema de tipos:

```onion
val s: String? = definitelyThere()
println(s!!.length())
```

<!-- en: 79d0d76a16 -->
## Genéricos que levam null em conta

Os parâmetros de tipo interagem com a anulabilidade do mesmo jeito que no Kotlin.

<!-- en: 0c5f5f41e0 -->
### Um `[T]` sem limite abrange tipos anuláveis

Um parâmetro de tipo declarado sem limite aceita tanto `String` quanto `String?` como argumento de tipo:

```onion
class Box[T] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def get(): T { return this.item }
}

val maybe: String? = null
val box = new Box[String?](maybe)   // OK: T := String?
val out: String? = box.get()
```

Como `T` pode ser um tipo anulável, valores do tipo `T` não podem ser desreferenciados diretamente dentro do corpo genérico (E0057):

```onion
def show(): String {
  return this.item.toString()       // E0057: item may be null
}
```

Use a chamada segura, o operador Elvis ou uma verificação de null, as mesmas ferramentas que funcionam com `T?`:

```onion
def safe(): String? { return this.item?.toString() }
def fallback(): String { return (this.item ?: "fb").toString() }
def checked(): String {
  val it = this.item
  if it != null { return it.toString() } else { return "<null>" }
}
```

<!-- en: a44d492030 -->
### `[T extends B]` mantém T não anulável

Declarar um limite restringe o parâmetro a tipos não anuláveis: argumentos de tipo anuláveis são rejeitados, e valores de `T` podem ser desreferenciados livremente no corpo:

```onion
class Sorted[T extends Comparable] {
  val item: T
public:
  def this(item: T) { this.item = item }
  def show(): String { return this.item.toString() }  // OK
}

new Sorted[String]("ok")      // OK
new Sorted[String?](maybe)    // E0000: String? does not satisfy the bound
```

Isso também vale para `[T extends Object]`: diferente de um `[T]` sem limite, ele rejeita argumentos anuláveis.

<!-- en: 7c8dbbb534 -->
### `[T extends B?]` volta a aceitar null com um limite

```onion
class Cache[T extends Comparable?] { ... }   // accepts String and String?
```

<!-- en: 9a1ed86a39 -->
### Inferência

A inferência de argumentos de tipo escolhe tipos anuláveis quando os argumentos exigem, e unifica anulabilidades misturadas:

```onion
static def first[T](a: T, b: T): T { return a }

first(maybe, "solid")   // T := String?  (String? + String merge)
```

Variáveis de tipo vindas de classes Java são parâmetros de *plataforma*: não se sabe se admitem null, então aceitam argumentos anuláveis e continuam podendo ser desreferenciadas (como os valores Java são tratados no resto da linguagem).

<!-- en: ca7fb99e77 -->
### Desempacotar um valor que pode ser null (W0015)

Desempacotar um null para `Int` lança uma exceção, então há um aviso, a menos que Onion tenha criado o valor ou a coleção de onde ele foi lido:

```onion
def f(n: Int): Int = n
val made = [1, 2]
val java = Arrays::asList(new Integer[2])   // holds two nulls

f(made[0])          // no warning
f(java[0])          // W0015: Java made the list
f(["a": 1]["b"])    // W0015: a lookup that finds nothing is null
```

Resolva com um valor padrão ou uma verificação:

```onion
f(java[0] ?: 0)
val n = java[0]
if n != null { f(n) }
```

- Sempre com aviso: uma busca que responde null para “não há nada aqui” (`map[k]`, `Map.get`, `Deque.poll()`).
- A leitura de um elemento (`xs[i]`, `List.get`, `Iterator.next`, `Map.Entry.getValue`) depende da coleção. Uma anotação não muda isso: `val l: List[Int] = Arrays::asList(..)` continua sendo uma lista criada pelo Java.
- Um parâmetro, campo ou resultado de método declarado como `List[Int]` é considerado confiável quando um elemento é lido diretamente dele. Verifique uma lista do Java antes de passá-la adiante.
- Uma verificação resolve o caso de uma variável local. Leia antes em um `val` os campos e os `var` do nível superior.
- `xs.add(null)` em uma `List[Int]` não compila. O código Java que recebe a lista ainda pode colocar um null nela, e uma leitura de `xs` não avisa sobre isso.

<!-- en: f39894bfc6 -->
### Chamadas da biblioteca que podem retornar null

Uma chamada da biblioteca padrão que responde null para “não há nada aqui” tem um tipo anulável. Usar o resultado sem verificar é E0070:

```onion
def agent(req: Server.Request): String = req.header("User-Agent") ?: "unknown"

def port(config: Object): Int = Json::getInt(config, "port") ?: 8080
```

| É null quando | Chamadas |
|---|---|
| o cabeçalho, a opção ou o caminho não existe | `header(name)` de uma requisição do servidor ou de uma resposta, `option(name)` de `Args`, `Config::get` |
| a chave não existe ou contém outro tipo | `Json::get`, `getString`, `getInt` e os demais métodos de leitura, `asObject`, `asArray` |
| o texto não pode ser analisado | `Json::parseOrNull`, `Yaml::parseOrNull`, `Toml::parseOrNull`, `Xml::parseOrNull` |
| não há mais nada para ler | `readLine()` de `Net`, `receive()` e `receiveTimeout(n)` de um canal |
| não há nenhum valor | `orNull()`, `minOrNull()`, `maxOrNull()`, `asString()` e `raw()` de um `Json::value` |

`Json::parse` tem simplesmente o tipo `Object`, embora o documento `null` seja analisado como null.

<!-- en: d073f7005b -->
## Próximos passos

- [Controle de fluxo](control-flow.md) - if, while, for, match
- [Funções](functions.md) - Definição de funções e lambdas
- [Variáveis e tipos](variables-and-types.md) - Visão geral do sistema de tipos
