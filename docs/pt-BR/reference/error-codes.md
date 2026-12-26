<!-- en: 00bf233eb5 -->
# Códigos de erro do compilador do Onion

O Onion informa erros de compilação com códigos estáveis. Esta página explica os mais comuns e sugere como corrigi-los.

<!-- en: 5524f9afb0 -->
## Erros internos

<!-- en: 3314a98f47 -->
### `I0000`: erro interno do compilador

Uma exceção inesperada escapou de uma fase do compilador. É uma falha do compilador, não do seu programa. Reduza o código a um exemplo mínimo que a reproduza e abra uma issue.

<!-- en: c0a3d9009b -->
## Erros de tipos

<!-- en: 2ad12e0615 -->
### `E0000`: tipo incompatível

Um valor de um tipo foi usado onde se esperava outro.

```onion
val x: Int = "hello"   // E0000: String where Int expected
```

Correção: converta o valor de forma explícita, por exemplo com `Integer::parseInt(s)`. Usar um valor anulável (`T?`) onde se espera `T` é [`E0070`](#e0070--nullable-value-used-without-a-null-check).

<!-- en: 1b63cbafde -->
### `E0001`: tipo de operando incompatível

Um operador foi aplicado a um tipo que não o aceita.

```onion
val b = true + 1   // E0001
```

<!-- en: b1b5297577 -->
### `E0066`: tipo genérico sem argumentos não permitido

Um tipo genérico foi usado sem argumentos de tipo. O Onion não permite tipos genéricos assim; escreva os argumentos de tipo.

```onion
val xs: List = [1]        // E0066: raw List
val ok: List[Int] = [1]   // fixed
```

<!-- en: 1776eed498 -->
### `E0067`: falta um return

Um método que devolve um valor tem um corpo de bloco que pode terminar sem devolver nada. Devolva um valor em todos os caminhos ou use um corpo de expressão.

```onion
class C {
public:
  static def f(): Int { 5 + 10 }   // E0067: value is never returned
}
```

Correções:
- Adicione um `return` explícito: `{ return 5 + 10 }`.
- Use um corpo de expressão: `def f(): Int = 5 + 10`.

<!-- en: 5dbc166ad4 -->
### `E0027`: o tipo não aceita boxing

Uma expressão do tipo `void` (o resultado de chamar um método `void`) foi usada onde um valor é necessário, por exemplo ao concatenar strings. `void` não tem forma de objeto.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a" + IO::println("b")   // E0027: IO::println returns void
    return 0
  }
}
```

Correção: não use como valor o resultado de uma chamada `void`; escreva-a como uma instrução separada.

<!-- en: 80a2a545f6 -->
### `E0028`: é necessário um destino atribuível

O lado esquerdo de uma atribuição não é algo a que se possa atribuir (uma variável local, um campo ou um elemento de array), e sim, por exemplo, o resultado de um método ou um literal.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    "a".length() = 3   // E0028: the left side isn't an assignable location
    return 0
  }
}
```

Correção: atribua a uma variável, um campo ou um elemento de array.

<!-- en: 2b86ccbae6 -->
### `E0036`: não é possível atribuir a um val

Um `val` recebeu outro valor (ou foi incrementado ou decrementado) depois da atribuição inicial. Pode ser uma variável local, ou um campo de instância escrito fora do seu construtor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: Int = 1
    x = 2   // E0036: x is a val, not a var
    return x
  }
}
```

Correção: declare-o como `var` se ele precisa mudar, ou atribua o campo `val` uma única vez, dentro do construtor.

<!-- en: a9e08f9a7c -->
### `E0030`: o tipo não é genérico

Argumentos de tipo foram passados a um tipo que não os aceita.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String[Int] = null   // E0030: String takes no type arguments
    return 0
  }
}
```

Correção: remova os argumentos de tipo (`String`, não `String[Int]`).

<!-- en: 7506e97078 -->
### `E0031`: número incorreto de argumentos de tipo

Um tipo genérico foi aplicado com um número incorreto de argumentos de tipo.

```onion
class Box[T] { public: def this {} }
class Test {
public:
  static def main(args: String[]): Int {
    val b = new Box[String, String]()   // E0031: Box takes 1, not 2
    return 0
  }
}
```

O erro também aparece quando está dentro de uma anotação de tipo anulável, por exemplo `val b: Box[String, String]? = null`.

<!-- en: 8e26e72290 -->
### `E0032`: o argumento de tipo deve ser um tipo de referência

`void` não pode ser um argumento de tipo. A sintaxe atual não permite escrevê-lo: `new Box[void]()` e `type T = void` são erros de sintaxe, então você não deve ver este código.

<!-- en: ca4fbcf9fb -->
### `E0033`: o método não é genérico

Argumentos de tipo foram passados na chamada de um método que não os aceita.

```onion
class Test {
public:
  static def main(args: String[]): Int { return "abc".length[String]() }   // E0033
}
```

Correção: remova os argumentos de tipo da chamada (`"abc".length()`).

<!-- en: 6e26d4585f -->
### `E0034`: número incorreto de argumentos de tipo em um método

A chamada de um método genérico passou um número incorreto de argumentos de tipo explícitos.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val l = java.util.Collections::emptyList[String, String]()   // E0034: expects 1, not 2
    return 0
  }
}
```

<!-- en: 7073727327 -->
### `E0035`: conflito de assinaturas da JVM após o apagamento

Duas sobrecargas têm parâmetros de tipos diferentes no Onion, mas iguais na JVM. Os genéricos são apagados, então lá `List[String]` e `List[Integer]` são o mesmo tipo.

```onion
class C {
public:
  def this {}
  def f(x: java.util.List[String]): Int = 1
  def f(x: java.util.List[Integer]): Int = 2   // E0035: both erase to f(List)I
}
```

Correção: dê a uma das sobrecargas outro número de parâmetros ou outra classe, ou junte as duas em um só método.

<!-- en: 9e66fdcb0d -->
## Erros de resolução

<!-- en: 0631ffd10c -->
### `E0002`: variável não encontrada

Foi usada uma variável local que não existe no escopo. O compilador sugere nomes parecidos quando possível.

```onion
val userName = "ok"
println(usrName)   // E0002, suggests userName
```

<!-- en: 515520e2e5 -->
### `E0003`: classe não encontrada

Não foi possível resolver o nome de um tipo. Confira a grafia e as importações.

```onion
val xs = new ArrayLst[String]()   // E0003, suggests ArrayList
```

Um bloco `extension` declara seus parâmetros de tipo depois da palavra-chave. Um argumento de tipo que não é declarado ali é resolvido como uma referência comum a um tipo:

```onion
extension List[T] {               // E0003: T is not declared
  def second: T = this[1]
}

extension[T] List[T] {            // OK
  def second: T = this[1]
}
```

A mensagem traz uma dica com as duas formas: `extension[T] List[T] { ... }` para qualquer `List`, e `extension List[Int] { ... }` para uma instanciação concreta.

<!-- en: 5a05a09e39 -->
### `E0004`: campo não encontrado

O tipo não tem nenhum campo com esse nome. Confira a grafia e a visibilidade do campo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val s = "a".noSuchField   // E0004
    return 0
  }
}
```

<!-- en: 913dd27f9e -->
### `E0005`: método não encontrado

Nenhum método corresponde à chamada. Se o nome existe com outros tipos de argumentos, a mensagem lista as assinaturas disponíveis. Se há um método acessível com nome parecido, a mensagem o sugere.

Quando só pode se tratar de uma assinatura, uma dica diz qual argumento tem o tipo errado, qual está faltando ou que há argumentos demais. `E0021` faz o mesmo para um construtor.

<!-- en: 08969cb260 -->
### `E0006`: método ambíguo

Duas sobrecargas servem igualmente para a chamada e nenhuma é mais específica. Costuma acontecer quando o tipo estático de um argumento (como `null` ou um supertipo comum) cabe em vários tipos de parâmetro sem relação entre si.

```onion
class A {}
class B {}
class Test {
public:
  static def foo(x: A): Int = 1
  static def foo(x: B): Int = 2
  static def main(args: String[]): Int {
    foo(null)   // E0006: applicable to both foo(A) and foo(B)
    return 0
  }
}
```

Correção: converta o argumento para escolher a sobrecarga (`foo(null as A)`), ou renomeie ou junte uma delas para que reste uma só candidata.

<!-- en: f878bac269 -->
### `E0011`: variável global duplicada

Duas declarações `var`/`val` de nível superior têm o mesmo nome, com ou sem um modificador como `static`.

```onion
static var x: Int = 1
static var x: Int = 2   // E0011: x already defined
```

<!-- en: a54b867d99 -->
### `E0012`: função duplicada

Duas funções `def` de nível superior têm o mesmo nome e os mesmos tipos de parâmetros. A sobrecarga com tipos diferentes é permitida.

```onion
def foo(x: Int): Int { return x }
def foo(x: Int): Int { return x + 1 }   // E0012: foo(Int) already defined

def bar(x: Int): Int { return x }
def bar(x: String): String { return x }   // fine: different parameter types
```

<!-- en: bd86b73700 -->
### `E0013`: método não acessível

Um método, construtor ou método estático `private` (ou com visibilidade insuficiente) é chamado de fora da classe que pode vê-lo.

```onion
class C {
private:
  static def s(): Int = 1
}
def main(args: String[]): void { IO::println(C::s()) }   // E0013
```

Um método `internal` só pode ser chamado no seu módulo, e um método Java sem modificador de acesso, só a partir do módulo que tem o nome do seu pacote. De qualquer outro lugar, os dois são E0013.

<!-- en: 63f2415443 -->
### `E0014`: campo não acessível

Um campo não público é lido ou escrito de fora da classe que o declara.

```onion
class Plain {
  var value: String
public:
  def this(v: String) { value = v }
}
val p = new Plain("orig")
p.value = "changed"   // E0014: value is not public
```

<!-- en: 2aab41ba18 -->
### `E0015`: classe não acessível

Um membro é acessado em um valor cujo tipo estático é uma classe `internal` de outro módulo. Uma classe `internal` só é visível no módulo que a declara (o prefixo com pontos antes do nome da classe).

```onion
module pkg.a
internal class Hidden {
public:
  var n: Int
  def this { n = 1 }
}
```

```onion
module pkg.b
import { pkg.a.Hidden }
class UseIt {
public:
  static def main(args: String[]): Int {
    val h: Hidden = null
    return h.n   // E0015: Hidden is internal to pkg.a
  }
}
```

Escrever o nome de uma classe assim também é E0015 (`new Hidden()`, `val h: Hidden`), assim como escrever, em outro pacote, o nome de uma classe Java que não é pública.

O mesmo código aponta um tipo aninhado de uma seção `private:` que é nomeado fora do tipo mais externo que o contém:

```onion
class Outer {
private:
  record Secret(n: Int)
}
val s = new Outer.Secret(1)   // E0015: Secret is private to Outer
```

<!-- en: eee40cc424 -->
### `E0016`: herança cíclica

A cadeia de supertipos (`extends`/`conforms`) de uma classe ou interface volta a ela mesma, diretamente ou por meio de outro tipo.

```onion
class A extends B {
}
class B extends A {   // E0016: A -> B -> A cyclicity
}
```

Correção: quebre o ciclo; uma das duas não deve estender a outra.

<!-- en: ac45a89506 -->
### `E0018`: herança inválida

Uma classe ou interface usa em `extends`/`conforms` um supertipo que não pode usar: ele é `final`, há uma classe no lugar de uma interface (ou o contrário), ou ele é `sealed` e foi compilado em outro lugar. Uma lambda também não pode implementar uma interface sealed.

```onion
class A extends java.lang.String { public: def this {} }   // E0018: String is final
```

Correção: estenda uma classe que não seja `final`, e use `conforms` só com interfaces e `extends` só com uma classe.

<!-- en: c3265b83e1 -->
### `E0019`: chamada de método inválida

Um método `static` foi chamado por meio de uma instância (`obj.m(...)` ou `obj?.m(...)`), e não da classe.

```onion
class A {
public:
  def this {}
  static def s(): Int = 1
}
class Test {
public:
  static def main(args: String[]): Int { return new A().s() }   // E0019
}
```

Correção: chame-o pela classe, `A::s()`.

<!-- en: d20cdcdd83 -->
### `E0071`: chamada estática em uma instância

Foi escrito `s::m()`, mas `s` é uma variável local, não um tipo. É o costume de Java e Kotlin de usar `::` em uma instância. Em vez de um simples "tipo não encontrado", o compilador indica a correção.

```onion
class Test {
public:
  static def main(args: String[]): void {
    val s: String = "hi"
    IO::println(s::length())   // E0071: s is a variable, not a type
  }
}
```

Correção: use `.` para chamar em uma instância (`s.length()`); `::` é só para os membros estáticos de um tipo. Um tipo real com o mesmo nome de uma variável local continua sendo resolvido corretamente: o erro só aparece quando `::` é aplicado a uma variável.

<!-- en: d28529afef -->
### `E0091`: classe usada como valor

O nome de uma classe foi usado onde se espera um valor, normalmente antes de um `.`. É o contrário de `E0071`.

```onion
static def main(args: String[]): void {
  IO::println(System.currentTimeMillis())   // E0091: System is a class, not a variable
}
```

Correção: use `::` para um membro estático (`System::currentTimeMillis()`). O `.` é para os membros de uma instância.

<!-- en: 910411e56c -->
### `E0092`: não é possível instanciar um tipo primitivo

`new` foi aplicado a um tipo primitivo (`Int`, `Long`, `Double`, `Boolean`, `Byte`, `Short`, `Char`, `Float`).

```onion
static def main(args: String[]): void {
  val d = new Double(1.5)   // E0092: Double is primitive, not a class
}
```

Correção: escreva o literal (`val d = 1.5`). O boxing é automático onde um objeto é necessário. As classes wrapper são `JByte`, `JShort`, `JCharacter`, `JInteger`, `JLong`, `JFloat`, `JDouble` e `JBoolean`.

<!-- en: e2c59631e7 -->
### `E0020`: não é possível devolver um valor

Há um `return;` sem valor em um método cujo tipo de retorno não é `void`, ou um `return` com uma expressão `void` onde se esperava um valor.

```onion
class Test {
public:
  static def f(): Int { return }   // E0020: f must return an Int
  static def main(args: String[]): Int { return 0 }
}
```

Correção: devolva um valor do tipo declarado (`return 0`), ou mude o tipo de retorno do método para `void`.

<!-- en: 945c18c891 -->
### `E0021`: construtor não encontrado

Nenhum construtor corresponde aos argumentos. O compilador lista os construtores disponíveis.

<!-- en: 8cd040d089 -->
### `E0022`: construtor ambíguo

Dois construtores servem igualmente para uma chamada `new`. Costuma acontecer quando o tipo estático de um argumento (como `null`) cabe em vários tipos de parâmetro sem relação entre si.

```onion
class C {
public:
  def this(a: String) {}
  def this(b: StringBuilder) {}
}
class Test {
public:
  static def main(args: String[]): Int { val c = new C(null); return 0 }   // E0022
}
```

Correção: converta o argumento para escolher a sobrecarga (`new C(null as String)`), ou altere ou junte um dos construtores para que reste um só candidato.

<!-- en: a77751308b -->
### `E0023`: é necessária uma interface

Um tipo que não é uma interface (por exemplo, uma classe) foi usado onde é preciso uma: o tipo de um campo delegado com `forward`, ou o tipo de destino de uma closure `{ ... }`.

```onion
class A {
  forward val x: String   // E0023: String is a class, not an interface
public:
  def this { x = "a" }
}
```

Correção: declare o campo ou o destino com um tipo de interface, ou remova `forward` se não precisar da delegação.

<!-- en: 6e193d5afd -->
### `E0037`: método abstrato não implementado

Uma classe não implementa um método abstrato de uma interface indicada em `conforms` (ou de uma classe abstrata indicada em `extends`), e ela mesma não é declarada `abstract`.

```onion
interface I { def m(): Int }
class A conforms I {   // E0037: A must implement m() or be declared abstract
public:
  def this {}
}
```

Correção: implemente os métodos que faltam, ou declare a classe `abstract`.

<!-- en: 17173b592d -->
### `E0038`: não é possível instanciar uma classe abstrata

Uma expressão `new` usa uma classe declarada `abstract`, tenha ela métodos abstratos próprios ou não.

```onion
abstract class Shape {
public:
  abstract def area(): Int
}
class Test {
public:
  static def main(args: String[]): Int {
    val s: Shape = new Shape();   // E0038: Shape is abstract
    return 0
  }
}
```

Correção: instancie uma subclasse concreta.

<!-- en: 6ffe46f5a9 -->
### `E0039`: não é possível sobrescrever um método final

Um método marcado com `override` tenta sobrescrever um que a superclasse declarou `final`.

```onion
class A {
public:
  def this {}
  final def m(): Int = 1
}
class B extends A {
public:
  def this {}
  override def m(): Int = 2   // E0039: A.m is final
}
```

Correção: remova `override`, ou remova `final` do método da superclasse se a intenção era mesmo sobrescrevê-lo.

<!-- en: 2cc5877bd4 -->
### `E0068`: não há nada para sobrescrever

Um método marcado com `override` não sobrescreve nada: nenhuma classe base ou interface declara um método com esse nome (e essa assinatura).

```onion
class Base {
public:
  def helper(): Int { return 1; }
}
class Sub extends Base {
public:
  override def notInBase(): Int { return 2; }   // E0068: no such method on Base
}
```

Correção: ajuste o nome ou a assinatura para corresponder ao método original, ou remova `override` se o método é novo.

<!-- en: 739ae71fad -->
### `E0072`: método abstrato com corpo

Um método declarado `abstract` também tem corpo. As duas coisas se contradizem, então o compilador o rejeita em vez de descartar o corpo em silêncio.

```onion
abstract class B {
public:
  abstract def foo(): Int { return 99 }   // E0072: abstract method cannot have a body
}
```

Correção: remova `abstract` para manter o corpo (um método concreto), ou remova o corpo para mantê-lo abstrato. Os métodos padrão de uma interface (com corpo e sem a palavra `abstract`) não são afetados.

<!-- en: 125af1186a -->
### `E0040`: não é possível chamar um método em um tipo primitivo

O alvo da chamada tem o tipo `void`. Costuma acontecer ao encadear uma chamada no resultado de outra que não devolve nada.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    IO::println("a").toString()   // E0040: println returns void
    return 0
  }
}
```

Correção: separe as duas chamadas em instruções distintas.

<!-- en: 100a2c6d31 -->
### `E0041`: alvo de chamada inválido

Uma chamada de método (ou uma indexação `[...]`) usa uma expressão cujo tipo não serve como receptor: por exemplo, um valor anulável (`T?`) não desembrulhado, ou um curinga sem um limite superior concreto.

```onion
class Box {
public:
  def this {}
}
class Test {
public:
  static def main(args: String[]): Int {
    val b: Box? = null;
    val v = b[0];   // E0041: Box? is not a valid method call target
    return 0
  }
}
```

Correção: descarte antes o `null` (`if b != null { ... }`, `b ?: default`, ou `b?.method()`/`b?[...]`) para que o receptor tenha um tipo definido e não nulo.

<!-- en: 87d02d73c4 -->
### `E0061`: tipo de componente não aceito por `from re"..."` ou uma cláusula `shape`

Uma cláusula que lê texto e cria um registro encontrou um componente de um tipo que não consegue ler.

```onion
record Inner(x: Int)
record R(a: String, b: Inner) from re"(\S+) (\S+)"   // E0061: Inner is not a supported component type
```

| Cláusula | Tipos de componente que ela lê |
|---|---|
| `from re"..."`, `shape name = re"..."`, `shape name = config` | `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`; um enum; um valor de `java.time`; `BigDecimal`, `BigInteger`, `UUID`, `URI`; e `T?` de qualquer um |
| `shape name = json`, `yaml`, `toml` | os mesmos; um registro com um shape próprio deste tipo; `List[T]` e `Map[String, T]` de todos eles; e `T?` de qualquer um |

Um componente `T?` ausente é `null`. Isto é E0061 em qualquer cláusula: um `Map` com outras chaves, um array, `List[List[S]]`, `List[S?]` e um registro sem shape:

```onion
record Inner(x: Int)                                   // no json shape
record R(a: String, b: Inner) { shape doc = json }     // E0061: shape doc = json cannot read Inner
```

Todos os shapes de um registro leem os mesmos componentes. Por isso, um registro com um `List[String]` não pode ter também um shape de expressão regular. A mensagem indica a cláusula que falhou.

Correção: use um tipo da tabela, ou dê ao registro aninhado o seu próprio `shape doc = json`.

<!-- en: 060bb28f85 -->
### `E0062`: tipo de componente não aceito por `derive!`

`derive!(Json)` e `derive!(Yaml)` leem e escrevem componentes que são um único valor: `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, um enum, um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` de qualquer um deles.

```onion
record Inner(z: Int)
record Bad(a: String, b: Inner) derive!(Json)   // E0062: Inner cannot be serialized
```

Um componente `T?` lê uma chave ausente ou um `null` como `null`, e escreve `null` de volta. Um valor do tipo errado continua fazendo falhar o registro inteiro:

```onion
record Person(name: String, nickname: String?) derive!(Json)
Person::fromJson("{\"name\": \"Ko\"}")                 // ok: nickname() is null
Person::fromJson("{\"name\": \"Ko\", \"nickname\": 5}") // null: nickname present as a number
```

Correção: use um tipo da lista acima. Para listas e registros aninhados, use `shape doc = json` no lugar de `derive!`.

<!-- en: 9f1941d6d1 -->
### `E0063`: marcador de `derive!` desconhecido

`derive!(...)` cita um formato que o compilador não implementa. Os marcadores aceitos são `Json` e `Yaml`, sozinhos ou juntos: `derive!(Json, Yaml)`.

```onion
record U(a: String) derive!(Bogus)   // E0063: unknown derive! marker Bogus
```

Correção: use `derive!(Json)`, `derive!(Yaml)` ou `derive!(Json, Yaml)`, ou remova a cláusula.

<!-- en: 473176fc53 -->
### `E0086`: componente de registro duplicado

Dois componentes de um registro têm o mesmo nome.

```onion
record R(a: Int, a: Int)   // E0086: duplicated record component a in R
```

Correção: renomeie um deles.

<!-- en: 2378ff4fa3 -->
### `E0073`: um Map não pode ser percorrido diretamente

`foreach` percorre um array ou algo com um `iterator()`; um `Map` não é nenhum dos dois.

```onion
val m = ["a": 1]
foreach k: String in m { println(k) }   // E0073
```

Percorra as entradas com a forma que desestrutura, ou escolha uma visão:

```onion
foreach (k, v) in m { println(k + "=" + v) }
foreach k: String in m.keySet() { println(k) }
```

<!-- en: 530349b5f7 -->
### `E0076`: formato de shape desconhecido

Uma cláusula `shape name = <format>` cita um formato de documento que o compilador não conhece. Adivinhar daria um shape que não lê nada sem avisar, então é um erro que lista os formatos aceitos.

```onion
record Pt(x: Int, y: Int) {
  shape doc = xml      // E0076: supported formats are json, yaml, toml, config
}
```

Para um padrão em linha, escreva `shape name = re"..."`.

<!-- en: bd1e29e83a -->
## Erros de capacidades

Uma declaração `tool` traça um limite com uma cláusula `requires { ... }`. O compilador infere os efeitos do corpo inteiro (também através de funções comuns) e os compara com a declaração.

<!-- en: 506f57cf61 -->
### `E0077`: a tool realiza um efeito não declarado

O corpo realiza um efeito que a cláusula `requires` não cobre. A mensagem cita o efeito que falta, a função chamada e o local da chamada.

```onion
tool sneaky(src: String, dst: String): void
  requires { read(src) }
{
  Files::writeText(dst, Files::readText(src))   // E0077: performs `write` (writeText)
}
```

Se o efeito é realizado por uma função mais interna do programa, a mensagem mostra as chamadas que levam até ele, por exemplo `calling app.Report.save -> onion.Files::writeText`.

Correção: adicione a capacidade que falta: `requires { read(src), write(dst) }`.

<!-- en: 426bd26ef8 -->
### `E0078`: capacidade declarada que o corpo não pode usar

Uma capacidade de `requires` não é usada: nada no corpo precisa dela. Um limite honesto lista só o que acontece de verdade.

```onion
tool overclaim(src: String): String
  requires { read(src), net }   // E0078: `net` is unused
{
  return Files::readText(src)
}
```

Correção: remova a capacidade não usada.

<!-- en: 124a0adf71 -->
### `E0079`: capacidade inválida

Uma entrada de `requires` não é uma capacidade válida: o nome do efeito não existe, foi dado um parâmetro a um efeito que não o aceita, ou o argumento não cita um parâmetro da tool.

```onion
tool t(): Int requires { teleport } { return 0 }
  // E0079: `teleport` is not an effect

tool t2(x: String): Int requires { console(x) } { IO::println(x); return 0 }
  // E0079: `console` does not take a parameter argument

tool t3(src: String): String requires { read(nope) } { return Files::readText(src) }
  // E0079: `nope` does not name a parameter
```

Os efeitos são `read write net exec env clock rand console unknown`; só `read`, `write`, `net` e `exec` aceitam um parâmetro.

<!-- en: 9d132cf860 -->
## Erros de segurança contra null

<!-- en: 9cbdf1d028 -->
### `E0057`: o parâmetro de tipo pode ser null

Um parâmetro de tipo `[T]` sem limite pode ser instanciado com um tipo anulável. Por isso, não é possível acessar diretamente seus membros sem uma verificação de null ou um limite não nulo.

```onion
class Box[T] {
public:
  def size(x: T): Int = x.toString().length()   // E0057
}
```

Correções:
- Use `?.` / `?:` / `if x != null`.
- Declare um limite não nulo: `class Box[T extends Object]`.

<!-- en: 8124d25ebf -->
### `E0070`: valor anulável usado sem verificar null

Um valor de tipo anulável (`T?`) foi usado onde `null` não é permitido, sem ser verificado antes.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String? = "abc"
    return x.length   // E0070: x may be null
  }
}
```

Corrija de uma destas formas:

- `?.` ou `?[` para acessar com segurança
- `?:` para dar um valor padrão
- `!!` para afirmar que não é null
- uma verificação antes: `if x != null { ... }`

O código cobre estes usos de um valor anulável:

| Uso | Exemplo |
|---|---|
| acesso a um membro, indexação | `x.length`, `b[i]`, `b[i] = v` |
| um operando | `n + 1`, `-n`, `n++`, `n += 1` |
| uma condição ou uma guarda de `match` | `if flag { }` com um `Boolean?` |
| a coleção de um `foreach`, o limite de um intervalo, o tamanho de um array | `foreach x in xs { }`, `1..n`, `new Int[n]` |
| desestruturação | `val (a, b) = p` |
| o valor de um `match`, a menos que um padrão aceite tudo | `s match { case "a" => 1 }` |
| `throw`, ou um recurso de `try` | `throw e`, `try (val r = res) { }` |
| atribuir, inicializar ou devolver onde o tipo não é anulável | `val s: String = name` |

`catch e: E?` também é E0070. Uma exceção capturada nunca é null, então remova o `?`.

**Um `var` de nível superior:** a verificação de null não basta se uma função ou uma lambda também atribui a variável. Ela poderia voltar a ser `null` depois da verificação:

```onion
var s: String? = "hi"
def clear(): void { s = null }
if s != null {
  IO::println(s.length)   // E0070
}
```

Copie-a antes para um `val` (`val t = s`) e verifique `t`.

<!-- en: 3efb4700d6 -->
### `E0081`: um parâmetro da tool não pode ser lido da linha de comando

A linha de comando de uma `tool` vem dos seus parâmetros, então cada um precisa poder ser lido de um argumento.

```onion
record P(x: Int)

tool takeRec(p: P): Int requires { console } { IO::println("" + p.x()); return 0 }
// E0081: parameter `p` has type P, which cannot be read from an argument.
//        Supported: String, Int, Long, Double, Float, Boolean, Short, Byte,
//        an enum of the same module, or a List of these.
```

Um `String[]` também é E0081: escreva `List[String]`. Uma lista sem valor padrão recebe todos os argumentos restantes, então precisa ser o último parâmetro obrigatório. Com valor padrão, é uma opção que pode ser repetida:

```onion
tool greet(names: List[String], titles: List[String] = []) requires { console } {
  foreach n in names { println("Hello, " + (titles + [n]).join(" ")) }
}
// $ onion greet.on ann bob --titles Dr.
```

<!-- en: 0fed4b0d9c -->
### `E0082`: nome de tool duplicado

Duas `tool` têm o mesmo nome. Sobrecarregar funções é permitido, mas a linha de comando escolhe uma tool **só pelo nome**. A segunda nunca poderia ser chamada, e `--contract` mostraria duas com o mesmo nome sem como distingui-las.

```onion
tool same(a: Int): Int requires { console } { IO::println("A"); return 0 }
tool same(b: String): Int requires { console } { IO::println("B"); return 0 }
// E0082: duplicate tool name `same`.
```

<!-- en: f0f707e8c3 -->
### `E0093`: dois parâmetros respondem à mesma opção

Um parâmetro com opção de um `def main` com CLI automática ou de uma `tool` é aceito com o seu próprio nome e em kebab-case (`makeSample` responde a `--makeSample` e a `--make-sample`). Se dois parâmetros compartilham uma forma, um deles nunca poderia ser definido, então o segundo é apontado na compilação.

```onion
def main(parseURL: Int = 1, parseUrl: Int = 2): void { IO::println(parseURL + parseUrl) }
// E0093: parameters `parseURL` and `parseUrl` of `main` would both answer to the
//        command-line flag `--parse-url`.
```

Renomeie um deles. Parâmetros posicionais (os que não têm valor padrão) não têm opção e não são verificados.

<!-- en: e855469fd9 -->
### `E0094`: a CLI automática não consegue ler o tipo de um parâmetro de `main`

O tipo de um parâmetro do `main` de nível superior não é um escalar aceito (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`), nem um enum do mesmo módulo, nem uma `List` deles. Um `String[]` é aceito como último parâmetro.

```onion
def main(name: String, count: Int = 3, opts: Map[String, String] = [:]): Int {
  return 0
}
// E0094: `main` cannot derive a command line: parameter `opts` has type
//        Map[String,String], which cannot be read from an argument.
```

Use um escalar, ou uma `List[String]` para recolher os argumentos finais (por exemplo, `def main(cmd: String, files: List[String])`).

Um parâmetro varargs (`files: String...`) também é E0094: escreva `files: String[]`. Uma `tool` aponta o mesmo erro como `E0081`.

<!-- en: bc27e069e1 -->
### `E0095` — O parâmetro `String[]` ou `List` de `main` está no lugar errado

Um `String[]` ou uma `List` sem valor padrão recebe todos os argumentos restantes. Aqui outro parâmetro ainda precisa de um, ou há um `String[]` ao lado de uma opção.

```onion
def main(args: String[], flag: Boolean = false): void {
  IO::println("BODY RAN")
}
// E0095: `main` has a String[] or List parameter, `args`, that is not in a
//        supported position.
```

| Parâmetro | Onde pode ficar |
|---|---|
| `args: String[]` | sozinho, ou por último depois dos parâmetros obrigatórios |
| `files: List[String]` | o último dos parâmetros obrigatórios; pode haver opções ao lado |
| `tags: List[String] = []` | em qualquer lugar: é uma opção que pode ser repetida |

O exemplo compila com `args: List[String]`.

<!-- en: b00b3a1a24 -->
## Erros de try/catch

<!-- en: d68ad4965a -->
### `E0083`: cláusula catch inalcançável

Uma cláusula `catch` posterior captura o mesmo tipo de uma anterior, ou um subtipo dele, e nunca executa: a anterior o trata primeiro.

```onion
try {
  risky()
} catch e: RuntimeException {
  handle(e)
} catch e: IllegalArgumentException {
  // E0083: IllegalArgumentException is a RuntimeException, already caught above
}
```

Ponha antes o tipo mais específico, ou remova a cláusula inalcançável. As alternativas de uma mesma cláusula múltipla (`catch e: A | B`) não são comparadas entre si.

<!-- en: d1efabd4d9 -->
## Erros de métodos de extensão

<!-- en: 33b32a0268 -->
### `E0084`: método de extensão duplicado

Um bloco `extension` tem dois métodos com o mesmo nome e os mesmos tipos de parâmetros.

```onion
extension Double {
  def pct(): String = "" + this
  def pct(): String = "" + this   // E0084: duplicated extension method pct() on Double
}
```

Correção: remova ou renomeie um. Métodos com tipos de parâmetros diferentes são sobrecargas comuns.

<!-- en: bfa6cf332b -->
### `E0102`: bloco `extension` duplicado para o mesmo tipo receptor

Um arquivo tem dois blocos `extension` para exatamente o mesmo tipo receptor.

```onion
extension List[Int] { def foo(): Int = 1 }
extension List[Int] { def bar(): Int = 2 }   // E0102: an extension block for List[int] is already defined
```

Correção: ponha os métodos em um só bloco. `extension List[Int]` e `extension List[String]` são tipos diferentes e podem conviver.

<!-- en: e5ecf3c965 -->
### `E0103`: `foreach (a, b)` sobre elementos que não podem ser decompostos

`foreach (a, b) in xs` percorre as entradas de um `Map` (ou de qualquer classe com o seu próprio `entrySet()`). Com qualquer outra coisa, decompõe cada elemento, como `val (a, b) = p`: um registro, um `Map.Entry`, um `List` ou um array. Elementos de outro tipo dão este erro.

```onion
record P(x: Int, y: Int)
foreach (x, y) in [new P(1, 2), new P(3, 4)] { println(x + y) }   // 3, 7
foreach (a, b) in [1, 2, 3] { println(a) }                        // E0103: List[Int]
```

Correção: dê um nome ao elemento inteiro.

```onion
foreach a in [1, 2, 3] { println(a) }
```

<!-- en: 4ded780655 -->
### `E0104`: a sobrescrita muda um tipo de retorno primitivo

Um método, ou o método de acesso de um componente de registro, sobrescreve um método herdado com outro tipo de retorno, e um dos dois tipos é primitivo. Na JVM isso não é uma sobrescrita, então uma chamada pelo supertipo executaria o método herdado.

```onion
interface Shape { def area(): JInteger }
record Circle(area: Int) conforms Shape   // E0104: area(): Int cannot override Shape.area(): JInteger
```

Correção: use o tipo herdado (`area: JInteger`), ou renomeie o componente ou o método.

<!-- en: 1c11eaf1bd -->
### `E0105`: uma cláusula de contrato com os contratos desligados

O programa tem uma cláusula `requires`, `ensures`, `invariant` ou `history` e foi compilado com `--contracts off`. Um contrato ignorado em silêncio enganaria, por isso é um erro.

```onion
class Counter {
  var n: Int
public:
  def get(): Int ensures result == n { return n }   // E0105: contracts are off
}
```

Correção: compile com `--contracts check` (o padrão), ou remova a cláusula.

<!-- en: fd5bfdefd8 -->
### `E0106`: um contrato que não é puro

Uma expressão de contrato chama algo que faz E/S, escreve na memória ou que a análise de efeitos não consegue garantir. Um contrato diz o que vale; ele não pode mudar nada. Um método do programa pode ser chamado se for puro.

```onion
import { java.util.* }
class A {
public:
  def f(xs: List[Int]): Int requires xs.add(1) { return 0 }   // E0106: List.add writes to memory
}
```

Correção: chame um método puro (`xs.size`, `xs.get(0)`), ou tire esse trabalho do contrato.

<!-- en: b0cd559f54 -->
### `E0107`: `old(...)` fora do lugar

`old(e)` é o valor de `e` na entrada de um método. Ele só significa isso em um `ensures` ou um `history`. Em um `requires` ou um `invariant` não há um estado anterior para consultar.

```onion
class A {
  var n: Int
public:
  def f(): void requires old(n) > 0 { }   // E0107
}
```

Correção: use o valor diretamente em um `requires`, ou leve a condição para um `ensures`.

Dentro de uma lambda, `old(...)` é E0107 mesmo em um `ensures` ou um `history`: o valor de entrada fica no quadro do método, e uma lambda não consegue lê-lo (ela pode capturar `result` e os parâmetros, mas não `old(...)`). Passe o valor como argumento:

```onion
def f(): void ensures ((o: Int) -> n >= o).call(old(n)) { n = n + 1 }
```

<!-- en: 88145b496c -->
### `E0108`: um `history` que não é uma pré-ordem

Um `history` relaciona dois estados de um objeto. Ele precisa ser reflexivo (`h(a, a)` vale) e transitivo, para que verificar cada chamada separadamente verifique toda a vida do objeto. `n == old(n) + 1` não é nenhum dos dois; `n > old(n)` não é reflexivo.

```onion
class A {
  var n: Int
  history n == old(n) + 1   // E0108
  history n >= old(n)       // ok
}
```

Correção: use `x >= old(x)`, `x <= old(x)` ou `x == old(x)`.

<!-- en: 4d6f2af2be -->
### `E0109`: uma escrita que pode quebrar um `history`

`history n >= old(n)` diz que `n` nunca diminui. Um método que reduz `n` pode quebrá-lo. Um método que atribui a `n` uma constante enquanto outro o aumenta também pode.

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def inc(): void requires n < 2147483647 { n = n + 1 }
}
class ResettableCounter extends Counter {
public:
  def reset(): void { n = 0 }   // E0109: inc raises n, so n can be above 0
}
```

Correção: remova a escrita, ou enfraqueça o history.

- Uma escrita dentro de uma lambda também conta.
- Um history de uma subclasse também obriga os métodos que ela herda. Sobrescreva esse método, ou declare o history na superclasse.
- Quando o compilador não sabe se uma escrita respeita o history, ele dá o aviso `W0024`.
- Uma escrita por meio de outro objeto (`o.n = 0`) é `E0110`.

<!-- en: cc05e7944c -->
### `E0110`: um `invariant` ou `history` sobre um objeto mutável, ou seu campo escrito por meio de outro objeto

Uma cláusula só pode citar campos de tipo primitivo, `String`, enum ou registro. Um `List` ou outro objeto pode mudar sem que esta classe saiba.

```onion
class A {
  var items: java.util.List
  invariant items != null   // E0110
}
```

Correção: cite um campo de um desses tipos, ou chame um método puro que leia o objeto.

Um campo citado por uma cláusula só pode ser escrito por meio de `this` (`n` ou `this.n`):

```onion
class Counter {
protected:
  var n: Int
  history n >= old(n)
public:
  def this { n = 0 }
  def copyFrom(o: Counter): void { o.n = n }                      // E0110
  static def at(k: Int): Counter { val c = new Counter(); c.n = k; return c }   // E0110
}
```

Correção: chame um método do outro objeto, ou defina o valor em um construtor (`def this(k: Int) { n = k }`).

<!-- en: a6a2b36498 -->
### `E0111`: um `invariant` ou `history` em uma classe com uma superclasse Java

Uma superclasse Java pode ter métodos que mudam o estado, e o compilador não consegue prová-los nem vigiá-los. Estenda só `Object` ou uma classe Onion.

```onion
class A extends java.util.ArrayList[String] {
  invariant size >= 0   // E0111
}
```

<!-- en: 0df14b9433 -->
### `E0112`: um history que quebra quando o código é executado

O solucionador encontrou um estado em que um método quebra um `history`, e executar o código compilado a partir desse estado confirma isso. `n = n + 1` com `history n >= old(n)` falha em `n = 2147483647`, onde `n + 1` vira um número negativo.

Correção: adicione um `invariant` ou um `requires` que exclua esse estado, ou enfraqueça o history. Um contraexemplo que não falha na execução continua sendo o aviso `W0021`.

<!-- en: f355a3fad5 -->
### `E0113`: um predicado fechado que é falso

A compilação executa todo `static def` ou `def` de nível superior que devolve `Boolean` e declara `ensures result`. Ele deve devolver `true`. Se tem parâmetros, deve devolvê-lo para cada valor de amostra.

```onion
def sums(): Boolean
  ensures result
  = 1 + 1 == 3   // E0113: false when the build runs it
```

Correção: corrija a expressão, ou o código que ela verifica.

A compilação não executa um predicado que imprime, faz E/S, chama algo de efeitos desconhecidos ou leva mais de 10 segundos. Em vez disso, dá o aviso `W0023`, que indica onde está o efeito. Conta tudo o que a execução pode alcançar: sobrescritas, inicializadores estáticos e métodos como `toString` que a biblioteca chama.

<!-- en: 6faa6b6a0a -->
### `E0114`: um `Shape` que não faz a ida e volta

Todo `onion.Shape` tem um contrato: `parse(print(v))` deve ser igual a `v` para cada valor que o shape consegue imprimir. A compilação tira amostras do tipo do valor e verifica isso. Um valor que não volta igual é E0114, com o valor e os `--contract-seed` / `--contract-samples` para reproduzi-lo.

```onion
class FixedWidth conforms Shape[Person] {
public:
  // ... print pads `name` to 10 columns and does not cut it ...
  def printable(v: Person): Boolean =   // states the domain; the default admits every value
    v.name().length() <= 10 && v.name() == v.name().trim()
}
```

Correção: sobrescreva `printable` para dizer quais valores o shape consegue imprimir, ou corrija `print` / `parse`. Um shape com `canPrint() == false` não deve nada. Um tipo do qual não dá para tirar amostras recebe o aviso `W0022`, nunca uma aprovação silenciosa.

<!-- en: 5d6c0701a7 -->
### `E0115`: chamada `super` a um método abstrato

`super.f()` executa o corpo da superclasse. Se `f` é abstrato lá, ou é deixado sem implementação por uma classe abstrata que implementa uma interface, não há corpo para executar. Sem este erro, a chamada compilava e lançava `AbstractMethodError`.

```onion
abstract class Base {
public:
  abstract def f(): Int
}
class Child extends Base {
public:
  override def f(): Int = 2
  def g(): Int = super.f()   // E0115
}
```

Correção: chame a sobrescrita em `this` (`f()`), ou dê um corpo ao método da superclasse.

<!-- en: 9c1a85e213 -->
### `E0116`: implementações padrão sem relação para um mesmo método

Uma classe segue duas interfaces que dão um corpo ao mesmo método, e nenhuma estende a outra. A JVM não consegue escolher, então antes deste erro a chamada compilava e lançava `AbstractMethodError`. O Java também rejeita uma classe assim.

```onion
interface A { def g(): Int = 1 }
interface B { def g(): Int = 2 }
class C conforms A, B {   // E0116
public:
  def this {}
}
```

Correção: sobrescreva o método na classe (`override def g(): Int = 1`). Um método herdado de uma superclasse, ou uma implementação padrão em uma interface que estenda as outras, também resolve.

<!-- en: ab9821e3d9 -->
## Erros de declaração

<!-- en: f3e4cdb6aa -->
### `E0007`: variável local duplicada

A mesma variável local foi declarada duas vezes no mesmo escopo.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x = 1
    val x = 2   // E0007: x is already declared in this scope
    return 0
  }
}
```

Correção: renomeie uma das variáveis, ou remova a declaração que sobra.

<!-- en: ca95c1581d -->
### `E0008`: classe duplicada

Duas classes (ou interfaces, registros ou enums) de nível superior têm o mesmo nome.

```onion
class A { public: def this {} }
class A { public: def this {} }   // E0008: A is already declared
```

Correção: renomeie ou remova uma das declarações.

<!-- en: 9ffbc65ab5 -->
### `E0009`: campo duplicado

Uma classe declara o mesmo campo duas vezes.

```onion
class A {
  var x: Int
  var x: Int   // E0009: x is already declared on A
public:
  def this {}
}
```

Correção: remova o campo duplicado, ou dê outro nome a ele.

<!-- en: f23ac022c7 -->
### `E0010`: método duplicado

Uma classe tem dois métodos com o mesmo nome e os mesmos tipos de parâmetros.

```onion
class Test {
public:
  def m(): Int = 1
  def m(): Int = 2   // E0010: m() is already declared on Test
  static def main(args: String[]): Int { return 0 }
}
```

Correção: renomeie um deles, ou dê a ele outros tipos de parâmetros.

Um componente de registro já tem um método de acesso, então um registro não pode definir um método com esse nome sem parâmetros:

```onion
record R(a: Int) {
public:
  def a(): Int = 42   // E0010: component a: Int already generates a(): Int
}
```

Um registro também tem `equals(Object)`, `hashCode()` e `toString()`. Um método de instância público ou protegido substitui o gerado. Um privado ou `static` é E0010:

```onion
record R(name: String) {
public:
  static def toString(): String = "s"   // E0010: clashes with the generated toString()
}
```

<!-- en: 8c4552d33a -->
### `E0025`: construtor duplicado

Dois construtores de uma classe têm os mesmos tipos de parâmetros, então nenhum é uma sobrecarga válida do outro.

```onion
class A {
public:
  def this(x: Int) {}
  def this(y: Int) {}   // E0025: this(Int) is already declared on A
}
```

Correção: dê a um deles outros tipos de parâmetros, ou remova o duplicado.

<!-- en: c148f3113b -->
### `E0026`: método gerado duplicado

Uma cláusula como `shape doc = json` gera um método com o seu nome, aqui `doc()`. Esse nome já é usado pelo método de acesso de um componente ou por outra cláusula.

```onion
record Point(x: Int, doc: String) {
  shape doc = json   // E0026
}
```

Correção: renomeie a cláusula ou o componente.

<!-- en: efb4c3767e -->
### `E0029`: parâmetro de tipo duplicado

O mesmo nome aparece duas vezes na lista de parâmetros de tipo de uma classe, interface ou método.

```onion
class Box[T, T] { public: def this {} }   // E0029: T is already declared
```

Correção: dê nomes diferentes aos parâmetros de tipo.

<!-- en: 662b63bee2 -->
### `E0051`: é necessário o tipo de retorno

Uma função de nível superior ou um método de extensão não declara o tipo de retorno, e o compilador não consegue inferi-lo. Costuma acontecer porque a função chama a si mesma e não há um corpo já tipado de onde inferir.

```onion
def f(n: Int) = f(n)   // E0051: f needs an explicit return type
def main(): void { }
```

Correção: escreva o tipo de retorno, por exemplo `def f(n: Int): Int = f(n)`.

<!-- en: f566943dbf -->
### `E0052`: o parâmetro de uma lambda deve indicar seu tipo

Um parâmetro de uma lambda não tem anotação de tipo, e o contexto não dá ao compilador um tipo de função de onde inferi-lo.

```onion
val f = (x) -> x + 1   // E0052: x's type can't be inferred here
def main(): void { }
```

Correção: anote o parâmetro (`(x: Int) -> x + 1`), ou use a lambda onde o tipo de destino é conhecido, por exemplo como argumento de um método com um parâmetro de tipo função.

<!-- en: 58e1e5abe8 -->
### `E0053`: alias de tipo cíclico

Dois ou mais aliases `type` se referem uns aos outros, e resolver qualquer um deles nunca terminaria.

```onion
type A = B
type B = A   // E0053: A -> B -> A
```

Correção: quebre o ciclo fazendo pelo menos um alias apontar para um tipo concreto.

<!-- en: 0d11da177b -->
### `E0054`: alias de tipo duplicado

O mesmo alias `type` é declarado duas vezes no mesmo escopo.

```onion
type A = java.lang.String
type A = java.lang.Integer   // E0054: A is already declared
```

Correção: renomeie ou remova uma das declarações.

<!-- en: b1e2d4b6dd -->
### `E0055`: a função precisa de um corpo

Uma função de nível superior foi declarada sem corpo (nem `{ ... }` nem `= expr`). Ao contrário de um método de classe, ela nunca pode ser abstrata, então sempre precisa de uma implementação.

```onion
def f(): Int;   // E0055: f requires a body
def main(): void { }
```

Correção: dê um corpo à função.

<!-- en: 7a8cf9c07e -->
### `E0085`: método estático sem corpo

Um método `static` não tem corpo. Ele também não pode ser abstrato, porque um método estático nunca é sobrescrito.

```onion
class LineFilter {
public:
  static def main(args: String[]): void
  // E0085: static method main must have a body
}
```

Correção: adicione um corpo, ou remova `static` para declarar um método de instância abstrato.

<!-- en: 5f469477f0 -->
### `E0120`: declaração de anotação inválida

Uma declaração `annotation` pede algo que um arquivo de classe não pode guardar: um componente de outro tipo, um valor padrão que não é um literal desse tipo, ou um nome desconhecido em `on` ou `retention`.

```onion
annotation Route(path: Object)            // E0120: a component cannot be an Object
annotation Retry(times: Int = "three")    // E0120: the default is not an Int
```

Correção: use um primitivo, `String`, `Class`, um enum, uma anotação ou um array deles, e um literal desse tipo como valor padrão.

<!-- en: fb56dad59e -->
### `E0096`: método abstrato privado

Um método abstrato (um `def` sem corpo) é privado. É assim com todo membro declarado antes de uma seção `public:`/`protected:`, e também com tudo o que está sob `private:`. Um método privado não pode ser sobrescrito, então nenhuma subclasse conseguiria implementá-lo. A JVM rejeita a combinação `ACC_PRIVATE|ACC_ABSTRACT`.

```onion
abstract class Shape {
  abstract def area(): Double
  // E0096: abstract method area cannot be private ...
}
```

Correção: declare-o sob `public:` ou `protected:`.

<!-- en: 6aa09c0bb3 -->
### `E0097`: `instance` duplicada para o mesmo (trait, tipo)

Duas declarações `instance` dão o mesmo trait para o mesmo tipo.

```onion
trait Numeric[T] { def zero(): T }
instance Numeric[Integer] { def zero(): Integer = 0 }
instance Numeric[Integer] { def zero(): Integer = 1 }
// E0097: instance Numeric[Integer] is already defined ...
```

Correção: remova uma, ou junte-as. Um primitivo e o seu wrapper (`Int` e `Integer`) contam como o mesmo tipo.

<!-- en: 5ac0e0255f -->
### `E0098`: um enum ADT mistura parâmetros compartilhados com casos `case`

Um enum com casos `case` também tem parâmetros próprios. Em um enum assim, cada caso declara os seus próprios campos.

```onion
enum Mixed(tag: String) {
  case A(x: Int)
  case B
}
// E0098: enum Mixed mixes shared parameters with `case` cases ...
```

Correção: leve os dados compartilhados para os casos, ou remova a palavra-chave `case` (`enum Mixed(tag: String) { A("a"), B("b") }`).

<!-- en: 4f100b179e -->
### `E0121`: campo ou construtor no corpo de um enum `case`

O corpo de um enum com casos `case` declara um `val`, um `var` ou um `def this`. Um enum assim vira uma interface sealed, que só contém métodos. Antes, esse membro era descartado sem erro.

```onion
enum Shape {
  case Circle(radius: Double)
  case Origin
public:
  static val PI: Double = 3.14
}
// E0121: enum Shape has `case` cases, so its body can declare only methods ...
```

Correção: transforme a constante em um `static def` (`static def pi(): Double = 3.14`), e ponha os dados de cada caso no próprio caso.

<!-- en: 60272777b2 -->
### `E0122`: cláusula shape que um enum não pode ter

Um enum com casos `case` pode ter um shape `json`. A chave `type` guarda o nome do caso. Isto não pode ser expresso assim:

- outro formato, como `shape doc = yaml` ou `shape line = re"..."`
- um enum sem casos `case`
- um enum com parâmetros de tipo
- um caso com um campo chamado `type`

```onion
enum Event {
  shape doc = yaml
  case Closed(reason: String)
}
// E0122: enum Event can only have a json shape ...
```

Correção: escreva `shape doc = json`. Para um enum de simples constantes, leia um `String` e use `Color::valueOf(name)`. Renomeie o campo chamado `type`.

<!-- en: 2e83a4d051 -->
### `E0123`: o uso não se encaixa na sintaxe

Alguma parte do uso tem um tipo sintático ou uma forma incorretos.

```onion
import syntax { timing.* }

val a = "3"s                 // E0123: expected Expr[Int] here, but this is Literal[String]
retry!(3 time) { poll() }    // E0123: expected "times" here, but this is `time`
```

Correção: escreva a forma que a mensagem mostra. Veja [Macros](../guide/macros.md).

<!-- en: bdc843681e -->
### `E0124`: sintaxe não importada

Um uso como `1s` ou `retry!(...)` não tem uma sintaxe importada, ou está no mesmo arquivo que a define.

```onion
println(1s)
// E0124: `s` is not imported. Add this line after `module`: import syntax { timing.seconds }
```

Correção: adicione a linha `import syntax`. Defina uma sintaxe em um arquivo diferente daquele em que você a usa.

<!-- en: 87417a6960 -->
### `E0125`: `import syntax` incorreto

Um `import syntax` cita um módulo ou uma sintaxe que não existe, ou duas importações dão a mesma forma.

```onion
import syntax { timing.*; other.* }

val t = 1s    // E0125: `s` could be timing.seconds or other.sec
```

Correção: importe uma delas pelo nome. Uma importação pelo nome vence `.*`.

<!-- en: d072237a41 -->
### `E0126`: definição de sintaxe que não pode funcionar

O padrão não pode ser lido, ou o modelo agiria sobre o código em volta do uso.

```onion
module lib

syntax(days) n:Expr[Int] "d" : Int = n                 // E0126: `3d` is already a Double
syntax(now)[T] now!() body:Block[T] : T = { return body }  // E0126: a template cannot use `return`
```

Correção: siga a mensagem. As regras estão em [Macros](../guide/macros.md#rules-for-a-definition).

<!-- en: a89eddaeab -->
### `E0127`: uso rejeitado pela sintaxe

A definição rejeita este uso com a sua própria mensagem, escrita com `error("...")`.

```onion
within!(3) { poll() }    // E0127: write 3s or 500ms (from syntax timing.within)
```

Correção: faça o que a mensagem diz.

<!-- en: ba259976ac -->
### `E0128`: a implementação de um método de interface não é pública

Um método que implementa o de uma interface é `protected` ou `internal`. Uma chamada pela interface não conseguiria chegar a ele.

```onion
interface Greeter { def greet(): String }
class Impl conforms Greeter {
public:
  def this {}
protected:
  def greet(): String = "hi"   // E0128: greet() implements a method of Greeter, so it must be public
}
```

Correção: mova o método para uma seção `public:`, ou remova `internal`. Uma classe abstrata pode mantê-lo se cada subclasse concreta o sobrescreve com um público.

<!-- en: 9ba45f8e94 -->
### `E0129`: um `match` usado como valor não tem caso padrão

O resultado de um `match` é usado (atribuído, devolvido ou passado), mas não há um `case _ =>`. Se nenhum caso corresponder, não haveria valor.

```onion
val r: String = v match { case 1 => "a" }   // E0129
```

Correção: adicione `case _ => ...`. Um `match` sobre um tipo sealed que lista todos os casos não precisa dele (se faltar algum, é E0042).

Um padrão de registro que olha dentro de um componente cobre só os valores que aceita. A mensagem cita um que ficou de fora:

```onion
record Flags(a: Boolean, b: Boolean)

val n: Int = flags match {     // E0129: not covered: Flags(false, _)
  case Flags(true, _) => 1
}
```

<!-- en: e463b90a6f -->
### `E0130`: um campo fica sem valor

Um construtor pode terminar sem dar um valor ao campo. Depois ele seria lido como `null`, ou como `0` em um `val`.

```onion
class User {
  val name: String        // E0130 when a constructor does not set it
  var nickname: String?   // fine: null is a value of String?
  var visits: Int         // fine: starts at 0
public:
  def this(name: String) {
    if name != "" { this.name = name }   // not set when name is ""
  }
}
```

A verificação cobre cada `val`, e cada `var` cujo tipo não aceita `null`. Um campo `static` precisa do valor na declaração.

Corrija de uma destas formas:

- Dê o valor na declaração: `var name: String = ""`.
- Atribua o campo em todos os caminhos de todos os construtores. Um caminho que lança uma exceção não conta.
- Declare o tipo como `T?` quando `null` é mesmo um valor do campo.

<!-- en: fbd5976025 -->
### `E0099`: enum homogêneo com parâmetros de tipo

Um enum homogêneo (sem casos `case`) declara parâmetros de tipo. Ele é compilado para um `java.lang.Enum`, e a JVM não permite que ele seja genérico. Só um enum ADT pode ser (com casos `case`, que vira uma interface sealed e registros).

```onion
enum Color[T] { RED, GREEN }
// E0099: enum Color cannot take type parameters ...
```

Correção: remova os parâmetros de tipo, ou mude para um enum ADT (`case`) se cada caso precisa mesmo do seu próprio argumento de tipo.

<!-- en: 1f468a4d41 -->
### `E0100`: alternativas que ligam um nome em um mesmo `case`

Um `case` separa padrões com `|`, e um deles liga um nome: um padrão de tipo, de desestruturação ou de expressão regular, ou um simples nome. Se outra alternativa correspondesse, esse nome não teria valor.

```onion
enum Shape { case Circle(radius: Double); case Square(side: Double); case Triangle(base: Double, height: Double) }
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square | t: Triangle => false   // E0100: only Triangle's binding survives
    case _ => false
  }
}
isRound(new Square(2.0))   // would throw: class Square cannot be cast to class Triangle
```

Correção: escreva um `case` para cada uma:

```onion
def isRound(sh: Shape): Boolean {
  return sh match {
    case c: Circle => true
    case s: Square => false
    case t: Triangle => false
  }
}
```

Valores simples (`case 1 | 2 | 3 =>`) não são problema.

<!-- en: ff76f126c4 -->
### `E0101`: a lambda tem um número incorreto de parâmetros

O número de parâmetros da lambda não é o do tipo de função esperado. A mensagem dá os dois números e o tipo esperado.

```onion
val m = ["a": 1, "b": 2]
m.filter { e -> e.getValue() > 0 }      // E0101: Map's filter takes (key, value)
[1, 2].fold(0) { acc -> acc }           // E0101: fold's function takes (acc, element)
```

Correção: escreva a lambda com os parâmetros que o tipo de função recebe: `m.filter { k, v -> v > 0 }`, `[1, 2].fold(0) { acc, x -> acc + x }`.

<!-- en: fe5818d017 -->
### `E0069`: um val local precisa de um valor inicial

Um `val` local foi declarado sem valor inicial (sem `= expr`). Ao contrário de um `var`, ele não pode ser atribuído depois, então só o zero padrão da JVM seria lido: uma falha, não um valor.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val x: String   // E0069: x is never initialized
    IO::println(x)
    return 0
  }
}
```

Correção: dê um valor inicial na declaração (`val x: String = ...`), ou use `var` se ele precisa mesmo ser atribuído depois. Um campo `val` inicializado no construtor não é afetado.

<!-- en: a1d1642401 -->
## Erros de construtores

<!-- en: 99d650a73b -->
### `E0087`: o construtor secundário deve delegar ao primário

A classe tem um construtor primário: uma lista de parâmetros, ou argumentos em `extends`. Um `def this` da classe não delega a ele. Só o primário chama a superclasse e guarda os parâmetros `val`/`var`.

```onion
class Point(val x: Int, val y: Int) {
public:
  def this(x: Int) { }   // E0087: must delegate — write `: this(x, 0)`
}
```

Correção: adicione a delegação: `def this(x: Int) : this(x, 0) { }`.

É permitido um `def this { ... }` sem parâmetros. Ele é executado depois que os campos são definidos; um segundo é E0087.

<!-- en: f19b908d54 -->
### `E0088`: ciclo de delegação entre construtores

Dois ou mais construtores delegam uns aos outros em um ciclo, e nenhum caminho chega a um que chame a superclasse. Ao usar `new` isso seria um `StackOverflowError`.

```onion
class C {
public:
  def this(a: Int) : this("s") { }   // E0088
  def this(s: String) : this(1) { }
}
```

Correção: faça um construtor do ciclo não delegar (ou, se a classe tem um primário, delegar a ele).

<!-- en: 37275f48d7 -->
### `E0089`: construtor no corpo de um registro ou enum

Um registro ou um enum tem um único construtor, criado a partir da sua lista de componentes ou parâmetros. O corpo não pode declarar outro.

```onion
record R(a: Int, b: Int) {
public:
  def this(a: Int) { }   // E0089
}
```

Correção: use um método de fábrica estático (`static def of(a: Int): R = new R(a, 0)`). Para verificar os componentes de um registro, escreva um único `def this { ... }` sem parâmetros nem `return`.

<!-- en: d18f2f6611 -->
### `E0090`: `this` antes de delegar a outro construtor

Os argumentos de `: this(...)` ou de `extends B(...)` usam `this` ou um campo. Nesse momento o objeto ainda não existe.

```onion
class F(val x: Int) {
public:
  var seed: Int = 3
  def this : this(seed) { }   // E0090: `seed` is a field of the not-yet-built object
}
```

Correção: passe um parâmetro ou uma constante. Uma lambda pode usar `this` ali, porque executa mais tarde.

<!-- en: 1c587532f1 -->
## Erros de fluxo de controle

<!-- en: 8b356543ec -->
### `E0048`: break fora de um laço

Há um `break` (com ou sem rótulo) fora de qualquer laço.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    break   // E0048: no enclosing loop
    return 0
  }
}
```

Correção: use `break` só dentro de um laço `while`, `for` ou `foreach`.

<!-- en: 2f5b35350f -->
### `E0049`: continue fora de um laço

Há um `continue` (com ou sem rótulo) fora de qualquer laço.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    continue   // E0049: no enclosing loop
    return 0
  }
}
```

Correção: use `continue` só dentro de um laço `while`, `for` ou `foreach`.

<!-- en: 4ea1d1bd5b -->
### `E0050`: não há instância atual em um contexto estático

`this` foi usado dentro de um método `static`, onde não há uma instância receptora.

```onion
class Test {
public:
  static def s(): Int { return this.hashCode() }   // E0050: s is static
  static def main(args: String[]): Int { return 0 }
}
```

Correção: remova `static`, ou passe a instância como parâmetro.

`super` dentro de um método de `extension` também é E0050, com a sua própria mensagem: o receptor é `this`, então chame o método nele.

<!-- en: 6545da5cd9 -->
### `E0117`: `self` foi aposentado

`self` era outra forma de escrever `this`. Ele foi aposentado (RFC #2788), então todo `self` dá este erro. Todos os `self` de um arquivo são apontados de uma vez. Em código estático, E0117 substitui E0050.

```onion
class Counter {
  var n: Int
public:
  def this { self.n = 0 }   // E0117: write this.n
}
```

Correção: escreva `this`. `onion migrate <path>` reescreve todos os `self` dos arquivos que você indicar, também os que estão em `#{...}` dentro de strings.

<!-- en: 346985323d -->
### `E0118`: um passo de um bloco do não é um valor da mônada

Em um bloco `do[M]`, o lado direito de cada `x <- e` e cada instrução solta devem ser um valor de `M`. O código é o mesmo seja qual for o tipo do passo (antes, um passo `void` era E0040 e qualquer outro tipo, E0005).

```onion
val r = do[Option] { x <- 42; yield x }   // E0118: 42 is an Int, not an Option
val s = do[Option] { x <- [1, 2]; yield x } // E0118: a List is another monad, not an Option
```

Um passo de outra mônada também é E0118: cada bloco `do` trabalha em uma só mônada.

Correção: embrulhe o valor (`x <- Option::some(42)`), ou ligue um valor comum com `val` fora do bloco. Ponha um efeito colateral no bloco `yield`: `yield { println(".."); x }`.

<!-- en: c83cdcd676 -->
### `E0119`: `sum` precisa de uma instância `Numeric` para o tipo dos elementos

`sum` funciona com listas cujos elementos têm uma instância `Numeric`: `Int`, `Long`, `Double`, `Float`, `BigInteger` e `BigDecimal`. Outro tipo (`Short`, `Number`, um seu) é E0119. Antes, a mensagem falava de um tipo inexistente chamado `instance`.

```onion
val xs: List[Short] = [1 as Short]
xs.sum()   // E0119: sum needs a Numeric instance for Short
```

Correção: `xs.sumBy { x -> x.doubleValue() }` para um total `Double`, ou declare `instance Numeric[Short] { ... }` depois de `import { onion.typeclass.Numeric }`.

<!-- en: 4e7aefe4e0 -->
### `E0058`: rótulo não encontrado

Um `break`/`continue` com rótulo cita um que não pertence a nenhum laço que o contenha.

```onion
class Test {
public:
  static def main(args: String[]): void {
    foreach i: Int in 0..3 {
      break nosuch   // E0058: no enclosing loop labeled nosuch
    }
  }
}
```

Correção: rotule o laço de destino (`outer: foreach ... { break outer }`), ou corrija a grafia do rótulo.

<!-- en: 166a136a77 -->
## Erros de casamento de padrões

<!-- en: 53afec7fee -->
### `E0042`: match não exaustivo

Um `match` sobre um tipo sealed não cobre todos os casos.

```onion
sealed interface Shape {}
record Circle(r: Int) conforms Shape
record Rect(w: Int, h: Int) conforms Shape

shape match {
  case Circle(r) => println("circle")
  // missing Rect case → E0042
}
```

<!-- en: 00f71d3d40 -->
### `E0043`: argumento nomeado desconhecido

Uma chamada usou `name = value` com um nome que não corresponde a nenhum parâmetro do método, construtor ou função.

```onion
class T {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, nope = 2) }   // E0043: f has no parameter named nope
}
```

Correção: compare a grafia do nome com a declaração.

<!-- en: 31235725fc -->
### `E0044`: argumento duplicado

O mesmo parâmetro recebeu dois valores em uma chamada, por exemplo com um argumento nomeado que repete outro já usado.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, x = 2) }   // E0044: x is already bound
}
```

Correção: remova o argumento repetido.

<!-- en: eca6d47e80 -->
### `E0045`: argumento posicional depois de um nomeado

Uma chamada põe um argumento posicional depois de um nomeado. A partir do primeiro argumento nomeado, todos os seguintes devem ter nome; senão, não fica claro a que parâmetro o posicional corresponde.

```onion
class Test {
public:
  static def f(x: Int, y: Int): Int = x + y
  static def main(args: String[]): Int { return f(x = 1, 2) }   // E0045: 2 comes after a named argument
}
```

Correção: dê nome a todos os argumentos restantes, ou leve os posicionais para o início.

<!-- en: 82b28f7ae2 -->
### `E0046`: número incorreto de nomes na desestruturação

Uma declaração `val`/`var (a, b, ...)` (ou um padrão aninhado) cita um número de variáveis diferente do número de componentes do registro.

```onion
record Point(x: Int, y: Int)
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b, c) = new Point(1, 2)   // E0046: Point has 2 fields, 3 bindings given
    return 0
  }
}
```

Correção: iguale o número de nomes ao de componentes do registro.

<!-- en: cfe613d755 -->
### `E0047`: não é um tipo registro

`val`/`var (a, b, ...) = expr` foi usado com um valor cujo tipo não é um registro, e não há componentes para ligar por posição.

```onion
class Test {
public:
  static def main(args: String[]): Int {
    val (a, b) = "not a record"   // E0047: String is not a record type
    return 0
  }
}
```

Correção: desestruture um registro, ou ligue o valor inteiro com um `val`/`var` comum.

<!-- en: 642ae5ef31 -->
### `E0059`: literal de expressão regular inválido

Um literal `re"..."` (solto, em um `match case` ou em uma cláusula `from re"..."`) não é uma expressão regular correta. Ele é validado na compilação, então um padrão incorreto não espera a execução para lançar `PatternSyntaxException`.

```onion
val p = re"(unclosed"   // E0059: invalid regular expression literal
```

Correção: corrija o padrão.

<!-- en: ccfba498e0 -->
### `E0131` — Literal de duração inválido

O texto de um literal `duration"..."` não é uma duração.

```onion
val limit = duration"5 minutes"   // E0131
```

Correção: escreva números com as unidades `w`, `d`, `h`, `m`, `s` e `ms`, da maior para a menor: `duration"5m"`, `duration"1h30m"`.

<!-- en: eb89a48646 -->
### `E0060`: os grupos de captura não correspondem aos nomes

Um padrão `case re"..." (b1, b2, ...)` (ou uma cláusula `record ... from re"..."`) tem um número de nomes ou componentes diferente do número de grupos de captura.

```onion
"x" match {
  case re"(\d+)-(\d+)" (a) => a   // E0060: pattern has 2 groups, 1 binding given
  case _ => "no"
}
```

Correção: iguale o número de nomes (ou de componentes do registro) ao de grupos de captura do padrão.

<!-- en: c5e26879b8 -->
## Erros do analisador sintático

Erros de sintaxe não têm código `E`; eles indicam o token encontrado e os que eram esperados.

```
Test.on:2:10: Syntax error. Encountered "{", but expecting ";"
```

<!-- en: 4bd6ecef53 -->
## Avisos

Ao contrário dos códigos `E`, os `W` não fazem a compilação falhar por padrão (`--warn error` os transforma em erros). Eles podem ser silenciados um a um com `--Wno` (o nome de cada código para `--Wno` está em [Ferramentas do compilador](../tools/compiler.md#-wno-codes)).

Um código marcado como **(reserved)** (reservado) está declarado e pode ser citado em `--Wno`, mas nenhuma fase do compilador o emite ainda, então ele não pode aparecer em um log de compilação.

| Código | Significado |
|------|---------|
| `W0001` | variável não usada |
| `W0002` | importação não usada (reservado) |
| `W0003` | código inalcançável |
| `W0004` | função obsoleta (reservado) |
| `W0005` | variável ocultada |
| `W0006` | parâmetro não usado |
| `W0007` | bloco vazio (reservado) |
| `W0008` | conversão redundante (reservado) |
| `W0009` | possível acesso a null (reservado) |
| `W0010` | conversão de tipo desnecessária (reservado) |
| `W0011` | conversão não verificada: `e as D` em que a verificação em execução não consegue conferir os argumentos de tipo de D (`o as List[String]`) ou uma variável de tipo D (`o as T`). Não avisam as conversões para um supertipo, os argumentos que são todos `Object`, nem as conversões para um subtipo cujos argumentos são inferidos da origem (`ls as ArrayList[String]`) |
| `W0012` | null atribuído a um tipo não anulável |
| `W0013` | sintaxe de interpolação de strings suspeita |
| `W0014` | instruções de nível superior ignoradas porque há um main definido |
| `W0015` | valor de plataforma com boxing convertido implicitamente em um primitivo não nulo |
| `W0016` | há uma anotação `@TailRecursive`, mas o método ou seu grupo de recursão mútua não pôde ser otimizado |
| `W0017` | o `META-INF/onion/effect-table.txt` de um jar de biblioteca está malformado e foi ignorado por inteiro (o jar e a linha são indicados) |
| `W0018` | a tabela de efeitos de um jar de biblioteca cita classes que não estão no jar; essas entradas foram ignoradas |
| `W0019` | o resultado de um método construtor imutável (`Http.Request.header`, ...) é descartado como instrução, então a chamada não faz nada. O mesmo vale para a cópia alterada de uma `String`, uma `List`, um valor de `java.time` ou um `BigDecimal`: `xs.sort()` e `s.trim()` deixam `xs` e `s` como estão |
| `W0020` | o nome e o número de parâmetros de um método de `extension` coincidem com os de um membro existente (próprio ou herdado); o membro existente sempre vence, então o de extensão nunca é chamado |
| `W0021` | um método pode quebrar um `history`: o solucionador encontrou um contraexemplo (é um aviso porque pode depender de um estouro de inteiros a que o programa nunca chega) |
| `W0022` | o contrato de um Shape não foi verificado: não dá para tirar amostras do seu tipo de valor |
| `W0023` | a compilação não executou um predicado de contrato: seus efeitos vão além de `mutate` (ele imprime, faz E/S ou chama algo `unknown`), ou ele não terminou em 10 segundos. Também um `Shape` cuja verificação de ida e volta (`E0114`) executaria código com um efeito assim, ou não terminou a tempo |
| `W0024` | um método escreve um campo citado por um `history`, e nenhuma verificação determinou se o history continua valendo: o campo não é um `Int`, o solucionador não modela o corpo do método, a escrita está em uma lambda, a prova precisa de um `invariant` da classe (na compilação nenhum é provado ainda, então um construtor poderia quebrá-lo), ou o history não tem a forma `x >= old(x)`, `x <= old(x)`, `x == old(x)`. Ali nada garante o history |
| `W0025` | uma sobrescrita pode quebrar o contrato que herda: o solucionador encontrou um contraexemplo (é um aviso porque pode depender de um estouro de inteiros a que o programa nunca chega) |
| `W0026` | `--contracts runtime` não faz cumprir uma cláusula de contrato em execução, e o motivo é dado (é um aviso, para que uma cláusula sem vigilância nunca passe em silêncio) |
| `W0027` | o contrato de um método é dado como certo, sem verificação (`@Trusted`): o corpo não é verificado e quem o chama confia nele; cada uso é listado |
| `W0028` | um método pode quebrar o seu `ensures`: o solucionador encontrou valores com os quais o corpo termina com a cláusula falsa |
| `W0030` | um método sem `override` difere de um método concreto herdado só em um `?` ou no boxing (`dec(k: Int?)` ao lado de `Base.dec(k: Int)`, ou o contrário). É uma sobrecarga separada, e uma chamada pelo tipo base executa o método base. Uma sobrescrita usa exatamente os tipos de parâmetros da base: adicione `override` com eles (`override def dec(k: Int)`), ou renomeie o método para mantê-lo separado |
| `W0031` | uma importação com curinga (`import { totally.nonexistent.pkg.* }`) cita um pacote sem classes no JDK, no classpath ou no código-fonte. Confira a grafia, ou adicione o jar ao classpath. |
| `W0032` | não é mais emitido. Uma classe que lê um `val` de nível superior agora o encontra com o seu valor, seja qual for o arquivo em que o programa começa. |
| `W0033` | um tipo de função está escrito como `Function1[A, B]` (ou `Function0[R]`, `Function2[A, B, R]`, ...) na posição de um tipo. É o mesmo tipo que `A -> B`, `() -> R`, `(A, B) -> R`; escreva a forma com seta. `onion migrate` reescreve todos os casos. Não é apontado com o nome completo `onion.Function1[...]` nem em um `import`. |
| `W0034` | `split` de uma `String` recebe uma expressão regular, e recebeu um único caractere especial: `path.split(".")` não dá nenhuma parte, e `split("\|")` corta entre duas letras quaisquer. Para dividir no próprio caractere, escreva `path.split(re"\.")`, que também dá uma `List`. |

<!-- en: bf2566f419 -->
## Todos os códigos de diagnóstico

As seções anteriores explicam com exemplos os códigos que você tem mais chance de encontrar. Esta tabela lista todos os códigos `E` e `I`, para que você sempre possa procurar o que aparece em um log de compilação. Para os códigos `W`, veja [Avisos](#warnings).

| Código | Significado |
|------|---------|
| `I0000` | erro interno do compilador: uma falha do compilador, não do seu programa |
| `E0000` | esperava-se o tipo …, mas foi usado o tipo … |
| `E0001` | o operador … não pode ser aplicado ao tipo … |
| `E0002` | variável não encontrada |
| `E0003` | classe não encontrada |
| `E0004` | o campo ….… não foi encontrado |
| `E0005` | não foi encontrado um método aplicável a ….…(…) |
| `E0006` | método ambíguo |
| `E0007` | variável local … definida duas vezes |
| `E0008` | classe … definida duas vezes |
| `E0009` | campo ….… definido duas vezes |
| `E0010` | método ….…(…) definido duas vezes |
| `E0011` | variável global … definida duas vezes |
| `E0012` | função …(…) definida duas vezes |
| `E0013` | o método ….…(…) não é acessível a partir da classe … |
| `E0014` | o campo ….… não é acessível a partir da classe … |
| `E0015` | a classe … não é acessível a partir da classe … |
| `E0016` | as relações de herança que incluem … formam um ciclo |
| `E0018` | a classe … tem uma herança inválida: … |
| `E0019` | não é possível chamar o método ….… |
| `E0020` | este método não pode devolver um valor |
| `E0021` | não foi encontrado um construtor aplicável a …(…) |
| `E0022` | construtor ambíguo |
| `E0023` | é necessária uma interface, mas foi usado o tipo … |
| `E0025` | construtor …(…) definido duas vezes |
| `E0026` | método gerado ….…(…) definido duas vezes |
| `E0027` | o tipo … não aceita boxing |
| `E0028` | é necessário um destino atribuível |
| `E0029` | parâmetro de tipo … definido duas vezes |
| `E0030` | o tipo … não aceita argumentos de tipo |
| `E0031` | o tipo … espera … argumento(s) de tipo, mas recebeu … |
| `E0032` | o argumento de tipo … deve ser um tipo de referência |
| `E0033` | o método ….… não aceita argumentos de tipo |
| `E0034` | o método ….… espera … argumento(s) de tipo, mas recebeu … |
| `E0035` | conflito de assinaturas da JVM após o apagamento: ….…… |
| `E0036` | não é possível atribuir ao val … |
| `E0037` | a classe … deve implementar o método abstrato …(…) ou ser declarada abstract |
| `E0038` | não é possível instanciar a classe abstrata … |
| `E0039` | o método …(…) não pode sobrescrever o método final de … |
| `E0040` | não é possível chamar o método … no tipo primitivo … |
| `E0041` | o tipo … não é um alvo de chamada válido |
| `E0042` | match não exaustivo |
| `E0043` | nome de parâmetro desconhecido: … |
| `E0044` | argumento duplicado: … |
| `E0045` | um argumento posicional não é permitido depois de um nomeado |
| `E0046` | número incorreto de nomes no padrão de desestruturação |
| `E0047` | … não é um tipo registro ou não existe |
| `E0048` | break só é permitido dentro de um laço |
| `E0049` | continue só é permitido dentro de um laço |
| `E0050` | não há instância atual em um contexto estático |
| `E0051` | o método … precisa de um tipo de retorno |
| `E0052` | o parâmetro … da lambda deve indicar um tipo |
| `E0053` | alias de tipo cíclico: … |
| `E0054` | alias de tipo duplicado: … |
| `E0055` | a função … precisa de um corpo |
| `E0057` | um valor do parâmetro de tipo … pode ser null e não pode ser acessado diretamente |
| `E0058` | nenhum laço que o contenha define o rótulo … |
| `E0059` | literal de expressão regular inválido: … |
| `E0060` | o padrão tem … grupo(s) de captura, mas foram dados … nome(s) |
| `E0061` | o componente … tem o tipo …, que não pode ser obtido de uma cláusula `…` |
| `E0062` | o componente … tem o tipo …, que derive! não consegue serializar |
| `E0063` | marcador de derive! desconhecido: `…` |
| `E0066` | o tipo … sem argumentos não é permitido; indique os argumentos de tipo (p. ex. |
| `E0067` | o método … pode chegar ao fim do corpo sem devolver um … |
| `E0068` | o método …(…) tem override, mas não sobrescreve nenhum método de uma classe base ou interface de … |
| `E0069` | o val local … deve ser inicializado na declaração |
| `E0070` | um valor do tipo … pode ser null e não pode ser acessado diretamente |
| `E0071` | … é uma variável, não um tipo |
| `E0072` | o método abstrato … não pode ter corpo (ele seria ignorado em silêncio) |
| `E0073` | foreach não consegue percorrer diretamente um Map (…) |
| `E0076` | formato de shape desconhecido: `…` |
| `E0077` | a tool `…` realiza `…` aqui (ao chamar …), mas não o declara |
| `E0078` | a tool `…` declara a capacidade `…`, mas nada no seu corpo pode usá-la |
| `E0079` | a tool `…` tem uma capacidade inválida `…`: … |
| `E0081` | o parâmetro da tool não pode ser convertido da linha de comando |
| `E0082` | nome de tool duplicado: `…` |
| `E0083` | esta cláusula catch para … nunca é alcançada: uma anterior para … já o trata |
| `E0084` | método de extensão …(…) duplicado em … |
| `E0085` | o método estático … deve ter um corpo |
| `E0086` | componente de registro … duplicado em … |
| `E0087` | a classe … tem um construtor primário, então cada `def this` deve delegar a ele |
| `E0088` | a delegação de construtores em … nunca chega a um que chame a superclasse |
| `E0089` | um registro ou um enum não pode declarar `def this`: … já tem o seu construtor canônico |
| `E0090` | `this` é usado nos argumentos de delegação de um construtor antes de o objeto de … existir |
| `E0091` | … é uma classe, não uma variável |
| `E0092` | não é possível instanciar o tipo primitivo … com `new` |
| `E0093` | os parâmetros `…` e `…` de `…` responderiam à mesma opção `--…` |
| `E0094` | o parâmetro `…` de `main` tem o tipo …, que não pode ser lido de um argumento |
| `E0095` | `main` tem um parâmetro String[] ou List, `…`, em uma posição não aceita |
| `E0096` | o método abstrato … não pode ser privado |
| `E0097` | a instância … já está definida (é permitida no máximo uma por (trait, tipo)) |
| `E0098` | o enum … mistura parâmetros compartilhados com casos `case` |
| `E0099` | o enum … não pode ter parâmetros de tipo |
| `E0100` | este `case` junta com `,` mais de um padrão de tipo, desestruturação, expressão regular ou nome |
| `E0101` | esta lambda recebe … parâmetro(s), mas o tipo de função esperado … recebe … |
| `E0102` | já existe um bloco extension para … (junte em um bloco os métodos do mesmo tipo) |
| `E0103` | `foreach (a, b) in ...` percorre as entradas de um Map ou decompõe elementos que são registros, entradas, listas ou arrays, mas isto é … |
| `E0104` | …(): … não pode sobrescrever ….…(): … (se um dos tipos de retorno é primitivo, os dois devem ser o mesmo) |
| `E0105` | a cláusula `…` é um contrato, e os contratos estão desligados (compile com `--contracts check`) |
| `E0106` | este contrato chama …, que … (um contrato não pode fazer E/S nem escrever na memória) |
| `E0107` | `old(...)` só é permitido em um `ensures` ou um `history` |
| `E0108` | este `history` não é uma pré-ordem: … não é ao mesmo tempo reflexivo e transitivo |
| `E0109` | esta escrita pode quebrar o history … de … |
| `E0110` | um `invariant` ou `history` cita um campo que guarda um objeto mutável, ou esse campo é escrito por meio de outro objeto |
| `E0111` | uma classe com um `invariant` ou `history` estende uma classe Java |
| `E0112` | este método quebra o history … quando executado a partir de … |
| `E0113` | o predicado fechado … é … quando a compilação o executa |
| `E0114` | o Shape … quebra o seu contrato de ida e volta |
| `E0115` | `super.…(...)` chama um método abstrato de … |
| `E0116` | a classe … herda um …(…) padrão de cada uma de …, e nenhuma sobrescreve as outras |
| `E0117` | `self` foi aposentado; escreva `this` |
| `E0118` | o lado direito de `<-` (ou uma instrução) em um bloco do deve ser um valor da mônada, mas este é … |
| `E0119` | `sum` precisa de uma instância `Numeric` para o tipo dos elementos: Int, Long, Double, Float, BigInteger e BigDecimal servem; para outros, escreva `xs.sumBy { x -> x.doubleValue() }` |
| `E0120` | anotação …: destino desconhecido, retention desconhecida, ou um tipo de componente ou valor padrão não permitido |
| `E0121` | o enum … tem casos `case`, então seu corpo só pode declarar métodos |
| `E0122` | o enum … só pode ter um shape json |
| `E0123` | aqui se esperava …, mas isto é …. A forma é: … |
| `E0124` | … não foi importada; adicione `import syntax { … }` |
| `E0125` | não existe essa sintaxe para importar, ou … poderia ser … ou … |
| `E0126` | definição de sintaxe: o padrão ou o modelo não pode funcionar |
| `E0127` | a mensagem que uma definição de sintaxe dá com `error("...")` |
| `E0128` | o método …(…) de … implementa um método da interface …, então deve ser público |
| `E0129` | este `match` é usado como valor, então precisa de um `case _ =>` |
| `E0130` | o campo … fica sem valor |
| `E0131` | “…” não é uma duração |

<!-- en: 73c9499ed9 -->
## Veja também

- [Especificação da linguagem](specification.md)
- [Biblioteca padrão](stdlib.md)
