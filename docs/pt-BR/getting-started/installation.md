<!-- en: 046cef0142 -->
# Instalação

Este guia ajuda você a instalar e configurar a linguagem de programação Onion no seu sistema.

<!-- en: e5609ab74b -->
## Pré-requisitos

O Onion roda na JVM e precisa de:

- **Java Development Kit (JDK) 17 ou posterior**

Compilar a partir do código-fonte não exige mais nada.

<!-- en: 6973cad77b -->
## Métodos de instalação

<!-- en: 78980b4e37 -->
### Método 1: baixar o binário pronto (recomendado)

1. Baixe a versão mais recente na [página de lançamentos do GitHub](https://github.com/onion-lang/onion/releases)
2. Extraia o arquivo:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   cd onion-dist
   chmod +x bin/*    # Linux and macOS
   ```
3. Adicione o diretório `bin` ao seu PATH:
   ```bash
   export PATH=$PATH:/path/to/onion-dist/bin
   ```

<!-- en: f890ea157c -->
### Método 2: compilar a partir do código-fonte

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

<!-- en: 158625f527 -->
## Tempo de inicialização e opções da JVM

O Onion inicia uma JVM a cada execução, e carregar o compilador responde pela maior parte desse tempo. Compartilhar essas classes por meio de um arquivo [AppCDS](https://openjdk.org/jeps/350) reduz o tempo mais ou menos pela metade: medido no JDK 25, `onion run/Hello.on` vai de 0,73 s para 0,38 s.

O instalador `curl | sh` cria esse arquivo para você. Se você instalou pelo zip da distribuição, crie-o uma vez depois de extrair:

```bash
ONION_GENERATE_CDS=1 onion run/Hello.on
```

Isso grava `lib/onion.jsa` (cerca de 15 MB) ao lado de `onion.jar`. A geração passa pelo lançador de propósito: o arquivo só serve quando o classpath é igual ao usado na criação. Crie-o de novo depois de atualizar o Onion ou trocar de JDK. Até lá, a JVM recusa em silêncio o arquivo desatualizado e roda normalmente, só que sem o ganho de velocidade.

Outras opções da JVM vão em `ONION_JAVA_OPTS`:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` faz o lançador parar de esconder as mensagens da JVM sobre compartilhamento de classes. É assim que você descobre por que um arquivo está sendo ignorado.

<!-- en: d8a3ec02db -->
### Codificação do console (Windows)

No Windows, `onion`, `onionc`, `onion repl` e os comandos de projeto escrevem a saída e os diagnósticos em UTF-8 quando a saída não é um console do Windows: um pipe, um arquivo ou um terminal como o Git Bash (mintty). Um console de verdade (cmd.exe, PowerShell, Windows Terminal, o terminal do VS Code) mantém sua própria página de códigos, que já é exibida corretamente. stdout e stderr são avaliados separadamente, então `onion script.on > out.txt` grava UTF-8 no arquivo e os diagnósticos no console continuam legíveis. Nas outras plataformas nada muda. Os arquivos-fonte são lidos como UTF-8, a menos que `-encoding` diga outra coisa.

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

<!-- en: 2698772572 -->
### Visual Studio Code

A extensão do Onion colore os arquivos `.on` e mostra erros, autocompletar e referências por meio do [servidor de linguagem](../tools/language-server.md). Ela não está no Marketplace. Construa-a uma vez; é preciso ter o [Node.js](https://nodejs.org/) 20 ou posterior:

```bash
git clone https://github.com/onion-lang/onion.git
cd onion/vscode-onion
npm ci
npm run package                                     # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

- **O servidor de linguagem** é o `bin/onion-lsp` da distribuição ZIP ou de uma compilação a partir do código-fonte. O instalador `curl | sh` não o inclui. Sem ele, você tem só as cores.
- **Para a extensão encontrá-lo**, defina `ONION_HOME` com o diretório que contém `bin`, ou defina `onion.serverPath` no VS Code com o caminho de `onion-lsp`.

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
