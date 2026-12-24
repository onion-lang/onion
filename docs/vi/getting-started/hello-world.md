<!-- en: 1bbcc0bc8b -->
# Hello World

Hãy viết và chạy chương trình Onion đầu tiên của bạn!

<!-- en: dc07e289ba -->
## Hello World kinh điển

Tạo một tệp tên là `Hello.on`:

```onion
println("Hello, World!")
```

Vậy là xong! Một dòng này là một chương trình Onion hoàn chỉnh.

<!-- en: 7f62667b08 -->
## Chạy chương trình

Có hai cách chạy chương trình Onion:

<!-- en: 2e5fd3af08 -->
### Cách 1: Chạy trực tiếp bằng `onion`

Lệnh `onion` biên dịch và chạy chương trình của bạn trong bộ nhớ:

```bash
onion Hello.on
```

Kết quả:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Cách 2: Biên dịch bằng `onionc`

Biên dịch thành tệp `.class` rồi chạy bằng Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Các câu lệnh của `Hello.on` trở thành lớp `HelloMain`. `onion.jar` nằm trong thư mục cài Onion. Trên Windows, hãy viết `;` thay cho `:`.

<!-- en: 34f9ce5e40 -->
## Hiểu đoạn mã

```onion
println("Hello, World!")
```

- `println()` - In một giá trị rồi xuống dòng. Đây là cách viết ngắn của `IO::println()`
- `IO` - Module vào/ra có sẵn
- `::` - Gọi phương thức tĩnh, như `.` trong Java
- `"Hello, World!"` - Một literal chuỗi

<!-- en: 45d2dd9add -->
## Thêm ví dụ

<!-- en: 0619721c19 -->
### Dùng biến

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Nhận dữ liệu từ người dùng

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Chạy thử:
```bash
onion greeting.on
```

Kết quả:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Với một lớp chính

Bạn cũng có thể viết chương trình với định nghĩa lớp tường minh:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Cách này theo mẫu phương thức main truyền thống của Java.

<!-- en: 1af0271313 -->
## Đối số dòng lệnh

Lấy đối số dòng lệnh qua phương thức `main`:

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

Chạy với đối số:
```bash
onion ArgsDemo.on hello world 123
```

Kết quả:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Bước tiếp theo

Bạn đã viết xong chương trình Onion đầu tiên. Hãy đọc tiếp:

- [Hướng dẫn bắt đầu nhanh](quick-start.md) - Tìm hiểu các tính năng thiết yếu của ngôn ngữ
- [Cú pháp cơ bản](../guide/basic-syntax.md) - Biến, kiểu và toán tử
