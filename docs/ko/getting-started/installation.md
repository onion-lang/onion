<!-- en: 046cef0142 -->
# 설치

이 문서는 시스템에 Onion 프로그래밍 언어를 설치하고 설정하는 방법을 안내합니다.

<!-- en: baa24277b8 -->
## 설치하기

명령 하나면 됩니다. Java도 관리자 권한도 필요 없고, 아무것도 없는 컴퓨터에서도 동작합니다.

**Linux와 macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows**(PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

새 터미널을 열고 사용해 보세요:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

설치 프로그램이 하는 일:

- **Onion:** 최신 릴리스를 내려받아 릴리스의 체크섬과 대조합니다. `onion`, `onionc`, `onion-repl`, 그리고 편집기용 `onion-lsp`가 설치됩니다.
- **Java:** 이미 있는 JDK 17 이상을 사용합니다. 없으면 Onion만 쓰는 JDK([Eclipse Temurin](https://adoptium.net/))를 내려받습니다. 기존 Java는 그대로 둡니다.
- **PATH:** 셸의 시작 파일이나 Windows 사용자 설정에서 명령을 `PATH`에 추가합니다.

|  | Linux와 macOS | Windows |
|---|---|---|
| 설치 위치 | `~/.local` | `%LOCALAPPDATA%\Onion` |
| 업데이트 | 명령을 다시 실행 | 명령을 다시 실행 |
| 다른 위치 | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| 특정 릴리스 | `--version=0.170.0` | `-Version 0.170.0` |
| JDK 내려받지 않기 | `--no-jdk` | `-NoJdk` |
| VS Code 확장 추가 | `--vscode` | `-VSCode` |
| `PATH`를 바꾸지 않기 | `--no-modify-path` | `-NoModifyPath` |
| Onion 제거 | `--uninstall` | `-Uninstall` |

옵션은 끝에 씁니다:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## 다른 설치 방법

<!-- en: 8dae5e9d9c -->
### ZIP 내려받기

JDK 17 이상이 필요합니다.

1. [릴리스 페이지](https://github.com/onion-lang/onion/releases)에서 `onion-dist-<version>.zip`을 내려받습니다.
2. 압축을 풉니다:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. 그 안의 `bin` 디렉터리를 `PATH`에 추가합니다.

<!-- en: d096ce56f4 -->
### 소스에서 빌드하기

JDK 17 이상만 있으면 됩니다.

1. 저장소를 복제합니다:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. 배포판을 빌드합니다. 처음 실행할 때 버전이 고정된 의존성을 내려받습니다.
   ```bash
   ./build.on dist
   ```

   Windows에서는 대신 `java -jar bootstrap/seed/onion-seed.jar build.on dist`를 실행합니다.

   만들어지는 압축 파일은 `target/standalone/onion-dist.zip`입니다. `target/standalone/dist/bin`을 바로 PATH에 추가해도 됩니다.

3. 컴파일러와 의존성을 JAR 하나로 묶으려면 다음을 실행합니다
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. `~/.local/bin`에 셸 명령을 두고 싶다면 로컬 설치 스크립트를 실행합니다:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## 설치 확인

Onion이 제대로 설치되었는지 확인합니다:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## 시작 시간과 JVM 옵션

Onion은 실행할 때마다 JVM을 시작하며, 그 시간의 상당 부분을 컴파일러를 불러오는 데 씁니다. Onion은 이 클래스들을 시작용 아카이브에 보관합니다([클래스 데이터 공유](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)). 덕분에 `run/Hello.on`의 실행 시간이 약 0.32초에서 0.15초로 줄어듭니다(JDK 21).

따로 할 일은 없습니다.

- 처음 실행할 때 백그라운드에서 아카이브를 만듭니다. 약 2초가 걸립니다.
- Onion이나 JDK를 업그레이드하면 다음 실행에서 새로 만듭니다.
- 아카이브는 `onion.jar` 옆의 `lib/onion.jsa`(약 20 MB)입니다. 그곳에 쓸 수 없으면 Onion의 캐시 디렉터리(`$ONION_CACHE_DIR`, Linux에서는 `~/.cache/onion`)에 둡니다.

`ONION_CDS_ARCHIVE=<path>`로 아카이브를 다른 곳에 둘 수 있고, `ONION_CDS_ARCHIVE=off`로 끌 수 있습니다.

그 밖의 JVM 옵션은 `ONION_JAVA_OPTS`에 넣습니다:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1`을 설정하면 실행 스크립트가 클래스 공유에 관한 JVM 메시지를 숨기지 않습니다. 아카이브가 무시되는 이유를 이것으로 알아낼 수 있습니다.

<!-- en: 994d935ab4 -->
### 콘솔 인코딩(Windows)

Windows에서 `onion`, `onionc`, `onion repl`과 프로젝트 명령은 출력 대상이 Windows 콘솔이 아닐 때, 곧 파이프, 파일, Git Bash(mintty) 같은 터미널일 때 출력과 진단 메시지를 UTF-8로 씁니다. 실제 콘솔(cmd.exe, PowerShell, Windows Terminal, VS Code 터미널)은 자기 코드 페이지를 유지하며, 이미 올바르게 표시됩니다. stdout과 stderr는 따로 판단하므로 `onion script.on > out.txt`는 파일에 UTF-8로 쓰고, 콘솔에 나오는 진단 메시지는 그대로 읽을 수 있습니다. 다른 플랫폼에서는 로캘이 없을 때만 달라집니다. 컨테이너나 cron에서는 Java가 출력, 인수, 파일 이름의 `é`를 모두 `?`로 바꿔 버립니다. 이때 Onion은 UTF-8을 사용합니다. 소스 파일은 `-encoding`으로 달리 지정하지 않는 한 UTF-8로 읽습니다.

표준 입력도 같은 규칙을 따릅니다. `IO::readLine`을 비롯한 `IO`의 읽기 메서드는 JDK 17과 JDK 18+ 모두에서 파이프나 파일을 UTF-8로 해독하고(`echo 日本語 | onion script.on`), Windows 콘솔은 그 콘솔의 코드 페이지로 해독합니다. 다른 플랫폼은 JDK 18+가 원래 하던 대로 stdin을 UTF-8로 읽습니다. `onion.Files`와 `file"…"`은 플랫폼의 문자 집합과 상관없이 항상 텍스트를 UTF-8로 읽고 씁니다. 다른 인코딩이 필요하면 `Files::readText`/`writeText`에 `java.nio.charset.Charset`을 넘기세요.

`ONION_CONSOLE_ENCODING`으로 이 선택을 바꿀 수 있습니다:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

설정하지 않거나 `auto`로 두면 위에서 설명한 대로 동작합니다. 다른 인코딩으로 고정하려면 `native`와 함께 `ONION_JAVA_OPTS`에 JVM 자체의 옵션을 쓰세요. JDK 19+에서는 `-Dstdout.encoding=...`과 `-Dstderr.encoding=...`, JDK 17과 18에서는 `-Dsun.stdout.encoding=...`과 `-Dsun.stderr.encoding=...`입니다. 표준 입력은 `-Donion.stdin.encoding=...`으로 고정하며, 실행 스크립트는 이 값을 그대로 둡니다. `native`에서는 예전처럼 JVM의 기본 문자 집합으로 stdin을 해독합니다.

<!-- en: ba97e5b705 -->
### 컴파일 데몬

`onionc`는 실행할 때마다 JVM을 시작하고 컴파일러를 불러와 JIT 컴파일한 다음에야 여러분의 파일을 처리합니다. `ONION_DAEMON=1`을 설정하면 `onionc`는 상주하는 컴파일러 프로세스에 명령줄을 넘기고, 그 출력과 종료 코드를 전달합니다. 이 프로세스는 처음 쓸 때 시작되며 사용자, JDK, Onion 설치마다 하나씩 있습니다. 데몬은 예열된 컴파일러를 실행 사이에 유지하므로, 파일 하나를 컴파일하는 시간이 보통 몇 분의 일로 줄어듭니다:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

데몬은 30분 동안 일이 없으면 스스로 멈춥니다. `java -cp onion.jar onion.tools.daemon.DaemonClient stop`(또는 `status`)으로 직접 제어할 수도 있습니다. 데몬은 본인만 읽을 수 있는 디렉터리(`$XDG_RUNTIME_DIR` 또는 임시 디렉터리, `ONION_DAEMON_SOCKET`으로 변경)의 유닉스 도메인 소켓에서 대기하며, 이를 위해 Java 16 이상이 필요합니다. 데몬에 연결하거나 데몬을 시작할 수 없으면 `onionc`는 예전처럼 자기 프로세스에서 컴파일합니다. `ONION_DAEMON_JAVA_OPTS`는 데몬 자체에 JVM 옵션을 추가합니다. `onion script.on`도 데몬을 씁니다. 데몬이 컴파일해서 클래스를 돌려주고, 프로그램은 늘 그렇듯 여러분의 프로세스에서 실행됩니다.

<!-- en: 663008ccfa -->
## IDE 설정

<!-- en: 0ea7605785 -->
### Visual Studio Code

확장 보기에서 "Onion Language"를 검색하거나 [Marketplace 페이지](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang)를 여세요. VSCodium, Cursor, Windsurf에서는 [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang)에서 찾을 수 있습니다. `.on` 파일을 열면 확장이 Onion도 설치할지 물어봅니다.

터미널에서는 `--vscode`를 주면 설치 프로그램이 확장도 추가합니다. 위의 어느 편집기에서나 됩니다.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

`.on` 파일을 열고 줄 번호 왼쪽을 클릭해 중단점을 설정한 다음 F5를 누르세요. 오류 표시, 자동 완성, 참조, 디버거를 쓸 수 있습니다([언어 서버](../tools/language-server.md)).

- **Onion이 다른 곳에 있다면** `ONION_HOME`을 `bin`이 있는 디렉터리로 설정하거나, VS Code의 `onion.serverPath`를 `onion-lsp`의 경로로 설정하세요.
- **확장을 직접 추가하려면** 배포판에서 `editors/onion-lang.vsix`를 꺼내 `code --install-extension onion-lang.vsix`를 실행하세요. 0.171.0 릴리스부터 들어 있습니다.

<!-- en: 2d5c74c8b5 -->
### 다른 편집기

Language Server Protocol을 지원하는 편집기라면 무엇이든 `onion-lsp`를 시작할 수 있습니다. 표준 입력과 출력으로 통신합니다. [언어 서버](../tools/language-server.md)를 참고하세요.

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Onion 컴파일러 자체를 개발할 때 씁니다:

저장소의 루트를 열고 JDK를 설정합니다. 터미널에서 `./build.on test`를 실행하면 의존성을 내려받고, 빌드하고, Onion 테스트를 실행합니다.

<!-- en: 455dc78d44 -->
## 다음 단계

- [Hello World 튜토리얼](hello-world.md) - 첫 Onion 프로그램 작성하기
- [빠른 시작](quick-start.md) - 핵심 기능 배우기
- [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md), [Python](../guide/from-python.md)에서 오셨다면
