<!-- en: 6e6b808c1d -->
# Gỡ lỗi

Hãy bắt đầu từ những gì báo cáo lỗi nói. Sau đó in ra, và cuối cùng mới dừng chương trình bằng trình gỡ lỗi.

<!-- en: cd37de43b2 -->
## Đọc báo cáo

Script nêu dòng bị lỗi và hiện nó. `onion run` cũng vậy, kèm các lời gọi dẫn tới đó:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Bạn đã chạy | Để có toàn bộ vết |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | dòng lỗi có trong báo cáo; `--verbose` còn hiện những gì bài kiểm thử đã in |
| `java -jar app.jar` | luôn được in |

Trong vết, hãy tìm các tệp của chính bạn:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Các hàm của `cart.on` nằm trong lớp `cartMain`. Mã của lambda có lớp riêng, chẳng hạn `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## In ra và ghi log

- **`println(x)`** thì nhanh. Record, list và map hiện nội dung của chúng.
- **`Log::debug("cache", ["size": n])`** có thể để lại trong chương trình. Nó chỉ in khi có `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Hỏi kiểu

Khi trình biên dịch không đồng ý với bạn về một kiểu, hãy hỏi nó. `:type` trong REPL không chạy mã:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Trình soạn thảo có [language server](../tools/language-server.md) hiện kiểu khi bạn trỏ vào một tên.

<!-- en: 3df8af2856 -->
## Xem biến mà không cần chạy từng bước

`onion debug` chạy chương trình một lần và viết báo cáo. Không ai phải ngồi trước trình gỡ lỗi, nên nó hợp với tác tử AI, với log và khi bạn vội. Ngoại lệ đi kèm các biến của mọi lời gọi:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Để biết một giá trị hình thành ra sao, hãy theo dõi một hàm. Mỗi dòng cho thấy nó đã thay đổi gì:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Bạn muốn | Tùy chọn |
|---|---|
| Các biến tại một dòng hoặc một hàm | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Chỉ lần đi qua đáng chú ý | `--at "7 if sum > 100"` |
| Một số biểu thức thay vì mọi biến | `--at 7 --show "i.name()" --show "sum / 2"` |
| Mọi dòng của một hàm | `--trace total` |
| Cả những ngoại lệ mà chương trình bắt | `--caught` |
| Nhiều hơn 5 lần đầu đi qua một chỗ | `--hits 50` |
| Câu trả lời sớm hơn 60 giây | `--timeout 5` |

- **Dùng được với** script, với dự án bằng `onion debug run -- <arguments>`, và với các bài kiểm thử của nó bằng `onion debug test <name>`. Tùy chọn đứng trước các từ đó.
- **Chương trình không kết thúc** bị dừng khi đến giới hạn. Báo cáo khi đó cho biết mỗi luồng đang ở đâu, cùng các biến của nó, và nếu có deadlock thì ai đang giữ khóa.
- **Những gì chương trình in ra** nằm đúng chỗ giữa các lần dừng, sau `out|` hoặc `err|`. Với đầu ra dài, các dòng đầu và cuối được giữ lại.
- **Hiện một giá trị** sẽ chạy `toString()` của nó. `--show` hoặc `if` cũng có thể gọi phương thức của chương trình.
- **Mã thoát** là `0` khi chương trình chạy được. Mã của chính chương trình nằm ở dòng cuối.

<!-- en: 10c394a06e -->
## Dừng tại một dòng

Trong VS Code có [phần mở rộng Onion](../tools/language-server.md#vscode-integration), bấm vào lề cạnh dòng đó rồi nhấn F5. Chương trình dừng ở đó và hiện các biến.

Các trình soạn thảo khác hỗ trợ Debug Adapter Protocol, như Neovim hoặc Emacs, cũng làm được. [Thiết lập](../tools/language-server.md#debugging) bằng `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Với jdb

Mọi trình gỡ lỗi JVM đều dừng được chương trình Onion và hiện các biến. Khởi động chương trình sao cho nó chờ trình gỡ lỗi:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Kết nối từ một terminal khác. `jdb` đi kèm JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Lệnh | Tác dụng |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | đặt điểm dừng, theo dòng hoặc theo phương thức |
| `locals`, `print i` | hiện các biến, hoặc một giá trị |
| `next`, `step`, `cont` | tới dòng tiếp theo, vào trong lời gọi, hoặc chạy tiếp |
| `catch java.lang.IllegalArgumentException` | dừng ở nơi ngoại lệ được ném |

- Với jar, truyền cùng tùy chọn đó cho Java: `java -agentlib:jdwp=... -jar app.jar`.
- Chạy `unset ONION_JAVA_OPTS` khi xong. Nếu không, mọi lệnh `onion` đều chờ trình gỡ lỗi.
- **Giữ nguyên địa chỉ `127.0.0.1`.** Ai tới được cổng đó đều có thể chạy mã với quyền của bạn.

<!-- en: 6fdef30d5e -->
## Chương trình bị treo hoặc chậm

Các công cụ của JDK dùng được với chương trình Onion đang chạy:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` nêu tên các hàm và dòng của bạn, giống như vết. Hãy chạy hai lần cách nhau vài giây: dòng có mặt cả hai lần là nơi chương trình đang chờ.

Để biết thời gian đi đâu, hãy ghi lại bằng Flight Recorder và mở tệp trong [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Để đo thời gian một phần, dùng `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Chỉ xảy ra trên môi trường thật

- Ghi log kèm các trường để có thể tìm kiếm: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` gán cho mỗi yêu cầu một `id`. Dòng của ngoại lệ có cùng id đó.
- [Chạy trên môi trường thật](production.md) nói về log, số liệu và kiểm tra tình trạng.

<!-- en: e5c4aa8ce5 -->
## Trình biên dịch sai

Nếu nó bị sập, hoặc chương trình làm khác với những gì mã nguồn nói, đó là lỗi của Onion. Hãy rút chương trình ngắn hết mức có thể và [báo lỗi](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Bước tiếp theo

- [Trình chạy script](../tools/script-runner.md) - Mọi tùy chọn của `onion`
- [Mã lỗi](../reference/error-codes.md) - Ý nghĩa của lỗi biên dịch
