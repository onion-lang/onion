<!-- en: 04553006dd -->
# Classes de types

Les classes de types apportent à Onion le *polymorphisme ad hoc* : vous contraignez un générique par les opérations qu'un type doit offrir, et le compilateur fournit la bonne implémentation à chaque appel. Elles se déclarent à la manière des traits de Rust, avec `trait`, `instance` et une borne de contexte `[T: Trait]`.

<!-- en: 0115bf3540 -->
## Déclarer un trait

Un `trait` décrit des opérations sur un paramètre de type :

```onion
trait Numeric[T] {
  def zero(): T
  def plus(a: T, b: T): T
}
```

Un trait peut avoir des méthodes par défaut, comme une interface :

```onion
trait Greeter {
  def name(): String
  def greet(): String = "Hi " + name()
}
```

<!-- en: 9f695a7b96 -->
## Fournir des instances

Une `instance` implémente un trait pour un type concret :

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

Il y a au plus **une instance par `(trait, type)`** (cohérence). Les formes primitive et emballée sont un même type : `Numeric[Int]` et `Numeric[Integer]` sont donc une seule instance, et déclarer les deux est une erreur. La règle vaut pour tout le programme : une seconde `instance Numeric[Int]` dans un autre `module` ou un autre fichier est la même erreur (E0097).

Une instance est trouvée quand elle est déclarée dans le module du code qui en a besoin, dans celui du trait, dans celui du type, ou dans un fichier sans ligne `module`.

<!-- en: 2584ee1414 -->
## Génériques contraints

Écrivez `[T: Numeric]` pour exiger que `T` ait une instance de `Numeric`. Dans le corps, appelez les méthodes du trait par `Numeric[T]::method(...)` :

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

À chaque appel, le compilateur trouve l'instance pour le `T` déduit et la transmet à votre place ; vous n'avez jamais à la mentionner. Appeler une fonction contrainte avec un type sans instance est une erreur de compilation, et non un échec à l'exécution.

Vous pouvez combiner une borne de contexte avec une borne supérieure `extends`, et en utiliser plusieurs : `[T extends Comparable[T]: Numeric]` ou `[T: Numeric, U: Numeric]`.

<!-- en: c16344623f -->
## Accès direct à l'instance d'un type concret

`Trait[ConcreteType]::method(...)` fonctionne directement, en dehors de tout générique :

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
## Fonctions contraintes qui en appellent d'autres

Une fonction contrainte peut en appeler une autre avec le même paramètre de type abstrait ; l'instance est transmise automatiquement :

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
## Le `Numeric` intégré

Onion fournit un trait, `onion.typeclass.Numeric[T]`, avec `zero`, `one`, `plus` et `times`. Importez-le, et les instances ci-dessous ne demandent aucune déclaration `instance` :

| Type | Instance | Remarque |
|---|---|---|
| `Int`, `Long` | exacte | un dépassement lève `ArithmeticException` |
| `Double`, `Float` | virgule flottante | `Float` additionne en précision float |
| `BigInteger`, `BigDecimal` | précision arbitraire | `BigDecimal` n'arrondit jamais |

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

- Pour un autre type, écrivez votre propre `instance Numeric[Short] { ... }` avec les quatre méthodes.
- Une seconde instance pour un type du tableau, comme `instance Numeric[Int]`, donne E0097.
- Le code Java obtient une instance par `Numeric.forInt()`, `forLong()`, `forDouble()`, `forFloat()`, `forBigInteger()` ou `forBigDecimal()`.
- `Stats::sum` ne l'utilise pas encore (RFC #2760).

<!-- en: 1811f71962 -->
## Vos propres traits

Les classes de types ne se limitent pas aux nombres : définissez tout trait dont vous avez besoin :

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
## Limites actuelles

La première version se concentre sur les cas courants :

- Traits à un seul paramètre (`trait C[T]`).
- Bornes de contexte sur les fonctions et les méthodes (`def f[T: C]`) ; une borne sur une *classe* générique (`class Box[T: C]`) est acceptée par la syntaxe, mais pas encore vérifiée.
- Les méthodes d'un trait s'appellent explicitement par `Trait[T]::method(...)` ; la forme UFCS `value.method(...)` n'est pas encore disponible.
- Les instances portent sur des types concrets (`instance Numeric[Integer]`), et non paramétrés (`instance Numeric[List[T]]`).
- `Numeric` est le seul trait intégré ; il n'y a pas encore de `Eq`/`Ord` intégrés.
- L'accès direct à un trait d'un autre paquet, comme `Numeric[Int]::zero()` pour celui qui est intégré, donne E0003 pour l'instant (#2962). Appelez-le plutôt depuis une fonction contrainte.
