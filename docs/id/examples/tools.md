<!-- en: f9e52d688d -->
# Tool

`tool` adalah fungsi dengan batas kapabilitas yang diperiksa. Satu deklarasi menghasilkan CLI, `--help`, kontrak yang dapat dibaca mesin, dan uji jalan `--plan`. Kompilator membuktikan bahwa isinya tidak dapat melampaui deklarasi (`E0077` di tempat pemanggilan jika mencobanya; `E0078` jika deklarasinya berlebihan).

Urutan tiga perintah yang diikuti sebuah agen:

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

Parameter wajib menjadi argumen posisional; parameter dengan nilai bawaan menjadi flag `--name`; nilai bawaan `Boolean` menjadi sakelar. Nilai bawaan flag yang tidak diberikan dievaluasi sebagai ekspresi aslinya, di dalam bahasa.

Demo selengkapnya adalah `run/ToolDemo.on` di repositori: tool peringkas log yang menggabungkan batas `shape` untuk masukan yang berantakan dengan batas kapabilitas untuk efeknya. Bab panduannya menjelaskan setiap bagian: [Tool dan Kapabilitas](../guide/tools.md).
