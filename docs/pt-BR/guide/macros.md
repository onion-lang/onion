<!-- en: aa765fafcc -->
# Macros

Uma macro em Onion é uma **definição de sintaxe**. Ela diz qual é a aparência do uso, que tipo tem cada parte e o que significa. Você pode usá-la sem saber em que ela se expande.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

Execute com `onion main.on`: o módulo `timing` é encontrado em `timing.on`, ao lado.

<!-- en: eb071df627 -->
## Ler uma definição

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Parte | Significado |
|---|---|
| `NAME` | dá nome à sintaxe, para `import syntax` e para outros padrões |
| `[T]` | parâmetros de tipo, deduzidos em cada uso |
| `PATTERN` | exatamente a aparência de um uso |
| `RESULT` | o tipo de um uso |
| `TEMPLATE` | a expressão que ela representa |

Em um padrão, `name:Kind` é uma variável e `"word"` é escrito como está.

| Espécie | Aceita |
|---|---|
| `Expr[T]` | uma expressão do tipo `T`, avaliada uma única vez |
| `Literal[T]` | um literal do tipo `T` |
| `Type[T]` | um tipo, como `Class[T]`: `make!(User)` |
| `Name` | um nome novo, entregue ao bloco por `with` |
| `Block[T]` | um `{ ... }` com um valor do tipo `T` |
| `Loop[T]` | um `{ ... }` que o modelo executa em um laço: `break` e `continue` agem sobre esse laço |
| o nome de uma sintaxe | somente aquela forma: `limit:seconds` aceita `1s`, não uma variável |

Há duas formas de uso:

- **Uma expressão e uma palavra**, como `1s` ou `500ms`. É uma expressão comum e tem precedência maior que `+`. As duas ficam na mesma linha.
- **`name!( ... )`**, seguido de um bloco quando o padrão tem um.

<!-- en: 406e154b9b -->
## Blocos

Acrescente uma segunda sintaxe a `timing.on`. Ela executa o bloco de novo quando ele lança uma exceção:

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

`return`, `break` e `continue` dentro de um bloco agem sobre o **seu** código, não sobre o modelo:

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` dá ao bloco uma variável com o nome escolhido por quem usa a macro:

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Os nomes de um modelo e os do local de uso nunca entram em conflito, mesmo quando são iguais.

<!-- en: c685e07f86 -->
## Erros

Um uso incorreto é um erro no lugar em que você o escreveu, antes de qualquer expansão:

| Escrito | Erro |
|---|---|
| `"3"s` | E0123: esperava-se Expr[Int], mas isto é Literal[String] |
| `retry!(3 time) { }` | E0123: esperava-se "times", mas isto é `time` |
| `println(1s)` sem a importação | E0124, com a linha a acrescentar |

Uma definição pode acrescentar sua própria mensagem. Definições com o mesmo nome são tentadas de cima para baixo:

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` agora diz "Write a unit: 3s or 500ms." (E0127).

<!-- en: a3422decaa -->
## Examinar o que foi escrito

Um modelo pode escolher pelo tipo sintático de um argumento. A escolha é feita durante a compilação:

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Um caso nomeia `Literal[T]`, `Name` ou uma sintaxe: `case t: seconds =>`.
- Uma guarda `if` compara o valor do literal. Ela não pode chamar suas funções.
- `case _` é obrigatório. Um ramo que é `error("...")` rejeita o uso (E0127).

`x.text` é o texto-fonte de um argumento:

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` falha com "failed: xs.size == 3".

<!-- en: a477da1841 -->
## Importar

- `import syntax { timing.seconds }` traz uma sintaxe, e `timing.*`, todas.
- A linha vem depois de `import { ... }`.
- O módulo `a.b` é procurado nos arquivos que você compila, depois em `a/b.on` ou `b.on` ao lado do arquivo que importa e, por fim, no classpath.
- Um módulo compilado carrega sua sintaxe, então um jar ou uma dependência do projeto funciona do mesmo jeito.
- Uma sintaxe não pode ser usada no arquivo que a define.
- Quando dois módulos oferecem a mesma forma, o uso é um erro (E0125). Uma importação por nome tem prioridade sobre `.*`.

<!-- en: f8edea6e06 -->
## Regras para uma definição

O compilador verifica uma definição mesmo que ninguém a use (E0126, ou os erros de tipo habituais).

- A palavra que termina uma expressão é um único identificador. Não pode ser um sufixo numérico: `3d` é um Double.
- Entre duas variáveis vem uma palavra ou uma vírgula.
- Um modelo não pode usar `return`, `this`, `super` nem um rótulo de laço.
- Um modelo menciona seu bloco uma única vez. Para executá-lo de novo, coloque-o em um laço.
- Um modelo só usa membros públicos, e nenhuma classe `internal`: ele é executado dentro de outros módulos.
- Um modelo não pode ler um `val` ou `var` de nível superior do seu arquivo. Funções podem ser usadas.
- `Name` e `Type` só podem aparecer dentro de `name!( ... )`.

<!-- en: fd6bff8b87 -->
## No editor

O servidor de linguagem mostra o padrão ao passar o cursor, leva de um uso à sua definição e completa as formas importadas e suas palavras. Uma sintaxe em si não pode ser renomeada ali.
