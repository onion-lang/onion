<!-- en: 046cef0142 -->
# 安装

本指南帮助你在自己的系统上安装并设置 Onion 编程语言。

<!-- en: baa24277b8 -->
## 安装

只需一条命令。它不需要 Java，也不需要管理员权限，在一台全新的机器上就能运行。

**Linux 和 macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows**（PowerShell）

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

打开一个新的终端试一试：

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

安装程序会做这些事：

- **Onion：**下载最新版本，并与该版本的校验和核对。你会得到 `onion`、`onionc`、`onion-repl`，以及供编辑器使用的 `onion-lsp`。
- **Java：**使用你已有的 JDK 17 或更高版本。如果没有，就下载一个只供 Onion 使用的 JDK（[Eclipse Temurin](https://adoptium.net/)）。你自己的 Java 保持不变。
- **PATH：**在 shell 的启动文件或 Windows 用户设置中，把这些命令加入 `PATH`。

|  | Linux 和 macOS | Windows |
|---|---|---|
| 安装位置 | `~/.local` | `%LOCALAPPDATA%\Onion` |
| 更新 | 再次运行该命令 | 再次运行该命令 |
| 换一个位置 | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| 指定版本 | `--version=0.170.0` | `-Version 0.170.0` |
| 不下载 JDK | `--no-jdk` | `-NoJdk` |
| 添加 VS Code 扩展 | `--vscode` | `-VSCode` |
| 不修改 `PATH` | `--no-modify-path` | `-NoModifyPath` |
| 卸载 Onion | `--uninstall` | `-Uninstall` |

选项写在末尾：

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## 其他安装方式

<!-- en: 8dae5e9d9c -->
### 下载 ZIP

需要 JDK 17 或更高版本。

1. 从[发布页面](https://github.com/onion-lang/onion/releases)下载 `onion-dist-<version>.zip`。
2. 解压：
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. 把其中的 `bin` 目录加入 `PATH`。

<!-- en: d096ce56f4 -->
### 从源码构建

需要 JDK 17 或更高版本，除此之外什么都不需要。

1. 克隆仓库：
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. 构建发行包。首次运行会下载版本固定的依赖。
   ```bash
   ./build.on dist
   ```

   在 Windows 上，改为运行 `java -jar bootstrap/seed/onion-seed.jar build.on dist`。

   生成的压缩包是 `target/standalone/onion-dist.zip`。你也可以直接把 `target/standalone/dist/bin` 加入 PATH。

3. 若要把编译器和依赖打包成单个 JAR，运行
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. 如果想在 `~/.local/bin` 中使用这些命令，运行本地安装脚本：
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## 验证安装

检查 Onion 是否安装正确：

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## 启动时间与 JVM 参数

Onion 每次运行都会启动一个 JVM，其中很大一部分时间用于加载编译器。Onion 把这些类保存在启动归档中（[类数据共享](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)），使运行 `run/Hello.on` 的时间从约 0.32 秒缩短到 0.15 秒（JDK 21）。

你不需要为此做任何事：

- 第一次运行会在后台创建归档，大约需要两秒。
- 升级 Onion 或 JDK 之后，下一次运行会重新创建归档。
- 归档是 `onion.jar` 旁边的 `lib/onion.jsa`（约 20 MB）。如果那里不可写，就放到 Onion 的缓存目录（`$ONION_CACHE_DIR`，在 Linux 上默认是 `~/.cache/onion`）。

`ONION_CDS_ARCHIVE=<path>` 可以把归档放到别处，`ONION_CDS_ARCHIVE=off` 可以关闭它。

其他 JVM 参数写在 `ONION_JAVA_OPTS` 中：

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1` 会让启动脚本不再隐藏 JVM 关于类共享的消息，可以借此查出归档为什么被忽略。

<!-- en: 994d935ab4 -->
### 控制台编码（Windows）

在 Windows 上，如果输出不是 Windows 控制台，而是管道、文件或 Git Bash（mintty）之类的终端，`onion`、`onionc`、`onion repl` 和项目命令会以 UTF-8 写出输出和诊断信息。真正的控制台（cmd.exe、PowerShell、Windows Terminal、VS Code 终端）保留自己的代码页，本来就能正确显示。stdout 和 stderr 分别判断，因此 `onion script.on > out.txt` 向文件写入 UTF-8，而控制台上的诊断信息仍然可读。在其他平台上，只有缺少区域设置时才有区别：在容器或 cron 中，Java 会把输出、参数和文件名里的每个 `é` 都变成 `?`。Onion 在这种情况下使用 UTF-8。除非用 `-encoding` 另行指定，源文件按 UTF-8 读取。

标准输入遵循同样的规则：在 JDK 17 和 JDK 18+ 上，`IO::readLine` 等 `IO` 读取方法都把管道或文件按 UTF-8 解码（`echo 日本語 | onion script.on`），把 Windows 控制台按其代码页解码。其他平台按 UTF-8 读取 stdin，与 JDK 18+ 原有的行为相同。无论平台字符集是什么，`onion.Files` 和 `file"…"` 总是以 UTF-8 读写文本；需要其他编码时，给 `Files::readText`/`writeText` 传入 `java.nio.charset.Charset`。

`ONION_CONSOLE_ENCODING` 可以覆盖这一选择：

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

不设置或设为 `auto` 时，行为如上所述。要固定为其他编码，请把 `native` 与 `ONION_JAVA_OPTS` 中 JVM 自己的参数组合使用：JDK 19+ 用 `-Dstdout.encoding=...` 和 `-Dstderr.encoding=...`，JDK 17 和 18 用 `-Dsun.stdout.encoding=...` 和 `-Dsun.stderr.encoding=...`。标准输入用 `-Donion.stdin.encoding=...` 固定，启动脚本会原样保留它；设为 `native` 时，stdin 仍按 JVM 的默认字符集解码。

<!-- en: ba97e5b705 -->
### 编译守护进程

每次运行 `onionc` 都要启动 JVM、加载编译器并对它做即时编译，然后才轮到你的文件。设置 `ONION_DAEMON=1` 后，`onionc` 会把命令行交给一个常驻的编译进程，并转发它的输出和退出码。该进程在首次使用时启动，每个用户、JDK 和 Onion 安装各有一个。守护进程在多次运行之间保留预热好的编译器，因此编译单个文件通常只需原来的一小部分时间：

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

守护进程空闲 30 分钟后会自行停止；也可以用 `java -cp onion.jar onion.tools.daemon.DaemonClient stop`（或 `status`）手动控制。它监听一个 Unix 域套接字，所在目录只有你能读取（`$XDG_RUNTIME_DIR` 或临时目录，可用 `ONION_DAEMON_SOCKET` 覆盖），为此需要 Java 16 或更高版本。无法连接或启动守护进程时，`onionc` 就像以前一样在自己的进程内编译。`ONION_DAEMON_JAVA_OPTS` 为守护进程本身添加 JVM 参数。`onion script.on` 也使用它：守护进程负责编译并交回类，程序本身仍在你自己的进程中运行。

<!-- en: 663008ccfa -->
## IDE 设置

<!-- en: 0ea7605785 -->
### Visual Studio Code

在扩展视图中搜索 "Onion Language"，或打开[它的 Marketplace 页面](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang)。VSCodium、Cursor 和 Windsurf 可以在 [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang) 上找到它。打开一个 `.on` 文件，扩展就会提议把 Onion 也装上。

在终端中，`--vscode` 会让安装程序同时装上扩展，以上任何编辑器都可以。

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

打开一个 `.on` 文件，点击行号左侧设置断点，然后按 F5。你将获得错误提示、补全、引用和调试器（[语言服务器](../tools/language-server.md)）。

- **如果 Onion 在别的位置**，把 `ONION_HOME` 设为包含 `bin` 的目录，或在 VS Code 中把 `onion.serverPath` 设为 `onion-lsp` 的路径。
- **如果要手动添加扩展**，从发行包中取出 `editors/onion-lang.vsix`，然后运行 `code --install-extension onion-lang.vsix`。从 0.171.0 起的版本都包含它。

<!-- en: 2d5c74c8b5 -->
### 其他编辑器

任何支持 Language Server Protocol 的编辑器都可以启动 `onion-lsp`。它通过标准输入和输出通信。参见[语言服务器](../tools/language-server.md)。

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

用于开发 Onion 编译器本身：

打开仓库根目录并配置 JDK。在终端运行 `./build.on test`，它会获取依赖、构建并运行 Onion 测试套件。

<!-- en: 455dc78d44 -->
## 下一步

- [Hello World 教程](hello-world.md) - 编写你的第一个 Onion 程序
- [快速上手](quick-start.md) - 学习核心功能
- 来自 [Java](../guide/from-java.md)、[Kotlin](../guide/from-kotlin.md) 或 [Python](../guide/from-python.md)
