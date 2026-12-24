<!-- en: 69d107ead3 -->
# Visão geral dos exemplos

Este capítulo traz exemplos práticos de programas em Onion que mostram vários recursos da linguagem e padrões de programação.

<!-- en: 2a2ceffcb7 -->
## Programas de exemplo

Todos os exemplos estão no diretório `run/` do repositório do Onion.

<!-- en: 19d2911712 -->
### Programas básicos

- [Hello World](basic.md#hello-world) - Saída simples
- [Arrays](basic.md#arrays) - Manipulação de arrays
- [Entrada do usuário](basic.md#user-input) - Ler a entrada

<!-- en: 08d4ee40f5 -->
### Exemplos orientados a objetos

- [Classes e objetos](oop.md#classes-and-objects) - Fundamentos da orientação a objetos
- [Herança](oop.md#inheritance) - Estender classes
- [Interfaces](oop.md#interfaces) - Implementar interfaces

<!-- en: 84f18d4ab0 -->
### Programação funcional

- [Expressões lambda](functional.md#lambda-expressions) - Funções anônimas
- [Closures](functional.md#closures) - Capturar variáveis
- [Recursão](functional.md#recursion) - Algoritmos recursivos

<!-- en: 27c761c8b3 -->
### Casos práticos

- [Scripts e linha de comando](scripting.md) - Argumentos, execução de processos, leitura e gravação de arquivos
- [JSON e HTTP](json-http.md) - Leitura de JSON/YAML, noções de cliente HTTP
- [Assincronia e concorrência](async.md) - Futures, composição assíncrona, notação do
- [Tratamento de erros](error-handling.md) - Option, Result, padrões de validação

<!-- en: cc749e2e5d -->
## Executar os exemplos

<!-- en: 428f5d09ae -->
### Com o executor de scripts

```bash
cd run
onion Hello.on
```

<!-- en: 17daae6b3b -->
### Compilar e executar

```bash
onionc Hello.on
java -cp "/path/to/onion.jar:." HelloMain
```

Os comandos de `Hello.on` viram a classe `HelloMain`. `onion.jar` está no diretório em que o Onion foi instalado. No Windows, escreva `;` no lugar de `:`.

<!-- en: 1a6edeabfd -->
## Índice de exemplos

| Arquivo | Descrição | Assuntos abordados |
|------|-------------|----------------|
| `Hello.on` | Hello World | Entrada e saída básicas |
| `Array.on` | Operações com arrays | Arrays, laços |
| `StringCat.on` | Concatenação de strings | Strings, arrays |
| `ReadLine.on` | Entrada do usuário | Entrada e saída, strings |
| `List.on` | Listas dinâmicas | ArrayList, operador `<<` |
| `Foreach.on` | Laço foreach | Iteração, coleções |
| `Match.on` | Casamento de padrões | Expressão `match` |
| `LineFilter.on` | Filtragem com lambdas | Lambdas, closures |
| `LineCounter.on` | Processamento de arquivos | Recursão, entrada e saída |
| `Factorial.on` | Recursão | Funções recursivas |
| `Primes.on` | Crivo de Eratóstenes e fatoração | Arrays de booleanos, laços for/while |
| `Delegation.on` | Padrão de delegação | Interfaces, forward |
| `Calculator.on` | Calculadora com interface gráfica | Swing, tratamento de eventos |
| `Bean.on` | Padrão JavaBean | Serialização, getters/setters |
| `OrderReport.on` | Um fluxo de dados maior | Registros, enums, operações encadeadas em coleções |
| `DeptReport.on` | Agrupamento e agregação de CSV | Csv, registros, `groupBy`, Stats |
| `ExprEval.on` | Avaliador de expressões | Interfaces, polimorfismo |
| `AdtExpr.on` | Avaliador de expressões como enum ADT | `case` de um `enum`, `match`, exaustividade |
| `StatsApp.on` | Processamento estatístico | Genéricos, métodos de extensão |
| `TodoManager.on` | Gerenciador de tarefas | Registros, enums, métodos de extensão |
| `ShapeProcessor.on` | Formas geométricas | Herança, métodos de extensão |
| `TextAnalyzer.on` | Estatísticas de texto | Métodos de extensão de String/List |
| `WordStats.on` | Estatísticas de frequência de palavras | Strings, `countBy`, registros |
| `LogSummary.on` | Análise de logs a partir de um shape | `record ... from re"..."`, `countBy` |
| `ConfigApp.on` | Linha de comando e arquivo de configuração | Args, YAML, `derive!(Yaml)` |
| `JsonApiClient.on` | Cliente JSON e HTTP | Http, Json, registros |
| `AsyncDownloader.on` | Futures concorrentes | Future, notação do |
| `ShellPipeline.on` | Pipeline de processos do shell | Proc, leitura e gravação de arquivos |
| `ResultValidation.on` | Validação com erros | Option, Result |
| `StaticImports.on` | Importação de métodos estáticos | `import { Class::method }` |
| `UnitConverter.on` | Conversor de unidades de linha de comando | Métodos de extensão, Args |
| `SetOperations.on` | Álgebra de conjuntos | Métodos de `Set` (união, interseção, diferença) |
| `PrimitivePredicate.on` | Filtragem com um predicado de tipo primitivo | `java.util.function.Predicate[Int]`, `removeIf` |
| `PrimitiveFunctionalInterfaces.on` | Interfaces funcionais do Java com tipos primitivos | `Predicate`, `Supplier`, `Function` com argumentos de tipo primitivos |
| `SortWithPrimitiveComparator.on` | Ordenação com um comparador de tipo primitivo | `java.util.Comparator[Int]`, ponte para lambdas primitivas |
| `CollectionUtilities.on` | Utilitários para mapas e listas | Métodos de `Map` (`mapValues`), ordenação própria |
| `FizzBuzz.on` | O clássico FizzBuzz | Laços, módulo, condicionais |
| `Fibonacci.on` | Fibonacci recursivo e iterativo | Recursão, laços, `Timing` |
| `DataClass.on` | Demonstração de `equals`/`hashCode`/`copy` em registros | Registros, `toString`, `copy` |
| `Bidirectional.on` | Um registro, todas as direções | `from re"..."`, `derive!(Json, Yaml)`, `ensures result` |
| `CsvProcessor.on` | Leitura de cabeçalhos CSV e agregação | `Csv::parseWithHeader` |
| `CliArgsDemo.on` | Leitura manual de argumentos | `onion.Args` |
| `FileWordCounter.on` | Contagem de palavras de um arquivo | Leitura de arquivos, `BufferedReader` |
| `Generics.on` | Classe genérica Box | Classes genéricas, parâmetros de tipo |
| `PairSample.on` | Classe genérica Pair | Classes genéricas, vários parâmetros de tipo |
| `Extension.on` | Métodos de extensão em um tipo embutido | Blocos `extension` |
| `NullSafety.on` | Tipos anuláveis e navegação segura | `T?`, operador de chamada segura `?.` |
| `ValVarInference.on` | Inferência de tipos com `val`/`var` | Inferência local de tipos, mutável e imutável |
| `PrimitivePrint.on` | Imprimir valores primitivos | `IO::println`/`IO::print` |
| `FunctionTypesSample.on` | Parâmetros de tipo função | Tipos função, lambdas |
| `JavaCollectionsSample.on` | Interoperabilidade com coleções do Java | `java.util.ArrayList`, `Collections` |
| `JavaGenerics.on` | Interoperabilidade com genéricos do Java | `java.util.ArrayList[String]` |
| `GuessNumber.on` | Jogo de adivinhar o número | `BufferedReader`, fluxo de controle |
| `TodoApp.on` | Lista de tarefas interativa no terminal | `ArrayList`, entrada e saída pelo console |
| `HttpJsonClient.on` | Cliente HTTP e JSON | `onion.Http` |
| `RegexLogParser.on` | Leitura de linhas de log | Padrões de expressão regular `re"..."` em `match` |
| `RecordLaws.on` | Regras de um registro, verificadas na compilação | `ensures result` em um `static def` |
| `SchemePrefix.on` | Literais com prefixo definidos pelo usuário | Literais de string sem escapes `prefix"..."` |
| `ShapeFirst.on` | Passeio pelos scripts a partir de shapes | `re"..."`, encadeamento, notação do, linha de comando automática |
| `FixedWidthDemo.on` | Instância de `Shape` escrita pelo usuário | `onion.Shape`, Outcome/Defect, `printable` |
| `JsonYamlShapeDemo.on` | Shape JSON/YAML com nome em um registro | `shape name = json`/`yaml` |
| `ConfigEditDemo.on` | Edição de configuração sem perdas | Lens, `Residue`, preservação de comentários e ordem |
| `BrokenLogDemo.on` | Leitura de logs com falhas parciais | `onion.Shape`, `Outcome::values`/`defects` |
| `ToolDemo.on` | Programa de linha de comando derivado de uma declaração `tool` | `tool`, capacidades, `--help`/`--contract`/`--plan` |
| `ArchiveDemo.on` | Compactar e descompactar zip, ida e volta com gzip | `onion.Archive` |

<!-- en: 64374b13fb -->
## Trilha de aprendizado

<!-- en: 352073fab0 -->
### Iniciante

1. Comece com `Hello.on` - Sintaxe básica
2. Experimente `Array.on` - Estruturas de dados
3. Explore `Foreach.on` - Iteração

<!-- en: 339f59edb9 -->
### Intermediário

1. Estude `Factorial.on` - Recursão
2. Aprenda com `LineFilter.on` - Lambdas
3. Leia `Bean.on` - Padrões orientados a objetos
4. Experimente `UnitConverter.on` - Métodos de extensão e argumentos

<!-- en: 750008ab2d -->
### Avançado

1. Analise `Calculator.on` - Programação de interfaces gráficas
2. Entenda `Delegation.on` - Padrões de projeto
3. Examine `LineCounter.on` - Processamento de arquivos

<!-- en: 5c60492c7e -->
### Prático

1. `ConfigApp.on` - Crie um carregador de configuração para a linha de comando
2. `JsonApiClient.on` - Leia JSON e chame APIs HTTP
3. `AsyncDownloader.on` - Execute tarefas ao mesmo tempo
4. `ShellPipeline.on` - Coordene comandos do shell
5. `ResultValidation.on` - Trate erros de forma funcional

<!-- en: f428f63719 -->
## Próximos passos

- [Programas básicos](basic.md) - Programas simples
- [Exemplos orientados a objetos](oop.md) - Código orientado a objetos
- [Programação funcional](functional.md) - Programação funcional
- [Scripts e linha de comando](scripting.md) - Linha de comando e automação de processos
- [JSON e HTTP](json-http.md) - Rede e formatos de dados
- [Assincronia e concorrência](async.md) - Programação concorrente
- [Tratamento de erros](error-handling.md) - Validação e erros
