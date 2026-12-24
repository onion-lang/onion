<!-- en: 58be0c6754 -->
# Guia de estilo

Como escrever Onion que outras pessoas leiam de primeira. `onion fmt` cuida dos espaços. O resto está aqui.

<!-- en: da5e860cd5 -->
## Nomes

| O quê | Como | Exemplo |
|---|---|---|
| Classe, registro, interface, enum, trait | `UpperCamelCase`, um substantivo | `OrderStore` |
| Função, método, variável, parâmetro | `lowerCamelCase` | `findOrder`, `lineCount` |
| Constante (`static val`), constante de enum | `UPPER_CASE` | `MAX_RETRIES` |
| Parâmetro de tipo | uma letra maiúscula | `T`, `K`, `V` |
| Módulo | minúsculas, com pontos | `shop.orders` |
| Arquivo | minúsculas; conforme o que contém, não um arquivo por classe | `orders.on` |
| Arquivo de teste | o mesmo nome com `_test` | `orders_test.on` |

- Uma função que responde sim ou não se lê como uma pergunta: `isEmpty`, `hasNext`.
- Em um padrão, uma minúscula inicial cria um nome novo e uma maiúscula compara. Siga estas regras, ou `case limit =>` não fará o que parece.

<!-- en: 26de7d6002 -->
## Formatação

- Recue com 2 espaços. Mantenha as linhas em até 120 caracteres.
- Omita os pontos e vírgulas.
- Ponha `public:` e `private:` no nível da classe. Os membros antes do primeiro são privados.
- Escreva uma única expressão curta depois de `=`. Use chaves para algo mais longo.

```onion
module shop.orders

record Line(product: String, price: Int, count: Int) {
public:
  def total(): Int = price * count
}

/** The orders of one day. */
class Orders {
  val lines: List[Line] = []

public:
  def add(line: Line): void { lines << line }

  /** The sum over all lines, before tax. */
  def total(): Int = lines.map { l -> l.total() }.fold(0) { sum, n -> sum + n }

  def largest(): Line? {
    var best: Line? = null
    foreach line in lines {
      if best == null || line.total() > best.total() { best = line }
    }
    return best
  }
}
```

<!-- en: 5150545d85 -->
## Escolher a forma simples

| Situação | Escreva |
|---|---|
| Um valor que não muda | `val`. Use `var` só quando atribuir de novo |
| O tipo fica claro pelo lado direito | `val name = "ann"`, sem o tipo |
| Uma função pública | Os tipos dos parâmetros e do retorno, sempre |
| Dados | Um `record`, não uma classe com campos |
| Uma entre várias espécies | Uma `sealed interface` ou um `enum` com `case`, e `match` |
| Transformar uma lista em outra | `map`, `filter`, `fold` |
| Fazer algo com cada elemento | `foreach` |
| Uma função auxiliar que não precisa de estado | Uma função de nível superior, não uma classe de métodos `static` |
| Texto com valores dentro | `"#{name}: #{count}"`, não `+` |

<!-- en: 7fff87fb20 -->
## Valores ausentes e erros

| Situação | Escreva |
|---|---|
| Um valor pode faltar, e quem chama sabe por quê | Devolva `T?` |
| Quem chama precisa saber o que deu errado | Devolva `Result[T, E]` |
| Ler algo de fora | Um shape, que devolve um `Outcome` com todos os motivos |
| O próprio programa está errado, ou não pode continuar | `throw` |

- Use `!!` só onde você consegue dizer por que o valor está lá. Quase sempre `?:`, `?.` ou `if x != null` é melhor.
- Capture a exceção que você consegue tratar. Um `catch e: Exception` pertence à borda do programa, onde é registrado no log.
- Nunca deixe um `catch` vazio.

```onion
def parsePort(text: String): Result[Int, String] {
  val port = text.toIntOrNull()
  if port == null { return Result::err("not a number: " + text) }
  if port < 1 || port > 65535 { return Result::err("out of range: " + port) }
  return Result::ok(port)
}

foreach text in ["8080", "http", "99999"] {
  parsePort(text) match {
    case Result.Ok(port) => println("port " + port)
    case Result.Err(why) => println(why)
  }
}
```
```text
port 8080
not a number: http
out of range: 99999
```

<!-- en: 75962cf3a8 -->
## Projetos

- **Comece cada arquivo com um `module`** assim que o projeto tiver mais do que alguns. Assim, dois arquivos com uma classe de mesmo nome não entram em conflito.
- **Divida por assunto:** `shop.orders`, `shop.billing`. Não por espécie, como `models` e `utils`.
- **Passe o que uma classe precisa** ao construtor dela: o banco de dados, o relógio. Assim, os testes podem [substituí-lo](testing.md#replace-what-a-test-cannot-use).
- **Mantenha `src/main.on` curto.** Ele lê as configurações, junta as partes e as inicia.
- **`internal`** esconde um membro ou uma classe dos outros módulos.

<!-- en: 06d4d2e255 -->
## Comentários

- Diga por quê, não o quê. O quê é dito pelo código.
- `/** ... */` antes de uma classe ou função pública é a documentação dela. `onion doc` e o editor a mostram. A primeira frase deve fazer sentido sozinha.

<!-- en: 9a5adedeaa -->
## Deixe as ferramentas verificarem

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Corrija um aviso em vez de escondê-lo. Onde ele estiver errado, desative só aquele tipo com `--Wno` e o código dele.

<!-- en: 7cbbafe8aa -->
## Próximos passos

- [Testes](testing.md)
- [Segurança contra null](null-safety.md)
- [Classes e objetos](classes-and-objects.md)
