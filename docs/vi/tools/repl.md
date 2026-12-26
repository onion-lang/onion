<!-- en: 2d351b7931 -->
# REPL

REPL của Onion do `onion.tools.Repl` hiện thực và là shell tương tác chính của ngôn ngữ.

<!-- en: 38da79ee72 -->
## Khởi động REPL

Dùng một trong các điểm vào sau:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Tính năng chính

- Nhập nhiều dòng với dấu nhắc tiếp tục
- `module`, `import`, `val`, `var`, `def` và khai báo lớp có hiệu lực trong cả phiên
- Ràng buộc `resN` được giữ lại cho các biểu thức đã tính
- Lịch sử và tô sáng cú pháp nhờ JLine 3
- Bộ nhớ đệm biên dịch của phiên cho việc xem lại nhiều lần cùng một trạng thái mã nguồn

<!-- en: 49cf5652ad -->
## Lệnh

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## Ví dụ

<!-- en: 9f780d41e4 -->
### Kết quả và `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Định nghĩa nhiều dòng

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### Xem kiểu và bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Nạp tệp

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Ghi chú

- `onion repl` và `onion-repl` khởi động cùng một bản hiện thực.
- `:time` hữu ích khi so sánh độ trễ biên dịch và tính toán của REPL lúc cải thiện hiệu năng trình biên dịch.
- `:bytecode` hiển thị lớp được sinh ra bằng bộ theo dõi của ASM, nên các lớp phụ trợ và lớp closure có thể xuất hiện bên cạnh lớp chính.
