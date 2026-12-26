<!-- en: 046cef0142 -->
# Instalação

Este guia ajuda você a instalar e configurar a linguagem de programação Onion no seu sistema.

<!-- en: baa24277b8 -->
## Instalar

Um único comando. Ele não precisa de Java nem de administrador e funciona em uma máquina vazia.

**Linux e macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Abra um novo terminal e experimente:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

O que o instalador faz:

- **Onion:** baixa a versão mais recente e a confere com as somas de verificação publicadas. Você recebe `onion`, `onionc`, `onion-repl` e, para editores, `onion-lsp`.
- **Java:** usa o seu JDK 17 ou posterior. Se não houver um, baixa um JDK ([Eclipse Temurin](https://adoptium.net/)) que só o Onion usa. O seu próprio Java fica como está.
- **PATH:** adiciona os comandos ao `PATH`, no arquivo de inicialização do seu shell ou nas configurações de usuário do Windows.

|  | Linux e macOS | Windows |
|---|---|---|
| Onde instala | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Atualizar | Execute o comando de novo | Execute o comando de novo |
| Outro local | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Uma versão específica | `--version=0.170.0` | `-Version 0.170.0` |
| Sem baixar um JDK | `--no-jdk` | `-NoJdk` |
| Acrescentar a extensão do VS Code | `--vscode` | `-VSCode` |
| Não mexer no `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Remover o Onion | `--uninstall` | `-Uninstall` |

As opções vão no final:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Outras formas de instalar

<!-- en: 8dae5e9d9c -->
### Baixar o ZIP

É preciso ter um JDK 17 ou posterior.

1. Baixe `onion-dist-<version>.zip` da [página de versões](https://github.com/onion-lang/onion/releases).
2. Extraia o arquivo:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Adicione o diretório `bin` dele ao seu `PATH`.

<!-- en: d096ce56f4 -->
### Compilar a partir do código-fonte

É preciso ter um JDK 17 ou posterior, e nada mais.

1. Clone o repositório:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Construa a distribuição. Na primeira execução, as dependências, com versões fixadas, são baixadas.
   ```bash
   ./build.on dist
   ```

   No Windows, execute `java -jar bootstrap/seed/onion-seed.jar build.on dist`.

   O arquivo gerado é `target/standalone/onion-dist.zip`. Você também pode adicionar `target/standalone/dist/bin` diretamente ao PATH.

3. Para empacotar o compilador e as dependências em um único JAR, execute
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Execute o instalador local se quiser os comandos em `~/.local/bin`:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Verificar a instalação

Confira se o Onion foi instalado corretamente:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Tempo de inicialização e opções da JVM

Onion inicia uma JVM a cada execução, e boa parte desse tempo é gasta carregando o compilador. Onion guarda essas classes em um arquivo de inicialização ([compartilhamento de dados de classes](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)), que reduz o tempo de executar `run/Hello.on` de cerca de 0,32 s para 0,15 s (JDK 21).

Você não precisa fazer nada para isso:

- A primeira execução cria o arquivo em segundo plano. Leva cerca de dois segundos.
- Depois de atualizar o Onion ou o JDK, a execução seguinte cria um novo.
- É o `lib/onion.jsa` (cerca de 20 MB), ao lado de `onion.jar`. Se não for possível gravar ali, ele vai para o diretório de cache do Onion (`$ONION_CACHE_DIR`, ou `~/.cache/onion` no Linux).

`ONION_CDS_ARCHIVE=<path>` coloca o arquivo em outro lugar, e `ONION_CDS_ARCHIVE=off` o desativa.

Outras opções da JVM vão em `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` faz o lançador parar de esconder as mensagens da JVM sobre compartilhamento de classes. É assim que você descobre por que um arquivo está sendo ignorado.

<!-- en: 994d935ab4 -->
### Codificação do console (Windows)

No Windows, `onion`, `onionc`, `onion repl` e os comandos de projeto escrevem a saída e os diagnósticos em UTF-8 quando a saída não é um console do Windows: um pipe, um arquivo ou um terminal como o Git Bash (mintty). Um console de verdade (cmd.exe, PowerShell, Windows Terminal, o terminal do VS Code) mantém sua própria página de códigos, que já é exibida corretamente. stdout e stderr são avaliados separadamente, então `onion script.on > out.txt` grava UTF-8 no arquivo e os diagnósticos no console continuam legíveis. Nas outras plataformas, só importa a falta de uma localidade definida: em um contêiner ou no cron, o Java transformaria cada `é` em `?`, na saída, nos argumentos e nos nomes de arquivo. Nesse caso, o Onion usa UTF-8. Os arquivos-fonte são lidos como UTF-8, a menos que `-encoding` diga outra coisa.

A entrada padrão segue a mesma regra: `IO::readLine` e os outros leitores de `IO` decodificam um pipe ou arquivo como UTF-8 (`echo 日本語 | onion script.on`), e um console do Windows na sua própria página de códigos, tanto no JDK 17 quanto no JDK 18+. As outras plataformas leem stdin como UTF-8, como o JDK 18+ já fazia. `onion.Files` e `file"…"` sempre leem e escrevem texto em UTF-8, qualquer que seja a codificação da plataforma; para outra codificação, `Files::readText`/`writeText` aceitam um `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` muda essa escolha:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Sem definir, ou com `auto`, vale o comportamento descrito acima. Para fixar outra codificação, combine `native` com a opção da própria JVM em `ONION_JAVA_OPTS`: `-Dstdout.encoding=...` e `-Dstderr.encoding=...` no JDK 19+, `-Dsun.stdout.encoding=...` e `-Dsun.stderr.encoding=...` nos JDK 17 e 18. A entrada padrão é fixada com `-Donion.stdin.encoding=...`, que os lançadores mantêm como está; com `native`, stdin é decodificado com a codificação padrão da JVM, como antes.

<!-- en: ba97e5b705 -->
### O daemon de compilação

Cada execução de `onionc` inicia uma JVM, carrega o compilador e o compila em tempo de execução antes de chegar ao seu arquivo. Com `ONION_DAEMON=1`, `onionc` entrega a linha de comando a um processo compilador residente e repassa a saída e o código de saída. Esse processo é iniciado no primeiro uso, um por usuário, JDK e instalação do Onion. O daemon mantém o compilador aquecido entre as execuções, então compilar um único arquivo costuma levar uma fração do tempo:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

O daemon para sozinho depois de 30 minutos sem trabalho; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (ou `status`) o controla manualmente. Ele escuta em um socket de domínio Unix, em um diretório que só você pode ler (`$XDG_RUNTIME_DIR` ou o diretório temporário; mude com `ONION_DAEMON_SOCKET`), e para isso precisa do Java 16 ou posterior. Quando não é possível contatá-lo ou iniciá-lo, `onionc` simplesmente compila no próprio processo, como antes. `ONION_DAEMON_JAVA_OPTS` adiciona opções da JVM ao próprio daemon. `onion script.on` também o usa: o daemon compila e devolve as classes, e o programa roda no seu próprio processo, como sempre.

<!-- en: 663008ccfa -->
## Configuração da IDE

<!-- en: 0ea7605785 -->
### Visual Studio Code

Procure "Onion Language" na visualização de extensões, ou abra [a página dela no Marketplace](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). O VSCodium, o Cursor e o Windsurf a encontram no [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang). Abra um arquivo `.on` e a extensão se oferece para instalar também o Onion.

Em um terminal, `--vscode` faz o instalador adicionar também a extensão, em qualquer um desses editores.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Abra um arquivo `.on`, clique à esquerda de um número de linha para definir um ponto de parada e pressione F5. Você terá erros, autocompletar, referências e um depurador ([servidor de linguagem](../tools/language-server.md)).

- **Se o Onion estiver em outro lugar,** defina `ONION_HOME` com o diretório que contém `bin`, ou defina `onion.serverPath` no VS Code com o caminho de `onion-lsp`.
- **Para acrescentar a extensão à mão,** tire `editors/onion-lang.vsix` da distribuição e execute `code --install-extension onion-lang.vsix`. As versões a trazem a partir da 0.171.0.

<!-- en: 2d5c74c8b5 -->
### Outros editores

Qualquer editor compatível com o Language Server Protocol pode iniciar o `onion-lsp`. Ele se comunica pela entrada e pela saída padrão. Veja [Servidor de linguagem](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Para desenvolver o próprio compilador do Onion:

Abra a raiz do repositório e configure um JDK. Execute `./build.on test` no terminal para baixar as dependências, compilar e rodar os testes do Onion.

<!-- en: 455dc78d44 -->
## Próximos passos

- [Tutorial Olá, mundo](hello-world.md) - Escreva seu primeiro programa em Onion
- [Início rápido](quick-start.md) - Aprenda o essencial
- Vindo de [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) ou [Python](../guide/from-python.md)
