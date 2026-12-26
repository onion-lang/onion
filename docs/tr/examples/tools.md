<!-- en: f9e52d688d -->
# Tool'lar

`tool`, denetlenen bir yetenek sınırı olan bir fonksiyondur. Tek bir bildirim; CLI, `--help`, makinece okunabilir bir sözleşme ve `--plan` ile deneme çalıştırması verir. Derleyici, gövdenin bildirimi aşamayacağını kanıtlar (aşmaya kalkarsa çağrının yerinde `E0077`; fazlasını bildirirse `E0078`).

Bir ajanın izlediği üç komutluk sıra:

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

Zorunlu parametreler konumsal olur; varsayılanı olan parametreler `--name` bayrağı olur; `Boolean` varsayılan bir anahtara dönüşür. Verilmeyen bayrağın varsayılanı, dilde özgün ifade olarak değerlendirilir.

Gösterimin tamamı depodaki `run/ToolDemo.on`'dur: dağınık girdi için bir `shape` sınırını, etkiler için bir yetenek sınırıyla birleştiren bir günlük özetleme tool'u. Kılavuzun bölümü her parçayı anlatır: [Tool'lar ve Yetenekler](../guide/tools.md).
