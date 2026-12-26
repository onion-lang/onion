<!-- en: bddcd7a1a8 -->
# Asenkron ve Eşzamanlılık Örnekleri

Onion, asenkron programlama için `Future` tipini ve `do[Future]` gösterimini sunar.

<!-- en: d9b53514d3 -->
## Future Oluşturma

`Future::async` ile arka planda iş çalıştırın.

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
## Birden Çok Future Bekleme

Birkaç future başlatın ve hepsini bekleyin.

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
## Do Gösterimi

Future'ları `do[Future]` ile zincirleyin.

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## Hata Yönetimi

Başarısızlıkları `onFailure`, `recover` veya `recoverWith` ile ele alın.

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
## Eksiksiz Örnek: Asenkron İndirici

**`AsyncDownloader.on`**, birkaç benzetim sayfasını eşzamanlı indirir ve sonuçları toplar.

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
## Future'ları Yarıştırma

İlk tamamlanan future'ın değerini almak için `race` kullanın.

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## Sonraki Adımlar

- [JSON ve HTTP Örnekleri](json-http.md) - Future'ları HTTP istekleriyle birleştirme
- [Hata Yönetimi Örnekleri](error-handling.md) - Asenkron başarısızlıkları ele alma
- [Standart Kütüphane Başvurusu](../reference/stdlib.md) - Future API'sinin tamamı
