<!-- en: 2c45f0b593 -->
# Compilador (onionc)

O comando `onionc` compila arquivos-fonte Onion em arquivos de classe da JVM.

<!-- en: 27f0dd6101 -->
## Uso

```bash
onionc [options] source files...
```

<!-- en: d3ad6f781e -->
## Opções

<!-- en: 9c709abea3 -->
### `-classpath <classpath>`

Define o classpath da compilação. Use quando seu código faz referência a bibliotecas Java externas ou a outras classes Onion já compiladas.

```bash
onionc -classpath lib/mylib.jar:lib/other.jar MyProgram.on
```

<!-- en: fd3f230e4a -->
### `-encoding <encoding>`

Indica a codificação de caracteres dos arquivos-fonte. O padrão é UTF-8 em todas as plataformas e JDKs (também no JDK 17, cuja codificação padrão é MS932 em um Windows configurado em japonês).

```bash
onionc -encoding UTF-8 MyProgram.on
```

<!-- en: 807e35d023 -->
### `-d <output directory>`

Define o diretório de saída dos arquivos de classe. Se não for indicado, as classes são gravadas no diretório atual.

```bash
onionc -d build/classes MyProgram.on
```

Os arquivos de classe são organizados pelo nome do módulo:
- Tipo Unix: `org/onion_lang/MyClass.class`
- Windows: `org\onion_lang\MyClass.class`

<!-- en: d78d211caf -->
### `-maxErrorReport <count>`

Limita o número de erros de compilação exibidos. Útil em projetos grandes com muitos erros.

```bash
onionc -maxErrorReport 10 MyProgram.on
```

<!-- en: f3aebf03d5 -->
### `-super <super class>`

Indica a classe que a classe sintetizada de um script de nível superior estende. Só faz sentido quando o arquivo não declara nenhuma classe.

```bash
onionc -super java.lang.Object MyScript.on
```

<!-- en: 5c30ebce3c -->
### `--verbose`

Mostra o tempo de cada fase da compilação (análise, reescrita, verificação de tipos, geração de código) durante a execução.

```bash
onionc --verbose MyProgram.on
```

<!-- en: 90b350455c -->
### `--dump-ast`

Escreve em stderr a AST analisada. Útil para depurar a sintaxe e a análise.

```bash
onionc --dump-ast MyProgram.on
```

<!-- en: c919c4df01 -->
### `--dump-typed-ast`

Escreve em stderr um resumo da AST com tipos (classes, campos, métodos).

```bash
onionc --dump-typed-ast MyProgram.on
```

<!-- en: 42853dd708 -->
### `--profile-compile`

Emite um perfil da compilação com o tempo por fase, o número de arquivos-fonte, o tamanho do classpath e o número de classes geradas.

```bash
onionc --profile-compile MyProgram.on
```

<!-- en: 4640442a00 -->
### `--profile-format <text|json>`

Escolhe o formato do perfil de compilação.

```bash
onionc --profile-compile --profile-format json MyProgram.on
```

<!-- en: 3bc02f59e2 -->
### `--profile-output <target>`

Grava o perfil de compilação em `stderr`, em `stdout` ou em um arquivo.

```bash
onionc --profile-compile --profile-format json \
       --profile-output target/profile.json \
       MyProgram.on
```

<!-- en: 80d3dabfcc -->
### `--warn <off|on|error>`

Controla os avisos. `error` os trata como erros de compilação.

```bash
onionc --warn error MyProgram.on
```

<!-- en: 5cc26906b7 -->
### `--Wno <codes>`

Silencia categorias específicas de avisos, por código ou por nome.

```bash
onionc --Wno W0001,unused-parameter MyProgram.on
```

Cada código aceita a forma `W####` ou o nome para `--Wno` mostrado abaixo. Uma descrição marcada como **(reservado)** corresponde a um código que o compilador aceita aqui, mas nunca emite: ainda não há nenhuma etapa que o detecte, então silenciá-lo não tem efeito.

| Código | Nome | Descrição |
|------|------|--------------|
| `W0001` | `unused-variable` | Variável não usada |
| `W0002` | `unused-import` | Importação não usada (reservado) |
| `W0003` | `unreachable-code` | Código inalcançável |
| `W0004` | `deprecated`, `deprecated-feature` | Recurso obsoleto (reservado) |
| `W0005` | `shadowed-variable` | Variável encoberta por outra |
| `W0006` | `unused-parameter` | Parâmetro não usado |
| `W0007` | `empty-block` | Bloco vazio (reservado) |
| `W0008` | `redundant-cast` | Conversão redundante (reservado) |
| `W0009` | `possible-null-deref`, `null-deref` | Possível desreferência de null (reservado) |
| `W0010` | `unnecessary-conversion` | Conversão de tipo desnecessária (reservado) |
| `W0011` | `unchecked-cast` | Conversão não verificada: a verificação em execução não consegue testar seus argumentos de tipo |
| `W0012` | `null-to-non-nullable` | null atribuído a um tipo não anulável |
| `W0013` | `suspicious-interpolation` | Sintaxe suspeita de interpolação de strings |
| `W0014` | `discarded-toplevel` | Comandos de nível superior ignorados porque há um main definido |
| `W0015` | `platform-unboxing` | Valor encaixotado da plataforma desencaixotado implicitamente para um primitivo não nulo |
| `W0016` | `ineffective-tail-recursive` | Há uma anotação `@TailRecursive`, mas o método ou seu grupo de recursão mútua não pôde ser otimizado |
| `W0017` | `malformed-effect-table` | A tabela de efeitos do jar de uma biblioteca está malformada e foi ignorada |
| `W0018` | `foreign-effect-entry` | A tabela de efeitos do jar de uma biblioteca cita classes de fora do jar; essas entradas foram ignoradas |
| `W0019` | `discarded-builder-result` | O resultado de um método construtor imutável, ou uma cópia alterada como `xs.sort()` ou `s.trim()`, é descartado, então a chamada não tem efeito |
| `W0020` | `extension-method-shadowed` | O nome e o número de parâmetros de um método de extensão coincidem com um membro existente, então a extensão nunca é chamada |
| `W0021` | `history-not-proved` | Um método pode quebrar uma history; o solucionador encontrou um contraexemplo |
| `W0022` | `shape-not-sampled` | O contrato de um Shape não foi verificado: não é possível gerar amostras do seu tipo de valor |
| `W0023` | `predicate-not-run` | A compilação não executou um predicado de contrato ou a verificação de ida e volta de um Shape: ele acessa o mundo externo ou não terminou a tempo |
| `W0024` | `history-not-checked` | Um método grava em um campo citado por uma history, e nenhuma verificação determinou se a history continua valendo |
| `W0025` | `override-breaks-contract` | Uma sobrescrita pode quebrar o contrato que herda; o solucionador encontrou um contraexemplo |
| `W0026` | `contract-not-enforced` | Uma cláusula de contrato não é exigida em execução por `--contracts runtime` |
| `W0028` | `ensures-not-proved` | Um método pode quebrar seu `ensures`; o solucionador encontrou um contraexemplo |
| `W0030` | `unmarked-nullable-overload` | Um método sem `override` difere de um herdado só por `?` ou pelo encaixotamento, então é uma sobrecarga, e não uma sobrescrita |
| `W0031` | `unknown-import-package` | Uma importação com curinga cita um pacote que não contém nenhuma classe |
| `W0032` | `top-level-val-other-entry` | Não é mais emitido: uma classe que lê um `val` de nível superior o encontra inicializado |
| `W0033` | `function-type-spelling` | Um tipo função está escrito como `Function1[A, B]`; escreva `A -> B` (`onion migrate` reescreve) |
| `W0034` | `split-by-pattern` | `split(".")` lê `.` como uma expressão regular; escreva `split(re"\.")` |
| `W0027` | `contract-trusted` | Um contrato é usado sem ser verificado (`@Trusted`) |

<!-- en: e6b545160f -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controla como são geradas as amostras de um predicado com parâmetros (um `static def` que declara `ensures result`). Uma amostra que falha informa as configurações que a produziram, então a execução pode ser repetida com exatidão; aumentar o número de amostras amplia a busca.

```bash
onionc --contract-samples 500 MyProgram.on
onionc --contract-seed 7 MyProgram.on
```

<!-- en: a118d76069 -->
### `--contracts <off|check|runtime>`

Aceita as cláusulas de contrato (`requires` e `ensures` em um método, `invariant` e `history` em uma classe) e as verifica estaticamente. É um recurso preliminar (RFC #2557). O padrão é `check`. Com `--contracts off`, uma cláusula é um erro que cita esta opção, então um contrato nunca é ignorado em silêncio.

`check` verifica os tipos das cláusulas e executa as verificações estáticas. **Nada é exigido quando o programa é executado.** `runtime` faz o mesmo e também mantém uma guarda para cada cláusula `requires`: quando uma é falsa, o método lança `onion.ContractViolation` (um `AssertionError`) antes de executar o corpo, com a cláusula e o método na mensagem. Ainda não há guardas para `ensures`, `invariant` e `history`. `verify` (provas) é um nome reservado: a linha de comando o recusa até que ele verifique algo.

```bash
onionc --contracts check MyProgram.on
```

<!-- en: f1e7ca0739 -->
### `--effects`

Escreve em stderr o conjunto de efeitos inferido de cada método compilado (`read write net exec env clock rand console unknown`; vazio significa puro).

```bash
onionc --effects MyProgram.on
```

<!-- en: 773f227052 -->
### `-g:none`

Deixa os nomes das variáveis locais fora dos arquivos de classe, para que fiquem menores. Um depurador ainda consegue avançar passo a passo pelo código, mas não mostra variáveis.

```bash
onionc -g:none MyProgram.on
```

<!-- en: ce5269c1b7 -->
### `--print-classpath`

Imprime o classpath com que executar as classes compiladas e termina sem compilar nada. A linha vai para stdout, separada com o separador de caminhos da plataforma (`:`, ou `;` no Windows), e contém, nesta ordem e uma só vez cada entrada:

1. o diretório de saída: o valor de `-d`, ou `.` quando não há nenhum, pois é onde `onionc` grava as classes;
2. as entradas de `-classpath`, quando indicado;
3. os jars a que levam as diretivas `//> using dep` dos arquivos dados, incluindo os transitivos (veja Dependências abaixo).

As diretivas são resolvidas exatamente como na compilação e com o mesmo cache, então consultar não custa nada a mais depois. O progresso dos downloads e os erros vão para stderr; uma diretiva malformada ou um arquivo ilegível termina com um código diferente de zero, sem imprimir o classpath.

```bash
onionc -d out Main.on
java -cp "$(onionc --print-classpath -d out Main.on)" Main
```

<!-- en: 214334d3e4 -->
## Dependências (`//> using dep`)

`onionc` lê as diretivas `//> using dep` e `//> using repository` dos arquivos que compila, exatamente como o [executor de scripts](script-runner.md): o mesmo analisador, a mesma regra de versões exatas, a mesma resolução e o mesmo cache do classpath. Os jars resolvidos, incluindo os transitivos, entram no classpath de compilação depois das entradas de `-classpath`.

```onion
//> using dep "com.google.code.gson:gson:2.11.0"

import { com.google.gson.Gson }

class ToJson {
public:
  static def of(value: Object): String { return new Gson().toJson(value) }
}
```

```bash
onionc -d out ToJson.on
```

Quando vários arquivos são compilados juntos, suas diretivas são **unidas**: uma biblioteca declarada por qualquer um deles está no classpath de todos, e os repositórios são consultados na ordem em que os arquivos e suas linhas os citam. O mesmo módulo em duas versões é um erro, estejam as duas declarações em um arquivo ou em dois, e o erro cita os dois arquivos. Um erro em uma diretiva interrompe `onionc` antes de compilar qualquer coisa.

`onionc` só compila: para executar as classes, os mesmos jars precisam estar no classpath de `java`. [`--print-classpath`](#--print-classpath) imprime esse classpath; um [projeto](project-cli.md) (`onion run`) ou o executor de scripts cuida disso para você.

<!-- en: 0d19ab4631 -->
## Exemplos

<!-- en: 05cbdf832f -->
### Compilação básica

Compilar um único arquivo:

```bash
onionc Hello.on
```

O arquivo de classe é gravado no diretório atual. Um arquivo que declara `class Hello` gera `Hello.class`. Um arquivo com comandos próprios gera `HelloMain.class`.

<!-- en: e97095ba33 -->
### Vários arquivos

Compilar vários arquivos-fonte:

```bash
onionc Person.on Employee.on Manager.on
```

<!-- en: 9d0fb69d31 -->
### Com diretório de saída

Organizar a saída:

```bash
onionc -d out/classes src/Main.on src/Utils.on
```

Os arquivos de classe aparecem em `out/classes/`.

<!-- en: d481e44220 -->
### Com classpath

Fazer referência a bibliotecas externas:

```bash
onionc -classpath lib/gson-2.8.jar:lib/commons-lang.jar \
       src/JsonParser.on
```

<!-- en: 769828c3cc -->
### Exemplo completo

```bash
onionc \
  -d build/classes \
  -classpath lib/external.jar \
  -encoding UTF-8 \
  -maxErrorReport 20 \
  src/*.on
```

<!-- en: 32e8559e3a -->
## Executar programas compilados

Depois de compilar, execute com Java. O programa precisa de `onion.jar`, que está no diretório em que o Onion foi instalado. No Windows, escreva `;` no lugar de `:`.

```bash
# Compile
onionc -d build Main.on

# Run with Java
java -cp "/path/to/onion.jar:build" Main
```

Para entregar um único JAR que rode com `java -jar`, crie um [projeto](project-cli.md) e use `onion package`. Ele coloca no JAR as bibliotecas e o ambiente de execução do Onion.

<!-- en: b44dc46271 -->
## Organização em módulos

O Onion usa nomes de módulo (pacotes) parecidos com os do Java:

**MyClass.on:**
```onion
module com.example.myapp

class MyClass {
  public:
    static def main(args: String[]): void {
      println("Hello")
    }
}
```

Compilar:
```bash
onionc -d build MyClass.on
```

Saída:
```
build/com/example/myapp/MyClass.class
```

Executar:
```bash
java -cp "/path/to/onion.jar:build" com.example.myapp.MyClass
```

<!-- en: 83f09968e4 -->
## Erros de compilação

Cada erro indica o arquivo, a linha e a coluna, seu código e a linha do programa. Muitas vezes há uma dica:

```text
$ onionc BadProgram.on
BadProgram.on:5:18: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  5 |     val n: Int = "a"
    |                  ~~~
BadProgram.on:6:13: [E0002] local variable count is not found.
  hint: `count` is a function. Call it with its arguments, or use it where a function type is written: `val f: A -> B = count`, `xs.map(count)`.
  6 |     println(count)
    |             ~~~~~
BadProgram.on:7:13: [E0005] a method applicable for P.getValue() is not found. Check spelling and argument types.
  7 |     new P().getValue()
    |             ~~~~~~~~~~
3 errors. Start with the first one.
```

`onion explain E0000` explica um código com um exemplo. Veja também os [códigos de erro](../reference/error-codes.md).

<!-- en: 6ee4e3b64f -->
## Compilação incremental

`onionc` compila todos os arquivos indicados a cada vez. Em projetos grandes, considere:

1. Transformá-lo em um [projeto](project-cli.md): `onion build` encontra sozinho os arquivos-fonte e as bibliotecas
2. Compilar as partes separadamente, como [descrito abaixo](#separate-compilation-and-linking)

<!-- en: 872cba92fc -->
## Integração com ferramentas de build

<!-- en: 3d5bf82102 -->
### Exemplo de Makefile

```makefile
SRC_DIR = src
OUT_DIR = build/classes
SOURCES = $(wildcard $(SRC_DIR)/*.on)

all: compile

compile:
	mkdir -p $(OUT_DIR)
	onionc -d $(OUT_DIR) $(SOURCES)

clean:
	rm -rf $(OUT_DIR)

run: compile
	java -cp "/path/to/onion.jar:$(OUT_DIR)" Main
```

<!-- en: de0889b17a -->
### Exemplo de script do shell

```bash
#!/bin/bash

SRC_DIR="src"
OUT_DIR="build/classes"
LIBRARY="lib/gson-2.11.0.jar"
ONION_JAR="/path/to/onion.jar"

mkdir -p "$OUT_DIR"

echo "Compiling Onion sources..."
onionc -d "$OUT_DIR" -classpath "$LIBRARY" "$SRC_DIR"/*.on

if [ $? -eq 0 ]; then
    echo "Compilation successful"
    echo "Running program..."
    java -cp "$ONION_JAR:$OUT_DIR:$LIBRARY" Main
else
    echo "Compilation failed"
    exit 1
fi
```

<!-- en: fded8ae9ad -->
## Saída do compilador

<!-- en: 90080937b7 -->
### Compilação bem-sucedida

A ausência de saída normalmente significa sucesso:

```bash
$ onionc Hello.on
$ ls
HelloMain.class  Hello.on
```

<!-- en: def7f6bd54 -->
### Erros de compilação

Erros e avisos são escritos na saída de erro padrão, e o código de saída não é 0. Havendo um erro, nenhum arquivo de classe é gravado.

<!-- en: c7a3b6f9d1 -->
## Compilação separada e ligação

As unidades do Onion podem ser compiladas separadamente e ligadas na carga por meio do classpath: não é preciso passar todos os arquivos em uma só chamada de `onionc`. Compile uma biblioteca e depois os clientes contra os arquivos `.class` gerados.

Compile primeiro a biblioteca:

```onion
// greeter/Greeter.on
class Greeter {
public:
  def this {}
  def greet(name: String): String = "Hello, " + name
}
```

```bash
onionc -d out/lib greeter/Greeter.on
```

Depois compile um cliente, colocando a saída da biblioteca no classpath:

```onion
// app/Main.on
class Main {
public:
  static def main(args: String[]): void {
    IO::println((new Greeter()).greet("Onion"))
  }
}
```

```bash
onionc -d out/app -classpath out/lib app/Main.on
```

A ligação é trabalho da JVM: execute com todos os diretórios de saída (e `onion.jar` como ambiente de execução) no classpath:

```bash
java -cp onion.jar:out/lib:out/app Main   # prints: Hello, Onion
```

Classes, interfaces, registros, enums, herança, membros estáticos **e tipos genéricos** atravessam os limites entre unidades. Um tipo genérico mantém seus parâmetros de tipo, porque `onionc` grava assinaturas genéricas da JVM no arquivo `.class`:

```bash
onionc -d out/lib Container.on            # class Container[T]
onionc -d out/app -classpath out/lib App.on   # new Container[String](x) resolves
```

Compile as unidades na ordem das dependências (uma unidade deve ser compilada depois das que ela cita). Não há cache de compilação incremental: recompile as unidades dependentes quando a API pública de uma mudar.

<!-- en: 5ad690b57d -->
## Próximos passos

- [Executor de scripts](script-runner.md) - Executar scripts Onion diretamente
- [REPL](repl.md) - Programação interativa
- [Compilar a partir do código-fonte](../contributing/building.md) - Construir o compilador
