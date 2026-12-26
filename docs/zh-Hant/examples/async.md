<!-- en: bddcd7a1a8 -->
# 非同步與並行範例

Onion 提供 `Future` 型別與 `do[Future]` 記法，用於非同步程式設計。

<!-- en: d9b53514d3 -->
## 建立 Future

以 `Future::async` 在背景執行工作。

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
## 等待多個 Future

啟動數個 Future 並等待全部完成。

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
## do 記法

以 `do[Future]` 串接 Future。

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## 錯誤處理

以 `onFailure`、`recover` 或 `recoverWith` 處理失敗。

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
## 完整範例：非同步下載器

**`AsyncDownloader.on`** 並行下載數個模擬頁面，並彙總結果。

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
## 讓 Future 競速

使用 `race` 取得最先完成的 Future 的值。

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## 下一步

- [JSON 與 HTTP 範例](json-http.md) - 將 Future 與 HTTP 請求結合
- [錯誤處理範例](error-handling.md) - 處理非同步的失敗
- [標準函式庫參考](../reference/stdlib.md) - 完整的 Future API
