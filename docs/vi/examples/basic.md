<!-- en: 3a3e7f0a17 -->
# Ví dụ cơ bản

Các chương trình đơn giản minh họa những tính năng nền tảng của Onion.

<!-- en: d1de0fb871 -->
## Hello World

Chương trình Onion đơn giản nhất:

**Tệp: `Hello.on`**
```onion
println("Hello")
```

**Chạy:**
```bash
onion Hello.on
```

**Kết quả:**
```
Hello
```

<!-- en: 20461a0072 -->
## Mảng

Làm việc với mảng:

**Tệp: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Chủ đề:**
- Khai báo và khởi tạo mảng
- Truy cập theo chỉ số
- Vòng lặp for với thuộc tính `.length`

<!-- en: 436053cd7a -->
## Nối chuỗi

Thao tác chuỗi và duyệt danh sách:

**Tệp: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Chủ đề:**
- Literal danh sách
- Nối chuỗi bằng `+`
- Thuộc tính `.size`
- Xuất ra hệ thống

<!-- en: 0fd0550852 -->
## Dữ liệu người dùng nhập

Đọc dữ liệu người dùng nhập:

**Tệp: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Chạy:**
```bash
onion ReadLine.on
```

**Tương tác:**
```
What's your name? Alice
Hello, Alice!
```

**Chủ đề:**
- `IO::readln()` để đọc dữ liệu nhập
- Nối chuỗi
- Chương trình tương tác

<!-- en: cc568ae6f7 -->
## Danh sách động

Thêm vào danh sách bằng toán tử nối thêm `<<`:

**Tệp: `List.on`**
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

**Chủ đề:**
- Tạo danh sách rỗng
- Toán tử nối thêm `<<`
- Truy cập tập hợp theo chỉ số

<!-- en: 332264cb72 -->
## Vòng lặp foreach

Vòng lặp for nâng cao với tập hợp:

**Tệp: `Foreach.on`**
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

**Kết quả:**
```
hello
world
onion
```

**Chủ đề:**
- Cú pháp vòng lặp `foreach`
- Ghi kiểu trong vòng lặp
- Gọi phương thức trên biến vòng lặp

<!-- en: 32e2905421 -->
## Khớp mẫu

Dùng câu lệnh `match`:

**Tệp: `Match.on`**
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

**Chủ đề:**
- Câu lệnh `match`
- Nhiều giá trị cho mỗi case
- `case _` cho mọi trường hợp còn lại
- Ép kiểu bằng `as`
- Hàm `Math::random()`

<!-- en: cb6e8c3d41 -->
## Ví dụ hoàn chỉnh: xử lý mảng

Kết hợp nhiều khái niệm:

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

**Kết quả:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Ví dụ hoàn chỉnh: máy tính đơn giản

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Kết quả:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Xử lý CSV

Phân tích dữ liệu CSV và tính một giá trị tổng hợp đơn giản:

**Tệp: `CsvProcessor.on`**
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

**Chủ đề:**
- Phân tích CSV bằng `Csv::parseWithHeader`
- Duyệt một `List[Map[String, String]]`
- Chuyển chuỗi thành số nguyên bằng `JInt::parseInt`
- Truy cập trường an toàn với null

<!-- en: 8917a0c3e9 -->
## Phân tích log bằng biểu thức chính quy

Trích giá trị số từ văn bản bằng biểu thức chính quy:

**Tệp: `RegexLogParser.on`**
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

**Chủ đề:**
- `Regex::findFirst` để khớp mẫu
- Cắt chuỗi bằng `substring`
- Tổng hợp các giá trị trong danh sách

<!-- en: 200774d257 -->
## Bước tiếp theo

- [Ví dụ hướng đối tượng](oop.md) - Chương trình hướng đối tượng
- [Ví dụ lập trình hàm](functional.md) - Lambda và hàm bậc cao
- [Hướng dẫn ngôn ngữ](../guide/overview.md) - Tìm hiểu sâu các tính năng
