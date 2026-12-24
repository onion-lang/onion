<!-- en: 58be0c6754 -->
# 風格指南

如何寫出別人一看就懂的 Onion。間距由 `onion fmt` 處理，其餘的都在這裡。

<!-- en: da5e860cd5 -->
## 名稱

| 對象 | 寫法 | 範例 |
|---|---|---|
| 類別、記錄、介面、enum、trait | `UpperCamelCase`，名詞 | `OrderStore` |
| 函式、方法、變數、參數 | `lowerCamelCase` | `findOrder`, `lineCount` |
| 常數（`static val`）、enum 常數 | `UPPER_CASE` | `MAX_RETRIES` |
| 型別參數 | 一個大寫字母 | `T`, `K`, `V` |
| 模組 | 小寫，以點分隔 | `shop.orders` |
| 檔案 | 小寫；以內容命名，不必一個類別一個檔案 | `orders.on` |
| 測試檔案 | 相同名稱加上 `_test` | `orders_test.on` |

- 回答是或否的函式，讀起來像個問句：`isEmpty`、`hasNext`。
- 在模式中，小寫字母開頭會建立新名稱，大寫字母開頭則是比較。因此請遵守這些規則，否則 `case limit =>` 的作用會和看起來的不同。

<!-- en: 26de7d6002 -->
## 版面

- 縮排 2 個空格。每行不超過 120 個字元。
- 省略分號。
- `public:`、`private:` 與類別對齊。第一個區段之前的成員是私有的。
- `=` 之後只寫一個簡短的運算式。更長的內容請用大括號。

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
## 選擇簡單的形式

| 情況 | 寫法 |
|---|---|
| 不會改變的值 | `val`。只有需要重新賦值時才用 `var` |
| 從右側就能清楚看出型別 | `val name = "ann"`，不寫型別 |
| 公開函式 | 一律寫出參數與回傳型別 |
| 資料 | `record`，而不是帶有欄位的類別 |
| 數種之一 | `sealed interface` 或帶有 `case` 的 `enum`，搭配 `match` |
| 將一個清單轉換為另一個 | `map`, `filter`, `fold` |
| 對每個元素做某件事 | `foreach` |
| 不需要狀態的輔助功能 | 頂層函式，而不是只有 `static` 方法的類別 |
| 含有值的文字 | `"#{name}: #{count}"`，而不是 `+` |

<!-- en: 7fff87fb20 -->
## 缺少的值與錯誤

| 情況 | 寫法 |
|---|---|
| 值可能不存在，而呼叫者知道原因 | 回傳 `T?` |
| 呼叫者必須知道哪裡出錯 | 回傳 `Result[T, E]` |
| 從外部讀取東西 | shape，它會回傳包含所有原因的 `Outcome` |
| 程式本身有錯，或無法繼續 | `throw` |

- 只有在您能說明值為何存在時才用 `!!`。大多數情況下，`?:`、`?.` 或 `if x != null` 更好。
- 只捕捉您能處理的例外。`catch e: Exception` 屬於程式的邊緣，並在那裡記錄。
- 絕不要留下空的 `catch`。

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
## 專案

- 當專案有好幾個檔案時，**每個檔案都以 `module` 開頭**。這樣兩個檔案中的同名類別就不會衝突。
- **依主題劃分：**`shop.orders`、`shop.billing`。不要依種類劃分，例如 `models` 與 `utils`。
- **把類別需要的東西傳入**建構子：資料庫、時鐘。這樣測試就能[替換它](testing.md#replace-what-a-test-cannot-use)。
- **讓 `src/main.on` 保持簡短。**它讀取設定、組合各個部分並啟動。
- **`internal`** 讓其他模組看不到某個成員或類別。

<!-- en: 06d4d2e255 -->
## 註解

- 說明為什麼，而不是做什麼。做什麼由程式碼說明。
- 公開類別或函式前的 `/** ... */` 是它的文件，`onion doc` 與編輯器會顯示。第一句應該能獨立成義。

<!-- en: 9a5adedeaa -->
## 讓工具檢查

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

請修正警告，而不是隱藏它。若警告有誤，請用 `--Wno` 與其代碼只關閉那一種。

<!-- en: 7cbbafe8aa -->
## 下一步

- [測試](testing.md)
- [Null 安全](null-safety.md)
- [類別與物件](classes-and-objects.md)
