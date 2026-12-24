<!-- en: f9e52d688d -->
# Tools

Um `tool` é uma função com um limite de capacidades verificado. Uma só declaração gera um programa de linha de comando, `--help`, um contrato legível por máquina e uma simulação com `--plan`. Além disso, o compilador prova que o corpo não pode ultrapassar a declaração (`E0077` na chamada infratora, se tentar; `E0078`, se declarar demais).

A sequência de três comandos que um agente segue:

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

Parâmetros obrigatórios viram posicionais; os que têm valor padrão viram opções `--name`; um valor padrão `Boolean` vira uma chave liga/desliga. Quando uma opção falta, seu valor padrão é avaliado como a expressão original, na linguagem.

A demonstração completa é `run/ToolDemo.on`, no repositório: uma ferramenta que resume logs e combina um limite `shape` para a entrada bagunçada com um limite de capacidades para os efeitos. O capítulo do guia explica cada parte: [Tools e capacidades](../guide/tools.md).
