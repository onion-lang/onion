<!-- en: f9e52d688d -->
# Tools

Ein `tool` ist eine Funktion mit einer geprüften Grenze für Berechtigungen. Eine einzige Deklaration ergibt ein Kommandozeilenprogramm, `--help`, einen maschinenlesbaren Vertrag und einen Probelauf mit `--plan`. Außerdem beweist der Compiler, dass der Rumpf die Deklaration nicht überschreiten kann (`E0077` am betreffenden Aufruf, wenn er es versucht; `E0078`, wenn zu viel deklariert ist).

Die Folge von drei Befehlen, die ein Agent abarbeitet:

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

Pflichtparameter werden zu Positionsargumenten, Parameter mit Vorgabewert zu `--name`-Optionen, und ein `Boolean`-Vorgabewert wird zu einem Schalter. Fehlt eine Option, wird ihr Vorgabewert als der ursprüngliche Ausdruck in der Sprache ausgewertet.

Die vollständige Vorführung ist `run/ToolDemo.on` im Repository: ein Werkzeug, das Logs zusammenfasst und eine `shape`-Grenze für unordentliche Eingaben mit einer Berechtigungsgrenze für Effekte verbindet. Das Kapitel im Leitfaden erklärt jeden Teil: [Tools und Berechtigungen](../guide/tools.md).
