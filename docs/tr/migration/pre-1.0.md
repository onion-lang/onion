<!-- en: 1f23c807b4 -->
# 1.0'a geçiş

Onion, birkaç programı bozmanın maliyeti hâlâ düşükken, 1.0'dan önce söz dizimini ve kütüphanesini toparlıyor. Bu sayfa bu tür her değişikliği ve yerine ne yazılacağını listeler.

1.0'dan sonra Onion bir söz verir: 1.x ile derlenen bir program sonraki 1.x sürümlerinde de derlenir ve aynı anlama gelir.

<!-- en: bb325f2331 -->
## Nasıl güncellenir

1. `onion migrate src/ tests/` komutunu çalıştırın. [İlk tablodaki](#what-onion-migrate-rewrites) düzenlemeleri yapar.
2. Derleyin. Öteki değişikliklerin çoğu, ne yazılacağını söyleyen hatalardır. Aşağıdaki tablolar bunları konuya göre listeler.
3. [Hata vermeyen değişiklikler](#changes-without-an-error) bölümünü okuyun. Derleyici bunları göstermez.
4. Eski sınıf dosyalarını yeniden derleyin. Kaldırılmış veya değişmiş bir kütüphane metodunu çağıran dosya, çalışırken hata verir.

<!-- en: d3f715da7d -->
## `onion migrate` neleri yeniden yazar

| Önce | Şimdi |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| bir değişkenle karşılaştıran `case limit:` | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`; son değer dahil değildir |

- `#{...}` içindeki kodu da yeniden yazar, yorumlara ve düz metne dokunmaz.
- Karar veremediği yeri olduğu gibi bırakır ve satırını bildirir.
- `yield` artık ayrılmış bir sözcüktür. Java'nın metodunu ``Thread::`yield`()`` olarak çağırın.
- Elle: `--law-seed` ve `--law-samples` artık `--contract-seed` ve `--contract-samples`, `--no-check-laws` ise `--contracts off` oldu.

<!-- en: ab70ec31e2 -->
## Sayılar

| Önce | Şimdi | Yazılacak |
|---|---|---|
| `1 - 2147483648` | aralık dışında; değer eskiden başa sarıyordu | `1 - 2147483648L` |
| `-2147483648 as Long` | aralık dışında, çünkü `as`, `-` işlecinden önce bağlanır | `-2147483648L` |
| `val m: Byte = 255B` | aralık dışında | `0b11111111B` |
| `val p: Short = 40000S` | aralık dışında | `val p: Int = 40000` |
| `Byte` tipindeki `b` ile `val n: Byte = -b` | E0000: `-b` bir `Int` değeridir | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## Null

| Önce | Şimdi | Yazılacak |
|---|---|---|
| `xs.add(null)` (`xs: List[Int]`) | E0000 | tip olarak `List[Int?]` |
| `["a", null][0].length()` | E0070: liste bir `List[String?]` olur | `?.length()` |
| `total([1, null])` (`total(xs: List[Int])`) | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| hiçbir kurucunun değer vermediği `var name: String` | E0130 | `var name: String = ""` veya `String?` |

- Bir listenin `first`, `last`, `head`, `maxBy` ve `minBy` metotları da null verebilir. Değer kesinlikle varsa `xs[0]` yazın veya `!!` ekleyin.
- `db.queryValue` bir `Object?` değeridir. Bu tür başka çağrılar [null güvenliği kılavuzunda](../guide/null-safety.md#library-calls-that-can-return-null) yer alır.

<!-- en: 3ffd2a33cc -->
## Daha kesin bulunan tipler

| Önce | Şimdi | Yazılacak |
|---|---|---|
| `val adj = [[1, 2], []]`, ardından `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `List[Object]` olarak kullanılan `val xs = [new Circle(1), new Square(2)]` | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `List[Object]` olarak kullanılan `val xs = [[1], ["a"]]` | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`, ardından `xs` içine bir `TreeSet` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }` (`other` bir `Option[String]`) | o dalda E0000 | iki dalda da aynı tip |
| `val r: P[Object, Int] = p.copy(y = 3)` (`p: P[String, Int]`) | E0000 | `new P[Object, Int](p.x(), 3)` |
| genel bir sınıfta `t = u` (`t: T` ve `u: U`) | E0000 | gerçekten bir `T` ise `t = (u as T)` |
| `class Mid[U] extends Box[U]` içinde `get().toString()` | E0057: `U` null olabilir | `get()?.toString()` |
| `if t.due() != null` sonrasında, `List[String?]` olarak kullanılan `val l = [t.due()]` | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `case null =>` sonrasındaki `case k =>` içinde, `List[Int?]` olarak kullanılan `val l = [k]` | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `W` başka değerler de taşıyorsa `w match { case W(s: String) => 5 }` | E0129 veya mühürlü bir tipte E0042 | geri kalanlar için bir durum veya `case _ =>` |

<!-- en: e365a04b9a -->
## Sınıflar, record'lar ve enum'lar

| Önce | Şimdi | Yazılacak |
|---|---|---|
| `dec(k: Int)` üzerine `override def dec(k: Int?)` | E0068 | temel sınıftakiyle aynı parametre tipleri |
| soyut bir `n(x: JInteger)` için `def n(x: Int)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000: varsayılan değer denetlenir | doğru tipte bir varsayılan değer |
| `protected` bir üye üzerinde `new A(9)` veya `a.f(b = 3, a = 7)` | E0013, bütün argümanlar verildiğinde olduğu gibi | üye `public:` altında |
| `record R(hashCode: Long)`; `toString` ve `getClass` için de geçerli | E0010 | başka bir ad |
| bir record içinde `def toString(): String?` | E0000 veya `Int` için E0104 | `def toString(): String` |
| `case` durumları olan bir enum içinde `val unit: Int = 1` | E0121; eskiden yok sayılıyordu | `static def unit(): Int = 1` |
| bir programda, hangi modülde olursa olsun, iki `instance Show[Int]` | E0097 | yalnızca biri |
| başka bir modülden çağrılan üst düzey `internal def helper()` | E0005 veya E0013 | `internal` olmadan |

<!-- en: 797ea3ae40 -->
## Birden çok metoda uyan çağrılar

Java'daki gibi daha çok aşırı yükleme dikkate alındığı için bir çağrı artık E0006 olabilir. Hangisini istediğinizi belirtin.

| Önce | Şimdi | Yazılacak |
|---|---|---|
| `g(c: CharSequence)` ve `g[T](c: Comparable[T])` varken `g("a")` | E0006 | `g("a" as CharSequence)` |
| `f(n: Long)` ve varsayılan değerli iki `f(n: Int, ...)` varken `f(1)` | E0006 | `f(1L)` |
| `f(x: Int)` ve `f(x: Int, y: Int = 2)` varken `f(x = 1)` | E0006 | `f(x = 1, y = 2)` |
| biri `Supplier`, biri `Callable` alan iki aşırı yükleme varken `"a".k { "v" }` | E0006 | tipi belli bir değer: `val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | parametrelerin kendi adları |
| `val n: List[String[]] = JList::of(sa)` (`sa: String[]`) | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## Sözleşmeler ve tool'lar

| Önce | Şimdi | Yazılacak |
|---|---|---|
| sınıfın bir `invariant` veya `history` koşulu `t` alanını anıyorsa `c.t = 5` | E0110 | o sınıfın bir metodu veya kurucusu |
| bir `ensures` veya `history` lambdasının içindeki `old(n)` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| çağırdığı kodun, `requires` içinde listelenmeyen bir etkisi olan `tool` | E0077 | hatanın adını verdiği yetenek |
| hiçbir şeyin kullanmadığı bir yeteneği listeleyen `tool` | E0078 | o yetenek olmadan `requires` |

Bir `tool` artık geçersiz kılan metotları, statik başlatıcıları ve `try (val r = ...)` içindeki `close()` çağrısını da sayar.

<!-- en: 26d9fd6afe -->
## Kütüphane

| Önce | Şimdi |
|---|---|
| `Colls::map(xs, f)`, `Iterables::map(xs, f)` | `xs.map(f)` |
| `Maps::filter(m, f)`, `Sets::union(a, b)` | `m.filter(f)`, `a.union(b)` |
| `Colls::listOf(1, 2)`, `Iterables::listOf(1, 2)` | `[1, 2]` |
| `Colls::mapOf(Colls::entry("a", 1))` | `["a": 1]` |
| `Colls::setOf(1, 2)`, `Sets::of(1, 2)` | `[1, 2].toSet` |
| `Colls::emptyList()`, `Iterables::newList(n)` | `[]` |
| `Colls::emptyMap()`, `Maps::newMap()` | `[:]` |
| `Colls::entry(k, v)` | `Map::entry(k, v)` |
| `Colls::range(0, 5)`, `Colls::rangeWithStep(0, 10, 2)` | `0..<5`, `(0..<10).step(2)` |
| `Iterables::sort(xs, comparator)` | `xs.sortedBy { x -> key }` |
| `foreach p: List[Object] in xs.zip(ys)` | `foreach (x, y) in xs.zip(ys)` |
| bir `zip` sonucunun `pair[0]`, `pair[1]` değerleri | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| `Double` olarak kullanılan `xs.sum()` | `(xs.sum() as Double)` |
| bir `List[Short]` veya `List[Number]` üzerinde `sum` (E0119) | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`, `Iterables`, `Maps` ve `Sets` artık yok: adlarını yazmak E0003 olur. `null` üzerinde bir metot çağrısı istisna fırlatır; bu sınıflar ise onu boş koleksiyon sayıyordu.
- **Java'dan:** `Http.Response` değerini `status()`, `body()` ve `headers()` ile okuyun; alanları özeldir. `Result.Ok` ve kütüphanenin öteki record'ları sıradan sınıflardır, bu yüzden record deseni yerine `value()` kullanın.

<!-- en: 85d398deea -->
## Hata vermeyen değişiklikler

Bu programlar hâlâ derlenir ama artık başka bir şey yapabilir. Kodunuzda bunları arayın.

| Program | Önce | Şimdi | Eski sonuç için |
|---|---|---|---|
| `0x1B`: `B` onaltılık bir rakamdır | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1, çünkü tam sayılar bölünür | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3: sondaki boş alan korunur | `Regex::split(s, ",", 0)`; satırlar için `Strings::lines(s)` |
| `xs.take(2)`, `xs.map(f)` ve benzerleri | bazıları değiştirilemez veya `xs` listesinin kendisi | her zaman değiştirebileceğiniz yeni bir liste | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`, ardından `p as List` | bir liste | `ClassCastException` | `p as Pair` |
| `f(o: Object)` ve `f[T](c: Comparable[T])` varken `f("a")` | ilki | ikincisi | `f("a" as Object)` |
| `pick()` ve `pick(n: Int = 1)` tanımlarının üstündeki `pick()` | ilki | altlarındaki gibi ikincisi | biri için başka bir ad |
| `sa: String[]` içinde üç metin varken `JList::of(sa).size()` | 1 | 3 | `JList::of[String[]](sa)` |
| devralınan bir `dec(k: Int)` yanında `def dec(k: Int?)` | geçersiz kılma | aşırı yükleme (W0030) | `override def dec(k: Int)` |
| `P` sınıfında `n` alanı varken `class C(n: Int) extends P(n + 1)` içindeki `val m: Int = n` | alan | parametre | `this.n` |
| dıştaki bir işlevle aynı adı taşıyan sonraki yerel işlevi çağıran yerel işlev | dıştaki | yerel olan | yerel olan için başka bir ad |
| `geo` modülünde bir `Server` varken `import { geo.* }` sonrasında `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | çıkış kodu 0 | çıkış kodu 1 | dönüş tipi olarak `void` |
| bir `config` dosyasında `name = "Alice"` | tırnaklar kalır | `Alice` | `name = "\"Alice\""` |
| varsayılanı olan bir bileşenin anahtarı bulunmayan `json`, `yaml` veya `config` belgesi | bir kusur veya `null` | varsayılan değer | varsayılanı olmayan bir bileşen |
| `--count abc` için `opts.intOption("count", 3)` | 3 | `IllegalArgumentException` | 3 veren bir `catch` |
| `Result.Err` döndüren bir `db.transaction` bloğu | güncellemeleri kalır | geri alınır | işlem dışında güncellemeler |
| `Server` sunucusuna gönderilen 10 MiB üstü istek gövdesi | okunur | 413 ile reddedilir | `server.maxBodySize(...)` |
| `server.handle` için verilen bir yoldaki `:id` | yalnızca kendisi | herhangi bir bölüm | `:` içermeyen bir yol |
