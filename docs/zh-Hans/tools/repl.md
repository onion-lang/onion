<!-- en: 2d351b7931 -->
# REPL

Onion REPL 由 `onion.tools.Repl` 实现，是这门语言主要的交互式 shell。

<!-- en: 38da79ee72 -->
## 启动 REPL

可以用以下任一方式启动：

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## 主要功能

- 带续行提示符的多行输入
- 在会话范围内有效的 `module`、`import`、`val`、`var`、`def` 和类声明
- 为求值过的表达式保留 `resN` 绑定
- 通过 JLine 3 提供历史记录和语法高亮
- 重复查看同一源代码快照时使用会话编译缓存

<!-- en: 49cf5652ad -->
## 命令

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## 示例

<!-- en: 9f780d41e4 -->
### 结果与 `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### 多行定义

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### 查看类型与字节码

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### 加载文件

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## 说明

- `onion repl` 和 `onion-repl` 启动同一个实现。
- 研究编译器性能时，`:time` 便于比较 REPL 的编译和求值延迟。
- `:bytecode` 用 ASM 跟踪显示类的输出，所以除主要生成的类之外，可能还会出现辅助类和闭包类。
