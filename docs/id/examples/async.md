<!-- en: bddcd7a1a8 -->
# Contoh Asinkron dan Konkurensi

Onion menyediakan tipe `Future` dan notasi `do[Future]` untuk pemrograman asinkron.

<!-- en: d9b53514d3 -->
## Membuat Future

Jalankan pekerjaan di latar belakang dengan `Future::async`.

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
## Menunggu Beberapa Future

Luncurkan beberapa future dan tunggu semuanya.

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
## Notasi Do

Rangkai future dengan `do[Future]`.

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## Penanganan Kesalahan

Tangani kegagalan dengan `onFailure`, `recover`, atau `recoverWith`.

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
## Contoh Lengkap: Pengunduh Asinkron

**`AsyncDownloader.on`** mengunduh beberapa halaman simulasi secara konkuren dan mengagregasi hasilnya.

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
## Memperlombakan Future

Gunakan `race` untuk mendapatkan nilai dari future yang pertama selesai.

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## Langkah Berikutnya

- [Contoh JSON dan HTTP](json-http.md) - Menggabungkan future dengan permintaan HTTP
- [Contoh Penanganan Kesalahan](error-handling.md) - Menangani kegagalan asinkron
- [Referensi Pustaka Standar](../reference/stdlib.md) - API Future selengkapnya
