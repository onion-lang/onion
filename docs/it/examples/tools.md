<!-- en: f9e52d688d -->
# Tool

Un `tool` è una funzione con un confine di capacità verificato. Una sola dichiarazione fornisce una CLI, `--help`, un contratto leggibile dalle macchine e una prova a vuoto con `--plan`. Il compilatore dimostra che il corpo non può superare la dichiarazione (`E0077` nel punto della chiamata se ci prova; `E0078` se dichiara troppo).

La sequenza di tre comandi che un agente segue:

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

I parametri obbligatori diventano posizionali; quelli con valore predefinito diventano flag `--name`; un valore predefinito `Boolean` diventa un interruttore. Il valore predefinito di un flag assente viene valutato come espressione originale, nel linguaggio.

La dimostrazione completa è `run/ToolDemo.on` nel repository: uno strumento che riassume log e combina un confine `shape` per l'input disordinato con un confine di capacità per gli effetti. Il capitolo della guida ne spiega ogni parte: [Tool e capacità](../guide/tools.md).
