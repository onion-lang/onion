<!-- en: 1bbcc0bc8b -->
# Hello World

來撰寫並執行您的第一個 Onion 程式吧！

<!-- en: dc07e289ba -->
## 經典的 Hello World

建立名為 `Hello.on` 的檔案：

```onion
println("Hello, World!")
```

就這樣！這一行就是完整的 Onion 程式。

<!-- en: 7f62667b08 -->
## 執行您的程式

執行 Onion 程式有兩種方式：

<!-- en: 2e5fd3af08 -->
### 方法一：用 `onion` 直接執行

`onion` 指令會在記憶體中編譯並執行您的程式：

```bash
onion Hello.on
```

輸出：
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### 方法二：用 `onionc` 編譯

編譯成 `.class` 檔，再用 Java 執行：

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` 的陳述式會成為類別 `HelloMain`。`onion.jar` 位於安裝 Onion 的目錄。在 Windows 上，請把 `:` 寫成 `;`。

<!-- en: 34f9ce5e40 -->
## 看懂程式碼

```onion
println("Hello, World!")
```

- `println()` - 輸出一個值並換行。它是 `IO::println()` 的簡寫
- `IO` - 內建的輸入輸出模組
- `::` - 呼叫靜態方法，相當於 Java 的 `.`
- `"Hello, World!"` - 字串字面值

<!-- en: 45d2dd9add -->
## 更多範例

<!-- en: 0619721c19 -->
### 使用變數

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### 取得使用者輸入

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

執行它：
```bash
onion greeting.on
```

輸出：
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### 使用主類別

您也可以用明確的類別定義撰寫程式：

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

這遵循傳統的 Java main 方法形式。

<!-- en: 1af0271313 -->
## 命令列引數

透過 `main` 方法取得命令列引數：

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

帶引數執行：
```bash
onion ArgsDemo.on hello world 123
```

輸出：
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## 下一步

您已經寫好第一個 Onion 程式了，接下來可以閱讀：

- [快速入門指南](quick-start.md) - 學習基本的語言功能
- [基本語法](../guide/basic-syntax.md) - 變數、型別與運算子
