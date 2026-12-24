<!-- en: 1466db9c49 -->
# Linguagem de programação Onion

![Build Status](https://github.com/onion-lang/onion/actions/workflows/build.yml/badge.svg?branch=main)

**Scripts que crescem e viram programas.** Onion é uma linguagem de tipagem estática que roda na JVM e chama Java diretamente.

- **Comece com um arquivo.** `onion hello.on` verifica os tipos e executa. Um `main` com tipos já é uma linha de comando com `--help`.
- **Faça crescer até virar um projeto.** `onion init` adiciona um manifesto e testes, e `onion add` traz bibliotecas do Maven. A linguagem continua a mesma.
- **Entregue.** [`onion package`](tools/project-cli.md#onion-package) gera um único jar que roda só com Java.

<!-- en: 31c2a15e2b -->
## Principais recursos

- **Tipagem estática** - Encontra erros na compilação, com inferência de tipos local
- **Segurança contra null** - Tipos anuláveis (`T?`), chamadas seguras (`?.`) e indexação segura (`?[]`), Elvis (`?:`), asserção de não nulo (`!!`), conversões inteligentes e genéricos que distinguem tipos anuláveis
- **Tipos de dados** - Registros (genéricos e desestruturáveis), enums com dados e casamento de padrões com verificação de exaustividade em hierarquias seladas
- **Registros bidirecionais** - Uma única declaração `record ... from re"..." derive!(Json, Yaml)` gera leitura e escrita, inclusive em JSON e YAML, nas *duas* direções
- **Especificações em tempo de compilação** - O compilador executa os predicados `ensures result` durante a compilação, então invariantes como `parse∘format == id` são verificadas pela máquina
- **Classes concisas** - Construtores primários: `class Point(val x: Int, val y: Int)`
- **Classes de tipos** - `trait` / `instance` com passagem de dicionários para genéricos com restrições (`sum[T: Numeric]`)
- **Orientação a objetos** - Classes, herança, interfaces e sobrecarga de métodos
- **Elementos funcionais** - Expressões lambda, closures e funções de primeira classe
- **Composição monádica** - Notação do para os tipos Option, Result e Future
- **Programação assíncrona** - Tipo Future embutido, com combinadores funcionais
- **Interoperabilidade com Java** - Acesso direto a bibliotecas e frameworks Java
- **Alvo JVM** - Compila para bytecode eficiente da JVM
- **Sintaxe concisa** - Código limpo e legível, com suporte a lambda no fim da chamada

<!-- en: a82f5f74c7 -->
## Exemplo rápido

```onion
// Hello World
println("Hello, World!")

// Class definition with inheritance
class Calculator extends JFrame conforms ActionListener {
  var result: Long

  public:
    def this {
      // Constructor logic
      this.result = 0L;
    }

    def calculate(x: Long, y: Long): Long {
      return x + y;
    }
}

// Lambda expressions
val filter: String -> Boolean = (line: String) -> {
  return line.startsWith("ERROR");
}

// Pattern matching with match
val value = 3
value match {
  case 0 | 1 | 2 =>
    println("Low")
  case 3 | 4 | 5 =>
    println("Medium")
  case _ =>
    println("High")
}

// Do notation for monadic composition
val result: Option[Int] = do[Option] {
  x <- parseNumber("42")
  y <- parseNumber("10")
  yield x + y
}

// Async programming with Future
val future: Future[String] = Future::async { fetchData() }
future.map { data -> processData(data) }
      .onSuccess { result -> println(result) }

// Null safety with safe call operator
val name: String? = getUserName()  // Nullable type
val upper: Object? = name?.toUpperCase()  // Safe call - returns null if name is null
val display: String = name ?: "unknown"  // Elvis operator for default value
```

<!-- en: 8db648a689 -->
## Primeiros passos

- [Guia de instalação](getting-started/installation.md) - Instale o Onion no seu sistema
- [Tutorial Olá, mundo](getting-started/hello-world.md) - Seu primeiro programa em Onion
- [Início rápido](getting-started/quick-start.md) - O essencial da linguagem
- Vindo de [Java](guide/from-java.md), [Kotlin](guide/from-kotlin.md) ou [Python](guide/from-python.md) - O que se escreve de outro jeito

<!-- en: 19d98fe2b1 -->
## Guia da linguagem

- [Visão geral](guide/overview.md) - Filosofia e projeto da linguagem
- [Sintaxe básica](guide/basic-syntax.md) - Variáveis, operadores e expressões
- [Variáveis e tipos](guide/variables-and-types.md) - Sistema de tipos e anotações de tipo
- [Segurança contra null](guide/null-safety.md) - Tipos anuláveis (`T?`) e o operador de chamada segura (`?.`)
- [Controle de fluxo](guide/control-flow.md) - if, while, for, foreach, match e a notação do
- [Funções](guide/functions.md) - Definição de funções e expressões lambda
- [Expressões lambda](guide/lambda-expressions.md) - Closures e a sintaxe de lambda no fim da chamada
- [Classes e objetos](guide/classes-and-objects.md) - Programação orientada a objetos
- [Herança](guide/inheritance.md) - Subclasses e implementação de interfaces
- [Coleções](guide/collections.md) - Listas, mapas e operações encadeadas embutidas
- [Classes de tipos](guide/type-classes.md) - `trait`, `instance` e genéricos com restrições
- [Interoperabilidade com Java](guide/java-interop.md) - Como usar bibliotecas Java
- [Shapes](guide/shapes.md) - Fronteiras com nome: ler, escrever e saber todos os motivos de uma falha de leitura
- [Scripts](guide/scripting.md) - Literais re""/file"", derive!, verificações na compilação, pipelines e linha de comando automática

<!-- en: 88af174a84 -->
## Trabalhando com Onion

- [Testes](guide/testing.md) - Testes, dublês, servidores e regras verificadas na compilação
- [Depuração](guide/debugging.md) - Relatórios de erro, pontos de parada e programas que travam
- [Bancos de dados](guide/database.md) - Registros a partir de SQL, transações, pools e testes
- [Em produção](guide/production.md) - Docker, configurações, logs, métricas, verificações de saúde e uma parada limpa
- [Guia de estilo](guide/style.md) - Nomes, formatação e qual forma escolher

<!-- en: 43798aeac5 -->
## Exemplos

- [Visão geral](examples/overview.md) - Coleção de programas de exemplo
- [Programas básicos](examples/basic.md) - Olá, mundo; arrays, laços e entrada/saída
- [Exemplos orientados a objetos](examples/oop.md) - Classes, herança, interfaces e delegação
- [Programação funcional](examples/functional.md) - Lambdas, closures, recursão, notação do e Future
- [Scripts e linha de comando](examples/scripting.md) - Argumentos, execução de processos e arquivos
- [JSON e HTTP](examples/json-http.md) - Leitura de JSON/YAML e o básico do cliente HTTP
- [Assincronia e concorrência](examples/async.md) - Futures, composição assíncrona e notação do
- [Tratamento de erros](examples/error-handling.md) - Option, Result e padrões de validação

<!-- en: e584aa913b -->
## Ferramentas

- [Compilador (onionc)](tools/compiler.md) - Compila arquivos-fonte Onion para arquivos .class
- [Executor de scripts (onion)](tools/script-runner.md) - Executa scripts Onion diretamente (compila e executa)
- [CLI de projetos (onion new/build/run/test/clean)](tools/project-cli.md) - Projetos com vários arquivos, com convenção em vez de configuração
- [REPL](tools/repl.md) - Console interativo para experimentar
- [Integração contínua](tools/github-actions.md) - Instale o Onion no GitHub Actions e verifique cada push

<!-- en: 7fb9521d8b -->
## Referência

- [Especificação da linguagem](reference/specification.md) - Especificação completa do Onion
- [Biblioteca padrão](reference/stdlib.md) - IO, Option, Result, Future e mais
- [Arquitetura do compilador](reference/compiler-architecture.md) - Como o compilador funciona
- [Códigos de erro](reference/error-codes.md) - Erros de compilação comuns e como corrigi-los
- [Efeitos](reference/effects.md) - O vocabulário de efeitos, a tabela de efeitos e `--effects`
- [Por dentro do compilador](compiler/tail-call-optimization.md) - Otimização de chamadas de cauda

<!-- en: f6a55f6c84 -->
## Como contribuir

- [Guia de desenvolvimento](contributing/development.md) - Como contribuir com o Onion
- [Compilar a partir do código-fonte](contributing/building.md) - Construa o compilador a partir do código-fonte
- [Lançamentos](RELEASING.md) - Processo de lançamento de versões

<!-- en: bc9b663c75 -->
## Notas de projeto

- [Classes de tipos](design/type-classes.md) - `trait`/`instance`, coerência e passagem de dicionários
- [Projeto dos genéricos](GENERICS_DESIGN.md) - Genéricos baseados em apagamento de tipos
- [Padrão de qualidade](quality-bar.md) - Indicadores mensuráveis de qualidade prática

<!-- en: 8aff2b2923 -->
## História do projeto

O Onion começou em Java, em 2005. Hoje o compilador, as ferramentas, os testes e o sistema de build são escritos em Onion, e o compilador compila o próprio código. A biblioteca de execução também é Onion.

1. **Análise sintática** - O parser do Onion, escrito à mão, produz uma AST sem tipos.
2. **Reescrita** - Normalização e transformação da AST
3. **Verificação de tipos** - Inferência de tipos, resolução de nomes e de sobrecargas, e construção da AST com tipos
4. **Otimização de chamadas de cauda** - Transforma recursão direta em laços
5. **Otimização de recursão mútua** - Transforma grupos `@TailRecursive` em máquinas de estados
6. **Geração de código** - Gera bytecode diretamente da AST com tipos, por meio do ASM
7. **Verificação de contratos** - Executa verificações, como predicados com amostras, sobre as classes geradas

<!-- en: dbec3506a8 -->
## Comunidade

- [Repositório no GitHub](https://github.com/onion-lang/onion)
- [Registro de issues](https://github.com/onion-lang/onion/issues)
- [Guia de contribuição](contributing/development.md)

<!-- en: 37b54a9e16 -->
## Licença

O Onion é software de código aberto. Veja [LICENSE](https://github.com/onion-lang/onion/blob/main/LICENSE) para mais detalhes.

Este software inclui software desenvolvido pela [Apache Software Foundation](http://www.apache.org/).
