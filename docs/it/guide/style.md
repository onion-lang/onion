<!-- en: 58be0c6754 -->
# Guida di stile

Come scrivere codice Onion che gli altri leggono al volo. Alla spaziatura pensa `onion fmt`. Il resto è qui.

<!-- en: da5e860cd5 -->
## Nomi

| Che cosa | Come | Esempio |
|---|---|---|
| Classe, record, interfaccia, enum, trait | `UpperCamelCase`, un sostantivo | `OrderStore` |
| Funzione, metodo, variabile, parametro | `lowerCamelCase` | `findOrder`, `lineCount` |
| Costante (`static val`), costante enum | `UPPER_CASE` | `MAX_RETRIES` |
| Parametro di tipo | una lettera maiuscola | `T`, `K`, `V` |
| Modulo | minuscolo, con punti | `shop.orders` |
| File | minuscolo; ciò che contiene, non un file per ogni classe | `orders.on` |
| File di test | lo stesso nome con `_test` | `orders_test.on` |

- Una funzione che risponde sì o no si legge come una domanda: `isEmpty`, `hasNext`.
- In un pattern, un'iniziale minuscola crea un nome nuovo e una maiuscola confronta. Segui quindi queste regole, altrimenti `case limit =>` non farà ciò che sembra.

<!-- en: 26de7d6002 -->
## Disposizione

- Rientra di 2 spazi. Resta entro 120 caratteri per riga.
- Ometti i punti e virgola.
- Metti `public:` e `private:` al livello della classe. I membri prima della prima sezione sono privati.
- Dopo `=` scrivi una sola espressione breve. Per tutto ciò che è più lungo usa le graffe.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Scegliere la forma semplice

| Situazione | Scrivi |
|---|---|
| Un valore che non cambia | `val`. Usa `var` solo quando assegni di nuovo |
| Il tipo è chiaro dal lato destro | `val name = "ann"`, senza il tipo |
| Una funzione pubblica | I tipi dei parametri e del risultato, sempre |
| Dati | Un `record`, non una classe con campi |
| Uno tra più generi | Una `sealed interface` o un `enum` con `case`, e `match` |
| Trasformare una lista in un'altra | `map`, `filter`, `fold` |
| Fare qualcosa per ogni elemento | `foreach` |
| Una funzione ausiliaria senza stato | Una funzione di primo livello, non una classe di metodi `static` |
| Testo con valori all'interno | `"#{name}: #{count}"`, non `+` |

<!-- en: 7fff87fb20 -->
## Valori mancanti ed errori

| Situazione | Scrivi |
|---|---|
| Un valore può mancare, e chi chiama sa perché | Restituisci `T?` |
| Chi chiama deve sapere che cosa è andato storto | Restituisci `Result[T, E]` |
| Leggere qualcosa dall'esterno | Una shape, che restituisce un `Outcome` con tutti i motivi |
| Il programma stesso è sbagliato, o non può proseguire | `throw` |

- Usa `!!` solo dove sai dire perché il valore c'è. Di solito è meglio `?:`, `?.` o `if x != null`.
- Cattura l'eccezione che sai gestire. Un `catch e: Exception` sta al bordo del programma, dove viene registrato.
- Non lasciare mai un `catch` vuoto.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Progetti

- **Inizia ogni file con un `module`** quando il progetto ne ha più di qualcuno. Così due file con una classe dallo stesso nome non entrano in conflitto.
- **Dividi per argomento:** `shop.orders`, `shop.billing`. Non per genere, come `models` e `utils`.
- **Passa al costruttore ciò che serve** a una classe: il database, l'orologio. I test possono allora [sostituirlo](testing.md#replace-what-a-test-cannot-use).
- **Tieni breve `src/main.on`.** Legge le impostazioni, mette insieme le parti e le avvia.
- **`internal`** nasconde un membro o una classe agli altri moduli.

<!-- en: 06d4d2e255 -->
## Commenti

- Di' perché, non che cosa. Il che cosa lo dice il codice.
- `/** ... */` davanti a una classe o funzione pubblica è la sua documentazione. La mostrano `onion doc` e l'editor. La prima frase deve reggersi da sola.

<!-- en: 9a5adedeaa -->
## Lasciare controllare agli strumenti

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Correggi un avviso invece di nasconderlo. Se è sbagliato, disattiva solo quel genere con `--Wno` e il suo codice.

<!-- en: 7cbbafe8aa -->
## Prossimi passi

- [Test](testing.md)
- [Sicurezza rispetto a null](null-safety.md)
- [Classi e oggetti](classes-and-objects.md)
