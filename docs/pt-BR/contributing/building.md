<!-- en: 5688e59e83 -->
# Compilar a partir do código-fonte

Você precisa do Git e de um JDK, versão 17 ou posterior. Não é preciso instalar mais nada.

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
./build.on build
target/standalone/dist/bin/onion run/Hello.on
```

O build é o `build.on`, um script Onion. Quem o executa é o compilador semente incluído no repositório, `bootstrap/seed/onion-seed.jar`.

No Windows, inicie-o pelo Java:

```powershell
java -jar bootstrap/seed/onion-seed.jar build.on build
target\standalone\dist\bin\onion.bat run\Hello.on
```

<!-- en: bd7e1c7cac -->
## Tarefas

Execute `./build.on <task>` a partir da raiz da sua cópia do repositório.

| Tarefa | O que faz | Resultado em `target/standalone/` |
|---|---|---|
| `build` | Constrói o compilador, a biblioteca e as ferramentas | `dist/onion.jar`, `dist/lib/`, `dist/bin/` |
| `test` | Executa `test-onion`, `test-llm` e `test-scripts` | `onion-tests.xml`, `llm-tests.xml` |
| `test-onion` | Testa o compilador, a biblioteca e as ferramentas | `onion-tests.xml` |
| `test-bootstrap` | Executa só a verificação de que o compilador reproduz a si mesmo byte a byte. `test-onion` já a inclui |  |
| `test-llm` | Constrói e testa a [bateria LLM](../batteries/llm.md) | `onion-llm.jar`, `llm-tests.xml` |
| `test-scripts` | Testa os scripts do próprio repositório e constrói este site |  |
| `assembly` | Empacota o compilador e suas dependências em um único JAR | `onion-assembly.jar` |
| `dist` | Empacota a distribuição | `onion-dist.zip` |
| `maven` | Prepara o que uma versão publica no Maven Central | `maven/` |
| `release` | Executa `test`, `assembly` e `dist` juntas | tudo o que está acima, exceto `maven/` |
| `update-seed` | Substitui a semente pelo compilador recém-construído | `bootstrap/seed/onion-seed.jar` |

Um build leva cerca de 15 segundos. A suíte completa de testes leva cerca de 8 minutos em 4 núcleos.

| Opção | Significado |
|---|---|
| `--language en` ou `--language ja` | A localidade em que os testes rodam. O padrão é a da máquina |
| `--offline` | Falha em vez de baixar uma dependência ausente |
| `--with-maven` | Com `test`, faz também o que `maven` faz |
| `--version X.Y.Z` | A versão que `maven` grava; o padrão é `0.0.0-local` |

O primeiro build baixa as dependências do Maven Central. `project/dependencies.lock` fixa cada uma pela soma de verificação.

Todo build parte do código-fonte, então não há nada para limpar. Apague `target` para remover toda a saída, inclusive as dependências baixadas.

<!-- en: c7fed0a915 -->
## Como o build funciona

1. A semente compila `src/main/onion`.
2. A semente compila `src/main/onion-late` com base nessas classes.
3. O novo compilador compila as duas árvores outra vez. O resultado contém só essas classes.

As duas árvores Onion devem usar só a sintaxe que a semente entende. [`src/main/onion/README.md`](https://github.com/onion-lang/onion/blob/main/src/main/onion/README.md) explica a ordem.

<!-- en: df42b71eff -->
## Usar o resultado

`target/standalone/dist` é uma instalação completa:

```bash
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion run/Hello.on           # run a script
onionc -d /tmp run/Hello.on  # compile to class files
onion repl                   # start the REPL
```

`onion-assembly.jar` roda sozinho. `java -jar` inicia o compilador, `onionc`. Para executar um script, informe o ponto de entrada:

```bash
./build.on assembly
java -jar target/standalone/onion-assembly.jar -d /tmp run/Hello.on
java -cp target/standalone/onion-assembly.jar onion.tools.OnionCli run/Hello.on
```

<!-- en: fc4b6fa5ef -->
## Executar uma única suíte de testes {#one-suite}

Primeiro faça o build. Depois compile uma vez as classes auxiliares compartilhadas e execute qualquer arquivo de teste como um script:

```bash
./build.on build
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/HelloWorld_test.on
```

- Execute a partir de `src/test/onion`; os testes localizam o repositório a partir dali.
- Depois de mudar o compilador, execute `./build.on build` de novo a partir da raiz.
- Para a localidade japonesa, defina `ONION_JAVA_OPTS=-Duser.language=ja`.
- `Db_test.on` também precisa do driver do banco de dados H2. Aponte `CLASSPATH` para o `h2-*.jar` em `target/standalone/dependencies`, que `./build.on test-onion` baixa.

<!-- en: 6e1d173384 -->
## Medições de desempenho

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner
```

O relatório vai para `target/readiness/benchmark-v3.json`. Para conferir rapidamente que a medição funciona, use as menores configurações:

```bash
java -cp target/standalone/dist/onion.jar onion.tools.BenchmarkRunner --warmups 0 --iterations 1
```

O conjunto mede:

- a compilação de `run/Hello.on`, `run/TodoManager.on` e `run/StatsApp.on` em uma JVM aquecida;
- um processo novo de `onion run/Hello.on`, incluindo o início e o encerramento da JVM;
- as entradas em uma sessão do REPL que não para de crescer;
- a compilação conjunta dos 20 arquivos em `benchmarks/fixtures/automation-project/`.

Cada item é medido 25 vezes, com limite de 30 segundos. O processo novo tem 3 aquecimentos e os demais têm 8; `--warmups N` muda todos. O relatório guarda os tempos brutos, a mediana e o p95, além das configurações e da máquina usadas na medição.

Estes limites são o primeiro marco prático:

| Medição | Mediana | p95 |
|---|---:|---:|
| Processo novo de `onion Hello.on` | 1.5 s | 2.5 s |
| Compilar `Hello.on`, aquecido | 150 ms | 300 ms |
| Compilar `StatsApp.on`, aquecido | 750 ms | 1.2 s |
| Próxima entrada do REPL | 100 ms | 250 ms |
| Projeto de 20 arquivos e cerca de 2.000 linhas | 2.0 s | 3.0 s |

Eles só são exigidos na máquina de referência: Ubuntu 24.04 x86-64, Eclipse Adoptium Temurin JDK 21, dois processadores, 4 GiB de memória, heap máximo de 2 GiB e G1. Nela, um resultado acima de um limite faz a medição falhar. Nas demais, o relatório diz `informational`.

Para ver onde uma compilação gasta seu tempo, use `--profile-compile`:

```bash
target/standalone/dist/bin/onionc -d /tmp --profile-compile run/Hello.on
```

Já `benchmarks/runtime/Idioms.on` mede o código gerado. Ele compara o jeito natural de escrever algo com um laço escrito à mão; uma razão próxima de 1 significa que o jeito natural não custa nada:

```bash
target/standalone/dist/bin/onion benchmarks/runtime/Idioms.on
```

O servidor web tem seus próprios scripts, para comparar sua velocidade com a do nginx e para horas sob carga: veja [benchmarks/server](https://github.com/onion-lang/onion/blob/main/benchmarks/server/README.md).

[benchmarks/languages](https://github.com/onion-lang/onion/blob/main/benchmarks/languages/README.md) compara programas pequenos com os mesmos em Go e Rust.

<!-- en: b0d46fb087 -->
## Solução de problemas

| Mensagem | O que fazer |
|---|---|
| `run this from the root of the checkout` | Entre com `cd` no diretório que contém `build.on` |
| `Missing offline dependency` | Execute uma vez sem `--offline` |
| `HTTP 429 fetching ...` | O Maven Central está limitando o seu endereço; tente de novo mais tarde |
| `Unexpected contents: ...` | Apague o arquivo indicado e faça o build de novo |
| `UnsupportedClassVersionError` | `java -version` mostra um JDK anterior ao 17; no macOS, `export JAVA_HOME=$(/usr/libexec/java_home -v 17)` |

<!-- en: ec0a5212cc -->
## Próximos passos

- [Guia de desenvolvimento](development.md) - Contribuir com o Onion
- [Arquitetura do compilador](../reference/compiler-architecture.md) - Funcionamento interno
- [Testes](development.md#testing-strategy) - Escrever testes
