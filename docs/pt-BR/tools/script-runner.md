<!-- en: cb639ffce9 -->
# Executor de scripts (onion)

O comando `onion` compila e executa arquivos-fonte Onion diretamente na memória, sem criar arquivos `.class`.

<!-- en: 8129b272ec -->
## Uso

```bash
onion [options] source_file [program arguments]
```

<!-- en: d3ad6f781e -->
## Opções

<!-- en: 6825b00600 -->
### `-classpath <classpath>`

Define o classpath de compilação e execução.

```bash
onion -classpath lib/mylib.jar MyScript.on
```

<!-- en: e6054f2b3f -->
### `-encoding <encoding>`

Indica a codificação de caracteres dos arquivos-fonte. O padrão é UTF-8.

```bash
onion -encoding UTF-8 MyScript.on
```

<!-- en: 44d2ab6d1c -->
### `-maxErrorReport <count>`

Limita o número de erros de compilação exibidos.

```bash
onion -maxErrorReport 10 MyScript.on
```

<!-- en: af606d3650 -->
### `-super <super class>`

Indica a classe que a classe sintetizada de um script de nível superior estende. Só faz sentido quando o arquivo não declara nenhuma classe.

```bash
onion -super java.lang.Object MyScript.on
```

<!-- en: a4fef9621a -->
### `--verbose`

Mostra o tempo de cada fase da compilação (análise, reescrita, verificação de tipos, geração de código) antes de executar o script.

```bash
onion --verbose MyScript.on
```

<!-- en: 54431641ab -->
### `--dump-ast`

Escreve em stderr a AST analisada antes de executar o script.

```bash
onion --dump-ast MyScript.on
```

<!-- en: a28a04f91c -->
### `--dump-typed-ast`

Escreve em stderr um resumo da AST com tipos (classes, campos, métodos) antes de executar o script.

```bash
onion --dump-typed-ast MyScript.on
```

<!-- en: 91664f11f1 -->
### `--profile-compile`

Emite um perfil da compilação antes de executar o script.

```bash
onion --profile-compile MyScript.on
```

<!-- en: fba10e21f5 -->
### `--profile-format <text|json>`

Escolhe entre texto e JSON para o perfil.

```bash
onion --profile-compile --profile-format json MyScript.on
```

<!-- en: 059a245730 -->
### `--profile-output <target>`

Grava o perfil de compilação em `stderr`, em `stdout` ou em um arquivo.

```bash
onion --profile-compile --profile-format json \
      --profile-output target/script-profile.json \
      MyScript.on
```

<!-- en: 64fc08097a -->
### `--warn <off|on|error>`

Controla os avisos. `error` os trata como erros de compilação.

```bash
onion --warn error MyScript.on
```

<!-- en: 5c09e574d1 -->
### `--Wno <codes>`

Silencia categorias específicas de avisos, por código ou por nome.

```bash
onion --Wno W0001,unused-parameter MyScript.on
```

<!-- en: 54583c1024 -->
### `--contract-seed <n>` / `--contract-samples <n>`

Controla como são geradas as amostras de um predicado com parâmetros (um `static def` que declara `ensures result`). Uma amostra que falha informa as configurações que a produziram, então a execução pode ser repetida com exatidão; aumentar o número de amostras amplia a busca.

```bash
onion --contract-samples 500 MyScript.on
```

<!-- en: 6b57343456 -->
### `--contracts <off|check|runtime>`

Aceita as cláusulas de contrato (`requires` e `ensures` em um método, `invariant` e `history` em uma classe) e as verifica estaticamente. É um recurso preliminar (RFC #2557). O padrão é `check`. Com `--contracts off`, uma cláusula é um erro que cita esta opção, então um contrato nunca é ignorado em silêncio.

`check` verifica os tipos das cláusulas e executa as verificações estáticas. **Nada é exigido quando o programa é executado.** `runtime` faz o mesmo e também mantém uma guarda para cada cláusula `requires`: quando uma é falsa, o método lança `onion.ContractViolation` (um `AssertionError`) antes de executar o corpo, com a cláusula e o método na mensagem. Ainda não há guardas para `ensures`, `invariant` e `history`. `verify` (provas) é um nome reservado: a linha de comando o recusa até que ele verifique algo.

```bash
onion --contracts check MyScript.on
```

<!-- en: 11520ca541 -->
### `--effects`

Escreve em stderr o conjunto de efeitos inferido de cada método compilado (`read write net exec env clock rand console unknown`; vazio significa puro).

```bash
onion --effects MyScript.on
```

<!-- en: 97bd1080ae -->
### `--stacktrace`

Imprime o rastreamento original da JVM para um erro de execução não capturado, em vez do relatório de diagnóstico.

```bash
onion --stacktrace MyScript.on
```

<!-- en: b66d7dacbc -->
### `--watch`

Executa o script e o executa de novo automaticamente sempre que o arquivo muda. Erros de compilação e exceções são impressos sem interromper o acompanhamento; pressione Ctrl-C para parar.

```bash
onion --watch MyScript.on
```

<!-- en: f8f8c53976 -->
## Dependências (`//> using dep`)

Um script declara no próprio cabeçalho as bibliotecas Maven de que precisa, com a sintaxe do scala-cli, em vez de recebê-las por `-classpath`:

```onion
//> using dep "org.apache.poi:poi-ooxml:5.5.1"

import { org.apache.poi.xssf.usermodel.XSSFWorkbook }

tool book(dst: String): Int requires { write(dst), unknown } {
  val wb = new XSSFWorkbook()
  wb.createSheet("report").createRow(0).createCell(0).setCellValue("hello")
  val bytes = new java.io.ByteArrayOutputStream()
  wb.write(bytes)
  wb.close()
  Files::writeBytes(dst, bytes.toByteArray())   // the `write(dst)` the tool declares
  return 0
}
```

```bash
onion book.on report.xlsx --plan
```

Uma biblioteca que não está no Maven Central precisa também do seu repositório:

```onion
//> using repository "https://nexus.example.com/repository/maven-public"   // optional
//> using dep "com.example.internal:ledger:2.3.0"
```

- `using dep` aceita uma ou mais coordenadas `"group:artifact:version"`, e `using repository`, uma ou mais URLs absolutas `http`, `https` ou `file`. Os valores podem vir com ou sem aspas, e um `// comment` no fim é permitido. Também são aceitos os plurais `deps` e `repositories`.
- Os repositórios são consultados **antes** do Maven Central, na ordem escrita, exatamente como os `[[repositories]]` de um projeto. A resolução usa o mesmo Apache Ivy de um projeto.
- Os jars resolvidos, incluindo os transitivos, estão no classpath ao compilar e ao executar, também com `--effects`, `--plan`/`--help` de um tool, `--watch` e `ONION_DAEMON=1` (o processo residente compila com os mesmos jars).
- As diretivas são lidas apenas do **bloco de comentários inicial**: uma linha `#!` opcional e, depois, linhas em branco e comentários, antes de qualquer código. Ali, uma linha `//>` precisa ser uma diretiva bem formada, e uma linha `//> using` depois do código é um erro, não um comentário ignorado. Uma diretiva malformada indica o script, a linha e a coluna, e interrompe a execução antes de compilar.
- As versões precisam ser exatas: um intervalo (`[1.0,2.0)`), `latest.*`, `LATEST`, `RELEASE` ou `1.+` é recusado, assim como o mesmo módulo em duas versões. É a regra que `[dependencies]` aplica em `onion.toml`, com o mesmo código, então um script aceita as coordenadas que um projeto aceita. A forma `group::artifact` do Scala não é aceita; escreva o nome completo do artefato.
- O progresso dos downloads é impresso em stderr.
- `onionc` lê as mesmas diretivas dos arquivos que compila, com o mesmo analisador e o mesmo cache (veja [o compilador](compiler.md)), e `onionc --print-classpath` imprime o classpath resultante.
- O servidor de linguagem também as lê: um script independente é validado contra os jars a que levam suas diretivas (veja [o servidor de linguagem](language-server.md)).

**Um script não tem arquivo de bloqueio.** As diretivas fixam cada dependência direta, mas as versões transitivas são as que a resolução escolher no momento, então duas máquinas podem executar o mesmo script com jars transitivos diferentes. Se isso importa, transforme-o em um [projeto](project-cli.md): `[dependencies]` em `onion.toml` e um `onion.lock` no repositório.

Para não repetir a resolução de dependências, o Onion guarda o classpath de cada conjunto de diretivas (um hash das dependências ordenadas e dos repositórios na sua ordem) em `script-deps/`, dentro do diretório de cache do Onion, e o reutiliza enquanto existirem todos os jars listados. O diretório de cache é `$ONION_CACHE_DIR` (ou `-Donion.cache.dir`), quando definido; senão, `%LOCALAPPDATA%\onion\cache` no Windows, `~/Library/Caches/onion` no macOS e `$XDG_CACHE_HOME/onion` (`~/.cache/onion`) nos demais. Apagá-lo é sempre seguro; a próxima execução resolve de novo.

<!-- en: 634634929b -->
## Argumentos do programa

Os argumentos depois do arquivo-fonte são passados ao seu programa:

```bash
onion MyScript.on arg1 arg2 arg3
```

Acesse-os no código:

```onion
class MyScript {
  public:
    static def main(args: String[]): void {
      foreach arg: String in args {
        println("Argument: " + arg)
      }
    }
}
```

<!-- en: a6d93a28d8 -->
## Ponto de entrada

O executor de scripts determina o ponto de entrada automaticamente:

<!-- en: 0fee08590f -->
### 1. Método main explícito

Se uma classe tem um método `main`, ele é o ponto de entrada:

```onion
class MyProgram {
  public:
    static def main(args: String[]): void {
      println("Hello from main method")
    }
}
```

<!-- en: b2b4fb5fbc -->
### 2. Primeira classe com main

Se várias classes têm métodos `main`, o primeiro é usado:

```onion
class First {
  public:
    static def main(args: String[]): void {
      println("This will run")
    }
}

class Second {
  public:
    static def main(args: String[]): void {
      println("This won't run")
    }
}
```

<!-- en: 22b76fffc3 -->
### 3. Declarações e expressões de nível superior

Se não há um método `main` explícito, o ponto de entrada é a primeira declaração ou expressão de nível superior:

```onion
println("Hello, World!")

val x: Int = 10
println("x = " + x)

// These block elements execute immediately
```

<!-- en: 0d19ab4631 -->
## Exemplos

<!-- en: 7625fa73c2 -->
### Script simples

**hello.on:**
```onion
println("Hello, World!")
```

Executar:
```bash
$ onion hello.on
Hello, World!
```

<!-- en: a9d9a864ee -->
### Com argumentos

**greet.on:**
```onion
class Greeter {
  public:
    static def main(args: String[]): void {
      if args.length > 0 {
        println("Hello, " + args[0] + "!")
      } else {
        println("Hello, stranger!")
      }
    }
}
```

Executar:
```bash
$ onion greet.on Alice
Hello, Alice!

$ onion greet.on
Hello, stranger!
```

<!-- en: 76b5802a43 -->
### Cálculos rápidos

**calc.on:**
```onion
val a: Int = 10
val b: Int = 20
println("Sum: " + (a + b))
println("Product: " + (a * b))
```

Executar:
```bash
$ onion calc.on
Sum: 30
Product: 200
```

<!-- en: dbf454e581 -->
### Processamento de arquivos

**count_lines.on:**
```onion
import {
  java.io.BufferedReader;
  java.io.FileReader;
}

class LineCounter {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        println("Usage: onion count_lines.on <filename>")
        return
      }

      val filename: String = args[0]
      val reader: BufferedReader = new BufferedReader(
        new FileReader(filename)
      )

      var count: Int = 0
      var line: String? = null
      while (line = reader.readLine()) != null {
        count = count + 1
      }

      reader.close()
      println("Lines: " + count)
    }
}
```

Executar:
```bash
$ onion count_lines.on data.txt
Lines: 42
```

<!-- en: 1a2005bf4e -->
## Compilação na memória

O comando `onion`:

1. Compila os arquivos-fonte para bytecode
2. Carrega as classes na memória
3. Executa o ponto de entrada
4. Não cria arquivos `.class`

É ideal para:
- Scripts rápidos
- Testar trechos de código
- Tarefas de automação
- Programas de uso único

<!-- en: 18d4e59b02 -->
### A segunda execução não compila

`onion` guarda as classes compiladas de um script em `scripts/`, dentro do [diretório de cache do Onion](#dependencies-using-dep). Um script sem alterações começa a partir delas, em mais ou menos metade do tempo.

- O script é compilado de novo quando mudam seu texto, suas opções, o Onion, o JDK, ou um jar ou arquivo de classe que ele usa.
- Os avisos são impressos em toda execução, com ou sem compilação.
- Um contrato, como um `static def` que declara `ensures result`, é verificado quando o script é compilado, portanto não em uma execução que reutiliza as classes.
- `--verbose` e as opções que imprimem algo sobre a compilação sempre compilam.
- `ONION_SCRIPT_CACHE=off` desativa isso. Apagar o diretório é sempre seguro.

<!-- en: 607dcb0e59 -->
## Vários arquivos-fonte

`onion` executa um só arquivo; o que vem depois é passado ao programa. Compile antes os outros arquivos e ponha suas classes no classpath:

```bash
onionc -d classes Utils.on Helper.on
onion -classpath classes Main.on
```

Para mais do que alguns arquivos, crie um [projeto](project-cli.md): `onion run` os compila juntos.

<!-- en: 660ef21289 -->
## Tratamento de erros

<!-- en: 1e391359c0 -->
### Erros de compilação

```text
$ onion bad_syntax.on
bad_syntax.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "a"
    |              ~~~
1 error to fix.
```

<!-- en: fde959d9ec -->
### Erros de execução

```text
$ onion runtime_error.on
runtime_error.on:1: error: division by zero
  1 | def f(n: Int): Int = 10 / n
  (run with --stacktrace for the full JVM trace)
```

[`onion debug`](../guide/debugging.md) executa o script e mostra as variáveis no ponto da falha.

<!-- en: 7ef9265f9f -->
## Depurar com pontos de parada

Um editor pode fazer isso por você: veja [Depuração](language-server.md#debugging). Esta seção usa `jdb`.

Qualquer depurador da JVM pode parar um script, avançar passo a passo e mostrar suas variáveis. Inicie o script de modo que ele espere por um depurador na porta 5005:

```bash
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005" \
  onion script.on
```

Depois conecte-se de outro terminal. `jdb` vem com o JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at scriptMain:5
main[1] run
Breakpoint hit: "thread=main", scriptMain.total(), line=5 bci=56
main[1] locals
xs = instance of java.util.ArrayList(id=1438)
sum = 0.0
part = 1.5
main[1] next
```

- A classe é o nome do arquivo mais `Main`: `script.on` vira `scriptMain`.
- O código de uma lambda fica em sua própria classe, como `scriptMain$Closure1`.
- Não defina `ONION_DAEMON` durante a depuração.

<!-- en: 8887b6ee99 -->
## Comparação com onionc

| Recurso | onion | onionc |
|---------|-------|--------|
| Cria arquivos .class | Não | Sim |
| Execução | Imediata | Requer o comando `java` |
| Uso | Scripts, testes | Produção, bibliotecas |
| Velocidade | Rápido em programas pequenos | A mesma depois da primeira execução |
| Distribuição | Requer o código-fonte | Pode distribuir .class/.jar |

<!-- en: f36216fd38 -->
## Boas práticas para scripts

<!-- en: 10122aff01 -->
### Linha shebang (sistemas tipo Unix)

Torne os scripts executáveis:

**hello.on:**
```onion
#!/usr/bin/env onion
println("Hello from script!")
```

Dar permissão de execução:
```bash
chmod +x hello.on
./hello.on
```

<!-- en: 10c1c14871 -->
### Mensagens de erro

Ofereça mensagens de erro úteis:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length < 2 {
        println("Error: Missing arguments")
        println("Usage: onion script.on <input> <output>")
        return
      }

      // Process arguments...
    }
}
```

<!-- en: cb32a268aa -->
### Códigos de saída

Devolva códigos de saída adequados:

```onion
class Script {
  public:
    static def main(args: String[]): void {
      if args.length == 0 {
        System::exit(1)  // Error
      }

      // Success
      System::exit(0)
    }
}
```

<!-- en: 53810067c8 -->
## Próximos passos

- [Compilador (onionc)](compiler.md) - Compilar para arquivos de classe
- [REPL](repl.md) - Programação interativa
- [Exemplos](../examples/basic.md) - Scripts de exemplo
