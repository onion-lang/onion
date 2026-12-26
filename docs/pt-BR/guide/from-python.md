<!-- en: 74473a0611 -->
# Onion para quem programa em Python

Um script continua sendo um arquivo e um comando. A diferença é que o Onion verifica os tipos antes de a primeira linha rodar, e que ele inicia na JVM.

<!-- en: a9be7a5e78 -->
## O mesmo programa

```onion
def count(words: List[String]): Map[String, Int] {
  val result: Map[String, Int] = [:]
  foreach w in words {
    result[w] = result.getOrDefault(w, 0) + 1
  }
  return result
}

val text = "the cat and the dog and the bird"
val counts = count(text.split(" ").toList)
foreach (word, n) in counts {
  if n > 1 { println("#{word}: #{n}") }
}
```
```text
the: 3
and: 2
```

Salve como `count.on` e execute com `onion count.on`.

<!-- en: c473e3f83e -->
## Escrita

| Python | Onion |
|---|---|
| `x = 1` | `val x = 1`, ou `var x = 1` se mudar |
| `def add(a, b): return a + b` | `def add(a: Int, b: Int): Int = a + b` |
| indentação | `{ ... }`; a indentação fica a seu critério |
| `if a: ... elif b: ... else: ...` | `if a { ... } else if b { ... } else { ... }` |
| `for x in xs:` | `foreach x in xs { ... }` |
| `for i, x in enumerate(xs):` | `foreach (i, x) in xs.withIndex() { ... }` |
| `for i in range(10):` | `foreach i in 0..<10 { ... }` |
| `for k, v in d.items():` | `foreach (k, v) in d { ... }` |
| `None`, `x is None` | `null`, `x == null` |
| `x or default` para um valor ausente | `x ?: default` |
| `a if c else b` | `if c { a } else { b }` |
| `and`, `or`, `not` | `&&`, `\|\|`, `!` |
| `f"{name}: {n}"` | `"#{name}: #{n}"` |
| `[1, 2]`, `{"a": 1}`, `{}` | `[1, 2]`, `["a": 1]`, `[:]` |
| `x in xs`, `x not in xs` | `x in xs`, `x !in xs` |
| `(f(x) for x in xs)`, `itertools.count(1)` | `xs.lazy.map { x -> f(x) }`, `Lazy::iterate(1) { n -> n + 1 }` |
| `[x * 2 for x in xs if x > 1]` | `xs.filter { x -> x > 1 }.map { x -> x * 2 }` |
| `lambda x: x * 2` | `x -> x * 2` |
| `s[1:4]`, `len(s)` | `s[1..<4]`, `s.length` |
| `len(xs)`, `xs.append(1)` | `xs.size`, `xs << 1` |
| `@dataclass class P: x: int` | `record P(x: Int)` |
| `self.x` | `this.x`, ou só `x` |
| `match v: case 1: ...` | `v match { case 1 => ... case _ => ... }` |
| `raise ValueError("no")` | `throw new IllegalArgumentException("no")` |
| `try: ... except IOError as e:` | `try { ... } catch e: IOException { ... }` |
| `with open(p) as f:` | `try (val f = ...) { ... }` |
| `# comment` | `// comment` |

<!-- en: 484d6a1dab -->
## Tarefas do dia a dia

| Python | Onion |
|---|---|
| `Path(p).read_text()` | `file(p).text()` |
| `for line in open(p):` | `Files::eachLine(p) { line -> ... }` |
| `csv.DictReader(open(p))` | `file(p).csvRows()` |
| `json.loads(s)` | `Json::parse(s)`, ou um registro com `shape doc = json` |
| `requests.get(url).text` | `Http::get(url)` |
| `subprocess.run([...])` | `Proc::run("git", "status")` |
| `re.fullmatch(r"(\d+)-(\d+)", s)` | `s match { case re"(\d+)-(\d+)" (a, b) => ... case _ => ... }` |
| `os.environ.get("PORT", "80")` | `Config::getEnv("PORT", "80")` |
| `logging.info(...)` | `Log::info(...)` |
| `argparse` | os parâmetros de `main`, abaixo |
| `if __name__ == "__main__":` | não é necessário |

```onion
def main(path: String, limit: Int = 10, quiet: Boolean = false): void {
  val lines = file(path).lines()
  if !quiet { println("#{lines.size} lines") }
  foreach line in lines.take(limit) { println(line) }
}
```

```console
$ onion head.on notes.txt --limit 1
2 lines
first line
```

As opções, a conversão para `Int` e `--help` vêm dos parâmetros.

<!-- en: 2de4f2508c -->
## O que vai surpreender você

**Números inteiros têm tamanho.** Um `Int` tem 32 bits e um `Long`, 64. Quando estouram, dão a volta. `BigInteger` cresce, como em Python. `7 / 2` é `3`.

```onion
import { java.math.BigInteger }

println(7 / 2)
println(7 / 2.0)
println(2147483647 + 1)
println(BigInteger::valueOf(2L).pow(100))
```
```text
3
3.5
-2147483648
1267650600228229401496703205376
```

**Um erro de tipo para o programa antes de ele começar**, mesmo em uma linha que raramente rodaria:

```onion
def half(n: Int): Int = n / 2
half("ten")
```

**`null` precisa ser permitido.** Um valor que pode faltar tem um tipo com `?`. Você decide o que acontece nesse caso, ou o programa não compila:

```onion
def find(id: Int): String? = if id == 1 { "ann" } else { null }

println(find(2) ?: "nobody")
val name = find(1)
if name != null { println(name.toUpperCase()) }
```
```text
nobody
ANN
```

**Uma condição é um `Boolean`.** Escreva `if xs.isEmpty()`, não `if xs`.

**As threads rodam em paralelo.** Não há trava global, então dados compartilhados pedem cuidado. Veja o módulo `Concurrent` na [biblioteca padrão](../reference/stdlib.md).

<!-- en: d0c2a63dd7 -->
## Suas ferramentas

| Você usa | Aqui |
|---|---|
| `python` sem arquivo | `onion repl` |
| `pip install x`, `requirements.txt` | `onion add group:name`, `onion.toml` e `onion.lock` |
| Um comentário para `uv run` ou `pipx` | `//> using dep "group:name:version"` no início de um script |
| `venv` | Não é necessário. Cada projeto nomeia suas próprias bibliotecas |
| PyPI | [Maven Central](https://central.sonatype.com), e `onion search` para bibliotecas Onion |
| `pytest` | `onion test`. Veja [Testes](testing.md) |
| `black` | `onion fmt`, que muda só os espaços |
| `pdb` | Um depurador da JVM. Veja [Depuração](debugging.md) |

<!-- en: 9d2d182c91 -->
## Próximos passos

- [Início rápido](../getting-started/quick-start.md)
- [Scripts](scripting.md)
- [Shapes](shapes.md) - Ler JSON e logs como registros, com todos os erros
