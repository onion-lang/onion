<!-- en: 58942a6267 -->
# Efeitos

Um efeito é algo que uma chamada pode fazer no mundo fora do programa, como ler um arquivo ou usar a rede. O compilador calcula os efeitos de cada método, e `--effects` os imprime:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` compila e imprime. `onion --effects` imprime e depois executa o script.

Esta página lista os efeitos, explica de onde eles vêm e diz o que a análise promete e o que não promete. Um `tool` os usa para declarar o que pode fazer: veja o [guia de tools](../guide/tools.md).

<!-- en: a3866f3c85 -->
## O vocabulário

Um método tem um conjunto de efeitos. O conjunto vazio é impresso como `pure`.

| Efeito | O que a chamada pode fazer |
|---|---|
| `read` | Ler o sistema de arquivos |
| `write` | Escrever no sistema de arquivos. `Files::copy` tem `read` e `write` |
| `net` | Usar a rede, em qualquer direção |
| `exec` | Iniciar, substituir ou encerrar um processo: `Proc::run`, e também `System::exit` |
| `env` | Ler o ambiente do processo: variáveis de ambiente, propriedades do sistema, o diretório de trabalho, estatísticas da JVM |
| `clock` | Ler o relógio ou esperar por ele: `DateTime::now`, `Timing::sleep` |
| `rand` | Obter um valor de uma fonte aleatória |
| `console` | Usar a entrada padrão, a saída padrão ou a saída de erros |
| `unknown` | Qualquer coisa: o compilador não tem informações sobre esta chamada |

Um método Java que ninguém classificou é `unknown`, não `pure`. Um `tool` que faz uma chamada dessas precisa permitir `unknown` explicitamente.

Há mais um efeito, `mutate`, que é interno. Ele significa que a chamada escreve em memória que continua existindo depois dela: um campo, um elemento de array, uma coleção, um `StringBuilder`. Ele diz respeito ao estado do próprio programa, então um `tool` nunca o declara (`requires { mutate }` é E0079). Uma expressão de [contrato](specification.md) não pode tê-lo.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Um construtor que preenche o próprio `this` não modifica nada, porque ninguém mais tem o objeto ainda. Por isso `new Counter(1)` é `pure`.

<!-- en: 69fa931ead -->
## De onde vêm as informações

O compilador traz uma tabela, `onion/effect-table.txt`. Cada linha classifica um método, ou uma classe inteira com `*`. A linha de um método tem prioridade sobre a linha da classe:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

A tabela cobre:

- **Toda a biblioteca padrão.** As classes com efeitos são `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` e `ToolCli`. Entre os métodos de extensão embutidos, `getOrPut` de `Map` (`onion.prelude.Extension$Map_K_V`) é `mutate`.
- **Os valores e coleções comuns do JDK**, e `java.time`, cujos métodos `now` são `clock`.
- **O acesso a arquivos do JDK**: os fluxos de arquivo e `File` de `java.io`, e `java.nio.file.Files`. Classes que envolvem outras, como `BufferedReader`, continuam `unknown`, porque podem envolver um socket ou `System.in`.
- **Chamadas do JDK com efeitos conhecidos**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep` e `PrintStream`, o tipo de `System::out`.

Para classes que guardam estado mutável, como `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` e `StringJoiner`, o padrão é `mutate`. Só aparecem como `pure` os métodos que comprovadamente não alteram o objeto, e também os construtores. Assim, um método acrescentado por um JDK posterior nunca é `pure` por engano.

A tabela conhece tipos, não objetos. Um `PrintStream` conta como `console` mesmo quando escreve em um arquivo. Quando isso importar, use `Files` e `IO`.

<!-- en: da175cbc5d -->
## Bibliotecas podem classificar suas próprias chamadas

O jar de uma biblioteca pode levar sua própria tabela, no mesmo formato, em:

```text
META-INF/onion/effect-table.txt
```

O compilador a lê de cada jar do classpath de compilação: `-classpath`, as linhas `//> using dep` de um script e as `[dependencies]` de um projeto. Um `tool` que chama a biblioteca declara então os efeitos reais, como `requires { net, env }`, em vez de `unknown`.

Um efeito pode indicar um operando fixo, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- O operando é tudo o que vai do primeiro `:` até a próxima `,`, sem os espaços em volta.
- Ele não pode ser vazio, e `pure` e `unknown` não aceitam nenhum.
- `--plan` o mostra, e `--contract` o lista em `staticOperands`, para cada chamada desse método. Ele se soma aos operandos lidos da própria chamada (veja [Operandos que o código-fonte deixa escritos](../guide/tools.md#operands-the-source-spells-out)).

O compilador aplica estas regras à tabela de uma biblioteca:

- **Só as próprias classes.** Uma linha só vale se o arquivo da classe estiver no mesmo jar. As outras são ignoradas, com um aviso por jar, **W0018**.
- **A tabela embutida tem prioridade para `onion.*` e `java.*`.** Uma biblioteca ainda pode classificar uma classe `onion.*` que a tabela embutida não cobre, como `onion.llm.Llm`.
- **O primeiro jar do classpath é o dono da classe.** Quando dois jars classificam a mesma classe, só valem as linhas do primeiro.
- **Uma tabela malformada é ignorada por inteiro.** O aviso **W0017** indica o jar e a linha. As chamadas ao jar voltam a ser `unknown`, então um `tool` que o usa falha com E0077.

O compilador só lê essas tabelas para um programa que declara um `tool`, ou com `--effects`. Ele não olha em diretórios do classpath. `--Wno W0017,W0018` silencia os dois avisos.

<!-- en: 3b1b297eb1 -->
## Como o conjunto de um método é calculado

O compilador examina cada chamada do corpo e junta os efeitos:

- Uma chamada a uma biblioteca recebe os efeitos da tabela.
- Uma chamada a um método ou construtor do seu programa recebe os efeitos calculados para ele, por qualquer número de chamadas, inclusive com recursão.
- Uma chamada que nenhum dos dois explica é `unknown`.

Dois casos podem surpreender você:

- **Uma lambda** conta para o método que a cria, não para o que a chama.
- **Um argumento padrão** conta para cada chamador que o omite. Com `def f(n: Long = System::currentTimeMillis())`, `f` é `pure` e quem chama `f()` tem `clock`.

O resultado diz o que um método *pode* fazer, não o que ele fará em uma execução. Um ramo que nunca é executado também conta. A pergunta é "o que eu permito quando executo isto?", então um efeito a mais não faz mal, e um a menos faz.

<!-- en: 5e3e6e11ef -->
## O que isto não promete

- **Não é uma sandbox.** Nada impede um programa de rodar. Os efeitos existem para que você, ou um `tool`, possa decidir se ele deveria rodar.
- **Reflexão, carregadores de classes e código nativo não são seguidos.** A chamada que chega até eles é `unknown`.
- **A tabela descreve a biblioteca padrão como ela é distribuída.** Se você fornecer uma classe própria chamada `onion.Files`, a tabela ainda responde por ela.
- **Os operandos são incompletos.** `--plan` também mostra os operandos que consegue ler no código-fonte: o servidor de uma URL literal, um comando de `Proc`, o nome passado a `System::getenv`, um caminho literal. Um operando que não é um literal é impresso como `(operand not statically known)` e nunca é adivinhado.
