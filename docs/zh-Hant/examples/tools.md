<!-- en: f9e52d688d -->
# 工具

`tool` 是具有受檢查能力邊界的函式。一個宣告就能產生 CLI、`--help`、機器可讀的契約，以及 `--plan` 試執行。編譯器會證明主體不可能超出宣告（若嘗試超出，會在該呼叫處得到 `E0077`；若宣告過多，則是 `E0078`）。

代理程式依循的三個命令：

```bash
$ onion Snapshot.on --contract
[{"tool":"snapshot","params":[{"name":"src","type":"String","role":"positional"},
  {"name":"dst","type":"String","role":"positional"},
  {"name":"tag","type":"String","role":"flag","default":"latest"}],
  "returns":"Int","capabilities":["read(src)","write(dst)","console"]}]

$ onion Snapshot.on notes.txt backup.txt --plan
plan: `snapshot` would
  read    src = notes.txt
  write   dst = backup.txt
  console
(nothing was executed)

$ onion Snapshot.on notes.txt backup.txt --tag nightly
snapshot [nightly]: 1 file copied
```

**Snapshot.on**

```onion
tool snapshot(src: String, dst: String, tag: String = "latest"): Int
  requires { read(src), write(dst), console }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  IO::println("snapshot [" + tag + "]: 1 file copied")
  return 0
}
```

必要參數成為位置參數；有預設值的參數成為 `--name` 旗標；預設值為 `Boolean` 的成為開關。未給旗標時，其預設值會以原本的運算式在語言中求值。

完整的示範是儲存庫中的 `run/ToolDemo.on`：這個日誌摘要工具以 `shape` 邊界處理雜亂的輸入，以能力邊界處理效果。指南的章節會逐一說明各個部分：[工具與能力](../guide/tools.md)。
