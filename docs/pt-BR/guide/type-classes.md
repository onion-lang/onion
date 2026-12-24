<!-- en: 04553006dd -->
# Classes de tipos

Classes de tipos dão a Onion *polimorfismo ad hoc*: você pode restringir um genérico pelas operações que um tipo precisa oferecer, e o compilador fornece a implementação certa em cada chamada. Elas são declaradas no estilo dos traits do Rust, com `trait`, `instance` e um limite de contexto `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Declarando um trait

Um `trait` descreve operações sobre um parâmetro de tipo:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Um trait pode ter métodos padrão, como uma interface:

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Fornecendo instâncias

Uma `instance` implementa um trait para um tipo concreto:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Long] {
  def zero(): Long = 0L
  def plus(a: Long, b: Long): Long = a + b
}
```

Há no máximo **uma instância por `(trait, type)`** (coerência). As formas primitiva e empacotada são o mesmo tipo, então `Numeric[Int]` e `Numeric[Integer]` são uma única instância, e declarar as duas é um erro. A regra vale para o programa inteiro: uma segunda `instance Numeric[Int]` em outro `module` ou em outro arquivo é o mesmo erro (E0097).

Uma instância é encontrada quando está declarada no módulo do código que precisa dela, no módulo do trait, no módulo do tipo ou em um arquivo sem linha `module`.

<!-- en: 2584ee1414 -->
## Genéricos restritos

Escreva `[T: Numeric]` para exigir que `T` tenha uma instância de `Numeric`. Dentro do corpo, chame os métodos do trait por `Numeric[T]::method(...)`:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}
instance Numeric[Double] {
  def zero(): Double = 0.0
  def plus(a: Double, b: Double): Double = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(sum([1, 2, 3, 4]))     // => 10
  println(sum([1.5, 2.5, 3.0]))  // => 7.0
}
```

O compilador encontra, em cada chamada, a instância para o `T` inferido e a passa por você; não é preciso mencioná-la. Chamar uma função restrita com um tipo sem instância é um erro de compilação, não uma falha em tempo de execução.

Você pode combinar um limite de contexto com um limite superior `extends` e usar vários: `[T extends Comparable[T]: Numeric]` ou `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Acesso direto à instância de um tipo concreto

`Trait[ConcreteType]::method(...)` funciona diretamente, fora de qualquer genérico:

```onion
trait Numeric[T] {
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def plus(a: Integer, b: Integer): Integer = a + b
}

def main(args: String[]): void {
  println(Numeric[Integer]::plus(3, 4))  // => 7
}
```

<!-- en: b35da45612 -->
## Funções restritas que chamam outras

Uma função restrita pode chamar outra com o mesmo parâmetro de tipo abstrato; a instância é repassada automaticamente:

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
instance Numeric[Integer] {
  def zero(): Integer = 0
  def plus(a: Integer, b: Integer): Integer = a + b
}

def sum[T: Numeric](xs: List[T]): T {
  var acc: T = Numeric[T]::zero()
  foreach x: T in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}
def sumTwice[T: Numeric](xs: List[T]): T = Numeric[T]::plus(sum(xs), sum(xs))

def main(args: String[]): void {
  println(sumTwice([1, 2, 3]))  // => 12
}
```

<!-- en: 7fe042adf9 -->
## O `Numeric` embutido

Onion traz um trait, `onion.typeclass.Numeric[T]`, com `zero`, `one`, `plus` e `times`. Importe-o, e as instâncias abaixo dispensam uma declaração `instance`:

| Tipo | Instância | Observação |
|---|---|---|
| `Int`, `Long` | exata | um estouro lança `ArithmeticException` |
| `Double`, `Float` | ponto flutuante | `Float` soma com precisão float |
| `BigInteger`, `BigDecimal` | precisão arbitrária | `BigDecimal` nunca arredonda |

```onion
import { onion.typeclass.Numeric }

def total[T: Numeric](xs: List[T]): T {
  var acc = Numeric[T]::zero()
  foreach x in xs { acc = Numeric[T]::plus(acc, x) }
  return acc
}

def main(args: String[]): void {
  println(total([3, 4]))        // => 7, an Int
  println(total([1.5, 2.0]))    // => 3.5
}
```

- Para outro tipo, escreva sua própria `instance Numeric[Short] { ... }` com os quatro métodos.
- Uma segunda instância para um tipo da tabela, como `instance Numeric[Int]`, é E0097.
- Código Java obtém uma instância de `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` ou `forBigDecimal()`.
- `Stats::sum` ainda não o usa (RFC #2760).

<!-- en: 1811f71962 -->
## Seus próprios traits

Classes de tipos não se limitam a números: defina qualquer trait de que precisar:

```onion
trait Eq[T] {
  def eq(a: T, b: T): Boolean
}
instance Eq[Integer] {
  def eq(a: Integer, b: Integer): Boolean = a == b
}

def allSame[T: Eq](xs: List[T]): Boolean {
  if xs.size() < 2 { return true }
  val head: T = xs.get(0)
  foreach x: T in xs {
    if !Eq[T]::eq(head, x) { return false }
  }
  return true
}

def main(args: String[]): void {
  println(allSame([7, 7, 7]))  // => true
  println(allSame([7, 8, 7]))  // => false
}
```

<!-- en: dfd359a4ec -->
## Limitações atuais

A primeira versão se concentra nos casos comuns:

- Traits com um único parâmetro (`trait C[T]`).
- Limites de contexto em funções e métodos (`def f[T: C]`); um limite em uma *classe* genérica (`class Box[T: C]`) é aceito pela sintaxe, mas ainda não é imposto.
- Os métodos de um trait são chamados explicitamente por `Trait[T]::method(...)`; a forma UFCS `value.method(...)` ainda não está disponível.
- As instâncias são para tipos concretos (`instance Numeric[Integer]`), não parametrizados (`instance Numeric[List[T]]`).
- `Numeric` é o único trait embutido; ainda não há `Eq`/`Ord` embutidos.
- O acesso direto a um trait de outro pacote, como `Numeric[Int]::zero()` para o embutido, é E0003 por enquanto (#2962). Chame-o de dentro de uma função restrita.
