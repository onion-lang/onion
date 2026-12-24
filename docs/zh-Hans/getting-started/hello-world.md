<!-- en: 1bbcc0bc8b -->
# Hello World

来编写并运行你的第一个 Onion 程序吧！

<!-- en: dc07e289ba -->
## 经典的 Hello World

创建一个名为 `Hello.on` 的文件：

```onion
println("Hello, World!")
```

就这么简单！这一行就是一个完整的 Onion 程序。

<!-- en: 7f62667b08 -->
## 运行程序

运行 Onion 程序有两种方法：

<!-- en: 2e5fd3af08 -->
### 方法一：用 `onion` 直接运行

`onion` 命令在内存中编译并运行你的程序：

```bash
onion Hello.on
```

输出：
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### 方法二：用 `onionc` 编译

编译成 `.class` 文件，再用 Java 运行：

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` 中的语句会成为类 `HelloMain`。`onion.jar` 在安装 Onion 的目录中。在 Windows 上，请用 `;` 代替 `:`。

<!-- en: 34f9ce5e40 -->
## 理解代码

```onion
println("Hello, World!")
```

- `println()` - 输出一个值并换行。它是 `IO::println()` 的简写
- `IO` - 内置的输入输出模块
- `::` - 调用静态方法，相当于 Java 中的 `.`
- `"Hello, World!"` - 字符串字面量

<!-- en: 45d2dd9add -->
## 更多示例

<!-- en: 0619721c19 -->
### 使用变量

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### 读取用户输入

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

运行：
```bash
onion greeting.on
```

输出：
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### 使用主类

你也可以用显式的类定义来编写程序：

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

这与 Java 传统的 main 方法写法一致。

<!-- en: 1af0271313 -->
## 命令行参数

通过 `main` 方法读取命令行参数：

```onion
class ArgsDemo {
  public:
    static def main(args: String[]): void {
      println("Number of arguments: " + args.length)
      for var i: Int = 0; i < args.length; i = i + 1 {
        println("Arg " + i + ": " + args[i])
      }
    }
}
```

带参数运行：
```bash
onion ArgsDemo.on hello world 123
```

输出：
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## 下一步

你已经写出了第一个 Onion 程序，接下来可以阅读：

- [快速上手](quick-start.md) - 学习语言的核心功能
- [基本语法](../guide/basic-syntax.md) - 变量、类型和运算符
