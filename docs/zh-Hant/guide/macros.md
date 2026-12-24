<!-- en: aa765fafcc -->
# 巨集

Onion 的巨集是一種**語法定義**。它說明使用時的樣子、每個部分的型別，以及它的意義。您不必知道它會展開成什麼就能使用。

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

以 `onion main.on` 執行：模組 `timing` 會在旁邊的 `timing.on` 中找到。

<!-- en: eb071df627 -->
## 閱讀定義

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| 部分 | 意義 |
|---|---|
| `NAME` | 語法的名稱，用於 `import syntax` 與其他模式 |
| `[T]` | 型別參數，在每次使用時推算 |
| `PATTERN` | 使用時的確切樣子 |
| `RESULT` | 使用處的型別 |
| `TEMPLATE` | 它所代表的運算式 |

在模式中，`name:Kind` 是變數，`"word"` 則照原樣書寫。

| 種類 | 接受 |
|---|---|
| `Expr[T]` | 型別為 `T` 的運算式，只求值一次 |
| `Literal[T]` | 型別為 `T` 的字面值 |
| `Type[T]` | 型別，以 `Class[T]` 表示：`make!(User)` |
| `Name` | 新名稱，由 `with` 交給區塊 |
| `Block[T]` | 值的型別為 `T` 的 `{ ... }` |
| `Loop[T]` | 由範本在迴圈中執行的 `{ ... }`：`break` 與 `continue` 作用於該迴圈 |
| 語法的名稱 | 只接受該形式：`limit:seconds` 接受 `1s`，不接受變數 |

使用方式有兩種：

- **運算式加上一個字詞**，例如 `1s` 或 `500ms`。它是一般的運算式，結合力比 `+` 強。兩者寫在同一行。
- **`name!( ... )`**，若模式中有區塊，後面就接區塊。

<!-- en: 406e154b9b -->
## 區塊

在 `timing.on` 中加入第二個語法。當區塊擲出例外時，它會再次執行區塊：

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

區塊中的 `return`、`break` 與 `continue` 作用於**您的**程式碼，而不是範本：

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` 以使用者選擇的名稱，提供區塊一個變數：

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

範本中的名稱與使用處的名稱絕不會衝突，即使兩者相同。

<!-- en: c685e07f86 -->
## 錯誤

錯誤的用法會在展開之前，於您書寫的位置報錯：

| 寫法 | 錯誤 |
|---|---|
| `"3"s` | E0123：預期為 Expr[Int]，但這是 Literal[String] |
| `retry!(3 time) { }` | E0123：預期為 "times"，但這是 `time` |
| 沒有匯入就寫 `println(1s)` | E0124，並附上應加入的那一行 |

定義可以加上自己的訊息。同名的定義會由上而下依序嘗試：

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` 現在會顯示「Write a unit: 3s or 500ms.」（E0127）。

<!-- en: a3422decaa -->
## 查看所寫的內容

範本可以依引數的語法型別做選擇。這個選擇在編譯時進行：

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- case 可以寫 `Literal[T]`、`Name` 或語法：`case t: seconds =>`。
- `if` 守衛會比較字面值。它不能呼叫您的函式。
- 必須有 `case _`。內容為 `error("...")` 的分支會拒絕該用法（E0127）。

`x.text` 是引數的原始碼文字：

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` 失敗時會顯示「failed: xs.size == 3」。

<!-- en: a477da1841 -->
## 匯入

- `import syntax { timing.seconds }` 匯入一個語法，`timing.*` 則匯入全部。
- 這一行寫在 `import { ... }` 之後。
- 模組 `a.b` 會先在您編譯的檔案中尋找，接著在匯入檔案旁的 `a/b.on` 或 `b.on` 中尋找，最後在 classpath 上尋找。
- 編譯後的模組帶有自己的語法，因此 jar 或專案相依項目的用法也相同。
- 語法不能在定義它的檔案中使用。
- 當兩個模組提供相同的形式時，使用它就是錯誤（E0125）。以名稱匯入優先於 `.*`。

<!-- en: f8edea6e06 -->
## 定義的規則

即使沒有人使用，編譯器也會檢查定義（E0126，或一般的型別錯誤）。

- 結束運算式的字詞是單一識別字。它不能是數字後綴：`3d` 是 Double。
- 兩個變數之間要有字詞或逗號。
- 範本不能使用 `return`、`this`、`super` 或迴圈標籤。
- 範本只能提到它的區塊一次。若要再次執行，請把它放進迴圈。
- 範本只使用公開成員，也不使用 `internal` 類別：因為它會在其他模組中執行。
- 範本不能讀取所在檔案的頂層 `val` 或 `var`。函式則沒有問題。
- `Name` 與 `Type` 只能出現在 `name!( ... )` 中。

<!-- en: fd6bff8b87 -->
## 在編輯器中

語言伺服器會在滑鼠停留時顯示模式，從使用處跳到定義，並補全已匯入的形式及其字詞。語法本身無法在編輯器中重新命名。
