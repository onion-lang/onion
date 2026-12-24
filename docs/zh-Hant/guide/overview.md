<!-- en: cc47cf2bc1 -->
# 語言總覽

**從腳本長成真正的程式。** Onion 是靜態型別語言，在 JVM 上執行，可以直接呼叫 Java。

如果您寫過 Java、Kotlin 或 Scala，本頁大部分內容都會很眼熟：類別、介面、泛型、lambda 都如您所預期。本頁會很快帶過這些，好讓您進入真正不同的部分。

<!-- en: a4292f086d -->
## Onion 適合做什麼

Onion 適合那些一開始很小、但不一定會一直小下去的程式。無論規模大小，語言都是同一個：

| 階段 | 您要做的 | 您會得到 |
|---|---|---|
| 腳本 | `onion report.on` | 一個經過型別檢查的檔案；帶有型別的 `main` 提供旗標與 `--help` |
| 專案 | `onion init`, `onion test`, `onion add` | 多個檔案、測試、Maven 函式庫 |
| 發行 | `onion package` | 一個只要有 Java 就能執行的 jar |

第一個階段請見[腳本撰寫](scripting.md)，另外兩個請見[專案命令列](../tools/project-cli.md)。

<!-- en: 161115a6e2 -->
## 讀取外部資料

腳本和服務都會讀取外部的文字。多數語言在邊界上只交給您一個 `String`（一行日誌、一段 JSON、一個命令列引數），其餘由您自理。Onion 請您把這個邊界描述一次，然後由這一份描述得出讀取、寫入、失敗回報與命令列。

```onion
record Access(ip: String, method: String, path: String, status: Int) {
  shape common = re"(\S+) (\w+) (\S+) (\d+)"
}

val each = file"access.log".eachLine(Access::common())
val rows = Outcome::values(each)      // the lines that read
val bad  = Outcome::defects(each)     // the ones that didn't, with line numbers
```

一份千行日誌若有五行損壞，您會得到 995 筆資料，**以及**無法讀取的那五行。多數工具只給您 995 筆，完全不提另外五行。

這個想法在 [Shape](shapes.md) 中說明。以下都是一般的語言功能。

<!-- en: acae06ca32 -->
## 設計目標

1. **大小規模都用同一個語言** - 腳本不必重寫就能成為專案
2. **靜態型別安全** - 在編譯時找出錯誤，同時保持簡潔
3. **誠實的邊界** - 讀取外部資料失敗時，結果是一個說明位置與原因的值
4. **Java 互通** - 不需包裝就能使用任何 Java 函式庫
5. **建置時檢查** - 標示 `ensures result` 的述詞會在編譯時執行
6. **JVM 的效能** - 成熟的執行環境，不必另外安裝虛擬機

<!-- en: 151398199e -->
## 語言特性

<!-- en: aafcba754a -->
### 靜態型別

每個變數和運算式的型別在編譯時都是已知的：

```onion
val name = "Alice"          // inferred as String
val age: Int = 30
val scores = [95, 87, 91]   // inferred as List[Int]
```

型別系統包含：
- 基本型別：`Int`、`Long`、`Double`、`Float`、`Boolean`、`Byte`、`Short`、`Char`
- 參考型別：類別與介面
- 陣列型別：`Type[]`
- null 型別：對 `null` 值的特別處理
- 底型別：`Nothing`，用於不會返回的運算式

<!-- en: 1c93b55d80 -->
### 物件導向

Onion 完整支援物件導向程式設計：

```onion
class Animal {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String {
      return "Some sound"
    }
}

class Dog(n: String) extends Animal(n) {
  public:
    def speak: String {
      return "Woof!"
    }
}
```

特色：
- **類別** - 封裝資料與行為
- **繼承** - 單一類別繼承，可實作多個介面
- **多型** - 方法覆寫與多載
- **存取控制** - 公開／私有的可見性
- **介面** - 抽象的契約

<!-- en: 9a23d6d805 -->
### 函數式元素

Onion 以物件導向為主，同時具備函數式程式設計的功能：

```onion
// Lambda expressions
val filter: (Int) -> Boolean = (x: Int) -> { return x > 10; }

// Closures
def makeCounter(): () -> Int {
  var count: Int = 0
  return () -> {
    count = count + 1;
    return count;
  };
}

val counter: () -> Int = makeCounter()
println(counter())  // 1
println(counter())  // 2
```

特色：
- **Lambda 運算式** - 以 `(params) -> { body }` 語法撰寫的匿名函式
- **閉包** - 會捕捉外層作用域變數的函式
- **一級函式** - 透過 `Function0` 到 `Function10` 介面，把函式當成值

<!-- en: cfb1f49d72 -->
### 以 JVM 為目標

Onion 直接編譯成 JVM 位元組碼：

- 編譯出的 `.class` 檔是標準的 JVM 類別
- 可以和 Java 類別一起打包進 JAR
- 承襲 JVM 的效能特性
- 可使用整個 Java 生態系

<!-- en: fe13ae686a -->
### Java 互通

直接、無縫地使用 Java：

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  javax.swing.JFrame;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val window: JFrame = new JFrame("Title")
```

重點：
- 用 `import { }` 匯入 Java 類別
- 用 `new` 建立 Java 物件
- 照常呼叫 Java 方法
- 實作 Java 介面
- 繼承 Java 類別
- 用 `::` 存取靜態方法

<!-- en: 497e26b67d -->
## 編譯模型

Onion 編譯器採用多階段架構：

```
Source Code (.on)
    ↓
[Parsing] - Tokens and grammar → Untyped AST
    ↓
[Rewriting] - Normalization → Transformed AST
    ↓
[Type Checking] - Type inference & validation → Typed AST
    ↓
[Code Generation] - ASM bytecode generation → .class files
```

<!-- en: 85c0c2ea0f -->
### 編譯方式

1. **檔案編譯**（`onionc`）- 產生 `.class` 檔
2. **執行腳本**（`onion`）- 編譯到記憶體並立即執行
3. **互動式 REPL**（`onion repl`）- 以互動方式求值

<!-- en: 05a2f2643c -->
## 語法重點

<!-- en: 9ef152a93b -->
### 用 `val` / `var` 宣告欄位

用 `val`（不可變）或 `var`（可變）宣告欄位，並以 `this.field` 存取：

```onion
class Counter {
  var count: Int

  public:
    def increment: void {
      this.count = this.count + 1
    }
}
```

<!-- en: 70c2006c7e -->
### 用 `:` 標註型別

型別寫在冒號後面。有初始值時，區域宣告可以省略型別：

```onion
val variable: Type = value
val inferred = value
def method(param: Type): ReturnType { }
```

<!-- en: a903e9c544 -->
### 用 `::` 存取靜態成員

靜態方法與欄位使用 `::`：

```onion
println("Hello")
Math::random()
System::out.println("Java style")
```

預設的靜態匯入讓某些類別成員不必寫 `::`（例如來自 `onion.IO` 的 `println("Hello")`）。這份預設清單刻意保持精簡，只有純粹的輔助函式，再加上主控台這個唯一的例外 `onion.IO`，因此有副作用的程式碼一眼就看得出來：`Files::readText`、`Http::get`、`DateTime::now` 和 `System::exit` 必須寫出類別名稱，或以 `import { onion.Files::* }`（整個類別）或 `import { java.lang.System::exit }`（單一成員）明確匯入。清單在 `src/main/resources/onion/default-static-imports.txt`。

<!-- en: 96a9e816ba -->
### 用 `as` 轉型

轉型運算式使用 `as` 運算子：

```onion
val x: Double = 3.14
val y: Int = (x as Int)  // Cast to Int

val obj: Object = "string"
val str: String = (obj as String)  // Cast to String
```

<!-- en: 21722a4357 -->
### 用 `match` 做模式比對

類似 switch 的模式比對：

```onion
value match {
  case 1 | 2 | 3 =>
    println("Small")
  case 4 | 5 | 6 =>
    println("Medium")
  case _ =>
    println("Large")
}
```

<!-- en: 52ac9e56ee -->
## 和 Java 有何不同？

| 功能 | Java | Onion |
|---------|------|-------|
| 欄位宣告 | `Type field` | `val/var field: Type` |
| 變數宣告 | `Type variable` | `val/var variable[: Type] = value` |
| 靜態存取 | `Class.method()` | `Class::method()` |
| 轉型 | `(Type) value` | `value as Type` |
| Lambda 語法 | `(x) -> x + 1` | `x -> x + 1` |
| 模式比對 | `switch`（Java 14+） | `match` |
| 附加到 List | `list.add(x)` | `list << x` |

<!-- en: f479f095ff -->
## 目前的限制

1. **穩固性** - 編譯器以變異模糊測試、當機重現案例集與程式碼產生正確性測試，嚴守不當機、不誤編譯的標準；若您仍遇到當機或誤編譯，請提交最小的重現範例
2. **抹除式泛型** - 執行時沒有型別引數的資訊；型別引數是不變的（沒有變異性或萬用字元）
3. **尾端呼叫最佳化** - 涵蓋直接與相互的自我遞迴，不含一般的接續傳遞風格
4. **診斷訊息** - 有些錯誤在編譯流程中回報得比理想更晚

`run/` 目錄中的範例都已確認能正確編譯與執行。

<!-- en: 09b2a7b422 -->
## 下一步

- [基本語法](basic-syntax.md) - 學習基礎
- [類別與物件](classes-and-objects.md) - 物件導向程式設計
- [Java 互通](java-interop.md) - 使用 Java 函式庫
