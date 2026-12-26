<!-- en: b887ec83ad -->
# Arquitetura do compilador

O compilador do Onion transforma arquivos `.on` em bytecode da JVM em sete fases. Ele é escrito em Onion.

<!-- en: c2585966fd -->
## Visão geral

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` executa as fases em ordem. Uma fase que encontra erros interrompe a compilação. Uma fase que falha de forma inesperada é relatada como `I0000`, com o nome da fase.

Para ver o tempo de cada fase, compile com `--profile-compile`.

<!-- en: 88821731d4 -->
## Onde está o código-fonte

O compilador está em duas árvores, porque o [build](../contributing/building.md#how-the-build-works) compila uma antes da outra:

| Árvore | O que contém |
|---|---|
| `src/main/onion/onion/compiler/` | O scanner, as duas árvores sintáticas, a busca de classes, os valores de erro |
| `src/main/onion-late/onion/compiler/` | As fases em si |

Os caminhos abaixo partem de `onion/compiler/` em uma das duas.

<!-- en: 9fd482972c -->
## Fase 1: análise sintática

O analisador é de descida recursiva e escrito à mão. Ele lê os tokens de `parser/OnionScanner.on` e constrói a AST sem tipos, definida em `AST.on`.

A gramática está dividida entre os arquivos de `parser/`:

| Arquivo | O que analisa |
|---|---|
| `TypeParser.on` | Tipos e parâmetros |
| `LiteralParser.on` | Números e strings |
| `ExpressionParser.on` | Operadores, chamadas, lambdas |
| `StatementParser.on` | Blocos, fluxo de controle, padrões |
| `DeclarationParser.on` | Funções, tipos, membros |
| `OnionFastParser.on` | O arquivo inteiro e suas importações |

Quando o analisador falha, `OnionSourceParsing.on` o executa de novo em modo de recuperação. Essa execução reúne vários erros de sintaxe, e não só o primeiro.

<!-- en: 9676dbb48f -->
## Fase 2: reescrita

`rewrite/OnionRewriting.on` transforma a sintaxe conveniente em uma mais simples, antes de qualquer tipo ser conhecido:

| O que se escreve | Onde é transformado |
|---|---|
| `main` com parâmetros, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Instâncias de traits | `TraitRewriting.on` |
| Um `enum` com `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Fase 3: tipagem

`typing/TypingRun.on` faz quatro passagens por todos os arquivos:

1. `OnionHeaderPass.on` registra as classes, interfaces, records, enums e aliases.
2. `OnionOutlinePass.on` resolve membros, supertipos e parâmetros de tipo.
3. `TypingBodyPass.on` verifica os corpos de métodos e construtores, e infere os tipos.
4. `OnionDuplicationPass.on` encontra membros duplicados e métodos que o apagamento de tipos torna iguais.

Depois ele verifica os efeitos e os contratos. O resultado é a AST com tipos, definida em `TypedAST.on`: toda expressão tem um tipo e todo nome aponta para o que significa.

Arquivos de `typing/` que vale a pena conhecer:

| Arquivo | O que faz |
|---|---|
| `OnionExpressionDispatch.on` | Envia cada espécie de expressão ao código que determina o tipo dela |
| `OnionNameResolution.on` | Encontra o tipo que um nome significa |
| `MethodResolution.on` | Escolhe entre sobrecargas |
| `GenericMethodTypeArguments.on` | Infere os argumentos de tipo de uma chamada |
| `OnionMethodCalls.on` | Determina o tipo das chamadas de método |

As classes são buscadas por `ClassTable.on`; as variáveis locais, por `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Fase 4: otimização de chamadas de cauda

`optimization/OnionTailCallOptimization.on` transforma em laço um método que chama a si mesmo em posição de cauda. O método precisa ser um que nada possa sobrescrever: private, static, final ou de uma classe que nada possa estender.

<!-- en: 2afd6b3975 -->
## Fase 5: otimização da recursão mútua

`optimization/OnionMutualRecursionOptimization.on` transforma em um único laço um grupo de métodos `@TailRecursive` que chamam uns aos outros. Ele avisa com `W0016` quando um grupo não atende às condições.

<!-- en: 1b7f753a7e -->
## Fase 6: geração de código

`backend/asm/OnionCodeGeneration.on` grava os arquivos de classe com a biblioteca [ASM](https://asm.ow2.io/). Eles rodam no Java 17 ou posterior.

| Arquivo em `backend/asm/` | O que faz |
|---|---|
| `OnionCodeVisitor.on` | Envia cada nó da AST com tipos ao código que o emite |
| `MethodEmitter.on` | Grava um método |
| `OnionLocalSlots.on` | Atribui slots às variáveis locais |
| `AsmUtil.on` | Mapeia os tipos do Onion para os da JVM |

<!-- en: 4a30e2176c -->
## Fase 7: verificação de contratos

`verification/OnionContractChecks.on` executa partes do programa que acabou de compilar:

- um contraexemplo de uma cláusula `history`;
- um predicado com `ensures result`, com valores de amostra;
- cada `Shape`: o que ele imprime deve ser lido de volta como o mesmo valor.

Só é executado código sem efeitos externos.

<!-- en: 162a4d4b9f -->
## Resultados e erros

`OnionCompiler.on` é a porta de entrada para as ferramentas. `compile` retorna um `CompilationOutcome`:

- `Success(classes)`: os arquivos de classe, em memória;
- `Failure(errors)`: uma lista de `CompileError`.

`compileDetailed` também fornece os avisos, os tempos e as árvores.

`CompilationReporter.on` imprime um erro com o código, o lugar e, muitas vezes, uma dica:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Códigos de erro](error-codes.md) explica todos os códigos.

<!-- en: dc785b21c2 -->
## As ferramentas

Os comandos compartilham o compilador. Seus pontos de entrada estão em `src/main/onion-late/onion/tools/`:

| Comando | Arquivo |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, que executa um script por meio de `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` mantém as classes de um script em memória e as carrega por meio de `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Auto-hospedagem

Um compilador escrito em sua própria linguagem precisa de uma cópia mais antiga de si mesmo para começar. Essa cópia é a semente, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` verifica se o novo compilador reproduz seus próprios arquivos de classe byte a byte.

<!-- en: 83ffe8871c -->
## Próximos passos

- [Especificação da linguagem](specification.md) - Detalhes da linguagem
- [Compilar a partir do código-fonte](../contributing/building.md) - Construir o compilador
- [Guia de desenvolvimento](../contributing/development.md) - Mudar o compilador
