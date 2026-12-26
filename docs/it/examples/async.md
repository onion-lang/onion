<!-- en: bddcd7a1a8 -->
# Esempi di asincronia e concorrenza

Onion offre un tipo `Future` e la notazione `do[Future]` per la programmazione asincrona.

<!-- en: d9b53514d3 -->
## Creare Future

Esegui un lavoro in background con `Future::async`.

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
## Attendere più Future

Avvia diversi future e attendili tutti.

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
## Notazione do

Concatena i future con `do[Future]`.

```onion
val combined: Future[String] = do[Future] {
  a <- fetchPage("page-a", 20L)
  b <- fetchPage("page-b", 20L)
  yield a.length() + ":" + b.length()
}

println(combined.getOrElse("failed"))
```

<!-- en: da17f376e7 -->
## Gestione degli errori

Gestisci gli errori con `onFailure`, `recover` o `recoverWith`.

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
## Esempio completo: downloader asincrono

**`AsyncDownloader.on`** scarica in parallelo diverse pagine simulate e ne aggrega i risultati.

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
## Far gareggiare i Future

Usa `race` per ottenere il valore del primo future che termina.

```onion
val fast = fetchPage("fast", 10L)
val slow = fetchPage("slow", 100L)
val winner = fast.race(slow)
println("winner: " + winner.getOrElse("none"))
```

<!-- en: 6998acc72c -->
## Prossimi passi

- [Esempi JSON e HTTP](json-http.md) - Combinare i future con le richieste HTTP
- [Esempi di gestione degli errori](error-handling.md) - Gestire gli errori asincroni
- [Riferimento della libreria standard](../reference/stdlib.md) - API completa di Future
