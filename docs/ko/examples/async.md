<!-- en: bddcd7a1a8 -->
# 비동기와 동시성 예제

Onion은 비동기 프로그래밍을 위해 `Future` 타입과 `do[Future]` 표기법을 제공합니다.

<!-- en: d9b53514d3 -->
## Future 만들기

`Future::async`로 작업을 백그라운드에서 실행합니다.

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
## 여러 Future 기다리기

여러 Future를 시작하고 모두 끝나기를 기다립니다.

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
## do 표기법

`do[Future]`로 Future를 이어 씁니다.

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## 오류 처리

`onFailure`, `recover`, `recoverWith`로 실패를 처리합니다.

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
## 완성 예제: 비동기 다운로더

**`AsyncDownloader.on`** 은 모의 페이지 여러 개를 동시에 내려받고 결과를 모읍니다.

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
## Future 경주

`race`를 쓰면 가장 먼저 끝난 Future의 값을 얻습니다.

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## 다음 단계

- [JSON과 HTTP](json-http.md) - Future와 HTTP 요청 결합하기
- [오류 처리](error-handling.md) - 비동기 실패 처리하기
- [표준 라이브러리](../reference/stdlib.md) - Future API 전체
