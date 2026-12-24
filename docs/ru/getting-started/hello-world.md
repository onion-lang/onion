<!-- en: 1bbcc0bc8b -->
# Hello World

Напишем и запустим вашу первую программу на Onion!

<!-- en: dc07e289ba -->
## Классический Hello World

Создайте файл `Hello.on`:

```onion
println("Hello, World!")
```

Вот и всё! Эта единственная строка — полноценная программа на Onion.

<!-- en: 7f62667b08 -->
## Запуск программы

Запустить программу на Onion можно двумя способами:

<!-- en: 2e5fd3af08 -->
### Способ 1: прямой запуск командой `onion`

Команда `onion` компилирует программу в памяти и сразу выполняет её:

```bash
onion Hello.on
```

Вывод:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Способ 2: компиляция командой `onionc`

Скомпилируйте программу в файлы `.class` и запустите её с помощью Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Инструкции из `Hello.on` становятся классом `HelloMain`. `onion.jar` лежит в каталоге, куда установлен Onion. В Windows пишите `;` вместо `:`.

<!-- en: 34f9ce5e40 -->
## Разбор кода

```onion
println("Hello, World!")
```

- `println()` - Выводит значение и перевод строки. Это краткая запись `IO::println()`
- `IO` - Встроенный модуль ввода и вывода
- `::` - Вызывает статический метод, как `.` в Java
- `"Hello, World!"` - Строковый литерал

<!-- en: 45d2dd9add -->
## Ещё примеры

<!-- en: 0619721c19 -->
### Переменные

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Ввод данных пользователем

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Запустите:
```bash
onion greeting.on
```

Вывод:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### С главным классом

Программу можно написать и с явным определением класса:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Это привычная для Java форма метода main.

<!-- en: 1af0271313 -->
## Аргументы командной строки

Аргументы командной строки приходят в метод `main`:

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

Запуск с аргументами:
```bash
onion ArgsDemo.on hello world 123
```

Вывод:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Что дальше

Первая программа на Onion написана. Продолжайте здесь:

- [Быстрый старт](quick-start.md) - Самое важное о языке
- [Базовый синтаксис](../guide/basic-syntax.md) - Переменные, типы и операторы
