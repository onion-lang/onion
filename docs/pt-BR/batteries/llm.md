<!-- en: 8520e57242 -->
# Bateria LLM (`onion-llm`)

`onion-llm` é a primeira *bateria* do Onion: uma biblioteca opcional, publicada como um artefato Maven próprio, ao lado do `onion.jar` e não dentro dele. Ela chama o Claude pela Messages API da Anthropic e lê a resposta como um registro com tipos, com o mesmo `Shape` que já lê seus arquivos JSON:

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
import { onion.llm.Llm; onion.llm.LlmError }

record Action(owner: String, task: String) { shape doc = json }
record Summary(title: String, actions: List[Action], risk: Int?) { shape doc = json }

val claude = Llm::claude().effort("low").system("You summarize meetings.")
val r: Result[Summary, LlmError] = claude.ask(Summary::doc(), "Summarize: " + notes)
r match {
  case ok: Result.Ok => println(ok.value().title())
  case err: Result.Err =>
    err.error() match {
      case e: LlmError.Refusal => println("declined: " + e.category())
      case e: LlmError.Invalid => foreach d: Defect in e.defects() { println(d.describe()) }
      case e: LlmError.Truncated => println("output cut at max_tokens")
      case e: LlmError.Api => println("api " + e.status() + ": " + e.message())
      case e: LlmError.Transport => println("network: " + e.message())
    }
}

val t: Result[String, LlmError] = claude.text("Say hi in Japanese")
```

O registro é a única descrição da resposta. `Summary::doc().jsonSchema()` é enviado como formato da saída estruturada, então o modelo fica restrito a essa forma. `Summary::doc().parse(...)` lê a resposta, então o que ainda não se encaixar volta como defeitos com caminhos como `actions[1].owner`, e não como uma exceção.

<!-- en: 7f2ba5e6dd -->
## Instalação

As versões são publicadas no Maven Central como `org.onion-lang:onion-llm`, com o mesmo número de versão do próprio Onion. Um script precisa apenas da linha `//> using dep` (veja o [executor de scripts](../tools/script-runner.md)):

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Um projeto a lista no `onion.toml`:

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Coordenadas | `org.onion-lang:onion-llm:<version>` |
| Pacote | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Depende de | `com.anthropic:anthropic-java` 2.68.0 (o SDK oficial para Java) |
| Runtime do Onion | `org.onion-lang:onion`, `provided`: os scripts já rodam com o `onion.jar`, então a bateria não traz uma segunda cópia |

O runtime do Onion é `provided` de propósito. `//> using dep` e `[dependencies]` colocam todas as dependências transitivas no classpath, então uma dependência normal carregaria um segundo compilador (com seu ASM, JLine e LSP4J), talvez em outra versão, ao lado do que executa o script. Um programa em Java ou Kotlin que usa a bateria diretamente declara ele mesmo `org.onion-lang:onion`, na mesma versão.

<!-- en: 7ed3376294 -->
### Uma versão ainda não publicada

Para testar uma bateria que ainda não foi publicada, gere um repositório Maven a partir de uma cópia do código do Onion:

```bash
./build.on maven --version 0.135.0-local
```

Isso também executa os testes da bateria. O repositório fica em `target/standalone/maven`, dentro dessa cópia, e contém apenas a versão que você indicar.

Depois indique esse repositório ao lado da dependência, como uma URL `file:` absoluta. Use `//> using repository` em um script ou `[[repositories]]` no `onion.toml`:

```onion
//> using dep "org.onion-lang:onion-llm:0.135.0-local"
//> using repository "file:///home/you/onion/target/standalone/maven"
```

```toml
[dependencies]
"org.onion-lang:onion-llm" = "0.135.0-local"

[[repositories]]
url = "file:///home/you/onion/target/standalone/maven"
```

No Windows, a URL tem esta forma: `file:///C:/Users/you/onion/target/standalone/maven`.

O `onion.jar` em si não muda: a bateria e o SDK só entram no classpath dos scripts e projetos que os pedem.

<!-- en: 3ce6432584 -->
## A API

`Llm::claude()` devolve um `Claude`: uma descrição imutável de um cliente. Cada passo do construtor devolve um novo `Claude` e deixa o original como estava, então você pode compartilhar um cliente base e especializá-lo. Construir não tem efeitos; só `ask` e `text` chamam a API.

| Método | Significado |
|---|---|
| `Llm::claude()` | Os valores padrão abaixo |
| `Llm::claude(model)` | Os valores padrão com outro modelo |
| `.model(id)` | O identificador do modelo, por exemplo `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, o limite da saída |
| `.system(text)` | O prompt de sistema (`null` o remove) |
| `.fallbacks(on)` | A alternativa para recusas no servidor, ativada por padrão |
| `.baseUrl(url)` | Envia as requisições para outro lugar: um gateway, um proxy, um servidor local simulado nos testes |
| `.apiKey(key)` | Usa esta chave em vez de obter uma do ambiente |
| `.ask(shape, prompt)` | `Result[T, LlmError]`: uma resposta lida por um shape `json` |
| `.text(prompt)` | `Result[String, LlmError]`: uma resposta em texto livre |

Um passo do construtor que recebe um valor inválido (`effort("extreme")`, `maxTokens(0)`, um `baseUrl` relativo) lança `IllegalArgumentException` no ponto em que foi escrito. O mesmo faz `ask` com um shape sem JSON Schema: só um shape `shape name = json` tem um (`Shape.hasJsonSchema()`), e passar um shape de expressão regular ou de config é um erro de programação, não algo a descobrir em uma resposta. O construtor de `Http::request` segue as mesmas regras.

<!-- en: bd992bc019 -->
### Valores padrão

| Configuração | Padrão | Altere com |
|---|---|---|
| Modelo | `claude-opus-5-5` | `.model(...)` |
| Esforço (effort) | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Alternativa para recusas | **ativada**: `fallbacks: "default"` com o cabeçalho beta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Credenciais | `ANTHROPIC_API_KEY` ou um perfil de `ant auth login` | `.apiKey(...)` |
| Novas tentativas | as do SDK: 2 novas tentativas com esperas crescentes para 429, 5xx e falhas de conexão | — |

A alternativa para recusas vem ativada. Quando um classificador de segurança recusa uma requisição, a API a executa de novo no servidor, com o modelo alternativo que a Anthropic recomenda para aquela categoria, em vez de devolver a recusa a você. Você só vê `LlmError.Refusal` quando todos os modelos da cadeia recusaram. `.fallbacks(false)` não envia nem o campo `fallbacks` nem o cabeçalho beta, então uma requisição recusada volta diretamente como recusa.

A bateria nunca envia um parâmetro `thinking`. O Claude Opus 5.5 sempre raciocina, e responde com 400 tanto a `thinking: {type: "disabled"}` quanto a um orçamento de tokens. O controle é o esforço: menos esforço significa menos raciocínio. As requisições não usam streaming.

As credenciais são obtidas como em `fromEnv()` do SDK: `ANTHROPIC_API_KEY` (ou `ANTHROPIC_AUTH_TOKEN`) e, na falta delas, um perfil de `ant auth login`. `ANTHROPIC_BASE_URL` é respeitada, e `.baseUrl(...)` tem prioridade sobre ela. Sem nenhuma credencial, a requisição é enviada mesmo assim, sem autenticação, e volta como `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Como uma resposta é lida

Cada chamada verifica a resposta em uma ordem fixa:

1. `stop_reason: "refusal"` vira `LlmError.Refusal`, com a categoria e a explicação de `stop_details` quando a API as fornece. Uma recusa é um HTTP 200, então é verificada antes de qualquer leitura do conteúdo.
2. `stop_reason: "max_tokens"` (ou `"model_context_window_exceeded"`) vira `LlmError.Truncated`, que guarda o texto parcial.
3. Nos demais casos, a resposta é o texto dos blocos de texto; os blocos de raciocínio são ignorados. `text` o devolve. `ask` o lê com `shape.parse`, e um `Outcome.Bad` vira `LlmError.Invalid` com todos os defeitos e o texto bruto.

<!-- en: 411b743897 -->
## Erros

`LlmError` é uma interface selada com cinco registros aninhados. Um padrão nomeia um tipo aninhado com um ponto, e um `match` sobre um tipo selado é verificado para que nenhum caso falte. Por isso o `match` no início desta página não precisa de `case _`, e esquecer um caso é um erro de compilação (E0042).

| Caso | Componentes | Quando |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Não houve resposta HTTP: a conexão falhou ou caiu, a resposta não pôde ser lida ou uma fonte de credenciais configurada não pôde ser resolvida |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | A API respondeu com um status de erro. `errorType()` é o tipo de erro da API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` é true para 429 e 5xx; o SDK já tentou de novo nesses casos |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Os dois componentes podem ser null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | A saída atingiu `max_tokens`: aumente `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | A resposta não pode ser lida pelo shape |

Cada caso também tem `describe()`, que o resume em uma linha.

O tipo do erro da API é `errorType()`, não `type()`: `type` é uma palavra reservada em Onion, então `e.type()` não seria aceito pelo analisador sintático.

Erros são valores: `ask` e `text` os devolvem em um `Err` e nunca os lançam. As exceções são os erros de programação acima (`IllegalArgumentException`) e uma thread interrompida.

<!-- en: 90ba1f8fa3 -->
## Efeitos e `--plan`

O jar da bateria traz uma tabela de efeitos em `META-INF/onion/effect-table.txt`:

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Construir um cliente é `pure`. `ask` e `text` são `net` (para `api.anthropic.com`) e `env` (leem `ANTHROPIC_API_KEY`). Os valores de erro são `pure`.

O compilador lê esta tabela do jar que está no classpath (veja a [referência de efeitos](../reference/effects.md)). Por isso um `tool` que chama o Claude declara os efeitos reais, e omitir `net` ou `env` é um erro (E0077):

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` mostra o que o tool tocaria, sem chamar a API:

```
$ onion summarize.on --plan notes.txt summary.txt
plan: `summarize` would
  read    derived from notes = notes.txt
  write   derived from out = summary.txt
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
```

<!-- en: 43b81c73e9 -->
## Testar sem uma chave de API

Aponte o cliente para um servidor local que responda como a Messages API. `baseUrl` e `apiKey` existem para isso. Um teste que nunca deve chegar à rede pode iniciar um `onion.Server`, servir uma resposta pronta e pará-lo depois:

```onion
import { onion.llm.Llm; onion.llm.Claude; onion.llm.LlmError }

def summarizeAgainst(fixture: String): Result[Summary, LlmError] {
  val body = Files::readText("tests/fixtures/" + fixture)
  val server = Server::start("127.0.0.1", 0).handleAll { req ->
    Server::status(200, body).withHeader("Content-Type", "application/json")
  }
  try {
    val claude: Claude = Llm::claude().baseUrl("http://127.0.0.1:" + server.port()).apiKey("test-key")
    return claude.ask(Summary::doc(), "notes")
  } finally {
    server.stop()
  }
}
```

Uma resposta pronta tem a forma da Messages API: `content` com um bloco de raciocínio seguido de um bloco de texto, e um `stop_reason`. Para uma recusa, `content` fica vazio, `stop_reason` é `"refusal"` e `stop_details` traz `category` e `explanation`.

<!-- en: 9bbc546767 -->
## Compilar a bateria

A bateria fica em `batteries/llm`. Ela nunca faz parte do `onion.jar`. Uma única tarefa a compila e testa:

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Os testes nunca chegam à rede. Eles apontam o cliente para um `com.sun.net.httpserver.HttpServer` local, que devolve JSON pronto da Messages API e registra cada requisição, e assim podem verificar o que foi enviado: o modelo, `output_config.effort`, o JSON Schema do shape como `output_config.format`, `fallbacks: "default"` e o cabeçalho beta.
