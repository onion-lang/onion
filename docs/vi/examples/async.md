<!-- en: bddcd7a1a8 -->
# Ví dụ bất đồng bộ và đồng thời

Onion cung cấp kiểu `Future` và ký pháp `do[Future]` cho lập trình bất đồng bộ.

<!-- en: d9b53514d3 -->
## Tạo Future

Chạy công việc trong nền bằng `Future::async`.

```onion
def fetchPage(url: String, delayMs: Long): Future[String] {
  return Future::async {
    Thread::sleep(delayMs)
    "body of " + url
  }
}

val f = fetchPage("https://example.com", 100L)
println(f.getOrElse("failed"))
```

<!-- en: eebb38c027 -->
## Chờ nhiều Future

Khởi chạy vài future và chờ tất cả.

```onion
val f1 = fetchPage("a", 50L)
val f2 = fetchPage("b", 30L)
val f3 = fetchPage("c", 40L)

Future::all(f1, f2, f3).onSuccess((results: List[String]) -> {
  println("Downloaded " + results.size + " pages")
  foreach r: String in results {
    println("  " + r)
  }
})
```

<!-- en: 6dfdaded7c -->
## Ký pháp do

Nối các future bằng `do[Future]`.

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## Xử lý lỗi

Xử lý thất bại bằng `onFailure`, `recover` hoặc `recoverWith`.

```onion
val risky: Future[Int] = Future::failed(new Exception("simulated failure"))

risky.onFailure((error: Throwable) -> {
  println("caught: " + error.getMessage())
})

val recovered = risky.recover((error: Throwable) -> {
  println("recovering from " + error.getMessage())
  return 0
})

println("value=" + recovered.getOrElse(-1))
```

<!-- en: d7fe3208f3 -->
## Ví dụ hoàn chỉnh: trình tải bất đồng bộ

**`AsyncDownloader.on`** tải đồng thời vài trang mô phỏng và tổng hợp kết quả.

```onion
def fetchPage(url: String, delayMs: Long): Future[String] {
  return Future::async {
    Thread::sleep(delayMs)
    "body of " + url
  }
}

val urls = [
  "https://example.com/a",
  "https://example.com/b",
  "https://example.com/c"
]

val f1 = fetchPage(urls[0] as String, 50L)
val f2 = fetchPage(urls[1] as String, 30L)
val f3 = fetchPage(urls[2] as String, 40L)

Future::all(f1, f2, f3).onSuccess((results: List[String]) -> {
  println("Downloaded " + results.size + " pages")
})

val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: 37b91b61bf -->
## Cho các Future chạy đua

Dùng `race` để lấy giá trị của future hoàn thành đầu tiên.

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## Bước tiếp theo

- [Ví dụ JSON và HTTP](json-http.md) - Kết hợp future với yêu cầu HTTP
- [Ví dụ xử lý lỗi](error-handling.md) - Xử lý thất bại bất đồng bộ
- [Tham khảo thư viện chuẩn](../reference/stdlib.md) - API đầy đủ của Future
