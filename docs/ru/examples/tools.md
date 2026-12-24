<!-- en: f9e52d688d -->
# Инструменты (tool)

`tool` - это функция с проверяемой границей прав. Одно объявление даёт программу командной строки, `--help`, машиночитаемый контракт и пробный запуск `--plan`. Кроме того, компилятор доказывает, что тело не может выйти за пределы объявления (`E0077` в месте вызова, если оно пытается; `E0078`, если объявлено лишнее).

Три команды, которые агент выполняет по очереди:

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

Обязательные параметры становятся позиционными, параметры со значением по умолчанию - флагами `--name`, а значение по умолчанию типа `Boolean` становится переключателем. Если флаг не указан, его значение по умолчанию вычисляется в языке как исходное выражение.

Полная демонстрация - `run/ToolDemo.on` в репозитории: инструмент для сводки по журналу, который сочетает границу `shape` для неаккуратного ввода с границей прав для эффектов. Глава руководства разбирает каждую часть: [Инструменты (tool) и права](../guide/tools.md).
