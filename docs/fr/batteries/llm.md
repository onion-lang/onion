<!-- en: 8520e57242 -->
# Batterie LLM (`onion-llm`)

`onion-llm` est la première *batterie* d'Onion : une bibliothèque facultative, publiée comme un artefact Maven à part, à côté de `onion.jar` et non à l'intérieur. Elle appelle Claude par la Messages API d'Anthropic et lit la réponse sous forme d'enregistrement typé, avec le même `Shape` qui lit déjà vos fichiers JSON :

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

L'enregistrement est la seule description de la réponse. `Summary::doc().jsonSchema()` est envoyé comme format de sortie structurée ; le modèle est donc contraint à cette forme. `Summary::doc().parse(...)` lit la réponse ; ce qui ne convient toujours pas revient donc sous forme de défauts avec des chemins comme `actions[1].owner`, et non sous forme d'exception.

<!-- en: 7f2ba5e6dd -->
## Installation

Les versions sont publiées sur Maven Central sous `org.onion-lang:onion-llm`, avec le même numéro de version qu'Onion. Un script n'a besoin que de la ligne `//> using dep` (voir le [lanceur de scripts](../tools/script-runner.md)) :

```onion
//> using dep "org.onion-lang:onion-llm:<version>"
```

Un projet la déclare dans `onion.toml` :

```toml
[dependencies]
"org.onion-lang:onion-llm" = "<version>"
```

| | |
|---|---|
| Coordonnées | `org.onion-lang:onion-llm:<version>` |
| Paquet | `onion.llm` (`Llm`, `Claude`, `LlmError`) |
| Dépend de | `com.anthropic:anthropic-java` 2.68.0 (le SDK Java officiel) |
| Runtime d'Onion | `org.onion-lang:onion`, `provided` : les scripts s'exécutent déjà avec `onion.jar`, la batterie n'en apporte donc pas une deuxième copie |

Le runtime d'Onion est `provided` à dessein. `//> using dep` et `[dependencies]` placent toutes les dépendances transitives dans le classpath ; une dépendance normale chargerait donc un deuxième compilateur (avec ses ASM, JLine et LSP4J), peut-être d'une autre version, à côté de celui qui exécute le script. Un programme Java ou Kotlin qui utilise directement la batterie déclare lui-même `org.onion-lang:onion`, à la même version.

<!-- en: 7ed3376294 -->
### Une version non publiée

Pour essayer une batterie qui n'est pas encore publiée, construisez un dépôt Maven à partir d'une copie du code d'Onion :

```bash
./build.on maven --version 0.135.0-local
```

Cette commande exécute aussi les tests de la batterie. Le dépôt se trouve dans `target/standalone/maven`, dans cette copie, et ne contient que la version que vous nommez.

Indiquez ensuite ce dépôt à côté de la dépendance, sous forme d'URL `file:` absolue. Utilisez `//> using repository` dans un script ou `[[repositories]]` dans `onion.toml` :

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

Sous Windows, l'URL ressemble à `file:///C:/Users/you/onion/target/standalone/maven`.

`onion.jar` lui-même ne change pas : la batterie et le SDK ne sont dans le classpath que des scripts et des projets qui les demandent.

<!-- en: 3ce6432584 -->
## L'API

`Llm::claude()` renvoie un `Claude` : la description immuable d'un client. Chaque étape du constructeur renvoie un nouveau `Claude` et laisse l'original tel quel ; vous pouvez donc partager un client de base et le spécialiser. La construction n'a aucun effet ; seuls `ask` et `text` appellent l'API.

| Méthode | Signification |
|---|---|
| `Llm::claude()` | Les valeurs par défaut ci-dessous |
| `Llm::claude(model)` | Les valeurs par défaut avec un autre modèle |
| `.model(id)` | L'identifiant du modèle, par exemple `"claude-sonnet-5-5"` |
| `.effort(level)` | `output_config.effort`: `"low"`, `"medium"`, `"high"`, `"xhigh"`, `"max"` |
| `.maxTokens(n)` | `max_tokens`, la limite de la sortie |
| `.system(text)` | Le prompt système (`null` le supprime) |
| `.fallbacks(on)` | Le repli côté serveur en cas de refus, activé par défaut |
| `.baseUrl(url)` | Envoie les requêtes ailleurs : une passerelle, un proxy, un faux serveur local dans les tests |
| `.apiKey(key)` | Utilise cette clé au lieu d'en chercher une dans l'environnement |
| `.ask(shape, prompt)` | `Result[T, LlmError]` : une réponse lue par un shape `json` |
| `.text(prompt)` | `Result[String, LlmError]` : une réponse en texte libre |

Une étape du constructeur qui reçoit une mauvaise valeur (`effort("extreme")`, `maxTokens(0)`, un `baseUrl` relatif) lève `IllegalArgumentException` là où elle est écrite. `ask` fait de même avec un shape sans JSON Schema : seul un shape `shape name = json` en a un (`Shape.hasJsonSchema()`), et passer un shape d'expression régulière ou config est une erreur de programmation, pas une chose à découvrir dans une réponse. Le constructeur de `Http::request` suit les mêmes règles.

<!-- en: bd992bc019 -->
### Valeurs par défaut

| Réglage | Par défaut | À changer avec |
|---|---|---|
| Modèle | `claude-opus-5-5` | `.model(...)` |
| Effort | `"medium"` | `.effort(...)` |
| `max_tokens` | 16000 | `.maxTokens(...)` |
| Repli en cas de refus | **activé** : `fallbacks: "default"` avec l'en-tête bêta `server-side-fallback-2026-07-01` | `.fallbacks(false)` |
| Identifiants | `ANTHROPIC_API_KEY`, ou un profil `ant auth login` | `.apiKey(...)` |
| Nouvelles tentatives | celles du SDK : 2 nouvelles tentatives, de plus en plus espacées, pour 429, 5xx et les échecs de connexion | — |

Le repli en cas de refus est activé par défaut. Quand un classificateur de sécurité refuse une requête, l'API la relance côté serveur sur le modèle de repli qu'Anthropic recommande pour cette catégorie, au lieu de vous renvoyer le refus. Vous ne voyez `LlmError.Refusal` que si tous les modèles de la chaîne ont refusé. `.fallbacks(false)` n'envoie ni le champ `fallbacks` ni l'en-tête bêta ; une requête refusée revient donc directement comme un refus.

La batterie n'envoie jamais de paramètre `thinking`. Claude Opus 5.5 réfléchit toujours, et répond par un 400 aussi bien à `thinking: {type: "disabled"}` qu'à un budget de tokens. Le réglage est l'effort : moins d'effort signifie moins de réflexion. Les requêtes n'utilisent pas le streaming.

Les identifiants sont cherchés comme le fait `fromEnv()` dans le SDK : `ANTHROPIC_API_KEY` (ou `ANTHROPIC_AUTH_TOKEN`), sinon un profil `ant auth login`. `ANTHROPIC_BASE_URL` est prise en compte, et `.baseUrl(...)` l'emporte sur elle. Sans aucun identifiant, la requête part quand même, non authentifiée, et revient comme `LlmError.Api` 401 `authentication_error`.

<!-- en: f4a5c69ac9 -->
### Comment une réponse est lue

Chaque appel examine la réponse dans un ordre fixe :

1. `stop_reason: "refusal"` devient `LlmError.Refusal`, avec la catégorie et l'explication de `stop_details` quand l'API les donne. Un refus est un HTTP 200 ; il est donc vérifié avant toute lecture du contenu.
2. `stop_reason: "max_tokens"` (ou `"model_context_window_exceeded"`) devient `LlmError.Truncated`, qui garde le texte partiel.
3. Sinon, la réponse est le texte des blocs de texte ; les blocs de réflexion sont ignorés. `text` le renvoie. `ask` le lit avec `shape.parse`, et un `Outcome.Bad` devient `LlmError.Invalid` avec tous les défauts et le texte brut.

<!-- en: 411b743897 -->
## Erreurs

`LlmError` est une interface scellée qui contient cinq enregistrements imbriqués. Un motif nomme un type imbriqué avec un point, et le compilateur vérifie qu'un `match` sur un type scellé est exhaustif. Le `match` en haut de cette page n'a donc pas besoin de `case _`, et oublier un cas est une erreur de compilation (E0042).

| Cas | Composants | Quand |
|---|---|---|
| `LlmError.Transport` | `message()`, `cause()` | Pas de réponse HTTP : la connexion a échoué ou s'est coupée, la réponse n'a pas pu être lue, ou une source d'identifiants configurée n'a pas pu être résolue |
| `LlmError.Api` | `status()`, `errorType()`, `message()`, `retryable()` | L'API a répondu par un statut d'erreur. `errorType()` est le type d'erreur de l'API (`"invalid_request_error"`, `"rate_limit_error"`, `"overloaded_error"`, ...). `retryable()` vaut true pour 429 et 5xx ; le SDK a déjà réessayé dans ces cas |
| `LlmError.Refusal` | `category()`, `explanation()` | `stop_reason: "refusal"`. Les deux composants peuvent être null |
| `LlmError.Truncated` | `stopReason()`, `partialText()` | La sortie a atteint `max_tokens` : augmentez `.maxTokens(...)` |
| `LlmError.Invalid` | `defects()`, `rawText()` | La réponse ne se lit pas avec le shape |

Chaque cas a aussi `describe()`, qui le résume en une ligne.

Le type de l'erreur de l'API est `errorType()`, et non `type()` : `type` est un mot réservé en Onion, `e.type()` ne serait donc pas accepté par l'analyseur syntaxique.

Les erreurs sont des valeurs : `ask` et `text` les renvoient dans un `Err` et ne les lèvent jamais. Les exceptions sont les erreurs de programmation ci-dessus (`IllegalArgumentException`) et un thread interrompu.

<!-- en: 90ba1f8fa3 -->
## Effets et `--plan`

Le jar de la batterie contient une table d'effets dans `META-INF/onion/effect-table.txt` :

```
onion.llm.Llm#*=pure
onion.llm.Claude#*=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Claude#text=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.LlmError#*=pure
```

Construire un client est `pure`. `ask` et `text` sont `net` (vers `api.anthropic.com`) et `env` (ils lisent `ANTHROPIC_API_KEY`). Les valeurs d'erreur sont `pure`.

Le compilateur lit cette table dans le jar présent dans le classpath (voir la [référence des effets](../reference/effects.md)). Un `tool` qui appelle Claude déclare donc les vrais effets, et omettre `net` ou `env` est une erreur (E0077) :

```onion
tool summarize(notes: String, out: String): Int
  requires { read(notes), write(out), net, env, console } {
  Llm::claude().ask(Summary::doc(), Files::readText(notes)) match {
    case Result.Ok(s) => Files::writeText(out, s.title()); return 0
    case Result.Err(e) => println(e.describe()); return 1
  }
}
```

`--plan` montre ce que le tool toucherait, sans appeler l'API :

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
## Tester sans clé d'API

Dirigez le client vers un serveur local qui répond comme la Messages API. `baseUrl` et `apiKey` existent pour cela. Un test qui ne doit jamais atteindre le réseau peut démarrer un `onion.Server`, servir une réponse préparée et l'arrêter ensuite :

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

Une réponse préparée a la forme de la Messages API : `content` avec un bloc de réflexion puis un bloc de texte, et un `stop_reason`. Pour un refus, `content` est vide, `stop_reason` vaut `"refusal"`, et `stop_details` porte `category` et `explanation`.

<!-- en: 9bbc546767 -->
## Compiler la batterie

La batterie se trouve dans `batteries/llm`. Elle ne fait jamais partie de `onion.jar`. Une seule tâche la compile et la teste :

```bash
./build.on test-llm   # writes target/standalone/onion-llm.jar
```

Les tests n'atteignent jamais le réseau. Ils dirigent le client vers un `com.sun.net.httpserver.HttpServer` local qui renvoie du JSON préparé de la Messages API et enregistre chaque requête. Ils peuvent ainsi vérifier ce qui a été envoyé : le modèle, `output_config.effort`, le JSON Schema du shape dans `output_config.format`, `fallbacks: "default"` et l'en-tête bêta.
