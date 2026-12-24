<!-- en: f9e52d688d -->
# Tools

Un `tool` es una función con un límite de capacidades comprobado. Una sola declaración da un programa de línea de comandos, `--help`, un contrato legible por máquinas y un simulacro con `--plan`. Además, el compilador demuestra que el cuerpo no puede exceder la declaración (`E0077` en la llamada infractora si lo intenta; `E0078` si declara de más).

La secuencia de tres comandos que sigue un agente:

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

Los parámetros obligatorios pasan a ser posicionales; los que tienen valor por defecto, opciones `--name`; un valor por defecto `Boolean` se convierte en un interruptor. Si falta una opción, su valor por defecto se evalúa como la expresión original, en el lenguaje.

La demostración completa es `run/ToolDemo.on`, en el repositorio: una herramienta que resume logs y combina un límite `shape` para la entrada desordenada con un límite de capacidades para los efectos. El capítulo de la guía explica cada pieza: [Tools y capacidades](../guide/tools.md).
