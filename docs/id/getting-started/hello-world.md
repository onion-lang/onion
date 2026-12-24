<!-- en: 1bbcc0bc8b -->
# Hello World

Mari menulis dan menjalankan program Onion pertama Anda!

<!-- en: dc07e289ba -->
## Hello World Klasik

Buat berkas bernama `Hello.on`:

```onion
println("Hello, World!")
```

Itu saja! Satu baris ini adalah program Onion yang lengkap.

<!-- en: 7f62667b08 -->
## Menjalankan Program Anda

Ada dua cara menjalankan program Onion:

<!-- en: 2e5fd3af08 -->
### Cara 1: Eksekusi Langsung dengan `onion`

Perintah `onion` mengompilasi dan menjalankan program Anda di memori:

```bash
onion Hello.on
```

Keluaran:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Cara 2: Kompilasi dengan `onionc`

Kompilasi menjadi berkas `.class` lalu jalankan dengan Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Pernyataan-pernyataan di `Hello.on` menjadi kelas `HelloMain`. `onion.jar` ada di direktori tempat Onion dipasang. Di Windows, tulis `;` sebagai ganti `:`.

<!-- en: 34f9ce5e40 -->
## Memahami Kodenya

```onion
println("Hello, World!")
```

- `println()` - Mencetak sebuah nilai dan pindah baris. Ini bentuk singkat dari `IO::println()`
- `IO` - Modul I/O bawaan
- `::` - Memanggil metode statis, seperti `.` di Java
- `"Hello, World!"` - Sebuah literal string

<!-- en: 45d2dd9add -->
## Contoh Lain

<!-- en: 0619721c19 -->
### Menggunakan Variabel

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Mengambil Masukan Pengguna

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Jalankan:
```bash
onion greeting.on
```

Keluaran:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Dengan Kelas Utama

Anda juga bisa menulis program dengan definisi kelas yang eksplisit:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Ini mengikuti pola metode main tradisional Java.

<!-- en: 1af0271313 -->
## Argumen Baris Perintah

Ambil argumen baris perintah melalui metode `main`:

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

Jalankan dengan argumen:
```bash
onion ArgsDemo.on hello world 123
```

Keluaran:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Langkah Berikutnya

Setelah menulis program Onion pertama Anda, lanjutkan dengan:

- [Panduan Mulai Cepat](quick-start.md) - Pelajari fitur penting bahasa ini
- [Sintaks Dasar](../guide/basic-syntax.md) - Variabel, tipe, dan operator
