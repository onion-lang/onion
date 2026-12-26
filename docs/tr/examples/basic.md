<!-- en: 3a3e7f0a17 -->
# Temel Örnekler

Onion'ın temel özelliklerini gösteren basit programlar.

<!-- en: d1de0fb871 -->
## Hello World

En basit Onion programı:

**Dosya: `Hello.on`**
```onion
println("Hello")
```

**Çalıştırma:**
```bash
onion Hello.on
```

**Çıktı:**
```
Hello
```

<!-- en: 20461a0072 -->
## Diziler

Dizilerle çalışma:

**Dosya: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Konular:**
- Dizi bildirimi ve başlatma
- İndisle erişim
- `.length` özelliğiyle for döngüsü

<!-- en: 436053cd7a -->
## String Birleştirme

String işlemleri ve liste yineleme:

**Dosya: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Konular:**
- Liste sabitleri
- `+` ile string birleştirme
- `.size` özelliği
- Sistem çıktısı

<!-- en: 0fd0550852 -->
## Kullanıcı Girdisi

Kullanıcı girdisini okuma:

**Dosya: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Çalıştırma:**
```bash
onion ReadLine.on
```

**Etkileşim:**
```
What's your name? Alice
Hello, Alice!
```

**Konular:**
- Girdi okumak için `IO::readln()`
- String birleştirme
- Etkileşimli programlar

<!-- en: cc568ae6f7 -->
## Dinamik Listeler

Listeyi `<<` ekleme işleciyle büyütme:

**Dosya: `List.on`**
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

**Konular:**
- Boş liste oluşturma
- `<<` ekleme işleci
- Koleksiyonlarda indisle erişim

<!-- en: 332264cb72 -->
## foreach Döngüsü

Koleksiyonlarla gelişmiş for döngüsü:

**Dosya: `Foreach.on`**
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

**Çıktı:**
```
hello
world
onion
```

**Konular:**
- `foreach` döngüsünün sözdizimi
- Döngülerde tip belirtimi
- Döngü değişkenlerinde metot çağrıları

<!-- en: 32e2905421 -->
## Kalıp Eşleme

`match` deyimini kullanma:

**Dosya: `Match.on`**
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

**Konular:**
- `match` deyimi
- Her case için birden çok değer
- Kalan her şey için `case _`
- `as` ile dönüştürme
- `Math::random()` fonksiyonu

<!-- en: cb6e8c3d41 -->
## Eksiksiz Örnek: Dizi İşleme

Birden çok kavramı birleştirme:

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

**Çıktı:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Eksiksiz Örnek: Basit Hesap Makinesi

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Çıktı:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## CSV İşleme

CSV verisini ayrıştırıp basit bir toplam hesaplama:

**Dosya: `CsvProcessor.on`**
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

**Konular:**
- `Csv::parseWithHeader` ile CSV ayrıştırma
- Bir `List[Map[String, String]]` üzerinde yineleme
- `JInt::parseInt` ile string'leri tam sayıya çevirme
- Null güvenli alan erişimi

<!-- en: 8917a0c3e9 -->
## Düzenli İfadeyle Günlük Ayrıştırma

Düzenli ifadelerle metinden sayısal değerler çıkarma:

**Dosya: `RegexLogParser.on`**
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

**Konular:**
- Kalıp eşleme için `Regex::findFirst`
- `substring` ile string parçası alma
- Listedeki değerleri toplama

<!-- en: 200774d257 -->
## Sonraki Adımlar

- [Nesne Yönelimli Örnekler](oop.md) - Nesne yönelimli programlar
- [Fonksiyonel Örnekler](functional.md) - Lambda'lar ve yüksek mertebeden fonksiyonlar
- [Dil Kılavuzu](../guide/overview.md) - Özelliklerin ayrıntıları
