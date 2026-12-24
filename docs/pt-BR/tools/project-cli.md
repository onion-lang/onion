<!-- en: 4e04d60125 -->
# CLI de projetos

O comando `onion` cria, constrói, executa, testa e compartilha projetos. Um projeto é um diretório com um `onion.toml`, os arquivos-fonte em `src/` e os testes em `tests/`. Não há mais nada a configurar.

Um único arquivo não precisa de projeto: `onion file.on` [o executa](script-runner.md).

<!-- en: 3513672f8c -->
## Início rápido

```bash
onion new hello
cd hello
onion run
onion test
```

`onion new hello` cria:

```text
hello/
├── onion.toml
├── src/
│   └── main.on
└── tests/
    └── main_test.on
```

O que é gerado fica em `hello/target/`, que `onion clean` remove. Nenhum repositório Git é inicializado e um caminho existente nunca é sobrescrito.

O manifesto gerado:

```toml
[package]
name = "hello"
version = "0.1.0"
```

O programa gerado:

```onion
def main(): void {
  println("Hello, hello!")
}
```

O teste gerado:

```onion
import { onion.test.FunSuite }

class MainSuite extends FunSuite {
public:
  def this {
    test("addition") {
      assertEquals(2 + 2, 4)
    }
  }
}

new MainSuite().run()
```

<!-- en: a7ddca3b26 -->
## Comandos

```text
onion help [<command>]
onion new [--web] <name>
onion init [--web] [<name>]
onion build [--verbose]
onion run [--verbose] [-- <arguments...>]
onion test [--verbose] [--coverage] [--report-xml <path>] [<name>...]
onion check [--format text|json|github] [--deny-warnings] [<path>...]
onion debug [--at <place>] [--trace <function>] [...] <source.on> | run | test
onion explain <code>
onion mcp [--read-only]
onion search [<word>...]
onion add [--test] <group:artifact[:version]>
onion add --path <dir>
onion add --git <url> [--tag <tag> | --rev <commit>]
onion remove <name>...
onion outdated
onion update [--major] [<name>...]
onion generate migration <Name> [<column>:<type>...]
onion generate seeds
onion db:migrate [--to <version>] [--no-dump] [--database <url>]
onion db:rollback [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:redo [--steps <n>] [--no-dump] [--database <url>]
onion db:migrate:status [--database <url>]
onion db:schema:load [--database <url>]
onion db:schema:dump [--database <url>]
onion db:seed [--database <url>]
onion db:setup [--database <url>]
onion package [--native] [-o <file>]
onion publish [--dry-run | --release]
onion clean
onion doc [-d <dir>] [<source.on>...]
onion fmt [--check] [<path>...]
onion migrate [--check] [-classpath <path>] <path>...
```

<!-- en: 2653884428 -->
### `onion help`

`onion help` lista todos os comandos, com uma linha para cada um. `onion help <command>`, ou `onion <command> --help`, mostra como ele é escrito e o que significam suas opções:

```text
$ onion help package
Write one jar that runs with java -jar, or one native program.

Usage:
  onion package [--native] [-o <file>]

Options:
  --native             Write a program that needs no Java and starts in milliseconds (needs GraalVM)
  -o <file>            Where to write it
```

Um comando digitado errado recebe uma sugestão e termina com `2`:

```text
$ onion buidl
error: `buidl` is neither an onion command nor a file.
Did you mean `onion build`?
`onion help` lists the commands.
```

O que vem depois de `--` pertence ao programa: `onion run -- --help` mostra a ajuda do próprio programa.

<!-- en: 1f5f4633be -->
### `onion init`

Transforma o diretório atual em um projeto:

```text
$ cd notes
$ onion init
Created /home/me/notes/src/main.on
Created /home/me/notes/tests/main_test.on
Created /home/me/notes/onion.toml
```

- **O nome** é o do diretório, com os outros caracteres trocados por `-`. `onion init <name>` o define.
- **Nada do que existe é alterado.** `src/main.on` só é gravado quando `src/` não tem nenhum arquivo `.on`, e `tests/main_test.on` só quando `tests/` não tem testes.
- **Arquivos `.on` fora de `src/`** são listados, não movidos. Mova os que pertencem ao projeto.

<!-- en: 787cf7ca44 -->
### `onion new --web`

Cria em vez disso um aplicativo web: uma API JSON com tipos, uma página que a usa e um teste. Veja [Aplicativos web](../guide/web-apps.md).

- `onion init --web` o cria no diretório atual.
- Ele se recusa, sem gravar nada, quando existe `src/`, `tests/` ou `web/`.

<!-- en: 9b0bc14b4d -->
### Quando `onion run` falha

Uma exceção que ninguém capturou é mostrada com seu arquivo, sua linha e as chamadas que levaram até ela. O código de saída é `1`:

```text
$ onion run
src/ink.on:2: error: IllegalArgumentException: negative count: ink
  2 |   if n < 0 { throw new IllegalArgumentException("negative count: " + name) }
  called from src/main.on:2 (main)
  (onion run --verbose shows the full JVM trace)
```

`--verbose` acrescenta o rastreamento de pilha do Java.

<!-- en: 60fca02759 -->
### `onion test <name>...`

Executa só os testes cujo nome contém um dos textos dados:

```text
$ onion test "adds two"
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
```

- **O que é pesquisado** é o nome que `onion test` imprime: `<file> / <suite> / <test>`. Maiúsculas e minúsculas são diferentes.
- **O caminho de um arquivo** executa o arquivo inteiro: `onion test math_test`.
- **Arquivos sem suíte** só são executados quando o caminho corresponde.
- **Nenhuma correspondência é um erro**, com código de saída `1`, então um nome escrito errado não parece um sucesso.
- Todos os arquivos de teste ainda são compilados. Um que não compila é apenas mencionado, a menos que seu caminho corresponda.
- Um arquivo que declara uma suíte é iniciado para encontrar seus testes, então seu próprio código de nível superior é executado.

<!-- en: 3e48279e8b -->
### `onion test --report-xml`

Grava os resultados como JUnit XML, para que a CI possa mostrar quais testes falharam:

```bash
onion test --report-xml target/test-reports/junit.xml
```

O resumo e o código de saída não mudam. Um relatório que não pode ser gravado é um erro por si só.

<!-- en: d5878a8ef2 -->
### `onion test --coverage`

Mostra quais linhas de `src/` os testes executaram:

```text
$ onion test --coverage
test tests/math_test.on / MathSuite / adds two integers ... ok

1 tests, 1 passed, 0 failed
Line coverage: 83.3% (35 of 42 lines)
Wrote /home/me/calc/target/coverage/index.html and /home/me/calc/target/coverage/cobertura.xml
```

| Arquivo | Para |
|---|---|
| `target/coverage/index.html` | Pessoas: a parcela de cada arquivo, e seu código com as linhas que foram executadas e as que não foram |
| `target/coverage/cobertura.xml` | CI: o formato Cobertura, lido por GitLab, Jenkins, Azure DevOps e Codecov |

- **Só contam linhas com código.** Uma linha em branco, um comentário ou uma chave de fechamento não contam.
- **Uma linha conta como executada quando qualquer parte do seu código foi executada.** `if a { b() } else { c() }` em uma linha não diz qual ramo foi executado.
- **Com nomes de testes,** o relatório cobre só esses testes. Cada execução substitui o relatório.
- **Não é medido:** os próprios testes, as dependências, os inicializadores de campos e os programas que um teste inicia como outro processo.
- O código de saída continua dizendo apenas se os testes passaram.

<!-- en: 44bb7890e0 -->
### `onion check`

Encontra os erros e avisos sem executar nada:

```text
$ onion check
src/main.on:3:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  3 | val x: Int = "s"
    |              ~~~
Checked 12 file(s): 1 error(s), 0 warning(s)
```

- **Em um projeto,** verifica todos os arquivos de `src/` e `tests/`. `onion build` não compila os testes.
- **Com caminhos,** verifica esses scripts e diretórios. Um arquivo de um projeto é verificado com o projeto inteiro; um script, sozinho.
- **Seu código não é executado,** e nada é gravado no projeto. Os predicados de contrato que uma construção avalia também não são avaliados: `onion build` ainda pode informar `E0113`. A exceção são os outros projetos Onion de que ele depende por caminho ou git: eles são construídos antes, como em uma construção.
- **O código de saída** é `1` quando há um erro. `--deny-warnings` faz com que seja `1` também para um aviso.
- **`--hook`** é para um agente de programação, depois de uma edição: [Agentes de IA e Onion](ai-agents.md#checking-from-another-agent).

| `--format` | Para |
|---|---|
| `text` | Pessoas. É o padrão |
| `json` | Programas: `diagnostics` traz o arquivo, a posição, a gravidade, o código e a mensagem de cada um |
| `github` | GitHub Actions, que mostra cada mensagem na sua linha do pull request |

<!-- en: bc6826affa -->
### `onion debug`

Executa o projeto (`onion debug run`), seus testes (`onion debug test <name>`) ou um script, e informa as variáveis em exceções, linhas e funções. Veja [Depuração](../guide/debugging.md#see-the-variables-without-stepping).

<!-- en: 16ffc11f1b -->
### `onion explain`

Diz o que significa um código de erro ou de aviso, com base na documentação da versão instalada:

```text
$ onion explain E0066
`E0066` — Raw generic type not allowed

A generic type was used without type arguments. ...
```

Não precisa de rede. Com a localidade japonesa, o texto é em japonês.

<!-- en: 600cb420d4 -->
### `onion mcp`

Inicia um servidor do Model Context Protocol, para que um agente de IA possa verificar e executar código Onion e consultar informações. Veja [Agentes de IA e Onion](ai-agents.md).

<!-- en: 996cf12e09 -->
### `onion search`

Procura bibliotecas Onion em uma lista pública e imprime o comando que adiciona cada uma:

```text
$ onion search claude
onion-llm - Calls Claude and reads the answer back as a typed record
  https://github.com/onion-lang/onion
  onion add org.onion-lang:onion-llm
```

- **Cada palavra precisa corresponder** ao nome, à descrição ou ao endereço. Maiúsculas e minúsculas são iguais. Sem nenhuma palavra, a lista inteira é impressa.
- **Só bibliotecas Onion são listadas.** Para as de Java, pesquise em [central.sonatype.com](https://central.sonatype.com).
- **Para adicionar sua biblioteca**, abra um pull request que acrescente algumas linhas a [libraries.toml](https://github.com/onion-lang/onion/blob/main/libraries.toml). Ela precisa estar no Maven Central, ou em um repositório git com uma tag de versão. Estar na lista não significa que o código foi revisado.

<!-- en: 43cd83827d -->
### `onion add`

Adiciona uma dependência a `onion.toml`:

```text
$ onion add com.google.code.gson:gson
Resolving com.google.code.gson:gson:2.15.0
Added "com.google.code.gson:gson" = "2.15.0"
$ onion add --path ../greeter
Added greeter = { path = "../greeter" }
```

- **Sem versão,** usa a mais nova que não seja preliminar, dos repositórios do projeto e depois do Maven Central. `group:artifact:version` indica uma.
- **Ele verifica antes.** Uma biblioteca que não pode ser resolvida não muda nada.
- **Uma biblioteca que já está lá** recebe a versão nova, no mesmo lugar.
- **`--test`** a adiciona [só para os testes](#test-dependencies).
- **`--path <dir>`** adiciona [outro projeto Onion](#another-project-by-path) com o próprio nome dele.
- **`--git <url>`** adiciona [um projeto Onion de um repositório git](#a-project-from-git) com o próprio nome dele. Usa a tag de versão mais nova, como `v1.2.0`; `--tag` e `--rev` indicam uma.
- **O resto do arquivo fica como está**, inclusive os comentários.

O próximo `build`, `run` ou `test` atualiza `onion.lock`.

<!-- en: 3205442b29 -->
### `onion outdated`, `onion update`

`outdated` lista as dependências que têm uma versão mais nova. `update` usa as que não devem quebrar seu código:

```text
$ onion outdated
Library                    Now       Compatible  Newest
com.google.code.gson:gson  2.10.1    2.15.0      2.15.0
com.google.guava:guava     31.1-jre  -           33.8.0-jre
$ onion update
Changed com.google.code.gson:gson from 2.10.1 to 2.15.0
com.google.guava:guava 33.8.0-jre may break your code. To take it: onion update --major com.google.guava:guava
```

- **Compatible** significa o mesmo primeiro número: de 2.10 para 2.15. Antes da 1.0, significa os mesmos dois primeiros: de 0.4.1 para 0.4.9. É uma convenção; uma biblioteca pode não segui-la, então execute seus testes.
- **`--major`** usa a versão mais nova, qualquer que seja o número.
- **Nomes** limitam a atualização: `onion update gson`. Escreva `group:artifact` quando duas bibliotecas tiverem o mesmo nome curto.
- **Tudo ou nada.** Se as versões novas não puderem ser resolvidas juntas, `onion.toml` fica como estava.
- **Uma dependência git** passa para uma tag de versão mais nova. As que usam `rev` ou `path` não são alteradas.
- **Versões preliminares são ignoradas**, a menos que você já use uma. Uma variante se mantém: `-jre` nunca vira `-android`.

<!-- en: 2a9c845e1d -->
### `onion remove`

Retira dependências de `onion.toml`:

```text
$ onion remove gson
Removed "com.google.code.gson:gson" = "2.15.0"
```

<!-- en: 74f9f7421d -->
### `onion generate migration`, `onion db:`

Alteram as tabelas de um banco de dados passo a passo. O [guia de bancos de dados](../guide/database.md#change-the-schema) mostra como usá-los, e a [referência](../reference/stdlib.md#schema-migrations), o que uma migração pode dizer.

```text
$ onion generate migration AddEmailToUsers email:string:uniq
Created db/migrate/20261223093000_add_email_to_users.on
$ onion db:migrate --database jdbc:sqlite:app.db
```

- **O nome diz o que escrever.** `Create<Table>`, `Add<What>To<Table>` e `Remove<What>From<Table>` usam as colunas. Qualquer outro nome gera um `change` vazio.
- **Uma coluna** é `<name>:<type>`. `!` depois do tipo proíbe NULL. `:index` ou `:uniq` no fim acrescenta um índice. Os tipos são `string`, `text`, `integer`, `bigint`, `float`, `decimal`, `boolean`, `date`, `time`, `datetime`, `binary`, `json`, `uuid` e `references`.
- **O nome do arquivo** é a hora em UTC e o nome da classe. A construção falha quando a classe tem outro nome.
- **O banco de dados** é `--database <url>` ou, na falta dele, `DATABASE_URL`. Os dois aceitam um endereço JDBC, `postgres://user:password@host/name`, `mysql://...`, `mariadb://...` ou `sqlite:<file>`. O driver precisa estar em `[dependencies]`.
- `db:migrate --to <version>` avança ou volta até uma versão. `--to 0` desfaz tudo.
- `db:rollback` e `db:migrate:redo` aceitam `--steps <n>`.
- **`db/schema.on`** é gravado depois de cada um destes três quando as tabelas mudam. `--no-dump` não mexe nele, para um servidor que não tem o código-fonte. `db:schema:dump` o grava a qualquer momento.
- `db:schema:load` cria as tabelas de `db/schema.on` em um banco de dados vazio. `db:seed` executa `db/seeds.on`, criado por `onion generate seeds`. `db:setup` faz as duas coisas.
- `--verbose` acrescenta a um erro o rastreamento de pilha do Java.

<!-- en: 6ad80e04ef -->
### `onion package`

Grava o projeto como um único jar que roda só com Java, versão 17 ou posterior. O Onion não precisa estar instalado lá:

```text
$ onion package
Packaged /home/me/hello/target/hello-0.1.0.jar
$ java -jar target/hello-0.1.0.jar
Hello, hello!
```

- **O arquivo** é `target/<name>-<version>.jar`. `-o <file.jar>` o grava em outro lugar, relativo ao diretório atual.
- **O jar contém** as classes do projeto, suas dependências resolvidas e a biblioteca de execução do Onion. O compilador fica de fora.
- **Ele inicia o mesmo que `onion run`**, então o projeto precisa de exatamente um [ponto de entrada](#entrypoint-convention). Os argumentos vão direto para o programa: `java -jar app.jar --help`.
- **O código de saída** é `1` quando `main` retorna um número diferente de zero ou lança uma exceção. Uma exceção não capturada imprime o rastreamento de pilha do Java.
- **As mesmas entradas geram os mesmos bytes.** Os itens do jar têm hora e ordem fixas.

Os jars das dependências são reunidos nesse único jar:

| Em mais de um jar | O que acontece |
|---|---|
| `META-INF/services/*` | As listas de provedores são unidas |
| Qualquer outro arquivo | Vale o primeiro, na ordem do classpath |
| A assinatura, o manifesto ou o `module-info.class` de um jar | Fica de fora |

<!-- en: bfd8c085e9 -->
#### Um programa nativo

`onion package --native` grava um arquivo executável que não precisa de Java e inicia em milissegundos:

```text
$ onion package --native
Building hello with native-image. This takes a minute or two.
Packaged /home/me/hello/target/hello
$ ./target/hello
Hello, hello!
```

Ele precisa do `native-image` do [GraalVM](https://www.graalvm.org/downloads/) para JDK 21 ou posterior. O Onion procura em `GRAALVM_HOME`, depois em `JAVA_HOME` e depois no `PATH`.

|  | `onion package` | `onion package --native` |
|---|---|---|
| Roda em | Qualquer sistema com Java 17 | O sistema e o processador em que foi construído |
| Início | Cerca de 0,1 segundo ou mais | Alguns milissegundos |
| Cálculos longos | Mais rápido: a JVM otimiza enquanto executa | Muitas vezes mais lento |
| Bom para | Servidores, tarefas com dados | Ferramentas de linha de comando, contêineres pequenos |

**Uma biblioteca que procura classes pelo nome pode falhar durante a execução.** Muitas bibliotecas trazem as listas de que o `native-image` precisa. Para uma que não traz, veja [o guia dele](https://www.graalvm.org/latest/reference-manual/native-image/metadata/). A biblioteca do próprio Onion, os registros e JSON não precisam de nada.

<!-- en: f17562d822 -->
### `onion publish`

Põe uma biblioteca no Maven Central, onde qualquer pessoa pode adicioná-la com `onion add group:name`. Para compartilhar uma sem ter conta, basta [um repositório git](#a-project-from-git).

**Uma só vez:**

1. Entre em [central.sonatype.com](https://central.sonatype.com) e verifique um namespace. Entrando com o GitHub, você recebe `io.github.<user>`.
2. Crie um token de usuário em [central.sonatype.com/usertoken](https://central.sonatype.com/usertoken). Defina `CENTRAL_USERNAME` e `CENTRAL_PASSWORD` com as duas metades dele.
3. Crie uma chave GPG com `gpg --gen-key` e envie a parte pública a um servidor de chaves: `gpg --keyserver keyserver.ubuntu.com --send-keys <key id>`. O `gpg` pede a frase secreta; defina `PGP_PASSPHRASE` onde ele não puder pedir, como na CI.
4. Diga o que é a biblioteca, em `onion.toml`. Todas as chaves são obrigatórias:

```toml
[publish]
group = "io.github.someone"
description = "Greets people"
license = "MIT"                      # an SPDX name; "MIT OR Apache-2.0" for a choice
repository = "https://github.com/someone/greeter"
developer = "Some One"
```

**A cada versão:**

```text
$ onion publish --dry-run
Checked io.github.someone:greeter:1.0.0. Nothing was signed or uploaded:
  target/publish/io/github/someone/greeter/1.0.0/greeter-1.0.0.jar
  ...
$ onion publish
Uploaded io.github.someone:greeter:1.0.0 as deployment 2f6c...
Maven Central accepted io.github.someone:greeter:1.0.0. Press Publish to release it, for good: https://central.sonatype.com/publishing/deployments
```

- **Uma publicação é permanente.** Ela não pode ser alterada nem apagada. Por isso `onion publish` para antes do último passo, e você clica em Publish na página. `--release` faz também esse passo.
- **`--dry-run`** não precisa de conta nem de chave. `target/publish` é então um repositório Maven: ponha a URL `file:` dele nos [`[[repositories]]`](#repositories) de outro projeto para experimentar a biblioteca.
- **O que é publicado:** as classes, um POM com as dependências, o código-fonte e as páginas que `onion doc` cria. Os usuários podem chamar pelo nome as funções de nível superior da biblioteca.
- **Todo arquivo precisa de um `module`.** Sem ele, uma classe poderia entrar em conflito com a de outra biblioteca.
- **O programa do próprio projeto fica de fora:** o arquivo que `onion run` inicia. A biblioteca não pode usá-lo.
- **As dependências também precisam estar publicadas.** Dependências `path` e `git` e versões snapshot são recusadas.

<!-- en: db99ae7e8c -->
### `onion fmt`

Arruma os espaços. Em um projeto, formata tudo o que está em `src/` e `tests/`:

```bash
onion fmt
```

Com caminhos, formata esses arquivos e diretórios, também fora de um projeto:

```bash
onion fmt scripts/
```

`--check` não grava nada, lista os arquivos que mudariam e termina com `1` se houver algum. Use na CI:

```bash
onion fmt --check
```

| Ele muda | Antes | Depois |
|---|---|---|
| Um espaço antes de uma vírgula ou de um ponto | `f(a , b)` | `f(a, b)` |
| Um espaço depois de um sinal de menos | `f(- 1)` | `f(-1)` |
| Falta a quebra de linha no fim do arquivo |  | acrescentada |

Todo o resto fica igual, byte por byte:

- **A indentação.** Uma linha pode continuar a anterior sem nenhum parêntese, então as chaves não bastam para saber a indentação correta.
- **As quebras de linha.** Uma quebra de linha pode encerrar um comando, então movê-la poderia mudar o programa.
- **Os espaços em volta de parênteses e colchetes.** Muitas vezes eles alinham colunas.

Antes de gravar um arquivo, ele confere se o texto novo tem os mesmos tokens e comentários do antigo. Se não tiver, o arquivo fica como estava e o comando informa um defeito.

<!-- en: c649cc5f66 -->
### `onion migrate`

Reescreve código que um Onion mais antigo aceitava, para que compile hoje. Altera os arquivos diretamente e imprime cada mudança:

```bash
onion migrate scripts/
```

```text
scripts/old.on:5:3: ret -> yield
Migrated 1 of 4 file(s)
```

| O quê | Antes | Depois |
|---|---|---|
| Correspondência de padrões | `select n { case 1, 2: a() else: b() }` | `n match { case 1 \| 2 => a() case _ => b() }` |
| O próprio objeto | `self` | `this` |
| Um tipo função | `Function1[Int, Int]` | `Int -> Int` |
| O valor final de um bloco `do` | `ret a + b` | `yield a + b` |
| Um inteiro aleatório | `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)` |
| O `law` de um registro | `law rt(p: Pt) { e }` | `public: static def rt(p: Pt): Boolean ensures result = e` |
| Um `example` | `example { e }` | `static def example1(): Boolean ensures result = e` |

- **Indique juntos os arquivos de um mesmo programa:** `onion migrate src/ tests/`. Migre um a um os scripts sem relação entre si. Em um diretório, são procurados os arquivos `.on`.
- **`--check`** não grava nada, imprime o que mudaria e termina com `1` se algo mudasse.
- **Só o código muda.** Strings, comentários e espaços ficam como estão. O código dentro de `#{...}` em uma string também é alterado.
- **Quem decide é o compilador.** Quando uma palavra antiga como `ret` ou `self` pode ser um nome seu, o arquivo só é alterado se não compilar como está e compilar depois.
- **Ele não adivinha.** O que não consegue decidir é impresso com a linha e o erro do compilador, e o arquivo fica como estava. O código de saída é então `1`. Corrija esse erro, ou mude a linha à mão.
- **`-classpath <path>`** indica as classes que vêm de outro lugar, como o jar de uma biblioteca.

[Migrar para a 1.0](../migration/pre-1.0.md) explica todas as mudanças, inclusive as que não têm reescrita automática.

<!-- en: 535f6fe38b -->
### `onion doc`

Grava a documentação da API em HTML. Em um projeto, documenta `src/` em `target/doc`:

```bash
onion doc
```

`-d <dir>` grava em outro lugar. Com arquivos-fonte, funciona também fora de um projeto:

```bash
onion doc -d api src/main.on src/util.on
```

As páginas mostram os comentários `/** … */` de classes, interfaces, registros, enums e métodos.

<!-- en: 41bb212611 -->
### Onde os comandos funcionam, e códigos de saída

Os comandos de projeto procuram `onion.toml` no diretório atual e depois em cada um acima dele. Por isso funcionam também a partir de `src/` ou de qualquer outro diretório do projeto.

| Código de saída | Significado |
|---|---|
| `0` | Funcionou |
| `1` | O projeto, o manifesto, a construção, um teste ou o programa falhou |
| `2` | A linha de comando está errada |

<!-- en: 7cea14741c -->
## Manifesto

`onion.toml` precisa de `[package]` com duas chaves:

- `name`: uma letra e depois letras, dígitos, `_` e `-`.
- `version`: uma versão [SemVer 2.0](https://semver.org/spec/v2.0.0.html), como `0.1.0`.

Uma chave ou tabela que o Onion não conhece é um erro, então uma escrita errada não passa despercebida.

<!-- en: 08007a2308 -->
### `[dependencies]`

Bibliotecas do Maven, uma por linha, como `"group:artifact" = "version"`:

```toml
[package]
name = "report"
version = "0.1.0"

[dependencies]
"org.postgresql:postgresql" = "42.7.3"
"com.fasterxml.jackson.core:jackson-databind" = "2.17.0"
```

- **Ponha o nome entre aspas,** porque ele contém dois-pontos.
- **As versões são exatas.** Um intervalo (`[1.0,2.0)`), `1.+`, `LATEST`, `RELEASE` e `latest.*` são erros. Uma versão `-SNAPSHOT` é aceita.
- **As bibliotecas de que uma biblioteca precisa** vêm junto, ao compilar e ao executar.
- **Uma biblioteca que não é encontrada** faz a construção falhar, com uma mensagem que a cita.

Um script avulso escreve em vez disso `//> using dep "group:artifact:version"` no início: veja [Executor de scripts](script-runner.md).

<!-- en: 8ac4858a26 -->
### `[test-dependencies]`

Bibliotecas que só os testes usam, escritas como em `[dependencies]`:

```toml
[test-dependencies]
"com.h2database:h2" = "2.3.232"
```

`onion add --test com.h2database:h2` escreve a entrada para você.

- **`onion test` e `onion check`** as usam para os arquivos de `tests/`, e o editor também.
- **`build`, `run`, `package` e `publish`** as ignoram. Elas não são baixadas, não estão no jar empacotado e não são exigidas de quem usa sua biblioteca.
- **Valem as versões do programa.** Quando os dois precisam de uma biblioteca, os testes rodam com a versão com que o programa roda. A primeira execução avisa quando não é a que você escreveu.
- **`onion.lock` as fixa** em uma parte própria, `[test]`. Uma mudança em `[dependencies]` elimina essa parte, então execute `onion test` antes de fazer commit do arquivo.
- Uma biblioteca nas duas tabelas é um erro. Um projeto por caminho ou git também: escreva-o em `[dependencies]`.

<!-- en: bc5451d4ac -->
### Outro projeto pelo caminho

`[dependencies]` também pode citar outro projeto Onion pelo diretório:

```toml
[dependencies]
greeter = { path = "../greeter" }
```

A chave é o `name` no `onion.toml` daquele projeto. O caminho é relativo ao `onion.toml` deste projeto.

```onion
// greeter/src/greet.on
def shout(s: String): String = s.toUpperCase()

// app/src/main.on
println(shout("hello"))
```

- **O que você pode usar:** as classes dele e, pelo nome, as funções de nível superior. As funções do programa dele (o arquivo que `onion run` iniciaria) ficam de fora.
- **Quando é construído:** `build`, `run`, `test` e `package` o constroem antes, como `onion build` faria no diretório dele. Uma mudança lá reconstrói também este projeto.
- **As dependências dele vêm junto**, tanto caminhos quanto coordenadas Maven. O `onion.lock` deste projeto registra as do Maven. Quando dois projetos pedem versões diferentes de uma biblioteca, usa-se a mais nova.
- **Os nomes de classe precisam ser diferentes.** Uma classe presente nos dois projetos é um erro que a cita. O código de nível superior de um arquivo conta como uma classe: `util.on` nos dois projetos entra em conflito como `utilMain`. Renomeie um deles, ou comece-o com `module <name>`. Dois programas `src/main.on` não são problema, desde que nada mais use o da biblioteca.
- Projetos que dependem uns dos outros em círculo são um erro.

<!-- en: 78750e408d -->
### Um projeto vindo do git

Um projeto Onion em um repositório git também é uma dependência. Ninguém precisa publicá-lo em lugar nenhum:

```toml
[dependencies]
greeter = { git = "https://github.com/someone/greeter", tag = "v1.0.0" }
```

```text
$ onion run
Fetching https://github.com/someone/greeter v1.0.0
Hello, app
```

Ele é usado como [um projeto indicado pelo caminho](#another-project-by-path). Para compartilhar uma biblioteca assim, envie-a com o `onion.toml` na raiz do repositório e ponha uma tag no commit.

- **`tag` ou `rev`:** indique um. `rev` é um commit completo, 40 dígitos hexadecimais. Uma branch não é aceita, porque ela se move.
- **A URL** é `https://`, `ssh://`, `git@host:path` ou `file://`. Repositórios privados funcionam com suas próprias chaves ssh e seu auxiliar de credenciais do git. Uma senha na URL é recusada.
- **`onion.lock` registra o commit** de cada tag. Se a tag for movida depois, nada muda até você apagar `onion.lock`.
- **O comando `git` precisa estar instalado.** Ele só é chamado para um commit que esta máquina ainda não tem. Os arquivos ficam no diretório de cache do Onion, então não são baixados de novo depois de `onion clean`.
- **Duas bibliotecas que pedem versões diferentes** de uma terceira são um erro. Acrescente a que quer usar às suas próprias `[dependencies]`; a sua entrada vale. Também pode ser um `path`, para testar uma mudança sua.
- Uma biblioteca só pode citar outros projetos pelo caminho dentro do próprio repositório. Submódulos do git não são baixados, e links simbólicos não são seguidos.

<!-- en: 60f921ed58 -->
### `[[repositories]]`

Mais repositórios Maven. São consultados na ordem escrita, **antes** do Maven Central:

```toml
[[repositories]]
url = "https://nexus.example.com/repository/maven-public"
```

A URL é absoluta e começa com `http`, `https` ou `file`. Escreva um `[[repositories]]` para cada um.

<!-- en: 8794df4ab6 -->
### Onde as bibliotecas ficam guardadas

As bibliotecas baixadas ficam em `ivy/`, no diretório de cache do Onion, e todos os projetos as usam. `ONION_CACHE_DIR` muda esse diretório. Uma biblioteca de um repositório `file` é usada onde está.

<!-- en: 59a8163c6b -->
### `onion.lock`

Uma construção grava `onion.lock` ao lado de `onion.toml`. **Faça commit dele**, e todos construirão com as mesmas bibliotecas.

- **Ele registra** a versão e o SHA-256 de cada biblioteca, incluindo as de que suas bibliotecas precisam.
- **Ele é reescrito** quando você muda uma versão em `[dependencies]` ou um repositório. Mudar a ordem das linhas não conta.
- **Para uma [dependência git](#a-project-from-git),** ele guarda o commit que a tag designava.
- **`onion clean` não mexe nele.**
- **A rede não é necessária** depois que uma construção encontrou as bibliotecas, até que `onion.lock` mude, falte o arquivo de uma biblioteca ou você execute `onion clean`.

A construção para quando o conteúdo de um arquivo não é o que `onion.lock` diz:

```text
error: Resolved dependencies do not match onion.lock:
different bytes for the same file:
  postgresql-42.7.3.jar
    locked 8f3a...
    found  1c90...
A published version's bytes should never change. Check the repository, or delete onion.lock
to accept what it is serving now.
```

Ela também para quando as versões são diferentes:

```text
error: Resolved dependencies do not match onion.lock:
not in the lock: lib-2.0.0.jar
missing: lib-1.0.0.jar
resolved versions differ from the lock:
  com.example:lib  locked 1.0.0  resolved 2.0.0
The artifacts resolved differently from the ones the lock records; no file's bytes changed.
Delete onion.lock to resolve again and record the new answer.
```

<!-- en: a698bd8575 -->
## Organização dos arquivos-fonte

| Arquivos | São |
|---|---|
| `src/**/*.on` | O programa. É preciso pelo menos um |
| `db/migrate/`, `db/schema.on`, `db/seeds.on` | Também parte do programa: [o banco de dados](../guide/database.md) |
| `tests/**/*_test.on` | Os testes. Pode não haver nenhum |

Links simbólicos não são seguidos.

<!-- en: d647ebb9d6 -->
## Cache de construção

`onion build` compila o projeto uma vez e guarda o resultado em `target/`. `run` e `test` também o usam:

```text
$ onion build
Built hello (1 classes)
$ onion build
Built hello (cached)
```

- **Tudo é compilado de novo** quando muda um arquivo-fonte, `onion.toml`, uma biblioteca, a versão do Java ou o próprio Onion. Você nunca precisa de `onion clean` para isso.
- **Uma construção que falha** mantém as classes da última que funcionou.

<!-- en: 11ca4b4626 -->
## Convenção do ponto de entrada

`onion run` inicia o único arquivo de `src/` que é um programa:

1. `src/main.on`, quando tem um comando no nível superior, como `println("hi")` ou `val n = 1`.
2. Um arquivo que declara uma função de nível superior `main`.
3. Um arquivo que declara um `tool` de nível superior e não tem nem `main` nem comando no nível superior.

Sem nenhum arquivo assim, ou com mais de um, ele para e diz o que encontrou.

Os argumentos depois de `--` vão para o programa. Uma [ferramenta](../guide/tools.md) responde então como em um script:

```text
$ onion run -- --help
usage: meeting-summary <notes> <out>
  ...
$ onion run -- samples/notes.md out.json --plan
plan: `summarize` would
  read    derived from notes = samples/notes.md
  write   derived from out = out.json
  ...
```

A linha de uso mostra o nome do projeto.

<!-- en: 58c0e45301 -->
## Testes

<!-- en: 4448331518 -->
### Testes com nome em Onion

Salve isto como `tests/math_test.on` e execute `onion test`. A biblioteca padrão inclui `onion.test.FunSuite`. Nenhum framework de testes externo é necessário.

```onion
import { onion.test.FunSuite }

class MathSuite extends FunSuite {
public:
  def this {
    test("adds two integers") {
      assertEquals(2 + 3, 5)
    }

    test("rejects invalid input") {
      val error = intercept(IllegalArgumentException::class) {
        throw new IllegalArgumentException("negative size")
      }
      assertEquals(error.getMessage(), "negative size")
    }
  }
}

new MathSuite().run()
```

O construtor registra os casos. `run()` os executa na ordem de declaração. Uma asserção que falha não impede o próximo caso de ser executado. Cada caso tem seu próprio resultado no terminal e em `--report-xml`. O arquivo compartilha uma única captura da saída, mostrada uma vez em caso de falha ou com `--verbose`.

- `assert(condition)` aceita uma mensagem opcional. `fail(message)` falha na hora.
- `assertEquals(actual, expected)` e `assertNotEquals(actual, expected)` comparam valores, incluindo arrays.
- `intercept(ExceptionType::class) { ... }` retorna a exceção correspondente. Outra exceção, ou nenhuma, faz o teste falhar.
- Sobrescreva `beforeAll()`, `beforeEach()`, `afterEach()` ou `afterAll()` para preparar e limpar. A limpeza é executada mesmo em caso de falha.
- `evaluate()` retorna os resultados individuais sem imprimir. Use `run()` na linha de comando.
- Execute um arquivo avulso com `onion tests/math_test.on`. Ele lança a primeira falha depois de executar todos os casos.
- Uma falha mostra sua mensagem e a linha do seu código. Passe `--stacktrace` para `onion` para ver o rastreamento completo da JVM.

<!-- en: 893f229005 -->
### Testes baseados em arquivos

Um arquivo de teste não precisa de uma suíte. Ele passa quando é executado até o fim:

```onion
// src/main.on
def twice(n: Int): Int = n * 2

// tests/main_test.on
Assert::equals(42, twice(21))
```

Um teste chama pelo nome as classes e as funções de nível superior do projeto:

- Uma função declarada no arquivo de teste tem prioridade sobre a do projeto.
- Quando dois arquivos do projeto declaram uma função que serve, a chamada é E0005.
- Os comandos de nível superior do projeto não são executados em um teste. Por isso, uma função chamada que lê um `var` de nível superior encontra `0`, `false` ou `null`. O mesmo vale para uma que lê um `val`, a menos que o valor seja uma constante como `val limit = 10`.
- Um teste não vê as funções de outro arquivo de teste.

Os arquivos são executados um após o outro, na ordem dos nomes. Um que falha não interrompe os outros. O que um teste imprime é mostrado quando ele falha, ou com `--verbose`. Uma falha indica a linha:

```text
$ onion test
test tests/summary_test.on ... FAILED

1 tests, 0 passed, 1 failed
error: tests/summary_test.on:4: AssertionError: Expected true but was false
  4 | Assert::isTrue(words.size == 4)
```

<!-- en: 47585c308f -->
## Limpeza

`onion clean` apaga o diretório `target/` do projeto e nada mais:

```text
$ onion clean
Cleaned target
```

Ele se recusa quando `target` é um link simbólico.

<!-- en: de49c232a8 -->
## Compatibilidade com scripts e o REPL

O nome de um comando só vale como primeiro argumento e escrito exatamente. `onion build.on` executa o script `build.on`, e `onion repl` inicia o [REPL](repl.md).

<!-- en: 281edc49a2 -->
## Ainda não disponível

Um projeto ainda não pode fazer isto:

- vários módulos ou um workspace em um projeto; use em vez disso [um caminho](#another-project-by-path)
- outros diretórios além de `src/` e `tests/`
- compilar só os arquivos que mudaram
- executar de novo sempre que um arquivo muda; um script pode, com `onion --watch`
- scripts ou hooks em `onion.toml`

<!-- en: 1c65830e39 -->
## Próximos passos

- [Executor de scripts (onion)](script-runner.md) - Executar diretamente um único arquivo Onion
- [Compilador (onionc)](compiler.md) - Compilar para arquivos de classe
- [REPL](repl.md) - Programação interativa
