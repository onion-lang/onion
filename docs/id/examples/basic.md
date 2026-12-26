<!-- en: 3a3e7f0a17 -->
# Contoh Dasar

Program sederhana yang menunjukkan fitur mendasar Onion.

<!-- en: d1de0fb871 -->
## Hello World

Program Onion yang paling sederhana:

**Berkas: `Hello.on`**
```onion
println("Hello")
```

**Jalankan:**
```bash
onion Hello.on
```

**Keluaran:**
```
Hello
```

<!-- en: 20461a0072 -->
## Array

Bekerja dengan array:

**Berkas: `Array.on`**
```onion
val array: String[] = new String[3]
array[0] = "A"
array[1] = "B"
array[2] = "C"

for var i: Int = 0; i < array.length; i = i + 1 {
  println(array[i])
}
```

**Topik:**
- Deklarasi dan inisialisasi array
- Akses berdasarkan indeks
- Perulangan for dengan properti `.length`

<!-- en: 436053cd7a -->
## Penggabungan String

Operasi string dan iterasi daftar:

**Berkas: `StringCat.on`**
```onion
val list: List[String] = ["a", "b", "c", "d", "e", "f", "g"];
for var i: Int = 0; i < list.size; i = i + 1 {
  System::out.println("list[" + i + "] = " + list[i]);
}
```

**Topik:**
- Literal daftar
- Penggabungan string dengan `+`
- Properti `.size`
- Keluaran sistem

<!-- en: 0fd0550852 -->
## Masukan Pengguna

Membaca masukan pengguna:

**Berkas: `ReadLine.on`**
```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

**Jalankan:**
```bash
onion ReadLine.on
```

**Interaksi:**
```
What's your name? Alice
Hello, Alice!
```

**Topik:**
- `IO::readln()` untuk membaca masukan
- Penggabungan string
- Program interaktif

<!-- en: cc568ae6f7 -->
## Daftar Dinamis

Menambah isi daftar dengan operator penambahan `<<`:

**Berkas: `List.on`**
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

**Topik:**
- Membuat daftar kosong
- Operator penambahan `<<`
- Akses koleksi berdasarkan indeks

<!-- en: 332264cb72 -->
## Perulangan foreach

Perulangan for yang disempurnakan untuk koleksi:

**Berkas: `Foreach.on`**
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

**Keluaran:**
```
hello
world
onion
```

**Topik:**
- Sintaks perulangan `foreach`
- Anotasi tipe dalam perulangan
- Pemanggilan metode pada variabel perulangan

<!-- en: 32e2905421 -->
## Pencocokan Pola

Menggunakan pernyataan `match`:

**Berkas: `Match.on`**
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

**Topik:**
- Pernyataan `match`
- Beberapa nilai per case
- `case _` untuk yang lainnya
- Konversi tipe dengan `as`
- Fungsi `Math::random()`

<!-- en: cb6e8c3d41 -->
## Contoh Lengkap: Pemrosesan Array

Menggabungkan beberapa konsep:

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

**Keluaran:**
```
Even numbers:
10
20
30
40
50
```

<!-- en: b2c63dae61 -->
## Contoh Lengkap: Kalkulator Sederhana

```onion
val x: Int = 10
val y: Int = 3

println("Addition: " + (x + y))
println("Subtraction: " + (x - y))
println("Multiplication: " + (x * y))
println("Division: " + (x / y))
println("Modulo: " + (x % y))
```

**Keluaran:**
```
Addition: 13
Subtraction: 7
Multiplication: 30
Division: 3
Modulo: 1
```

<!-- en: b404a9b81b -->
## Pemrosesan CSV

Mengurai data CSV dan menghitung agregat sederhana:

**Berkas: `CsvProcessor.on`**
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

**Topik:**
- Penguraian CSV dengan `Csv::parseWithHeader`
- Iterasi atas `List[Map[String, String]]`
- Mengurai string menjadi bilangan bulat dengan `JInt::parseInt`
- Akses field yang aman terhadap null

<!-- en: 8917a0c3e9 -->
## Penguraian Log dengan Regex

Mengambil nilai numerik dari teks dengan ekspresi reguler:

**Berkas: `RegexLogParser.on`**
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

**Topik:**
- `Regex::findFirst` untuk pencocokan pola
- Memotong string dengan `substring`
- Mengagregasi nilai dari daftar

<!-- en: 200774d257 -->
## Langkah Berikutnya

- [Contoh OOP](oop.md) - Program berorientasi objek
- [Contoh Fungsional](functional.md) - Lambda dan fungsi tingkat tinggi
- [Panduan Bahasa](../guide/overview.md) - Mendalami fitur-fiturnya
