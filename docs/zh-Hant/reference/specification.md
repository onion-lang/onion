<!-- en: 2b9b93955e -->
# 語言規格

本頁概述目前的編譯器所實作的 Onion 語法和語意。語法以剖析器 `OnionFastParser.on` 為準。

<!-- en: fe2f18f744 -->
## 詞彙結構

<!-- en: aacfefb60c -->
### 關鍵字

```
abstract     and          as           break        case         catch
class        const        continue     def          do           else
enum         extends      extension    false        final        finally
for          foreach      forward      goto         if           import
instance     interface    internal     is           module       new
null         or           override     private      protected    public
record       return       sealed       self         static       super
synchronized this         throw        throws       trait        true
try          type         val          var          volatile     while
yield
```

用反引號跳脫後，關鍵字也可以當作識別字：`` `class` ``。

有兩組關鍵字，在不可能是關鍵字的位置不需要反引號：

- `type`、`record`、`instance` 和 `forward`，只要後面不是宣告，就是一般名稱：`val type = 1`、`record Token(type: Kind)`、`foreach record in rows { }`。
- 除了 `class`、`this`、`super` 和 `new` 以外的任何關鍵字，在 `.`、`?.` 或 `::` 之後，以及在帶有簽章的 `def` 之後，都是一般名稱：`p.or(q)`、`token.type()`、`Thread::yield()`、`def is(kind: Kind): Boolean`。

`self` 是保留字，但已經停用：使用它是錯誤 E0117。請用 `this` 表示目前的實例。

<!-- en: aac8b38130 -->
### 識別字

- 以字母或底線開頭，後面接字母、數字、底線
- 區分大小寫

<!-- en: 4149cd9a83 -->
### 字面值

**整數字面值**（所有數字字面值都可以用底線分組）：
- 十進位：`42`、`1_000_000`
- 十六進位：`0xFF`、`0xFF_FF`
- 二進位：`0b1010`、`0b1010_1010`
- 八進位：`077`

後綴決定型別：`B`（Byte）、`S`（Short）、`L`（Long）；沒有後綴的整數是 `Int`。

**浮點數：**`3.14`、`1.23e10`、`1_234.5`。預設是 `Double`，`f`/`F` 表示 `Float`，`D` 明確表示 `Double`。

**字串：**`"text"`，支援常見的跳脫；多行用 `"""..."""`。字串插值用 `#{expr}` 嵌入運算式（插值中可以巢狀使用字串字面值）。`#{expr,8}` 會把值補到 8 欄並靠右對齊；`#{expr,-8}` 則靠左對齊。`#{expr:.2f}` 會格式化數字：請參閱 [Format](stdlib.md#format-module)。

**字元：**`'A'`、`'\n'`。**布林值：**`true`、`false`。**Null：**`null`。

**集合字面值：**`[1, 2, 3]` 建立 `List`；`["a": 1, "b": 2]` 建立依插入順序排列的 `Map`；`[:]` 是空的 map。

**範圍：**`a..b`（包含結尾）和 `a..<b`（不包含結尾）。可以在 `foreach` 中逐一處理，不必先產生集合。兩個 `Int` 構成 `onion.Range`；以 `Long`、`Char` 和 `LocalDate` 為端點的範圍也能逐一處理，其他有順序的型別作端點時只能用於 `in`：請參閱[其他值的範圍](stdlib.md#ranges-of-other-values)。

<!-- en: 81438b58a8 -->
## 型別系統

<!-- en: 40440dd8d8 -->
### 基本型別

| 型別 | 大小 |
|------|------|
| `Byte` / `Short` / `Int` / `Long` | 8/16/32/64 位元整數 |
| `Float` / `Double` | IEEE 754 |
| `Char` | 16 位元 Unicode |
| `Boolean` | `true`/`false` |

大寫開頭的名稱表示基本型別；裝箱的包裝類別則以 `JByte`、`JInteger`、`JDouble` 等名稱提供。放進 `Object`/`Number` 的位置時會自動裝箱。

<!-- en: 698272662e -->
### 參考型別

- **類別 / 介面型別**，包括套用型別引數的泛型：`List[String]`、`Box[T]`
- **陣列型別**：`T[]`、`T?[]`（元素可為 null）、多維的 `T[][]`
- **函式型別**：`Int -> Int`、`(Int, Int) -> String`
- **可為 null 的型別**：`T?`，見下文
- **Null 型別**（`null` 的型別）和**底部型別**（不會傳回的運算式，例如 `return`/`throw`/`break`/`continue`）

<!-- en: 2d97681940 -->
### 可為 null 的型別與 null 安全

`T` 不能持有 `null`；`T?` 可以。`T → T?` 會隱含地放寬；`T? → T` 則需要解開：

- `x?.member`：安全呼叫，結果放寬為可為 null
- `xs?[i]`、`xs?[1..3]`：安全索引
- `x ?: default`：Elvis 運算子；後備值不可能是 null 時，結果型別就不再可為 null
- `x!!`：非 null 斷言（是 null 時拋出 `NullPointerException`）
- 智慧轉型：`if x != null { ... }` 會窄化不可變的區域變數和從未被指派的參數；`is` 檢查也會同樣窄化，而 `!(cond)` 會對調哪個分支被窄化
- 每次都給出同一個值的路徑也一樣，例如 `task.due()`：從不可變的區域變數、`this` 或靜態 `val` 出發的記錄組成部分和 `val` 欄位。`a?.b() != null` 會同時窄化 `a` 和 `a.b()`
- 把 `null` 字面值指派給不可為 null 的型別會發出警告（W0012）
- `Object` 接受任何可為 null 的值（它是最上層的型別，如同 Scala 的 `Any`）

<!-- en: 2d0155a2ca -->
### 泛型

以 `[]` 語法撰寫、採用型別抹除的泛型：`class Box[T]`、`def first[T](xs: List[T]): T`、`record Pair[A, B](first: A, second: B)`。型別引數可以使用萬用字元 `?`、`? extends T`、`? super T`。

基本型別可以作為型別引數。它們在內部會裝箱（`Int` -> `Integer`），所以 Onion 程式碼可以用基本型別的參數實作 `Comparator[Int]` 這樣的 Java 泛型介面。編譯器會在抹除後的裝箱契約與基本型別的實作之間產生必要的橋接方法。

```onion
class IntComparator conforms Comparator[Int] {
public:
  def compare(a: Int, b: Int): Int {
    return a - b
  }
}

val nums: List[Int] = [5, 1, 3]
Collections::sort(nums, new IntComparator())
```

型別參數是否可為 null，遵循 Kotlin 的做法：

- 單獨的 `[T]` 接受可為 null 的型別引數（`Box[String?]`）；在泛型的主體中，型別為 `T` 的值不能直接取用成員（E0057），必須先用 `?.`、`?:`、`!!` 或 null 檢查窄化
- `[T extends B]` 把 `T` 限制為不可為 null 的型別，並允許直接取用成員；`[T extends B?]` 則以 `B` 為界限，重新允許可為 null
- 來自 Java 類別的型別變數是*平台*型別：兩個方向都寬鬆

<!-- en: 0faf91adc8 -->
### 型別轉換

放寬（`Byte → Short → Int → Long → Float → Double`、`Char → Int`）是自動的。縮小則需要 `as`：

```onion
val i: Int = (3.14 as Int)
```

`as` 也用於參考型別的轉型：`(obj as JButton).getText()`。`expr is Type` 測試執行時的型別。

<!-- en: bd0612b2e9 -->
## 宣告

<!-- en: f56d9f4804 -->
### 變數

```onion
val name: Type = expr     // immutable
var name: Type = expr     // mutable
val inferred = expr       // local type inference
val (a, b) = recordValue  // destructuring (records / Map.Entry / a List or array by index)
```

<!-- en: 057c4286e1 -->
### 函式

```onion
def name(param: Type, opt: Type = default): ReturnType { body }
def name(param: Type): ReturnType = expression      // expression body
def vararg(parts: String...): String { ... }        // varargs
def generic[T](x: T): T { ... }                     // method type params
```

呼叫時可以用名稱傳遞引數（`f(b = 2, a = 1)`）；省略的參數會以預設值填入。方法、建構子和記錄都支援具名引數和預設值。引數依照撰寫的順序求值。

<!-- en: 1b62c73e46 -->
### 類別

```onion
class Name [TypeParams] [(primary params)] [extends Super[(args)]] [conforms I1, I2] {
  sections
}
```

**主要建構子：**`val`/`var` 參數會宣告自動指派的公開欄位（不可變/可變），或具有寫在前面的存取層級的欄位（`private val key: String`）；一般參數只存在於建構子中：`extends Super(args)` 和實例欄位的初始值可以讀取它們，方法則不行（E0002）。類別主體可以省略。

```onion
class Point(val x: Int, val y: Int)
class Dog(name: String, val breed: String) extends Animal(name)
```

**次要建構子**以 `def this` 宣告，並用 `: this(...)` 委派給同類別的另一個建構子。類別有主要建構子時（有參數清單、`extends` 有引數，或兩者都有），每個次要建構子都必須委派給它（E0087），唯一的例外是一個沒有參數的 `def this { ... }`，它在每次建構時都會於欄位初始值之後執行；只有主要建構子會呼叫父類別的建構子，並儲存 `val`/`var` 參數的欄位。沒有主要建構子的類別，可以宣告會隱含呼叫父類別無引數建構子的 `def this` 建構子。

```onion
def this(params) : this(args) { body }   // delegate to a sibling constructor
def this(params) { body }                // only in a class with no primary
def this(params) throws E1, E2 { body }  // `throws` as on a method, after any `: this(args)`
```

成員預設為私有；`public:` / `protected:` / `private:` 區段設定存取權。`internal` 成員不採用區段的存取權：它只在自己的模組中可見，在 JVM 上是套件私有，`internal` 型別也是如此。沒有存取修飾詞的 Java 成員或類別，同樣只能從與其套件同名的模組使用。`static def` 宣告靜態方法；`static val` 宣告常數。欄位的初始值依宣告順序執行，時間在主要建構子儲存參數之後，而且只在主要建構子中執行。在 `: this(...)` 或 `extends B(...)` 的引數中，既不能讀取 `this`，也不能讀取欄位（E0090）；循環委派會被拒絕（E0088）；記錄和列舉不能宣告其他建構子（E0089）。記錄可以宣告一個沒有參數、也沒有 `return` 的 `def this { ... }`：它在標準建構子中，於儲存組成部分之前針對它們執行。

<!-- en: 4afc9a3101 -->
### 介面

```onion
interface Greeter {
  def name(): String                                  // abstract
  def greet(): String { return "Hello, " + this.name() }  // default method
  def shout(): String = "HEY " + this.name()          // expression body
  static def polite(name: String): String = "Dear " + name  // Greeter::polite("Ann")
}
```

有主體的方法會編譯成 JVM 的預設方法。`sealed interface` 把實作限制在同一個編譯單元，並讓 `match` 能檢查是否窮盡。類別檔會列出子型別，與 Java 相同。所以其他模組中的 `match` 也會檢查，而那裡的類別或 lambda 不能實作這個介面（E0018）。

<!-- en: 61a9ad3897 -->
### 註記型別

```onion
annotation Route(path: String, method: String = "GET") on METHOD, TYPE retention RUNTIME
```

這會宣告供 Java 程式碼和反射使用的註記型別。

- 組成部分是基本型別、`String`、`Class`、列舉、另一個註記，或這些型別的一維陣列。
- 預設值是字面值；陣列則是字面值的清單。
- `on` 列出 `java.lang.annotation.ElementType` 的名稱。省略時允許用於所有宣告。
- `retention` 是 `SOURCE`、`CLASS` 或 `RUNTIME`（預設）。

其他任何寫法都是 E0120。Onion 程式碼目前還不能在自己的宣告上使用這種註記。

<!-- en: df3af3af3e -->
### 巢狀型別

類別、記錄或列舉的主體，可以在任何存取區段中宣告 `class`、`record`、`interface` 和 `enum` 型別。介面或 trait 的主體也可以；其中的巢狀型別是公開的：

```onion
class Parser {
public:
  record Result(n: Int)
  static def run(): Result = new Result(1)
}
val r: Parser.Result = Parser::run()
```

巢狀型別是靜態的：它不持有宿主的實例，也看不到宿主的型別參數。在宿主內部（以及巢狀於其中的型別內部），會優先解析它的簡單名稱；在外部則是 `Host.Name`。它會編譯成成員類別 `Host$Name`。寫在 `private:` 區段或第一個區段之前的巢狀型別，只能在包住它的最外層型別內部使用其名稱（E0015）。巢狀 `case` 列舉的各個情況，會與列舉巢狀於同一個宿主中。

<!-- en: 646182625b -->
### 記錄

```onion
record Point(x: Int, y: Int)
record Pair[A, B](first: A, second: B) conforms SomeInterface
```

組成部分會成為私有的 final 欄位，並具有公開的存取*方法*（`p.x()`）；`equals`/`hashCode`/`toString`/`copy` 會自動產生。`copy` 支援完整複製，以及依位置或依名稱的部分複製（`p.copy(y = 9)`）。記錄可以在 `val (a, b) = p` 和 `match` 模式中解構。

記錄也可以像類別或列舉一樣，帶有 `{ ... }` 方法主體：實例方法、靜態工廠、私有的輔助方法和運算子方法。寫在第一個存取區段之前的成員是私有的，與類別相同。方法可以看到所產生的組成部分存取方法：

```onion
record Fraction(num: Int, den: Int) {
public:
  static def of(n: Int, d: Int): Fraction { ... }
  def plus(o: Fraction): Fraction =            // backs the `+` operator
    Fraction::of(num() * o.den() + o.num() * den(), den() * o.den())
}
```

主體也可以宣告欄位。`static val` 是記錄型別的常數（`Fraction::ZERO`）。實例欄位在每次建構時（包括 `copy`），於儲存組成部分之後初始化。它不是組成部分：`equals`、`hashCode`、`toString`、`copy` 和模式都會忽略它；欄位與組成部分同名則是 E0009。

<!-- en: 6a7068fd9d -->
#### 附帶模式的記錄（`from re"..."`）

在組成部分清單之後（任何 `conforms` 父型別之前）直接附上正規表示式字面值，記錄就能從自己的形狀衍生出具有型別的剖析器。`from` 是軟關鍵字，只有在後面緊接正規表示式字面值時才會被辨識，所以仍可作為一般的識別字使用：

```onion
record Access(time: String, method: String, path: String, status: Int)
  from re"(\S+) (\w+) (\S+) (\d+)"
```

會合成兩個靜態方法：

- `Access::parse(s: String): Access?`：以**錨定**的方式比對整個字串。每個擷取群組會轉換成對應組成部分所宣告的型別；成功時傳回記錄。不相符**或**轉換失敗時（例如 `status` 不是數字）傳回 `null`，這可以與智慧轉型和 Elvis 運算子搭配。
- `Access::parseAll(text: String): List[Access]`：把 `text` 分成各行，逐行剖析，捨棄 `null`，並傳回相符的結果。

支援的組成部分型別是純量 `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`，列舉、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及它們的 `T?`。擷取群組的數量必須等於組成部分的數量，正規表示式也必須有效。兩者都在編譯時檢查（數量不符是 **E0060**，正規表示式格式錯誤是 **E0059**），不支援的組成部分型別則是 **E0061**。

<!-- en: ec0302bea4 -->
#### `shape`：記錄的具名邊界

寫在記錄大括號主體中的 `shape name = re"..."` 子句，會合成一個傳回 `Shape[R]` 的靜態方法。`Shape[R]` 是文字與記錄之間的第一級對應關係，並且可能是雙向的。`shape` 是軟關鍵字，只在這個位置才會被辨識，所以仍可作為一般的識別字使用。

```onion
record Access(time: String, method: String, path: String, status: Int) {
  shape v1 = re"(\S+) (\w+) (\S+) (\d+)"
  shape v2 = re"(\S+)\t(\w+)\t(\S+)\t(\d+)"
}

val rows = Access::v1().eachLine(logText)
```

指定格式而不是模式時，shape 也可以讀取結構化的文件，而不只是一行文字：

```onion
record Person(name: String, age: Int) {
  shape doc = json
  shape cfg = yaml
}
```

這裡組成部分的名稱就是文件的鍵。缺少的鍵和型別不符的值都是缺陷，格式錯誤的文件會回報失敗的行。未知的格式名稱是 **E0076**。

`json`、`yaml` 或 `toml` shape 的組成部分不限於純量：可以是列舉、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID` 或 `URI`，也可以是自己宣告了這種 shape 的記錄或 `case` 列舉（用它的第一個 json shape 讀取，沒有時則用第一個 yaml 或 toml shape），以及它們的 `List[T]` 和 `Map[String, T]`，還有以上任何型別的 `T?`，表示鍵可以不存在或是 `null`。鍵不存在時，如果組成部分有預設值就會採用，`config` 也一樣。結構內部的缺陷會帶有路徑（`actions[2].owner`），`jsonSchema()` 則以 JSON Schema 描述 `json` shape 能讀取的文件。`config` 或正規表示式的 shape 沒有清單、map 或巢狀記錄（**E0061**，會指出子句）。

記錄可以帶有**多個** shape，格式不限。對於正規表示式的 shape，組成部分的型別、群組數量（**E0060**）和正規表示式（**E0059**）的檢查方式與 `from` 相同。

shape 提供而 `from` 沒有的功能：

- **失敗是帶有位置的值。**`parse` 傳回 `Outcome[R]`，每個缺陷都會說明它來自哪裡。整段文字都不相符時，缺陷的 `path` 是空的。`from` 的 `parse` 則對所有失敗都傳回 `null`。
- **一次列出所有錯誤的欄位。**把 `"abc,def"` 讀成兩個 `Int` 會回報兩個缺陷。
- **不會遺失任何行。**`eachLine` 對每一行傳回一個 `Outcome`。`Outcome::values` 給出各列資料，`Outcome::defects` 給出失敗的行及其行號。`parseAll` 則會捨棄那些行。
- **它會說明能否印出。**模式沒有唯一的呈現方式時（例如分隔符號是 `\s+`），`canPrint()` 是 `false`。

shape 在每次呼叫時都會重新建立，所以讀取大量輸入時，請把它繫結到 `val`。`onion.Shapes::regex` 是同樣的建構方式，以一般 API 的形式提供，用於不是由您宣告的型別。

<!-- en: be44eff58f -->
#### `derive!`：衍生記錄的序列化

在記錄的組成部分清單之後寫 `derive!(Format, ...)`，編譯器就會為它撰寫序列化方法。它要放在 `from re"..."` 子句之後、`conforms` 之前。

```onion
record User(name: String, age: Int) derive!(Json)
record Config(host: String, port: Int, debug: Boolean) derive!(Json, Yaml)
record Point(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json, Yaml)
  conforms Printable
```

支援的標記是 **`Json`** 和 **`Yaml`**；不認識的標記是 **E0063**。對每個標記，編譯器會在記錄上合成兩個靜態方法：

| 標記 | 合成的方法 | 合成的方法 |
|--------|-------------------|-------------------|
| `Json` | `R::fromJson(s: String): R?` | `R::toJson(v: R): String` |
| `Yaml` | `R::fromYaml(s: String): R?` | `R::toYaml(v: R): String` |

衍生出的方法是靜態的。對值的呼叫 `v.toJson()` 會執行 `R::toJson(v)`，`toYaml` 和 `toMap` 也一樣。同名的方法、組成部分或擴充優先。在 `record P(toJson: Int, n: Int) derive!(Json)` 中，`p.toJson()` 是組成部分的存取方法，`P::toJson(p)` 則是序列化方法。

`Json` 還會提供 `R::fromJsonList(s: String): List[R]`，`Yaml` 則提供 `R::fromYamlList(s: String): List[R]`。兩者都讀取最上層的清單。不符合的元素會被略過。格式錯誤的文字，或最上層不是清單時，會得到空清單。

- 文字無法剖析或值無法轉換時，`fromJson` 和 `fromYaml` 傳回 `null`。它們絕不拋出例外。
- 組成部分是 NaN 或無限大時，`toYaml` 會拋出 `IllegalArgumentException`，因為 YAML 無法把它讀回來。`toJson` 會在那裡寫入 `null`，而對其結果執行 `fromJson` 會傳回 `null`。
- 對於有限的值，往返後會得到相同的值：`fromJson(toJson(v)) == v`。

支援的組成部分型別是純量 `String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`，列舉、`java.time` 的值、`BigDecimal`、`BigInteger`、`UUID`、`URI`，以及它們的 `T?`。日期和列舉會寫成字串，`BigDecimal` 會寫成保留所有位數的數字。其他型別的組成部分是 **E0062**。`derive!` 可以與 `from re"..."` 並存於同一個記錄；這兩項功能互相獨立。

<!-- en: 2869c2b6ee -->
#### 契約述詞：編譯時的規格檢查

傳回 `Boolean` 並寫有 `ensures result` 的 `static def` 是**契約述詞**。編譯器會在建置時執行它（在型別檢查之後，使用預設的 `--contracts check`）。述詞失敗是**編譯錯誤**，不是執行階段錯誤。在頂層，同樣的述詞是一般的 `def`。

```onion
record Pt(x: Int, y: Int) from re"(-?\d+),(-?\d+)" {
public:
  static def roundtrip(p: Pt): Boolean
    ensures result
    = Pt::parse(Pt::format(p)) == p
  static def parsesThreeFour(): Boolean
    ensures result
    = Pt::parse("3,4") == new Pt(3, 4)
}
```

**沒有參數**：具體的斷言。編譯器會對它求值，並要求結果為 `true`。如果是 `false` 或拋出例外，編譯會以 **E0113** 失敗。

**有參數**：性質。編譯器會為每個參數產生一組樣本值（邊界值、負數和隨機值），並以它們執行述詞。只要有任何樣本不成立，編譯就會以 **E0113** 失敗，報告中包含反例，以及能重現它的 `--contract-seed` / `--contract-samples`。參數可以是 `derive!` 支援的純量型別（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`）或記錄型別本身。無法取樣的參數型別也是 E0113，絕不會默默略過。

只有 `ensures result` 本身才會標示述詞。具有其他後置條件的 `Boolean` 函式，例如 `ensures result == (x > 0)`，是在描述該函式，不會被執行。

區塊主體以 `return` 結束；運算式主體使用 `= expr`：

```onion
record R(x: Int, y: Int) from re"(-?\d+),(-?\d+)" derive!(Json) {
public:
  static def textRoundtrip(r: R): Boolean
    ensures result
    = R::parse(R::format(r)) == r
  static def jsonRoundtrip(r: R): Boolean
    ensures result
    = R::fromJson(R::toJson(r)) == r
}
```

每次編譯都會檢查這個性質。對模式的修改如果破壞了往返，建置就會失敗。

<!-- en: 2eca2ac649 -->
### 列舉

```onion
enum Color { RED, GREEN, BLUE }

enum Planet(mass: Double) {
  MERCURY(3.3e23),
  EARTH(5.97e24)
public:
  def heavierThan(other: Planet): Boolean = this.mass() > other.mass()
}
```

列舉會編譯成 JVM 列舉：可以使用 `name()`、`ordinal()`、`values()`、`valueOf(String)`。記錄風格的參數會成為具有存取方法的 final 欄位。常數清單之後的成員用來宣告方法和欄位；第一個存取區段之前的是私有的。`static val` 在常數之後初始化，而型別為列舉自身的 `static val`（`static val first: Color = Color::RED`）不是常數：`values()` 和 `match` 不會包含它。參數可以宣告預設值（`enum Level(code: Int, tag: String = "")`）；省略該引數的常數會採用它（`LOW(1)`），與記錄相同。引數可以具名，如同 `new R(...)`：`HIGH(9, tag = "!")`。沒有 `case _` 時，對列舉的 `match` 會檢查是否窮盡。

<!-- en: 58a5e1f5c5 -->
#### 代數資料型別（`case` 情況）

各個情況使用 `case` 關鍵字時，每個情況會宣告自己的欄位，所以 `enum` 會成為積之和型別（Scala 3 風格的 ADT），而不是同質的 `java.lang.Enum`：

```onion
enum Shape {
  case Circle(radius: Double)
  case Square(side: Double)
  case Origin
public:
  def area(): Double = this match {
    case c: Circle => c.radius() * c.radius() * 3.14
    case s: Square => s.side() * s.side()
    case o: Origin => 0.0
  }
}
```

`case` 風格的列舉會展開成一個 `sealed interface`，每個情況對應一個 `record`（列舉主體的方法成為介面的預設方法），所以窮盡檢查（`E0042`）和 `match` 模式比對都適用。帶有資料的情況具有附存取方法、有型別的欄位；單例的情況（`case Origin`）是沒有欄位的記錄，以 `new Origin()` 使用。`Shape.Circle` 與 `Circle` 指的是同一個記錄。這種列舉是密封的階層，不是 `java.lang.Enum`，所以沒有 `values()`/`valueOf()`/`ordinal()`。把列舉層級的共用參數與 `case` 情況混用是編譯錯誤（E0098），主體中有欄位或 `def this` 也是（E0121）。

這種列舉可以在第一個情況之前宣告 JSON shape。鍵 `type` 保存情況的名稱，情況的欄位則並列在旁邊：

```onion
enum Event {
  shape doc = json
  case Renamed(title: String)
  case Closed
}

Event::doc().print(new Renamed("Plan"))      // {"type":"Renamed","title":"Plan"}
Event::doc().parse("{\"type\":\"Closed\"}")    // Ok(value=Closed())
```

- 每個情況都遵循具有 `json` shape 的記錄的規則，也會得到那個 shape。
- 記錄的 `json` shape 可以包含這個列舉、它的清單，或 `Event?`。
- 從列舉主體之外加入的記錄（`conforms Event`）不在 shape 之內：對它來說 `printable` 是 `false`，`print` 會拋出例外。
- 其他格式、泛型列舉、沒有情況的列舉，以及名為 `type` 的欄位，都是 **E0122**。

<!-- en: 0506654ac7 -->
### 擴充

```onion
extension String {
  def shout(): String { return this.toUpperCase() + "!" }
}
```

區塊可以在關鍵字之後宣告型別參數；它們在接收者型別和每個方法中都有效，並在呼叫時從接收者推論：

```onion
extension[T extends Comparable[T]] List[T] {
  def biggest(): T { ... }
}
```

一起編譯的檔案可以看到彼此的擴充。已編譯函式庫的擴充，會提供給以萬用字元匯入其模組的檔案，或屬於同一個模組的檔案：

```onion
import { geo.text.* }        // every extension of module geo.text
println("a".shout())
```

- `import { geo.text.Point }` 只會帶入類別。
- 沒有模組的檔案，可以看到同樣沒有模組的類別檔的擴充。所以專案的測試可以看到 `src/` 的擴充。
- 您自己的擴充會取代接收者和參數相同的函式庫擴充。
- 兩個函式庫有相同的擴充時，呼叫會有歧義（E0006）。

<!-- en: 36a46c4ddb -->
### 語法定義

檔案頂層的 `syntax(name)` 定義巨集。它的模式為每個部分指定語法型別，使用處會在展開之前依此檢查。規則請參閱[巨集](../guide/macros.md)。

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = { ... }
```

- 其他檔案在 `import { ... }` 之後，用 `import syntax { timing.seconds }` 或 `import syntax { timing.* }` 帶入它。在定義它的檔案中使用，或沒有匯入就使用，是 E0124。
- 不符合模式的使用是 E0123；定義有自己的訊息時則是 E0127。
- `import syntax` 會在一起編譯的檔案中、匯入它的檔案旁邊，或類別路徑上尋找模組。
- 形如 `x match { case k: Literal[Int] if k.value < 0 => ...; case _ => ... }` 的樣板，會在編譯時選擇分支。`x.text` 是引數的原始文字。
- 無法成立的定義是 E0126。錯誤或有歧義的匯入是 E0125。

<!-- en: 37387f7b6e -->
### 型別別名

```onion
type Names = List[String]
type Table[K, V] = Map[K, List[V]]
```

別名在編譯之後仍然有效。`import { geo.* }` 會帶入模組 `geo` 的別名，`import { geo.Names }` 或 `import { geo.Names as N }` 則帶入一個。

<!-- en: 4d1da67d22 -->
### 函式庫的頂層函式與值

`import { geo.* }` 也會帶入模組 `geo` 的頂層函式和值。同一模組的檔案不需要匯入。這個檔案的名稱、靜態匯入，以及一起編譯的檔案，都優先於函式庫。`internal def` 只在自己的模組中可見。

<!-- en: afb7f8ab93 -->
### 委派

```onion
class MyClass conforms Interface {
  forward val member: Interface
  ...
}
```

`forward` 會自動把介面的方法委派給該成員。

<!-- en: 8e2e58b817 -->
## 陳述式與運算式

控制流程的形式都是運算式：區塊的值是它的最後一個運算式，`if`/`match`/`try` 會產生值，迴圈的值是 `void`，而 `return`/`throw`/`break`/`continue` 的型別是底部型別。

<!-- en: c2177e8939 -->
### 條件

```onion
if cond { ... } else if cond2 { ... } else { ... }
val label = if ok { "yes" } else { "no" }
```

可以在加了括號的條件中指派：`while (line = reader.readLine()) != null { ... }`。

<!-- en: 7dd6f0297f -->
### 迴圈

```onion
while cond { ... }
do { ... } while cond                  // body-first
for var i = 0; i < n; i += 1 { ... }
foreach x in collection { ... }        // type inferred from the collection
foreach x: Type in collection { ... }
foreach i: Int in 0..<n { ... }
foreach (k, v) in map { ... }
break / continue
```

<!-- en: cad1b9dcf4 -->
### Match（模式比對）

```onion
expr match {
case 1 | 2 => ...                    // value cases (any expressions)
case Color::RED => ...               // enum constants (exhaustiveness-checked)
case s: String => ...                // type pattern, binds s narrowed
case Circle(r) if r > 9 => ...       // record destructuring + guard
case Rect(w, _) => ...               // _ ignores a component
case re"(\w+)@(\w+)" (u, h) => ...   // regex pattern: binds capture groups
case other => ...                    // a small-letter name binds the value
case _ => ...                        // anything else
}
```

- `match` 寫在值的後面：`value match { ... }`。它的優先順序低於所有運算子，所以 `a + b match { ... }` 比對的是 `a + b`。
- `|` 分隔多個選項。選項不能繫結名稱（E0100）。一個守衛會套用到所有選項。本身使用 `|` 的值請加上括號：`case (A | B) =>`。
- 以小寫字母開頭的名稱會繫結值。大寫開頭的名稱，或放在反引號中的名稱（`` case `limit` => ``），則會與它比較。在對列舉的 match 中，常數的名稱永遠是那個常數。
- 情況的主體會延伸到下一個 `case`；不會貫穿到下一個情況。
- `match` 只在這個位置才是關鍵字，所以方法或變數可以取名為 `match`。

對 `sealed` 介面和列舉的 match，在沒有 `case _` 時會檢查是否窮盡（E0042）；窮盡的 match 可以作為運算式使用。

正規表示式模式會以**錨定**的正規表示式字面值比對 `String`（必須整個相符），並把擷取群組繫結為 `String` 區域變數；守衛可以使用繫結的群組。因為模式是字面值，所以會在編譯時驗證：正規表示式格式錯誤是 E0059，擷取群組與繫結的數量不符是 E0060。

<!-- en: f67298ebfe -->
### 例外

```onion
try { ... }
catch e: IllegalArgumentException | IllegalStateException { ... }  // multi-catch
catch e: Exception { ... }
finally { ... }

try (val r = open(); val w = openOther()) { ... }   // try-with-resources
throw new IllegalStateException("message")
```

資源會依宣告的相反順序自動關閉。

<!-- en: 0296fc406f -->
### Lambda 與函式值

```onion
val f: Int -> Int = x -> x * 2          // bare param, expression body
val g = (a: Int, b: Int) -> a + b
list.map { x -> x * 2 }                 // trailing lambda
Future::async { compute() }             // no parameters: no arrow needed
val r: Runnable = () -> println("hi")   // SAM conversion
```

<!-- en: 283770eb67 -->
### Do 記法

```onion
do[Option] { a <- getA(); b <- getB(); yield a + b }
do[Future] { x <- fetch(); yield x.size() }
do[List]   { x <- [1, 2]; y <- ["a", "b"]; yield x + y }   // comprehension
```

`x <- e; rest` 會展開成 `e.bind((x) -> rest)`；後面直接接最後的 `yield e2` 的繫結，會成為 `e.map((x) -> e2)`。任何具有 `bind`/`map`（實例方法或擴充方法）的型別都可以使用：`Option`、`Result`、`Future`、`List`（列表推導式）和使用者的型別。在腳本的頂層也能使用。

<!-- en: 6ba7d2ba8f -->
### 帶前綴的字面值

```onion
val p    = re"\d+-\d+"                        // compiled Pattern (RAW: no \\ escaping)
val text = file"notes.txt".text()             // FileResource: text/lines/csv/csvRows/json/yaml/toml/xml/write/append
val rows = file"data.csv".csvRows()           // List of Map (header -> value), RFC 4180
val body = http"https://api.example.com".get() // HttpResource: get/getJson/post/postJson/put/delete
```

對**任何識別字**，`prefix"raw"` 都表示呼叫 `prefix("raw")`。`re`、`file`、`http` 和 `duration` 是預設匯入的 `onion.Resources` 的函式。定義一個函式就能建立自己的前綴：`sql"SELECT ..."` 會呼叫 `sql("SELECT ...")`。值不是字面值時，請直接呼叫函式：`file(path)`。

- 內容是原始文字：反斜線就代表它自己。`\"` 是引號，並保留反斜線。
- 前綴與引號之間不能有空白。
- 關鍵字絕不會是前綴：`return"x"` 表示 `return "x"`。
- 未定義的前綴，就是一般的「找不到方法」錯誤。

<!-- en: 398cc22331 -->
#### 透過 shape 讀取資源

`file"…"` 有固定的讀取方法：`text`、`lines`、`json`、`yaml`、`toml`、`xml`、`csv` 和 `csvRows`。`http"…"` 有 `get`、`getJson`、`post`、`postJson`、`put` 和 `delete`。要把資源讀成自己的型別，請把 shape 傳給 `read`：

```onion
record Pt(x: Int, y: Int) {
  shape doc = json
  shape line = re"(-?\d+),(-?\d+)"
}

val one  = file"point.json".read(Pt::doc())        // Outcome[Pt]
val many = file"points.txt".eachLine(Pt::line())   // List[Outcome[Pt]]
val api  = http"https://example.com/p".read(Pt::doc())
```

每個缺陷都會指出檔案或 URL。無法讀取的檔案或失敗的請求也是缺陷，而不是例外。

<!-- en: 7887b6d6d7 -->
### 管線運算子

```onion
5 |> double               // double(5)
5 |> add(3)               // add(5, 3) — first-argument injection
xs.map { x -> x * 2 }
  |> println              // a newline before |> continues the pipeline
```

`e |> f(args...)` 把 `e` 作為第一個引數插入；右邊可以是單獨的函式名稱、未限定的呼叫，或方法/靜態呼叫。優先順序介於指派與 `||` 之間。

<!-- en: 7854909652 -->
### 運算子

優先順序（由高到低）：

1. 成員存取 / 靜態存取 / 索引：`.` `?.` `::` `[]` `?[]`
2. 後置：`++` `--` `!!` / 轉型 `as`
3. 一元：`!` `-` `+` `~`
4. 乘法類：`*` `/` `%`
5. 加法類：`+` `-`
6. 位移：`<<` `>>` `>>>`（集合上的 `<<` 表示附加）
7. 範圍：`..` `..<`
8. 關係：`<` `>` `<=` `>=` `is` `in` `!in`
9. 相等：`==` `!=`（值）、`===` `!==`（參考）
10. 位元 AND：`&`
11. 位元 XOR：`^`
12. 位元 OR：`|`
13. 邏輯 AND：`&&`
14. 邏輯 OR / Elvis：`||` `?:`（同一級，由左至右）
15. 指派：`=` 和複合指派 `+=` `-=` `*=` `/=` `%=` `&=` `|=` `^=` `<<=` `>>=` `>>>=`

每一列都比下一列結合得更緊：`6 | 1 & 2` 是 `6 | (1 & 2)`，不是 `(6 | 1) & 2`；`a || b && c` 是 `a || (b && c)`，不是 `(a || b) && c`。

物件的 `==` 是值相等（`equals`），`null` 只等於 `null`；`===` 比較參考。兩個數字不論型別都以值比較，其中一個可能為 null 時也一樣：持有 `1L` 的 `Long?` 等於 `1`。對不可為 null 的 `Comparable`（String、BigDecimal、LocalDate、遵循 `Comparable` 的類別），`<` `<=` `>` `>=` 表示 `a.compareTo(b) < 0` 等。`x in xs` 表示 `xs.contains(x)`，`x !in xs` 表示 `!xs.contains(x)`；對映射，`contains` 查的是鍵。任一運算元是 `String` 時，`+` 會串接字串。

<!-- en: 1fd3a8c68a -->
## 匯入與模組

```onion
module my.pkg

import {
  java.util.*
  java.lang.Long as JLong;
}
```

`onion.*`、`java.lang.*`、`java.io.*`、`java.util.*` 預設會匯入。以單一類別匯入未知的類別是編譯錯誤。

多個匯入提供同一個簡單名稱時，以下列最先符合者為準：

1. 單一類別匯入的類別（`import { geo.Server }`）
2. 檔案自己模組的 Onion 類別，或以萬用字元匯入的模組的 Onion 類別（`import { geo.* }`）
3. 預設匯入，`onion.*` 優先
4. 其他任何萬用字元匯入

所以在 `import { geo.* }` 之後，`Server` 是 `geo.Server`。Java 套件不會遮蔽預設匯入：在 `import { java.nio.file.* }` 之後，`Files` 仍是 `onion.Files`。要使用另一個，請匯入 `java.nio.file.Files as JFiles`。

<!-- en: 28b757ac7b -->
## 進入點

對於 `onion`/`runScript`，進入點依序是：具有 `main` 方法的明確類別；最上面的類別的 `main` 方法；否則是第一個頂層陳述式。頂層陳述式、`def` 函式和 `val`/`var` 宣告會形成隱含的腳本；可以使用 `args: String[]`。

<!-- en: 884d62f8fd -->
### 自動 CLI

頂層的 `main` 若參數都是可由 CLI 轉換的型別（`String`、`Int`、`Long`、`Double`、`Float`、`Boolean`、`Short`、`Byte`，或同一模組中以常數名稱讀取的列舉），就會以從命令列剖析出的引數自動呼叫：

```onion
def main(name: String, count: Int = 3, loud: Boolean = false): void { ... }
// $ onion greet.on world --count 5 --loud
```

- 沒有預設值的參數是位置引數。有預設值的會成為 `--name` 旗標，`Boolean` 的則是開關。
- 駝峰式的名稱也可以用連字號形式：`makeSample` 同時接受 `--make-sample` 和 `--makeSample`。兩個參數的旗標相同時，例如 `parseURL` 和 `parseUrl`，是 **E0093**。
- 值會轉換成宣告的型別。沒有給旗標時才會計算預設值。錯誤時會印出用法。
- `main` 傳回 `Int` 時，那就是結束代碼。`onion run` 和打包後的 jar 對任何非零的值都以 `1` 結束。
- `onion` 命令列上，腳本檔案之後的一切都會傳給腳本。

另外還有兩種接受陣列的形式：

```onion
def main(args: String[]): void { ... }              // raw argv, unparsed
def main(cmd: String, files: String[]): void { ... } // scalar prefix + rest collector
```

- 單獨的 `String[]` 會原樣接收命令列。
- 結尾的 `String[]` 會收集必要引數之後的所有引數。
- 兩者都可以寫成 `List[String]`，這時得到的是清單。
- 這樣的 `String[]` 出現在其他位置，或具有預設值，是 **E0095**。

元素為任何可轉換型別的 `List[T]` 還可以與旗標並列，在 `main` 和 `tool` 中都行：

```onion
def main(files: List[String], tags: List[String] = [], depth: Int = 3): void { ... }
// $ onion index.on a.md b.md --tags x --tags y
```

- 沒有預設值時，它接收剩下的所有位置引數，也可能一個都沒有。它必須是最後一個沒有預設值的參數，否則是 **E0095**（`main`）或 **E0081**（`tool`）。
- 有預設值時，它是可以重複的旗標。給出的值會取代預設值。

<!-- en: 5a3be1b8df -->
## 類別檔

<!-- en: b146e05378 -->
### 參數名稱與預設值

已編譯的類別會保留參數的名稱和預設值。呼叫時可以為引數具名，並省略有預設值的引數：

```onion
// geo.on, compiled first
record Endpoint(host: String, port: Int = 8080)
```

```onion
// use.on, run with the class files of geo.on
println(new Endpoint("a"))                  // Endpoint(host=a, port=8080)
println(new Endpoint("a").copy(port = 9))   // Endpoint(host=a, port=9)
```

預設值由函式庫計算。變更預設值之後，不必重新編譯使用它的程式就會生效。

<!-- en: 16d3742361 -->
### OnionSignature 屬性

已編譯的類別會保留可為 null 的型別。傳回型別、參數、欄位或型別引數中的 `T?`，在其他編譯讀取類別檔時仍是 `T?`。

```onion
// Lib.on, compiled first with `onionc -d out Lib.on`
class Lib {
public:
  static def maybe(s: String): String? = if s == "" { null } else { s }
}
```

```onion
// use.on, run with `-classpath out`
println(Lib::maybe("a").length())   // E0070, as in one compilation
```

JVM 描述子和 JVM 的 `Signature` 屬性無法表達 `T?`。因此，編譯器會寫入名為 `OnionSignature` 的類別檔屬性：

- **位置：**在方法、建構子或欄位上。
- **時機：**只有在成員的型別提到 `?` 時。其他成員沒有這個屬性。
- **內容：**以 UTF-8 表示的簽章文字，填滿整個屬性。其中不含常數池索引。

文字依序是版本、冒號，以及成員的型別：

```
OnionSignature ::= Version ':' ( MethodType | Type )
Version        ::= digit+
MethodType     ::= '(' Type* ')' Type
Type           ::= '?' NonNull | NonNull
NonNull        ::= Primitive | 'V' | 'N' | ClassType | TypeVariable | ArrayType
Primitive      ::= 'Z' | 'B' | 'S' | 'C' | 'I' | 'J' | 'F' | 'D'
ClassType      ::= 'L' BinaryName ( '<' TypeArgument+ '>' )? ';'
TypeVariable   ::= '!'? 'T' Name ';'
ArrayType      ::= '[' Type
TypeArgument   ::= '*' | '+' Type | '-' Type | Type
```

| 文字 | 意思 |
|------|---------|
| 型別前面的 `?` | 可為 null（`T?`） |
| `Z B S C I J F D` | `Boolean Byte Short Char Int Long Float Double` |
| `V`, `N` | `void`, `Nothing` |
| `Lpkg/Outer$Inner;` | 類別，以 JVM 內部名稱表示 |
| 類別名稱後面的 `<...>` | 它的型別引數 |
| `TName;` | 型別變數；前面的 `!` 表示已窄化為不可為 null |
| `[` | 陣列的一個維度 |
| `*`, `+T`, `-T` | 萬用字元 `?`、`? extends T`、`? super T` |

除了 `?`、`!` 和 `N`，這就是 JVM 簽章的文法。`?I` 是 `Int?`。

| 宣告 | 屬性的文字 |
|-------------|----------------|
| `def maybe(s: String): String?` | `1:(Ljava/lang/String;)?Ljava/lang/String;` |
| `def f(xs: List[String?], n: Int): Map[String, T?]?` | `1:(Ljava/util/List<?Ljava/lang/String;>;I)?Ljava/util/Map<Ljava/lang/String;?TT;>;` |
| `var note: String?` | `1:?Ljava/lang/String;` |

版本是 `1`。舊的讀取程式無法理解的變更，會使用新的編號。

**退回規則。**只有以下條件全部成立時，才由這個屬性決定成員的型別：

1. 文字可以剖析，而且版本是已知的；
2. 其中的每個類別和型別變數都能解析；
3. 它抹除後的結果等於成員的描述子。

否則就從描述子和 `Signature` 讀取成員，與 Java 類別完全相同。有問題的屬性絕不會讓編譯失敗。

較舊的 Onion 編譯器產生的類別檔沒有這個屬性。它的可為 null 參數，仍會從那個編譯器寫入的 `onion.internal.Nullable` 參數註記讀取。

<!-- en: 7713322f88 -->
## 警告

`--warn off|on|error` 設定層級；`--Wno codes` 抑制特定的警告。值得注意的有：W0006 未使用的參數、W0012 null 字面值流入不可為 null 的型別。

<!-- en: 38ff31d105 -->
## 目前的限制

1. 泛型會被抹除：執行時沒有型別資訊。型別引數是不變的，以萬用字元代替變異
2. 尾端呼叫最佳化涵蓋直接和相互的自我遞迴；不涵蓋一般的 CPS
3. 有些診斷在管線中回報的時間仍比理想的晚

編譯器以變異模糊測試、當機重現案例集和程式碼產生正確性測試，來維持不當機、不誤編譯的標準。如果您真的遇到當機或誤編譯，請提交最小的重現案例。

<!-- en: d521277095 -->
## 文法參考

`docs/grammar.txt` 概述了文法。剖析器是 `src/main/onion-late/onion/compiler/parser/OnionFastParser.on`。

<!-- en: 56746b62df -->
## 下一步

- [標準函式庫](stdlib.md) - 內建的函式與類別
- [編譯器架構](compiler-architecture.md) - 編譯器如何運作
- [範例](../examples/overview.md) - 程式碼範例
