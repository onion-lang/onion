<!-- en: f9e52d688d -->
# tool

`tool` 是带有受检查的能力边界的函数。一个声明就能得到命令行程序、`--help`、机器可读的契约，以及 `--plan` 试运行。编译器还会证明函数体不会超出声明（超出时在相应的调用处报告 `E0077`，声明过多则报告 `E0078`）。

代理依次使用的三条命令：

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

必需的参数成为位置参数，带默认值的参数成为 `--name` 标志，默认值为 `Boolean` 的参数成为开关。没有给出标志时，会在语言中对原来的默认表达式求值。

完整的演示是仓库中的 `run/ToolDemo.on`。它是一个汇总日志的工具，用 `shape` 边界处理杂乱的输入，用能力边界管理效果。指南中的这一章会逐一讲解：[tool 与能力](../guide/tools.md)。
