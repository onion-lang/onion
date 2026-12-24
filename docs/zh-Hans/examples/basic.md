<!-- en: 3a3e7f0a17 -->
# 基础程序

展示 Onion 基本特性的简单程序。

<!-- en: d1de0fb871 -->
## Hello World

最简单的 Onion 程序：

**文件：`Hello.on`**
```onion
println("Hello")
```

**运行：**
```bash
onion Hello.on
```

**输出：**
```
Hello
```

<!-- en: 20461a0072 -->
## 数组

使用数组：

**文件：`Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**主题：**
- 数组的声明与初始化
- 通过索引访问
- 使用 `.length` 属性的 for 循环

<!-- en: 436053cd7a -->
## 字符串拼接

字符串操作与列表迭代：

**文件：`StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**主题：**
- 列表字面量
- 用 `+` 拼接字符串
- `.size` 属性
- 系统输出

<!-- en: 0fd0550852 -->
## 用户输入

读取用户输入：

**文件：`ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**运行：**
```bash
onion ReadLine.on
```

**交互：**
```
What's your name? Alice
Hello, Alice!
```

**主题：**
- 用 `IO::readln()` 读取输入
- 字符串拼接
- 交互式程序

<!-- en: cc568ae6f7 -->
## 动态列表

用追加运算符 `<<` 让列表增长：

**文件：`List.on`**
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

**主题：**
- 创建空列表
- 追加运算符 `<<`
- 通过索引访问集合

<!-- en: 332264cb72 -->
## foreach 循环

用于集合的增强型 for 循环：

**文件：`Foreach.on`**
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

**输出：**
```
hello
world
onion
```

**主题：**
- `foreach` 循环语法
- 循环中的类型标注
- 在循环变量上调用方法

<!-- en: 32e2905421 -->
## 模式匹配

使用 `match` 语句：

**文件：`Match.on`**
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

**主题：**
- `match` 语句
- 一个 case 对应多个值
- 用 `case _` 处理其余情况
- 用 `as` 转换类型
- `Math::random()` 函数

<!-- en: cb6e8c3d41 -->
## 完整示例：数组处理

组合多个概念：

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

**输出：**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## 完整示例：简单计算器

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**输出：**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## CSV 处理

解析 CSV 数据并计算简单的聚合值：

**文件：`CsvProcessor.on`**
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

**主题：**
- 用 `Csv::parseWithHeader` 解析 CSV
- 迭代 `List[Map[String, String]]`
- 用 `JInt::parseInt` 把字符串解析为整数
- 对 null 安全的字段访问

<!-- en: 8917a0c3e9 -->
## 用正则解析日志

用正则表达式从文本中提取数值：

**文件：`RegexLogParser.on`**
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

**主题：**
- 用 `Regex::findFirst` 进行模式匹配
- 用 `substring` 截取字符串
- 聚合列表中的值

<!-- en: 200774d257 -->
## 下一步

- [面向对象示例](oop.md) - 面向对象的程序
- [函数式编程](functional.md) - Lambda 与高阶函数
- [语言指南](../guide/overview.md) - 深入了解各项特性
