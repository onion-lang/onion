<!-- en: 3a3e7f0a17 -->
# 기본 프로그램

Onion의 기본 기능을 보여 주는 간단한 프로그램입니다.

<!-- en: d1de0fb871 -->
## Hello World

가장 간단한 Onion 프로그램입니다.

**파일: `Hello.on`**
```onion
println("Hello")
```

**실행:**
```bash
onion Hello.on
```

**출력:**
```
Hello
```

<!-- en: 20461a0072 -->
## 배열

배열을 사용합니다.

**파일: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**주제:**
- 배열 선언과 초기화
- 인덱스로 접근
- `.length` 속성을 쓰는 for 반복문

<!-- en: 436053cd7a -->
## 문자열 연결

문자열 연산과 리스트 반복입니다.

**파일: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**주제:**
- 리스트 리터럴
- `+`로 문자열 연결
- `.size` 속성
- 시스템 출력

<!-- en: 0fd0550852 -->
## 사용자 입력

사용자 입력을 읽습니다.

**파일: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**실행:**
```bash
onion ReadLine.on
```

**대화:**
```
What's your name? Alice
Hello, Alice!
```

**주제:**
- `IO::readln()`으로 입력 읽기
- 문자열 연결
- 대화형 프로그램

<!-- en: cc568ae6f7 -->
## 동적 리스트

추가 연산자 `<<`로 리스트를 늘립니다.

**파일: `List.on`**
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

**주제:**
- 빈 리스트 만들기
- 추가 연산자 `<<`
- 컬렉션을 인덱스로 접근

<!-- en: 332264cb72 -->
## foreach 반복문

컬렉션을 위한 향상된 for 반복문입니다.

**파일: `Foreach.on`**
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

**출력:**
```
hello
world
onion
```

**주제:**
- `foreach` 반복문 문법
- 반복문의 타입 표기
- 반복 변수의 메서드 호출

<!-- en: 32e2905421 -->
## 패턴 매칭

`match` 문을 사용합니다.

**파일: `Match.on`**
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

**주제:**
- `match` 문
- case 하나에 여러 값
- 나머지 모두를 받는 `case _`
- `as`로 타입 변환
- `Math::random()` 함수

<!-- en: cb6e8c3d41 -->
## 완성 예제: 배열 처리

여러 개념을 함께 사용합니다.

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

**출력:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## 완성 예제: 간단한 계산기

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**출력:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## CSV 처리

CSV 데이터를 해석하고 간단히 집계합니다.

**파일: `CsvProcessor.on`**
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

**주제:**
- `Csv::parseWithHeader`로 CSV 해석
- `List[Map[String, String]]` 반복
- `JInt::parseInt`로 문자열을 정수로 변환
- 널에 안전한 필드 접근

<!-- en: 8917a0c3e9 -->
## 정규식으로 로그 해석

정규식으로 텍스트에서 숫자를 뽑아냅니다.

**파일: `RegexLogParser.on`**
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

**주제:**
- `Regex::findFirst`로 패턴 찾기
- `substring`으로 문자열 자르기
- 리스트의 값 집계

<!-- en: 200774d257 -->
## 다음 단계

- [객체 지향 예제](oop.md) - 객체 지향 프로그램
- [함수형 프로그래밍](functional.md) - 람다와 고차 함수
- [언어 가이드](../guide/overview.md) - 기능 자세히 알아보기
