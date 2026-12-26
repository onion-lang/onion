<!-- en: 1f23c807b4 -->
# 遷移到 1.0

Onion 在 1.0 之前整理語法與標準函式庫，因為現在受影響的程式還很少。本頁列出每一項這樣的變更，以及新的寫法。

1.0 之後，Onion 會遵守一個承諾：能在 1.x 上編譯的程式，在之後的 1.x 版本上仍能編譯，意義也不變。

<!-- en: bb325f2331 -->
## 如何更新

1. 執行 `onion migrate src/ tests/`。它會完成[第一張表](#what-onion-migrate-rewrites)中的修改。
2. 編譯。其他變更大多會報錯，並告訴您該怎麼寫。下面的表依主題列出它們。
3. 閱讀[不報錯的變更](#changes-without-an-error)。編譯器不會指出這些地方。
4. 重新編譯舊的類別檔。如果它呼叫了已移除或已變更的函式庫方法，執行時會失敗。

<!-- en: d3f715da7d -->
## `onion migrate` 會改寫什麼

| 以前 | 現在 |
|---|---|
| `select x { case 1, 2: a; else: b }` | `x match { case 1 \| 2 => a; case _ => b }` |
| `case s is String:` | `case s: String =>` |
| `case n when n > 0:` | `case n if n > 0 =>` |
| 與變數比較的 `case limit:` | `` case `limit` => `` |
| `do[Option] { a <- f(); ret a }` | `do[Option] { a <- f(); yield a }` |
| `self.name` | `this.name` |
| `law same(p: Pt) { e }` | `static def same(p: Pt): Boolean ensures result = e` |
| `example { e }` | `static def example1(): Boolean ensures result = e` |
| `OnionMath::randomInt(1, 6)` | `Rand::nextInt(1, 7)`，不包含結束值 |

- 它也會改寫 `#{...}` 裡的程式碼，但不更動註解與一般文字。
- 無法判斷的地方會保持原樣，命令會指出行號。
- `yield` 現在是保留字。Java 的同名方法請寫成 ``Thread::`yield`()``。
- 需要手動修改：`--law-seed` 與 `--law-samples` 改為 `--contract-seed` 與 `--contract-samples`，`--no-check-laws` 改為 `--contracts off`。

<!-- en: ab70ec31e2 -->
## 數字

| 以前 | 現在 | 新寫法 |
|---|---|---|
| `1 - 2147483648` | 超出範圍；以前會繞回 | `1 - 2147483648L` |
| `-2147483648 as Long` | 超出範圍，因為 `as` 的優先順序高於 `-` | `-2147483648L` |
| `val m: Byte = 255B` | 超出範圍 | `0b11111111B` |
| `val p: Short = 40000S` | 超出範圍 | `val p: Int = 40000` |
| `val n: Byte = -b`，其中 `b` 是 `Byte` | E0000：`-b` 是 `Int` | `(-b) as Byte` |

<!-- en: 227b1d3810 -->
## 空值

| 以前 | 現在 | 新寫法 |
|---|---|---|
| `xs.add(null)`，其中 `xs: List[Int]` | E0000 | 型別寫成 `List[Int?]` |
| `["a", null][0].length()` | E0070：清單是 `List[String?]` | `?.length()` |
| `total([1, null])`，其中 `total(xs: List[Int])` | E0005 | `total(xs: List[Int?])` |
| `val n: String = names.find { ... }` | E0070 | `names.find { ... } ?: "nobody"` |
| `val n: Int = xs.reduce { a, b -> a + b }` | E0070 | `xs.reduce(0) { a, b -> a + b }` |
| `val n: Int = Json::getInt(obj, "n")` | E0070 | `Json::getIntOr(obj, "n", 0)` |
| `req.header("X").trim()` | E0070 | `req.header("X")?.trim()` |
| `db.queryOne(sql).size()` | E0070 | `db.queryOne(sql)?.size() ?: 0` |
| 沒有任何建構子賦值的 `var name: String` | E0130 | `var name: String = ""`，或 `String?` |

- 清單的 `first`、`last`、`head`、`maxBy` 與 `minBy` 也可能為 null。如果值一定存在，請寫 `xs[0]` 或加上 `!!`。
- `db.queryValue` 的型別是 `Object?`。更多這樣的呼叫請見[空值安全指南](../guide/null-safety.md#library-calls-that-can-return-null)。

<!-- en: 3ffd2a33cc -->
## 推斷得更準確的型別

| 以前 | 現在 | 新寫法 |
|---|---|---|
| `val adj = [[1, 2], []]`，然後 `adj.add("x")` | E0005: a `List[List[Int]]` | `val adj: List[Object] = ...` |
| `val xs = [new Circle(1), new Square(2)]`，當作 `List[Object]` 使用 | E0000: a `List[Shape]` | `val xs: List[Object] = ...` |
| `val xs = [[1], ["a"]]`，當作 `List[Object]` 使用 | E0000: a `List[List[Object]]` | `val xs: List[Object] = ...` |
| `var xs = (1..3).map { ... }`，然後把 `TreeSet` 放進 `xs` | E0000: a `List[Int]` | `var xs: Iterable[Int] = ...` |
| `val c: Option[Int] = if b { some } else { other }`，其中 `other` 是 `Option[String]` | 在該分支報 E0000 | 兩個分支使用同一型別 |
| `val r: P[Object, Int] = p.copy(y = 3)`，其中 `p: P[String, Int]` | E0000 | `new P[Object, Int](p.x(), 3)` |
| 泛型類別中的 `t = u`，其中 `t: T`、`u: U` | E0000 | `t = (u as T)`，前提是它確實是 `T` |
| `class Mid[U] extends Box[U]` 中的 `get().toString()` | E0057：`U` 可能為 null | `get()?.toString()` |
| `if t.due() != null` 之後的 `val l = [t.due()]`，當作 `List[String?]` 使用 | E0000: a `List[String]` | `val l: List[String?] = ...` |
| `case null =>` 之後，`case k =>` 中的 `val l = [k]`，當作 `List[Int?]` 使用 | E0000: a `List[Int]` | `val l: List[Int?] = ...` |
| `w match { case W(s: String) => 5 }`，而 `W` 中還可能是其他值 | E0129；密封型別則是 E0042 | 為其餘情況加上分支，或 `case _ =>` |

<!-- en: e365a04b9a -->
## 類別、記錄與 enum

| 以前 | 現在 | 新寫法 |
|---|---|---|
| 對 `dec(k: Int)` 的 `override def dec(k: Int?)` | E0068 | 與基底類別相同的參數型別 |
| 為抽象方法 `n(x: JInteger)` 撰寫的 `def n(x: Int)` | E0037 | `def n(x: JInteger)` |
| `abstract def f(n: Int = "x")` | E0000：預設值也會檢查 | 型別正確的預設值 |
| 對 `protected` 成員的 `new A(9)` 或 `a.f(b = 3, a = 7)` | E0013，與傳入全部引數時相同 | 把成員移到 `public:` 下 |
| `record R(hashCode: Long)`，`toString` 與 `getClass` 也一樣 | E0010 | 換一個名稱 |
| 記錄中的 `def toString(): String?` | E0000；如果是 `Int` 則為 E0104 | `def toString(): String` |
| 帶有 `case` 的 enum 中的 `val unit: Int = 1` | E0121；以前會被忽略 | `static def unit(): Int = 1` |
| 一個程式中有兩個 `instance Show[Int]`，不論在哪個模組 | E0097 | 只保留一個 |
| 從其他模組呼叫頂層的 `internal def helper()` | E0005 或 E0013 | 拿掉 `internal` |

<!-- en: 797ea3ae40 -->
## 適用於多個方法的呼叫

與 Java 一樣，現在會考慮更多多載，因此呼叫可能變成 E0006。請寫明您要的是哪一個。

| 以前 | 現在 | 新寫法 |
|---|---|---|
| `g("a")`，存在 `g(c: CharSequence)` 與 `g[T](c: Comparable[T])` | E0006 | `g("a" as CharSequence)` |
| `f(1)`，存在 `f(n: Long)` 與兩個帶預設值的 `f(n: Int, ...)` | E0006 | `f(1L)` |
| `f(x = 1)`，存在 `f(x: Int)` 與 `f(x: Int, y: Int = 2)` | E0006 | `f(x = 1, y = 2)` |
| `"a".k { "v" }`，存在 `Supplier` 與 `Callable` 兩個多載 | E0006 | 帶型別的值：`val s: Supplier[String] = ...` |
| `b(arg0 = 1, arg1 = 2)` | E0043 | 參數自己的名稱 |
| `val n: List[String[]] = JList::of(sa)`，其中 `sa: String[]` | E0000 | `JList::of[String[]](sa)` |

<!-- en: 9d2b5f94a1 -->
## 契約與工具

| 以前 | 現在 | 新寫法 |
|---|---|---|
| `c.t = 5`，而該類別的 `invariant` 或 `history` 提到了 `t` | E0110 | 該類別的方法或建構子 |
| `ensures` 或 `history` 的 lambda 中的 `old(n)` | E0107 | `((o: Int) -> n >= o).call(old(n))` |
| `tool` 呼叫的程式碼具有 `requires` 未列出的效果 | E0077 | 錯誤訊息指出的能力 |
| `tool` 列出了沒有用到的能力 | E0078 | 去掉該能力的 `requires` |

`tool` 現在還會計入覆寫的方法、靜態初始化，以及 `try (val r = ...)` 的 `close()`。

<!-- en: 26d9fd6afe -->
## 標準函式庫

| 以前 | 現在 |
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
| `zip` 結果的 `pair[0]`、`pair[1]` | `pair.first()`, `pair.second()` |
| `Stats::sumInt(xs)`, `Stats::sumLong(xs)` | `Stats::sum(xs)` |
| 當作 `Double` 使用的 `xs.sum()` | `(xs.sum() as Double)` |
| 對 `List[Short]` 或 `List[Number]` 呼叫 `sum`（E0119） | `xs.sumBy { x -> x.doubleValue() }` |
| `val h: Map[String, Object] = req.headers()` | `val h: Map[String, String] = req.headers()` |

- `Colls`、`Iterables`、`Maps` 與 `Sets` 已移除，使用這些名稱會報 E0003。它們把 `null` 當作空集合，而對 `null` 呼叫方法會拋出例外。
- **在 Java 中使用時：**用 `status()`、`body()` 與 `headers()` 讀取 `Http.Response`，它的欄位是私有的。`Result.Ok` 等函式庫中的記錄是一般類別，所以請用 `value()` 代替記錄模式。

<!-- en: 85d398deea -->
## 不報錯的變更

這些程式仍能編譯，但現在的行為可能不同。請在您的程式碼中搜尋它們。

| 程式 | 以前 | 現在 | 要得到以前的結果 |
|---|---|---|---|
| `0x1B`：`B` 是十六進位數字 | 1 | 27 | `1B` |
| `[1, 2].sumBy { x -> x } / 2` | 1.5 | 1，因為整數相除 | `[1, 2].averageBy { x -> x }` |
| `Strings::split("a,b,", ",").size` | 2 | 3：保留結尾的空欄位 | `Regex::split(s, ",", 0)`；依行分割則用 `Strings::lines(s)` |
| `xs.take(2)`、`xs.map(f)` 等 | 有些不可修改，有些就是 `xs` 本身 | 一律是可以修改的新清單 | `java.util.Collections::unmodifiableList(...)` |
| `foreach p: Object in xs.zip(ys)`，然後 `p as List` | 一個清單 | `ClassCastException` | `p as Pair` |
| `f("a")`，存在 `f(o: Object)` 與 `f[T](c: Comparable[T])` | 第一個 | 第二個 | `f("a" as Object)` |
| 寫在 `pick()` 與 `pick(n: Int = 1)` 上方的 `pick()` | 第一個 | 第二個，與寫在下方時相同 | 為其中一個換名稱 |
| `JList::of(sa).size()`，其中 `sa: String[]` 有三個字串 | 1 | 3 | `JList::of[String[]](sa)` |
| 與繼承來的 `dec(k: Int)` 並存的 `def dec(k: Int?)` | 覆寫 | 多載（W0030） | `override def dec(k: Int)` |
| `class C(n: Int) extends P(n + 1)` 中的 `val m: Int = n`，而 `P` 有欄位 `n` | 欄位 | 參數 | `this.n` |
| 區域函式呼叫後面的區域函式，而後者與外層函式同名 | 外層函式 | 區域函式 | 為區域函式換名稱 |
| `import { geo.* }` 之後的 `Server`，而模組 `geo` 中有 `Server` | `onion.Server` | `geo.Server` | `import { onion.Server }` |
| `def main(path: String): Int { return 1 }` | 結束代碼 0 | 結束代碼 1 | 回傳型別寫成 `void` |
| `config` 檔案中的 `name = "Alice"` | 保留引號 | `Alice` | `name = "\"Alice\""` |
| `json`、`yaml` 或 `config` 文件缺少某個鍵，而對應的元件有預設值 | 一個缺陷，或 `null` | 預設值 | 沒有預設值的元件 |
| 對 `--count abc` 呼叫 `opts.intOption("count", 3)` | 3 | `IllegalArgumentException` | 回傳 3 的 `catch` |
| 回傳 `Result.Err` 的 `db.transaction` 區塊 | 更新會保留 | 更新會回復 | 在交易之外更新 |
| 傳給 `Server` 的超過 10 MiB 的請求本文 | 會讀取 | 以 413 拒絕 | `server.maxBodySize(...)` |
| 傳給 `server.handle` 的路徑中的 `:id` | 只符合它本身 | 符合任意一段 | 不含 `:` 的路徑 |
