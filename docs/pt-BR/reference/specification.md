<!-- en: 2b9b93955e -->
# Especificação da linguagem

Esta página resume a sintaxe e a semântica do Onion conforme implementadas pelo compilador atual. A autoridade em sintaxe é o analisador, `OnionFastParser.on`.

<!-- en: fe2f18f744 -->
## Estrutura léxica

<!-- en: aacfefb60c -->
### Palavras-chave

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

Uma palavra-chave pode ser usada como identificador entre crases: `` `class` ``.

Dois grupos dispensam as crases onde não podem ser palavras-chave:

- `type`, `record`, `instance` e `forward` são nomes, a menos que uma declaração venha em seguida: `val type = 1`, `record Token(type: Kind)`, `foreach record in rows { }`.
- Qualquer palavra-chave, exceto `class`, `this`, `super` e `new`, é um nome depois de `.`, `?.` ou `::`, e depois de `def` com uma assinatura: `p.or(q)`, `token.type()`, `Thread::yield()`, `def is(kind: Kind): Boolean`.

`self` continua reservada, mas foi aposentada: usá-la é o erro E0117. Escreva `this` para a instância atual.

<!-- en: aac8b38130 -->
### Identificadores

- Começam com uma letra ou sublinhado, seguidos de letras, dígitos ou sublinhados
- Diferenciam maiúsculas de minúsculas

<!-- en: 4149cd9a83 -->
### Literais

**Literais inteiros** (o sublinhado pode agrupar dígitos em qualquer literal numérico):
- Decimal: `42`, `1_000_000`
- Hexadecimal: `0xFF`, `0xFF_FF`
- Binário: `0b1010`, `0b1010_1010`
- Octal: `077`

O sufixo escolhe o tipo: `B` (Byte), `S` (Short), `L` (Long); inteiros sem sufixo são `Int`.

**Ponto flutuante:** `3.14`, `1.23e10`, `1_234.5`. O padrão é `Double`; `f`/`F` dá `Float` e `D` indica `Double` explicitamente.

**Strings:** `"text"` com os escapes habituais; `"""..."""` para várias linhas. A interpolação insere expressões com `#{expr}` (literais de string aninhados são permitidos dentro dela). `#{expr,8}` completa o valor até 8 colunas, alinhado à direita; `#{expr,-8}` alinha à esquerda. `#{expr:.2f}` formata um número: veja [Format](stdlib.md#format-module).

**Caracteres:** `'A'`, `'\n'`. **Booleanos:** `true`, `false`. **Nulo:** `null`.

**Literais de coleção:** `[1, 2, 3]` cria um `List`; `["a": 1, "b": 2]` cria um `Map` que mantém a ordem de inserção; `[:]` é o mapa vazio.

**Intervalos:** `a..b` (inclusivo) e `a..<b` (exclusivo), que podem ser percorridos com `foreach` sem criar uma coleção. Dois `Int` formam um `onion.Range`; intervalos com limites `Long`, `Char` e `LocalDate` também podem ser percorridos, e os de qualquer outro tipo ordenado só respondem a `in`: veja [intervalos de outros valores](stdlib.md#ranges-of-other-values).

<!-- en: 81438b58a8 -->
## Sistema de tipos

<!-- en: 40440dd8d8 -->
### Tipos primitivos

| Tipo | Tamanho |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | Inteiros de 8/16/32/64 bits |
| `Float` / `Double` | IEEE 754 |
| `Char` | Unicode de 16 bits |
| `Boolean` | `true`/`false` |

Nomes com inicial maiúscula indicam os primitivos; as classes invólucro estão disponíveis como `JByte`, `JInteger`, `JDouble` etc. A conversão para o invólucro onde se espera `Object`/`Number` é automática.

<!-- en: 698272662e -->
### Tipos de referência

- **Tipos de classe ou interface**, inclusive genéricos aplicados: `List[String]`, `Box[T]`
- **Tipos de array**: `T[]`, `T?[]` (elementos anuláveis), multidimensionais `T[][]`
- **Tipos de função**: `Int -> Int`, `(Int, Int) -> String`
- **Tipos anuláveis**: `T?`, descritos abaixo
- **Tipo nulo** (o tipo de `null`) e **tipo vazio** (expressões que não retornam, como `return`/`throw`/`break`/`continue`)

<!-- en: 2d97681940 -->
### Tipos anuláveis e segurança contra null

`T` não pode conter `null`; `T?` pode. `T → T?` é ampliado implicitamente; `T? → T` exige extrair o valor:

- `x?.member`: chamada segura, com o resultado ampliado para anulável
- `xs?[i]`, `xs?[1..3]`: indexação segura
- `x ?: default`: Elvis; quando a alternativa não pode ser null, o resultado deixa de ser anulável
- `x!!`: asserção de não nulo (lança `NullPointerException` quando é null)
- Conversões inteligentes: `if x != null { ... }` restringe variáveis locais imutáveis e parâmetros que nunca recebem atribuição; verificações com `is` restringem do mesmo modo, e `!(cond)` troca o ramo que é restringido
- O mesmo vale para um caminho que dá sempre o mesmo valor, como `task.due()`: componentes de registro e campos `val`, a partir de uma variável local imutável, de `this` ou de um `val` estático. `a?.b() != null` restringe tanto `a` quanto `a.b()`
- Atribuir o literal `null` a um tipo não anulável gera um aviso (W0012)
- `Object` aceita qualquer valor anulável (é o tipo do topo, como `Any` em Scala)

<!-- en: 2d0155a2ca -->
### Genéricos

Genéricos baseados em apagamento, com a sintaxe `[]`: `class Box[T]`, `def first[T](xs: List[T]): T`, `record Pair[A, B](first: A, second: B)`. Os curingas `?`, `? extends T` e `? super T` são aceitos em argumentos de tipo.

Tipos primitivos podem ser argumentos de tipo. Internamente eles são convertidos para o invólucro (`Int` -> `Integer`), então código Onion pode implementar interfaces genéricas de Java, como `Comparator[Int]`, com parâmetros de tipo primitivo. O compilador gera os métodos ponte necessários entre a assinatura apagada com invólucros e a implementação primitiva.

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

A nulabilidade dos parâmetros de tipo segue o Kotlin:

- Um `[T]` simples aceita argumentos de tipo anuláveis (`Box[String?]`); dentro do corpo genérico, não se pode acessar diretamente os membros de um valor do tipo `T` (E0057) até restringi-lo com `?.`, `?:`, `!!` ou uma verificação de null
- `[T extends B]` restringe `T` a tipos não anuláveis e permite o acesso direto; `[T extends B?]` volta a admitir anuláveis, com o limite `B`
- Variáveis de tipo de classes Java são *de plataforma*: permissivas nos dois sentidos

<!-- en: 0faf91adc8 -->
### Conversões de tipo

A ampliação (`Byte → Short → Int → Long → Float → Double`, `Char → Int`) é automática. A redução exige `as`:

```onion
val i: Int = (3.14 as Int)
```

`as` também é a conversão de referências: `(obj as JButton).getText()`. `expr is Type` testa o tipo em tempo de execução.

<!-- en: bd0612b2e9 -->
## Declarações

<!-- en: f56d9f4804 -->
### Variáveis

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### Funções

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

Na chamada, argumentos podem ser passados por nome (`f(b = 2, a = 1)`); parâmetros omitidos recebem o valor padrão. Métodos, construtores e registros aceitam argumentos nomeados e valores padrão. Os argumentos são avaliados na ordem em que estão escritos.

<!-- en: 1b62c73e46 -->
### Classes

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**Construtores primários:** parâmetros `val`/`var` declaram campos públicos (final ou mutáveis), atribuídos automaticamente, ou campos com o acesso escrito antes deles (`private val key: String`). Parâmetros comuns só existem no construtor: `extends Super(args)` e os inicializadores dos campos de instância os leem, os métodos não (E0002). O corpo da classe é opcional.

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**Construtores secundários** são declarados com `def this` e delegam a outro construtor da classe com `: this(...)`. Em uma classe com construtor primário (uma lista de parâmetros, argumentos em `extends` ou ambos), todo secundário precisa delegar a ele (E0087), exceto um único `def this { ... }` sem parâmetros, executado depois dos inicializadores dos campos em cada construção; só o primário chama o construtor da superclasse e guarda os campos dos parâmetros `val`/`var`. Uma classe sem primário pode declarar construtores `def this`, que chamam implicitamente o construtor sem argumentos da superclasse.

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

Os membros são privados por padrão; as seções `public:` / `protected:` / `private:` definem a acessibilidade. Um membro `internal` não é afetado pela seção: ele só é visível em seu módulo e, na JVM, é privado do pacote, como um tipo `internal`. Um membro ou classe Java sem modificador de acesso também só pode ser usado no módulo que tem o nome de seu pacote. `static def` declara métodos estáticos; `static val`, constantes. Os inicializadores de campos rodam na ordem de declaração, depois que o construtor primário guarda seus parâmetros, e só no construtor primário. Nos argumentos de `: this(...)` ou `extends B(...)` não se pode ler `this` nem um campo (E0090); um ciclo de delegação é rejeitado (E0088); registros e enums não podem declarar outro construtor (E0089). Um registro pode declarar um `def this { ... }` sem parâmetros nem `return`: ele roda no construtor canônico, sobre os componentes, antes que sejam guardados.

<!-- en: 4afc9a3101 -->
### Interfaces

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

Métodos com corpo são compilados como métodos padrão da JVM. `sealed interface` limita as implementações à unidade de compilação e ativa a verificação de exaustividade em `match`. O arquivo de classe lista os subtipos, como em Java. Por isso um `match` em outro módulo também é verificado, e uma classe ou lambda de lá não pode implementar a interface (E0018).

<!-- en: 61a9ad3897 -->
### Tipos de anotação

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

Isto declara um tipo de anotação para uso em código Java e em reflexão.

- Um componente é um primitivo, `String`, `Class`, um enum, outra anotação ou um array unidimensional de um desses.
- Um valor padrão é um literal, ou uma lista de literais para um array.
- `on` lista nomes de `java.lang.annotation.ElementType`. Omita-o para permitir qualquer declaração.
- `retention` é `SOURCE`, `CLASS` ou `RUNTIME` (o padrão).

Qualquer outra coisa é E0120. Código Onion ainda não pode escrever uma anotação dessas em suas próprias declarações.

<!-- en: df3af3af3e -->
### Tipos aninhados

O corpo de uma classe, registro ou enum pode declarar tipos `class`, `record`, `interface` e `enum` em qualquer seção de acesso. O corpo de uma interface ou de um trait também pode; seus tipos aninhados são públicos:

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

Um tipo aninhado é estático: não guarda uma instância do hospedeiro nem vê seus parâmetros de tipo. Dentro do hospedeiro (e dos tipos aninhados nele), seu nome simples é resolvido primeiro; fora dele, é `Host.Name`. Ele é compilado como a classe membro `Host$Name`. Um tipo aninhado escrito em uma seção `private:`, ou antes da primeira seção, só pode ser nomeado dentro do tipo mais externo que o contém (E0015). Os casos de um enum `case` aninhado ficam aninhados no mesmo hospedeiro que o enum.

<!-- en: 646182625b -->
### Registros

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

Os componentes viram campos final privados com *métodos* de acesso públicos (`p.x()`); `equals`/`hashCode`/`toString`/`copy` são gerados. `copy` aceita clones completos e cópias parciais por posição e por nome (`p.copy(y = 9)`). Registros são desestruturados em `val (a, b) = p` e em padrões de `match`.

Um registro também pode ter um corpo `{ ... }` de métodos (de instância, fábricas estáticas, auxiliares privados e operadores), como uma classe ou um enum. Um membro antes da primeira seção de acesso é privado, como em uma classe. Os métodos veem os métodos de acesso gerados:

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

O corpo também pode declarar campos. Um `static val` é uma constante do tipo do registro (`Fraction::ZERO`). Um campo de instância é inicializado depois que os componentes são guardados, em toda construção, inclusive em `copy`. Ele não é um componente: `equals`, `hashCode`, `toString`, `copy` e os padrões o ignoram, e um campo com o nome de um componente é E0009.

<!-- en: 6a7068fd9d -->
#### Registros com padrão (`from re"..."`)

Um registro pode obter um analisador com tipos se receber um literal de expressão regular logo depois da lista de componentes (antes dos supertipos de `conforms`). `from` é uma palavra-chave contextual: só é reconhecida quando seguida imediatamente de um literal de expressão regular, então continua servindo como identificador comum:

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

Dois métodos estáticos são gerados:

- `Access::parse(s: String): Access?`: correspondência ANCORADA da string inteira. Cada grupo de captura é convertido para o tipo declarado de seu componente, e o registro é devolvido em caso de sucesso. Se não houver correspondência **ou** uma conversão falhar (por exemplo, um `status` não numérico), devolve `null`, que combina bem com as conversões inteligentes e o operador Elvis.
- `Access::parseAll(text: String): List[Access]`: divide `text` em linhas, analisa cada uma, descarta os `null` e devolve as correspondências.

Os tipos de componente aceitos são os escalares `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, um enum, um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` de qualquer um deles. O número de grupos de captura deve ser igual ao de componentes, e a expressão regular deve ser válida. As duas coisas são verificadas na compilação (número diferente é **E0060**, expressão malformada é **E0059**), e um tipo de componente não aceito é **E0061**.

<!-- en: ec0302bea4 -->
#### `shape`: uma fronteira com nome para um registro

Uma cláusula `shape name = re"..."`, escrita dentro do corpo entre chaves de um registro, gera um método estático que devolve um `Shape[R]`: uma correspondência entre texto e registro que é um valor como outro qualquer e pode funcionar nos dois sentidos. `shape` é uma palavra-chave contextual, reconhecida só nesta posição, então continua servindo como identificador comum.

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

Um shape também pode ler um documento estruturado em vez de uma linha, quando se indica um formato no lugar de um padrão:

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

Aqui os nomes dos componentes são as chaves do documento. Uma chave ausente e um valor de tipo errado são defeitos, e um documento malformado informa a linha em que falhou. Um nome de formato desconhecido é **E0076**.

Os componentes de um shape `json`, `yaml` ou `toml` podem ir além dos escalares: um enum; um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID` ou `URI`; um registro ou enum com `case` que declare um shape assim (lido pelo seu primeiro shape json ou, na falta dele, pelo primeiro yaml ou toml); `List[T]` e `Map[String, T]` de todos eles; e `T?` de qualquer um, o que significa que a chave pode faltar ou ser `null`. Uma chave ausente recebe o valor padrão do componente, se houver, também em `config`. Um defeito dentro de uma estrutura traz o seu caminho (`actions[2].owner`), e `jsonSchema()` descreve como JSON Schema os documentos que um shape `json` lê. Um shape `config` ou de expressão regular não aceita listas, mapas nem registros aninhados (**E0061**, que nomeia a cláusula).

Um registro pode ter **vários** shapes, de qualquer formato. Em um shape de expressão regular, os tipos dos componentes, o número de grupos (**E0060**) e a expressão (**E0059**) são verificados como em `from`.

O que um shape oferece e `from` não:

- **Uma falha é um valor com posição.** `parse` devolve `Outcome[R]`, e cada defeito diz de onde veio. Quando o texto inteiro não corresponde, o `path` do defeito é vazio. O `parse` de `from` devolve `null` para qualquer falha.
- **Todos os campos ruins de uma vez.** Ler `"abc,def"` como dois `Int` relata dois defeitos.
- **Nenhuma linha perdida.** `eachLine` devolve um `Outcome` por linha. `Outcome::values` dá as linhas lidas, e `Outcome::defects`, as que falharam, com seus números. `parseAll` descarta essas linhas.
- **Ele diz se consegue imprimir.** `canPrint()` é `false` quando o padrão não tem uma única forma de escrita, como com um separador `\s+`.

O shape é reconstruído a cada chamada, então guarde-o em um `val` ao ler muitas entradas. `onion.Shapes::regex` é a mesma construção como API comum, para um shape sobre um tipo que você não declarou.

<!-- en: be44eff58f -->
#### `derive!`: serialização derivada para registros

`derive!(Format, ...)` depois da lista de componentes de um registro faz o compilador escrever seus métodos de serialização. Vem depois de uma cláusula `from re"..."` e antes de `conforms`.

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

Os marcadores aceitos são **`Json`** e **`Yaml`**; um marcador desconhecido é **E0063**. Para cada marcador, o compilador gera dois métodos estáticos no registro:

| Marcador | Método gerado | Método gerado |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

Os métodos derivados são estáticos. Uma chamada sobre o valor, `v.toJson()`, executa `R::toJson(v)`, e o mesmo vale para `toYaml` e `toMap`. Um método, um componente ou uma extensão com esse nome tem prioridade. Em `record P(toJson: Int, n: Int) derive!(Json)`, `p.toJson()` é o método de acesso do componente e `P::toJson(p)` é o serializador.

`Json` também oferece `R::fromJsonList(s: String): List[R]`, e `Yaml` oferece `R::fromYamlList(s: String): List[R]`. Cada um lê uma lista no nível superior. Um elemento que não se encaixa é pulado. Um texto malformado, ou um nível superior que não é uma lista, dá uma lista vazia.

- `fromJson` e `fromYaml` devolvem `null` quando o texto não pode ser analisado ou um valor não pode ser convertido. Eles nunca lançam exceções.
- Para um componente NaN ou infinito, `toYaml` lança `IllegalArgumentException`, porque o YAML não consegue lê-lo de volta. `toJson` escreve `null` no lugar, e `fromJson` do resultado devolve `null`.
- Para valores finitos, a ida e volta dá o mesmo valor: `fromJson(toJson(v)) == v`.

Os tipos de componente aceitos são os escalares `String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, um enum, um valor de `java.time`, `BigDecimal`, `BigInteger`, `UUID`, `URI`, e `T?` de qualquer um deles. Uma data ou um enum é escrito como texto, e um `BigDecimal` como um número com todos os dígitos. Um componente de outro tipo é **E0062**. `derive!` pode conviver com `from re"..."` no mesmo registro; os dois recursos são independentes.

<!-- en: 2869c2b6ee -->
#### Predicados de contrato: verificações da especificação na compilação

Um `static def` que devolve `Boolean` e declara `ensures result` é um **predicado de contrato**. O compilador o executa durante a compilação (depois da verificação de tipos, com `--contracts check`, o padrão). Um predicado que falha é um **erro de compilação**, não de execução. No nível superior, o mesmo predicado é um `def` comum.

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**Sem parâmetros**: uma asserção concreta. O compilador a avalia e exige `true`. Se der `false` ou lançar uma exceção, a compilação falha com **E0113**.

**Com parâmetros**: uma propriedade. O compilador gera um conjunto de valores de amostra para cada parâmetro (valores limite, negativos e casos aleatórios) e executa o predicado com eles. Se alguma amostra o desmentir, a compilação falha com **E0113** e um relatório que inclui o contraexemplo e os `--contract-seed` / `--contract-samples` que o reproduzem. Os parâmetros podem ser dos tipos escalares aceitos por `derive!` (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`) ou do próprio tipo do registro. Um tipo de parâmetro que não pode ser amostrado também é E0113; nunca é pulado em silêncio.

Só `ensures result` por si marca um predicado. Uma função `Boolean` com outra pós-condição, como `ensures result == (x > 0)`, descreve a função e não é executada.

Um corpo de bloco termina com `return`; um corpo de expressão usa `= expr`:

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

A propriedade é verificada em toda compilação. Uma mudança no padrão que quebre a ida e volta faz a compilação falhar.

<!-- en: 2eca2ac649 -->
### Enums

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

Enums são compilados como enums da JVM: `name()`, `ordinal()`, `values()` e `valueOf(String)` funcionam. Parâmetros no estilo dos registros viram campos final com métodos de acesso. Membros depois da lista de constantes declaram métodos e campos; os que vêm antes da primeira seção de acesso são privados. Um `static val` é inicializado depois das constantes, e um do próprio tipo do enum (`static val first: Color = Color::RED`) não é uma constante: `values()` e `match` não o incluem. Um parâmetro pode declarar um valor padrão (`enum Level(code: Int, tag: String = "")`); a constante que omite o argumento o recebe (`LOW(1)`), como em um registro. Argumentos podem ser nomeados, como em `new R(...)`: `HIGH(9, tag = "!")`. Um `match` sobre um enum verifica a exaustividade quando não há `case _`.

<!-- en: 58a5e1f5c5 -->
#### Tipos de dados algébricos (casos com `case`)

Quando se usa a palavra-chave `case`, cada caso declara seus próprios campos, e o `enum` vira uma soma de produtos (um ADT no estilo do Scala 3) em vez de um `java.lang.Enum` homogêneo:

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

Um enum com `case` é traduzido para uma `sealed interface` com um `record` por caso (os métodos do corpo do enum viram métodos padrão da interface), então valem a exaustividade (`E0042`) e os padrões de `match`. Casos com dados têm campos tipados e métodos de acesso; um caso único (`case Origin`) é um registro sem campos, criado com `new Origin()`. `Shape.Circle` indica o mesmo registro que `Circle`. Um enum assim é uma hierarquia selada, não um `java.lang.Enum`, então não tem `values()`/`valueOf()`/`ordinal()`. Misturar parâmetros compartilhados do enum com casos `case` é um erro de compilação (E0098), assim como um campo ou um `def this` em seu corpo (E0121).

Antes do primeiro caso, um enum assim pode declarar um shape JSON. A chave `type` contém o nome do caso, e os campos do caso ficam ao lado dela:

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- Cada caso segue as regras de um registro com um shape `json`, e também recebe esse shape.
- O shape `json` de um registro pode conter o enum, uma lista dele ou `Event?`.
- Um registro que se junta ao enum de fora do corpo dele (`conforms Event`) não está no shape: `printable` é `false` para ele, e `print` lança uma exceção.
- Outros formatos, enums genéricos, enums sem casos e um campo chamado `type` são **E0122**.

<!-- en: 0506654ac7 -->
### Extensões

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

Um bloco pode declarar parâmetros de tipo depois da palavra-chave; eles são visíveis no tipo receptor e em todos os métodos, e são deduzidos do receptor na chamada:

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

Arquivos compilados juntos veem as extensões uns dos outros. As de uma biblioteca compilada chegam a um arquivo que importa o módulo dela com um curinga ou que pertence ao mesmo módulo:

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` traz só a classe.
- Arquivos sem módulo veem as extensões de arquivos de classe sem módulo. Assim, os testes de um projeto veem as de seu `src/`.
- Sua própria extensão substitui a de uma biblioteca com o mesmo receptor e os mesmos parâmetros.
- Duas bibliotecas com a mesma extensão tornam a chamada ambígua (E0006).

<!-- en: 36a46c4ddb -->
### Definições de sintaxe

`syntax(name)` no nível superior de um arquivo define uma macro. Seu padrão dá a cada parte um tipo sintático, e cada uso é verificado com ele antes da expansão. As regras estão em [Macros](../guide/macros.md).

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- Outro arquivo a traz com `import syntax { timing.seconds }` ou `import syntax { timing.* }`, depois de seu `import { ... }`. Usá-la no arquivo que a define, ou sem a importação, é E0124.
- Um uso que não se encaixa no padrão é E0123, ou E0127 com a mensagem da própria definição.
- `import syntax` procura um módulo entre os arquivos compilados, ao lado do arquivo que importa ou no classpath.
- Um modelo da forma `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` escolhe seu ramo durante a compilação. `x.text` é o texto-fonte de um argumento.
- Uma definição que não pode funcionar é E0126. Uma importação errada ou ambígua é E0125.

<!-- en: 37387f7b6e -->
### Apelidos de tipos

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

Os apelidos continuam funcionando depois da compilação. `import { geo.* }` traz os do módulo `geo`, e `import { geo.Names }` ou `import { geo.Names as N }` traz um.

<!-- en: 4d1da67d22 -->
### Funções e valores de nível superior de uma biblioteca

`import { geo.* }` também traz as funções e os valores de nível superior do módulo `geo`. Um arquivo do mesmo módulo não precisa importar. Os nomes deste arquivo, as importações estáticas e os arquivos compilados com ele têm prioridade sobre os de uma biblioteca. Um `internal def` só é visível em seu módulo.

<!-- en: afb7f8ab93 -->
### Delegação

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` delega automaticamente ao membro os métodos da interface.

<!-- en: 8e2e58b817 -->
## Instruções e expressões

As estruturas de controle são expressões: um bloco vale sua última expressão, `if`/`match`/`try` produzem valores, laços valem `void`, e `return`/`throw`/`break`/`continue` têm o tipo vazio.

<!-- en: c2177e8939 -->
### Condicionais

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

É permitido atribuir dentro de uma condição entre parênteses: `while (line = reader.readLine()) != null { ... }`.

<!-- en: 7dd6f0297f -->
### Laços

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### match (casamento de padrões)

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` vem depois do valor: `value match { ... }`. Ele se liga com menos força que qualquer operador, então `a + b match { ... }` examina `a + b`.
- `|` separa alternativas. Uma alternativa não pode ligar um nome (E0100). Uma única guarda vale para todas. Ponha entre parênteses um valor que use `|`: `case (A | B) =>`.
- Um nome que começa com letra minúscula liga o valor. Um nome com inicial maiúscula, ou entre crases (`` case `limit` => ``), é comparado com ele. Dentro de um match sobre um enum, o nome de uma constante é sempre a constante.
- O corpo de um caso vai até o próximo `case`; a execução não continua no caso seguinte.
- `match` só é palavra-chave nesta posição, então um método ou uma variável pode se chamar `match`.

Em um match sobre interfaces `sealed` e enums, a exaustividade é verificada (E0042) quando não há `case _`; um match exaustivo pode ser usado como expressão.

Padrões de expressão regular comparam uma `String` com um literal **ancorado** (a string inteira precisa corresponder) e ligam os grupos de captura como variáveis locais `String`; as guardas podem usá-los. Como o padrão é um literal, ele é validado na compilação: uma expressão malformada é E0059, e um número diferente de grupos e nomes é E0060.

<!-- en: f67298ebfe -->
### Exceções

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

Os recursos são fechados automaticamente na ordem inversa da declaração.

<!-- en: 0296fc406f -->
### Lambdas e valores de função

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Notação do

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` é traduzido para `e.bind((x) -> rest)`; uma ligação seguida diretamente do `yield e2` final vira `e.map((x) -> e2)`. Serve qualquer tipo com `bind`/`map` (métodos de instância ou de extensão): `Option`, `Result`, `Future`, `List` (compreensão) e tipos do usuário. Também funciona no nível superior de um script.

<!-- en: 6ba7d2ba8f -->
### Literais com prefixo

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

`prefix"raw"` significa a chamada `prefix("raw")`, com **qualquer identificador**. `re`, `file`, `http` e `duration` são funções de `onion.Resources`, que é importado por padrão. Defina uma função para ter seu próprio prefixo: `sql"SELECT ..."` chama `sql("SELECT ...")`. Para um valor que não é um literal, chame a função: `file(path)`.

- O corpo é texto bruto: uma barra invertida é só uma barra invertida. `\"` é uma aspa, e mantém a barra invertida.
- Não pode haver espaço entre o prefixo e a aspa.
- Uma palavra-chave nunca é um prefixo: `return"x"` significa `return "x"`.
- Um prefixo não definido dá o erro comum de método não encontrado.

<!-- en: 398cc22331 -->
#### Ler um recurso com um shape

`file"…"` tem métodos de leitura fixos: `text`, `lines`, `json`, `yaml`, `toml`, `xml`, `csv` e `csvRows`. `http"…"` tem `get`, `getJson`, `post`, `postJson`, `put` e `delete`. Para ler um recurso como um tipo seu, passe um shape a `read`:

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

Cada defeito nomeia o arquivo ou a URL. Um arquivo que não pode ser lido, ou uma requisição que falha, também é um defeito, e não uma exceção.

<!-- en: 7887b6d6d7 -->
### Operador de encadeamento

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` insere `e` como primeiro argumento; o lado direito pode ser o nome de uma função, uma chamada sem qualificação ou uma chamada de método ou de membro estático. Sua precedência fica entre a atribuição e `||`.

<!-- en: 7854909652 -->
### Operadores

Precedência (da maior para a menor):

1. Acesso a membros, acesso estático e indexação: `.` `?.` `::` `[]` `?[]`
2. Pós-fixados: `++` `--` `!!` e a conversão `as`
3. Unários: `!` `-` `+` `~`
4. Multiplicativos: `*` `/` `%`
5. Aditivos: `+` `-`
6. Deslocamentos: `<<` `>>` `>>>` (`<<` em coleções acrescenta)
7. Intervalo: `..` `..<`
8. Relacionais: `<` `>` `<=` `>=` `is` `in` `!in`
9. Igualdade: `==` `!=` (valor), `===` `!==` (referência)
10. E bit a bit: `&`
11. OU exclusivo bit a bit: `^`
12. OU bit a bit: `|`
13. E lógico: `&&`
14. OU lógico e Elvis: `||` `?:` (mesmo nível, da esquerda para a direita)
15. Atribuição: `=` e as compostas `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

Cada linha se liga com mais força que a seguinte: `6 | 1 & 2` é `6 | (1 & 2)`, não `(6 | 1) & 2`, e `a || b && c` é `a || (b && c)`, não `(a || b) && c`.

`==` em objetos é igualdade de valor (`equals`), e `null` só é igual a `null`; `===` compara referências. Dois números são comparados por valor, sejam quais forem seus tipos, também quando um deles pode ser null: um `Long?` que contém `1L` é igual a `1`. `<` `<=` `>` `>=` em um `Comparable` não anulável (String, BigDecimal, LocalDate, uma classe que segue `Comparable`) significam `a.compareTo(b) < 0` etc. `x in xs` significa `xs.contains(x)`, e `x !in xs` significa `!xs.contains(x)`; em um mapa, `contains` procura uma chave. `+` concatena strings quando um dos operandos é uma `String`.

<!-- en: 1fd3a8c68a -->
## Importações e módulos

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`, `java.lang.*`, `java.io.*` e `java.util.*` são importados por padrão. Importar individualmente uma classe desconhecida é um erro de compilação.

Quando várias importações oferecem o mesmo nome simples, vale a primeira destas:

1. uma classe de uma importação individual (`import { geo.Server }`)
2. uma classe Onion do próprio módulo do arquivo, ou de um módulo importado com curinga (`import { geo.* }`)
3. uma importação padrão, com `onion.*` primeiro
4. qualquer outra importação com curinga

Assim, `Server` é `geo.Server` depois de `import { geo.* }`. Um pacote Java não esconde uma importação padrão: depois de `import { java.nio.file.* }`, `Files` ainda é `onion.Files`. Importe `java.nio.file.Files as JFiles` para usar a outra.

<!-- en: 28b757ac7b -->
## Pontos de entrada

Para `onion`/`runScript`, o ponto de entrada é, nesta ordem: uma classe explícita com um método `main`; o método `main` da primeira classe; senão, a primeira instrução de nível superior. Instruções de nível superior, funções `def` e declarações `val`/`var` formam scripts implícitos; `args: String[]` está disponível.

<!-- en: 884d62f8fd -->
### CLI automática

Um `main` de nível superior cujos parâmetros são de tipos conversíveis da linha de comando (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte` ou um enum do mesmo módulo, lido pelo nome da constante) é chamado automaticamente com os argumentos lidos dela:

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- Um parâmetro sem valor padrão é posicional. Um que tem valor padrão vira uma opção `--name`, e um `Boolean`, uma chave liga/desliga.
- Um nome em camelCase também funciona em kebab-case: `makeSample` responde a `--make-sample` e `--makeSample`. Dois parâmetros com a mesma opção, como `parseURL` e `parseUrl`, são **E0093**.
- Os valores são convertidos para os tipos declarados. O valor padrão é calculado quando a opção está ausente. Um erro imprime uma linha de uso.
- Quando `main` devolve um `Int`, esse é o código de saída. `onion run` e um jar empacotado saem com `1` para qualquer valor diferente de zero.
- Tudo o que vem depois do arquivo do script na linha de comando do `onion` vai para o script.

Outras duas formas recebem arrays:

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- Um único `String[]` recebe a linha de comando como ela é.
- Um `String[]` no final reúne todos os argumentos depois dos obrigatórios.
- Qualquer um dos dois pode ser escrito `List[String]`, e então é uma lista.
- Um `String[]` desses em qualquer outra posição, ou com valor padrão, é **E0095**.

Uma `List[T]` de qualquer tipo conversível também pode ficar ao lado de opções, em um `main` e em um `tool`:

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- Sem valor padrão, ela recebe todos os argumentos posicionais restantes, que podem ser nenhum. Precisa ser o último parâmetro sem valor padrão; caso contrário, é **E0095** (`main`) ou **E0081** (`tool`).
- Com valor padrão, é uma opção que pode ser repetida. Os valores informados substituem o padrão.

<!-- en: 5a3be1b8df -->
## Arquivos de classe

<!-- en: b146e05378 -->
### Nomes de parâmetros e valores padrão

Uma classe compilada mantém os nomes de seus parâmetros e seus valores padrão. Uma chamada pode nomear os argumentos e omitir os que têm valor padrão:

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

A biblioteca calcula o valor padrão. Uma mudança nele passa a valer sem recompilar o programa que a usa.

<!-- en: 16d3742361 -->
### O atributo OnionSignature

Uma classe compilada mantém seus tipos anuláveis. Um `T?` em um tipo de retorno, parâmetro, campo ou argumento de tipo continua sendo `T?` quando outra compilação lê o arquivo de classe.

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

Nem um descritor da JVM nem o atributo `Signature` da JVM conseguem expressar `T?`. Por isso o compilador grava um atributo de arquivo de classe chamado `OnionSignature`:

- **Onde:** em um método, um construtor ou um campo.
- **Quando:** só quando o tipo do membro contém `?`. Os outros membros não recebem o atributo.
- **Conteúdo:** o texto da assinatura em UTF-8, que ocupa o atributo inteiro. Ele não contém índices do pool de constantes.

O texto é uma versão, dois-pontos e o tipo do membro:

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| Texto | Significado |
|------|---------|
| `?` antes de um tipo | anulável (`T?`) |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | uma classe, pelo seu nome interno na JVM |
| `<...>` depois do nome de uma classe | seus argumentos de tipo |
| `TName;` | uma variável de tipo; `!` antes dela significa restrita a não nulo |
| `[` | uma dimensão de array |
| `*`, `+T`, `-T` | os curingas `?`, `? extends T`, `? super T` |

Fora `?`, `!` e `N`, esta é a gramática de uma assinatura da JVM. `?I` é `Int?`.

| Declaração | Texto do atributo |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

A versão é `1`. Uma mudança que um leitor mais antigo não conseguiria entender recebe um novo número.

**Regra de reserva.** O atributo dá os tipos do membro só quando tudo isto é verdade:

1. o texto pode ser analisado e sua versão é conhecida;
2. todas as classes e variáveis de tipo nele são resolvidas;
3. seu apagamento é igual ao descritor do membro.

Caso contrário, o membro é lido de seu descritor e de `Signature`, exatamente como uma classe Java. Um atributo ruim nunca faz uma compilação falhar.

Um arquivo de classe de um compilador Onion mais antigo não tem o atributo. Seus parâmetros anuláveis ainda são lidos da anotação de parâmetro `onion.internal.Nullable` que aquele compilador gravava.

<!-- en: 7713322f88 -->
## Avisos

`--warn off|on|error` define o nível; `--Wno codes` silencia avisos específicos. Destaques: W0006, parâmetro não usado, e W0012, literal null indo para um tipo não anulável.

<!-- en: 38ff31d105 -->
## Limitações atuais

1. Os genéricos são apagados: não há informação de tipos em tempo de execução. Argumentos de tipo são invariantes, e os curingas fazem o papel da variância
2. A otimização de chamadas de cauda cobre a recursão direta e a mútua, não o CPS geral
3. Alguns diagnósticos ainda são emitidos mais tarde do que o ideal nas fases de compilação

O compilador mantém a exigência de não quebrar nem gerar código errado por meio de um fuzzer de mutações, uma coleção de reproduções de falhas e testes de correção do código gerado. Se mesmo assim você encontrar uma quebra ou um erro de compilação do código, envie um exemplo mínimo que o reproduza.

<!-- en: d521277095 -->
## Referência da gramática

`docs/grammar.txt` esboça a gramática. O analisador é `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`.

<!-- en: 56746b62df -->
## Próximos passos

- [Biblioteca padrão](stdlib.md) - Funções e classes embutidas
- [Arquitetura do compilador](compiler-architecture.md) - Como o compilador funciona
- [Exemplos](../examples/overview.md) - Exemplos de código
