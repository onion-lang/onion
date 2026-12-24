<!-- en: 1bbcc0bc8b -->
# Hello World

Haydi ilk Onion programınızı yazıp çalıştıralım!

<!-- en: dc07e289ba -->
## Klasik Hello World

`Hello.on` adında bir dosya oluşturun:

```onion
println("Hello, World!")
```

Hepsi bu kadar! Bu tek satır eksiksiz bir Onion programıdır.

<!-- en: 7f62667b08 -->
## Programınızı Çalıştırma

Onion programlarını çalıştırmanın iki yolu vardır:

<!-- en: 2e5fd3af08 -->
### 1. Yol: `onion` ile Doğrudan Çalıştırma

`onion` komutu programınızı bellekte derler ve çalıştırır:

```bash
onion Hello.on
```

Çıktı:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### 2. Yol: `onionc` ile Derleme

`.class` dosyalarına derleyin ve Java ile çalıştırın:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on` dosyasındaki deyimler `HelloMain` sınıfı olur. `onion.jar`, Onion'ın kurulu olduğu dizindedir. Windows'ta `:` yerine `;` yazın.

<!-- en: 34f9ce5e40 -->
## Kodu Anlamak

```onion
println("Hello, World!")
```

- `println()` - Bir değeri yazdırır ve satır atlar. `IO::println()` için kısa yazımdır
- `IO` - Yerleşik giriş/çıkış modülü
- `::` - Java'daki `.` gibi, statik bir metodu çağırır
- `"Hello, World!"` - Bir metin sabiti

<!-- en: 45d2dd9add -->
## Başka Örnekler

<!-- en: 0619721c19 -->
### Değişken Kullanma

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Kullanıcıdan Girdi Alma

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Çalıştırın:
```bash
onion greeting.on
```

Çıktı:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Ana Sınıfla

Programları açık sınıf tanımlarıyla da yazabilirsiniz:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Bu, Java'nın geleneksel main metodu kalıbını izler.

<!-- en: 1af0271313 -->
## Komut Satırı Argümanları

Komut satırı argümanlarına `main` metoduyla erişin:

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

Argümanlarla çalıştırın:
```bash
onion ArgsDemo.on hello world 123
```

Çıktı:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Sonraki Adımlar

İlk Onion programınızı yazdığınıza göre şunlarla devam edin:

- [Hızlı Başlangıç Kılavuzu](quick-start.md) - Dilin temel özelliklerini öğrenin
- [Temel Sözdizimi](../guide/basic-syntax.md) - Değişkenler, tipler ve işleçler
