<!-- en: cc47cf2bc1 -->
# Visão geral da linguagem

**Scripts que crescem e viram programas.** Onion é uma linguagem de tipagem estática que roda na JVM e chama Java diretamente.

Se você já escreveu Java, Kotlin ou Scala, a maior parte desta página vai parecer familiar: classes, interfaces, genéricos e lambdas funcionam como você espera. Esta página passa rápido por esse terreno para você chegar logo ao que é diferente.

<!-- en: a4292f086d -->
## Para que serve o Onion

Onion é para programas que começam pequenos e talvez não continuem assim. A linguagem é a mesma em todos os tamanhos:

| Etapa | O que você faz | O que você tem |
|---|---|---|
| Script | `onion report.on` | Um arquivo com os tipos verificados; um `main` tipado fornece opções e `--help` |
| Projeto | `onion init`, `onion test`, `onion add` | Vários arquivos, testes, bibliotecas do Maven |
| Lançamento | `onion package` | Um jar que roda só com Java |

Veja [Scripts](scripting.md) para a primeira etapa e a [CLI de projetos](../tools/project-cli.md) para as outras duas.

<!-- en: 161115a6e2 -->
## Lendo dados externos

Tanto scripts quanto serviços leem texto de fora. A maioria das linguagens entrega uma `String` na fronteira (uma linha de log, um corpo JSON, um argumento de linha de comando) e deixa o resto com você. O Onion pede que você descreva essa fronteira uma vez e deriva dessa única descrição a leitura, a escrita, o relato de falhas e a CLI.

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

Um log de mil linhas com cinco corrompidas dá a você 995 registros **e** as cinco linhas que não puderam ser lidas. A maioria das ferramentas dá 995 registros e nenhum sinal de que as outras cinco existiam.

Essa ideia é explicada em [Shapes](shapes.md). Tudo a seguir é a linguagem comum.

<!-- en: acae06ca32 -->
## Objetivos de projeto

1. **Uma linguagem para todos os tamanhos** - um script vira projeto sem ser reescrito
2. **Segurança de tipos estática** - encontra erros na compilação sem deixar de ser concisa
3. **Fronteiras honestas** - uma falha ao ler dados externos é um valor que diz onde e por quê
4. **Interoperabilidade com Java** - use qualquer biblioteca Java sem adaptadores
5. **Verificado na compilação** - predicados marcados com `ensures result` são executados durante a compilação
6. **Desempenho da JVM** - um ambiente de execução maduro, sem outra máquina virtual para instalar

<!-- en: 151398199e -->
## Características da linguagem

<!-- en: aafcba754a -->
### Tipagem estática

Toda variável e toda expressão têm um tipo conhecido na compilação:

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

O sistema de tipos inclui:
- Tipos primitivos: `Int`, `Long`, `Double`, `Float`, `Boolean`, `Byte`, `Short`, `Char`
- Tipos de referência: classes e interfaces
- Tipos de array: `Type[]`
- Tipo nulo: tratamento especial para valores `null`
- Tipo inferior: `Nothing` para expressões que não retornam

<!-- en: 1c93b55d80 -->
### Orientação a objetos

Onion oferece suporte completo à programação orientada a objetos:

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

Recursos:
- **Classes** - Encapsulamento de dados e comportamento
- **Herança** - Herança simples de classes, implementação de várias interfaces
- **Polimorfismo** - Sobrescrita e sobrecarga de métodos
- **Controle de acesso** - Visibilidade pública ou privada
- **Interfaces** - Contratos abstratos

<!-- en: 9a23d6d805 -->
### Elementos funcionais

Embora seja principalmente orientada a objetos, a linguagem Onion inclui recursos de programação funcional:

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

Recursos:
- **Expressões lambda** - Funções anônimas com a sintaxe `(params) -> { body }`
- **Closures** - Funções que capturam variáveis do escopo ao redor
- **Funções de primeira classe** - Funções como valores por meio das interfaces `Function0` a `Function10`

<!-- en: cfb1f49d72 -->
### A JVM como destino

Onion compila diretamente para bytecode da JVM:

- Os arquivos `.class` compilados são classes comuns da JVM
- Podem ser empacotados em JARs junto com classes Java
- Herda as características de desempenho da JVM
- Acesso a todo o ecossistema Java

<!-- en: fe13ae686a -->
### Interoperabilidade com Java

Acesso direto e sem atrito ao Java:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

Pontos principais:
- Importe classes Java com `import { }`
- Crie objetos Java com `new`
- Chame métodos Java normalmente
- Implemente interfaces Java
- Estenda classes Java
- Use `::` para acessar métodos estáticos

<!-- en: 497e26b67d -->
## Modelo de compilação

O compilador do Onion segue uma arquitetura de várias fases:

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### Modos de compilação

1. **Compilação de arquivos** (`onionc`) - Produz arquivos `.class`
2. **Execução de scripts** (`onion`) - Compila na memória e executa imediatamente
3. **REPL interativo** (`onion repl`) - Avalia expressões de forma interativa

<!-- en: 05a2f2643c -->
## Destaques da sintaxe

<!-- en: 9ef152a93b -->
### Campos com `val` / `var`

Declare campos com `val` (imutável) ou `var` (mutável) e acesse-os com `this.field`:

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### Anotações de tipo com `:`

Os tipos vêm depois de dois-pontos. Declarações locais podem omitir o tipo quando há um valor inicial:

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### Acesso estático com `::`

Métodos e campos estáticos usam `::`:

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

As importações estáticas padrão deixam alguns membros de classe disponíveis sem `::` (por exemplo, `println("Hello")` de `onion.IO`). O conjunto padrão é pequeno de propósito: funções auxiliares puras e `onion.IO` como única exceção para o console. Assim, uma linha com efeitos parece ter efeitos: `Files::readText`, `Http::get`, `DateTime::now` e `System::exit` precisam ser escritos com o nome da classe, ou importados explicitamente com `import { onion.Files::* }` (uma classe inteira) ou `import { java.lang.System::exit }` (um membro). A lista fica em `src/main/resources/onion/default-static-imports.txt`.

<!-- en: 96a9e816ba -->
### Conversão de tipos com `as`

Conversões de tipo usam o operador `as`:

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### Casamento de padrões com `match`

Casamento de padrões no estilo do switch:

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## O que muda em relação ao Java?

| Recurso | Java | Onion |
|---------|------|-------|
| Declaração de campos | `Type field` | `val/var field: Type` |
| Declaração de variáveis | `Type variable` | `val/var variable[: Type] = value` |
| Acesso estático | `Class.method()` | `Class::method()` |
| Conversão de tipos | `(Type) value` | `value as Type` |
| Sintaxe de lambda | `(x) -> x + 1` | `x -> x + 1` |
| Casamento de padrões | `switch` (Java 14+) | `match` |
| Acrescentar a uma lista | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## Limitações atuais

1. **Robustez** - O compilador mantém a exigência de não travar nem compilar errado com um fuzzer de mutação, um acervo de casos que reproduzem falhas e testes de correção da geração de código; se mesmo assim você encontrar uma falha ou uma compilação incorreta, envie um exemplo mínimo que a reproduza
2. **Genéricos com apagamento de tipos** - Não há informação de tipos em tempo de execução; os argumentos de tipo são invariantes (sem variância nem curingas)
3. **Otimização de chamadas de cauda** - Cobre a autorrecursão direta e a mútua, não o estilo geral de passagem de continuação
4. **Diagnósticos** - Alguns erros são informados em uma fase mais tardia do que o ideal

Os exemplos do diretório `run/` foram verificados: compilam e executam corretamente.

<!-- en: 09b2a7b422 -->
## Próximos passos

- [Sintaxe básica](basic-syntax.md) - Aprenda os fundamentos
- [Classes e objetos](classes-and-objects.md) - Programação orientada a objetos
- [Interoperabilidade com Java](java-interop.md) - Como trabalhar com bibliotecas Java
