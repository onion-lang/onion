<!-- en: 3a3e7f0a17 -->
# Простые программы

Простые программы, которые показывают основные возможности Onion.

<!-- en: d1de0fb871 -->
## Hello World

Самая простая программа на Onion:

**Файл: `Hello.on`**
```onion
println("Hello")
```

**Запуск:**
```bash
onion Hello.on
```

**Вывод:**
```
Hello
```

<!-- en: 20461a0072 -->
## Массивы

Работа с массивами:

**Файл: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Темы:**
- Объявление и инициализация массива
- Доступ по индексу
- Цикл for со свойством `.length`

<!-- en: 436053cd7a -->
## Конкатенация строк

Операции со строками и перебор списка:

**Файл: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Темы:**
- Литералы списков
- Конкатенация строк с помощью `+`
- Свойство `.size`
- Системный вывод

<!-- en: 0fd0550852 -->
## Ввод пользователя

Чтение ввода пользователя:

**Файл: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Запуск:**
```bash
onion ReadLine.on
```

**Диалог:**
```
What's your name? Alice
Hello, Alice!
```

**Темы:**
- `IO::readln()` для чтения ввода
- Конкатенация строк
- Интерактивные программы

<!-- en: cc568ae6f7 -->
## Динамические списки

Пополнение списка оператором добавления `<<`:

**Файл: `List.on`**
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

**Темы:**
- Создание пустого списка
- Оператор добавления `<<`
- Доступ к коллекциям по индексу

<!-- en: 332264cb72 -->
## Цикл foreach

Улучшенный цикл for для коллекций:

**Файл: `Foreach.on`**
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

**Вывод:**
```
hello
world
onion
```

**Темы:**
- Синтаксис цикла `foreach`
- Указание типа в цикле
- Вызов методов у переменной цикла

<!-- en: 32e2905421 -->
## Сопоставление с образцом

Использование инструкции `match`:

**Файл: `Match.on`**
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

**Темы:**
- Инструкция `match`
- Несколько значений в одном случае
- `case _` для всего остального
- Приведение типа с помощью `as`
- Функция `Math::random()`

<!-- en: cb6e8c3d41 -->
## Полный пример: обработка массива

Сочетание нескольких понятий:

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

**Вывод:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Полный пример: простой калькулятор

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Вывод:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Обработка CSV

Разбор данных CSV и вычисление простого итога:

**Файл: `CsvProcessor.on`**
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

**Темы:**
- Разбор CSV с помощью `Csv::parseWithHeader`
- Перебор `List[Map[String, String]]`
- Преобразование строк в целые числа с помощью `JInt::parseInt`
- Доступ к полям с учётом null

<!-- en: 8917a0c3e9 -->
## Разбор журнала регулярными выражениями

Извлечение чисел из текста регулярными выражениями:

**Файл: `RegexLogParser.on`**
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

**Темы:**
- `Regex::findFirst` для поиска по образцу
- Вырезание части строки с помощью `substring`
- Подсчёт итога по значениям списка

<!-- en: 200774d257 -->
## Что дальше

- [Объектно-ориентированные примеры](oop.md) - объектно-ориентированные программы
- [Функциональное программирование](functional.md) - лямбды и функции высшего порядка
- [Руководство по языку](../guide/overview.md) - возможности языка подробно
