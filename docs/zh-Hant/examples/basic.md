<!-- en: 3a3e7f0a17 -->
# 基本範例

展示 Onion 基本功能的簡單程式。

<!-- en: d1de0fb871 -->
## Hello World

最簡單的 Onion 程式：

**檔案：`Hello.on`**
```onion
println("Hello")
```

**執行：**
```bash
onion Hello.on
```

**輸出：**
```
Hello
```

<!-- en: 20461a0072 -->
## 陣列

使用陣列：

**檔案：`Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**主題：**
- 陣列的宣告與初始化
- 以索引存取
- 使用 `.length` 屬性的 for 迴圈

<!-- en: 436053cd7a -->
## 字串串接

字串操作與清單迭代：

**檔案：`StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**主題：**
- 清單字面值
- 以 `+` 串接字串
- `.size` 屬性
- 系統輸出

<!-- en: 0fd0550852 -->
## 使用者輸入

讀取使用者輸入：

**檔案：`ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**執行：**
```bash
onion ReadLine.on
```

**互動：**
```
What's your name? Alice
Hello, Alice!
```

**主題：**
- 以 `IO::readln()` 讀取輸入
- 字串串接
- 互動式程式

<!-- en: cc568ae6f7 -->
## 動態清單

以附加運算子 `<<` 擴充清單：

**檔案：`List.on`**
```onion
val list: List[String] = [];

list << "a";
list << "b";
list << "c";
list << "d";

for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println(list[i]);
}
```

**主題：**
- 建立空清單
- 附加運算子 `<<`
- 以索引存取集合

<!-- en: 332264cb72 -->
## foreach 迴圈

用於集合的增強型 for 迴圈：

**檔案：`Foreach.on`**
```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]
list << "HELLO";
list << "WORLD";
list << "ONION";

foreach object: String in list {
  println(object.toLowerCase())
}
```

**輸出：**
```
hello
world
onion
```

**主題：**
- `foreach` 迴圈語法
- 迴圈中的型別標註
- 對迴圈變數呼叫方法

<!-- en: 32e2905421 -->
## 模式比對

使用 `match` 陳述式：

**檔案：`Match.on`**
```onion
val value: Int = (Math::random() * 10) as Int

value match {
  case 0 | 1 | 2 | 3 =>
    println("Low: " + value)
  case 4 | 5 | 6 =>
    println("Medium: " + value)
  case 7 | 8 | 9 =>
    println("High: " + value)
  case _ =>
    println("Out of range: " + value)
}
```

**主題：**
- `match` 陳述式
- 每個 case 有多個值
- 以 `case _` 處理其他一切
- 以 `as` 轉型
- `Math::random()` 函式

<!-- en: cb6e8c3d41 -->
## 完整範例：處理陣列

結合多個概念：

```onion
import { java.util.ArrayList; }

// Create numbers list
val numbers: java.util.List[Int] = [10, 20, 30, 40, 50]

// Filter even numbers
val evens: ArrayList[Integer] = new ArrayList[Integer]
foreach num: Int in numbers {
  if num % 2 == 0 {
    evens << num
  }
}

// Print results
println("Even numbers:")
foreach even: Object in evens {
  println((even as Int))
}
```

**輸出：**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## 完整範例：簡單的計算機

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**輸出：**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## 處理 CSV

剖析 CSV 資料並計算簡單的彙總：

**檔案：`CsvProcessor.on`**
```onion
import {
  java.lang.Integer as JInt;
}

class CsvProcessor {
public:
  static def main(args: String[]): String {
    val input = "name,score\nAlice,85\nBob,92\nCharlie,78\nDiana,95\n"
    val rows = Csv::parseWithHeader(input)

    var total: Int = 0
    var count: Int = 0
    for var i: Int = 0; i < rows.size(); i = i + 1 {
      val row = rows.get(i)
      val scoreText = row.get("score")
      if (scoreText != null) {
        total = total + JInt::parseInt(scoreText)
        count = count + 1
      }
    }

    var average: Int = 0
    if (count > 0) {
      average = total / count
    }
    return "Processed " + count.toString() + " rows, average score = " + average.toString()
  }
}
```

**主題：**
- 以 `Csv::parseWithHeader` 剖析 CSV
- 迭代 `List[Map[String, String]]`
- 以 `JInt::parseInt` 將字串剖析為整數
- 對 null 安全的欄位存取

<!-- en: 8917a0c3e9 -->
## 以正規表示式剖析日誌

以正規表示式從文字中擷取數值：

**檔案：`RegexLogParser.on`**
```onion
import {
  java.lang.Integer as JInt;
}

class RegexLogParser {
public:
  static def main(args: String[]): String {
    val logs = [
      "[INFO] request took 45ms",
      "[WARN] request took 120ms",
      "[INFO] request took 30ms"
    ]

    val pattern = "\\d+ms"
    var total: Int = 0
    var count: Int = 0

    for var i: Int = 0; i < logs.size(); i = i + 1 {
      val line = logs.get(i)
      val match = Regex::findFirst(line, pattern)
      if (match.length() > 0) {
        val msText = match.substring(0, match.length() - 2)
        total = total + JInt::parseInt(msText)
        count = count + 1
      }
    }

    var average: Int = 0
    if (count > 0) {
      average = total / count
    }
    return "Average response time: " + average.toString() + "ms"
  }
}
```

**主題：**
- 以 `Regex::findFirst` 比對模式
- 以 `substring` 擷取部分字串
- 彙總清單中的值

<!-- en: 200774d257 -->
## 下一步

- [物件導向範例](oop.md) - 物件導向程式
- [函數式範例](functional.md) - Lambda 與高階函式
- [語言指南](../guide/overview.md) - 深入了解各項功能
