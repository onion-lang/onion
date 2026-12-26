<!-- en: 46413d8519 -->
# Tools et capacités

Un `tool` est une fonction dotée d'une frontière : il annonce ce qu'il a le droit de faire au monde extérieur au programme, et le compilateur l'oblige à s'y tenir.

```onion
tool ingest(src: String, dst: String): Int
  requires { read(src), write(dst) }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  return 0
}
```

La clause `requires` énumère des *capacités* : les effets que le corps peut produire, chacun pouvant être lié au paramètre par lequel il agit. Si le corps, ou tout ce qu'il appelle, même indirectement, produit un effet que la clause ne déclare pas, le programme ne compile pas.

<!-- en: 4fc16c5691 -->
## Le principe : inférence partout, déclaration à la frontière

Les fonctions ordinaires ne portent jamais d'annotation d'effet. Le compilateur déduit ce que chacune peut faire en examinant son corps et en réunissant les résultats au fil des appels (la [référence des effets](../reference/effects.md) décrit le vocabulaire et l'analyse). Vous déclarez les effets à un seul endroit, la frontière d'un `tool`, et la vérification compare la déclaration à ce qui a été déduit :

```onion
def helper(msg: String): void {
  IO::println(msg)          // inferred: console — no annotation needed
}

tool speak(msg: String): Int
  requires { console }      // declared once, at the boundary
{
  helper(msg)               // covered: helper's inferred console is inside the clause
  return 0
}
```

Il n'y a ni polymorphisme d'effets, ni variables d'effet dans les signatures ordinaires, ni gestionnaires. Cette retenue est délibérée : le but est une promesse vérifiable au bord d'un programme, et non un système d'effets pour tout le langage.

<!-- en: 26be005acf -->
## À quoi ressemble une infraction

Un tool qui ne déclare que `read` puis écrit ne compile pas, et le diagnostic nomme l'effet, la méthode appelée et l'appel exact qui l'a introduit :

```
ingest.on:5:10: [E0077] tool `sneaky` performs `write` here (calling
onion.Files::writeText) but does not declare it. Add `write` to its
`requires { ... }` clause.
  5 |   Files::writeText(dst, data)
    |          ~~~~~~~~~~~~~~~~~~~~
```

La vérification est honnête dans l'autre sens aussi. Une capacité que le corps ne peut pas exercer est une erreur, et non une décoration : un tool qui déclare `net` et ne touche jamais au réseau en déclare trop et reçoit `E0078`. Et une capacité absente du vocabulaire, ou qui nomme un paramètre que le tool n'a pas, est `E0079`.

<!-- en: 661ba159e6 -->
## `unknown` doit être admis, pas passé sous silence

Une méthode Java dont la table des effets ne peut pas répondre a des effets *inconnus* ; aucune table ne couvrira jamais le JDK et tous les jars d'un classpath. Traiter l'inconnu comme interdit tuerait l'interopérabilité ; le traiter comme inoffensif ferait de la garantie un mensonge. `unknown` se propage donc comme tout autre effet et doit être admis explicitement à la frontière :

```onion
import { java.util.Random; }

tool roll(): Int
  requires { unknown }      // says out loud: this body calls code I cannot vouch for
{
  return new Random().nextInt()
}
```

Sans la clause, le lieu de l'appel reçoit `E0077`, qui nomme `unknown`. Avec elle, le contrat du tool dit vrai : « ceci fait quelque chose que l'analyse ne peut pas borner ».

<!-- en: e5539d9ba4 -->
## Ce que coûte un tool à l'exécution : rien

Les effets sont vérifiés pendant la vérification des types et effacés à ce moment-là. Un `tool` se compile exactement vers le même bytecode que la fonction équivalente ; les tests du compilateur s'en assurent en désassemblant les deux et en les comparant instruction par instruction. La frontière est une promesse faite à la compilation, et non un bac à sable à l'exécution : appeler un tool ne coûte rien, et il n'empêche rien à l'exécution. Ce qu'il garantit est plus étroit et plus utile : *un tool qui compile ne peut pas faire en cachette plus que ce que dit sa déclaration*.

<!-- en: 3b0f24eeab -->
## Deux détails utiles à connaître

Les effets d'une fermeture sont imputés à la fonction qui la *crée*, et non à celle qui finit par l'invoquer. Si un tool construit une lambda qui affiche quelque chose, il a besoin de `console` même si la lambda n'est invoquée qu'ailleurs : le lieu de création est celui que le vérificateur peut toujours voir.

De plus, `tool` et `requires` sont des mots-clés contextuels : seul `tool name(` ouvre une déclaration et seul `requires {` ouvre la clause ; les deux restent donc utilisables comme identificateurs ordinaires dans le code existant.

<!-- en: 724fefb8fb -->
## De la déclaration à la ligne de commande

Un script qui déclare des tools au premier niveau, et qui n'a ni `main` à lui ni instructions de premier niveau, *est* un programme en ligne de commande. Le compilateur dérive tout des déclarations. Ici, `ingest` prend aussi `count: Int = 3` et `loud: Boolean = false`, et déclare `console` :

```bash
$ onion ingest.on --contract
[{"tool":"ingest",
  "params":[{"name":"src","type":"String","role":"positional"},
            {"name":"dst","type":"String","role":"positional"},
            {"name":"count","type":"Int","role":"flag","default":"3"},
            {"name":"loud","type":"Boolean","role":"switch","default":"false"}],
  "returns":"Int",
  "capabilities":["read(src)","write(dst)","console"]}]

$ onion ingest.on --help
usage: ingest.on <src> <dst> [--count <Int>] [--loud]
  <src>                   String
  <dst>                   String
  --count <int>           Int (default: 3)
  --loud                  Boolean (default: false)
  requires: read(src), write(dst), console
  --plan                  show what a run would do, without doing it
  --contract              print the machine-readable contract
  --help, -h              show this help
```

Le contrat est l'unique source. `--contract` l'affiche tel quel pour qu'un agent le lise ; `--help`, l'analyse des options, la conversion des types et les messages d'erreur en sont dérivés à l'exécution, et l'appel typé de votre tool est dérivé de la même déclaration à la compilation. Les paramètres obligatoires sont positionnels ; ceux qui ont une valeur par défaut deviennent des options `--name` (`--count 5` ou `--count=5`) ; les `Boolean` deviennent des interrupteurs. Un paramètre en camelCase répond à son option en kebab-case comme à son propre nom : `maxRows` est `--max-rows` ou `--maxRows`, et `--help` affiche la forme kebab-case ; deux paramètres qui partageraient une option (`parseURL` et `parseUrl`) sont une erreur de compilation (`E0093`). Une valeur par défaut absente de la ligne de commande est évaluée comme l'expression d'origine, dans le langage ; elle ne passe jamais par une chaîne.

L'analyse et la conversion des types derrière `--help` et les options sont du code généré qui appelle `onion.Cli`, un module d'exécution de plus bas niveau que vous pouvez aussi utiliser directement ; voir le [module `Cli`](../reference/stdlib.md#cli-module) dans la référence de la bibliothèque standard.

Une valeur par défaut qui n'est pas un littéral (par exemple `= retries() + 1`) n'a pas de valeur que le contrat puisse citer ; son entrée porte donc `"defaultComputed":true` au lieu d'une clé `"default"`. `--help` la décrit par `(default: computed at call time)`, et `--plan` présente un opérande non fourni, lié à un tel paramètre, comme une valeur par défaut calculée, au lieu d'inventer ou d'omettre une valeur : c'est la règle d'honnêteté que `--plan` applique partout ailleurs.

Un `--` seul termine les options : tout ce qui suit est une valeur, quelle que soit son écriture ; un tool peut donc recevoir un argument qui commence par `--`. Les trois options de mode (`--help`, `--contract`, `--plan`) s'excluent mutuellement, et en donner deux est une erreur plutôt qu'un choix silencieux entre elles. Les noms des tools doivent être distincts (`E0082`), car le nom est le seul moyen de sélection dont dispose une ligne de commande.

Les échecs sont des codes de sortie, et non `System.exit` : un argument positionnel manquant, une valeur qui ne correspond pas au type déclaré ou une option inconnue affichent chacun un message nommant l'argument et le type attendu, puis `main` renvoie `1`. Quand un script déclare plusieurs tools, le premier argument en choisit un par son nom, comme une sous-commande, et le contrat porte une entrée par tool.

Le type de retour d'un tool détermine ce qu'il affiche et son code de sortie :

| Type de retour | Code de sortie | Sortie |
|-------------|-----------|--------|
| `Int` | la valeur renvoyée (le système d'exploitation garde les 8 bits de poids faible ; `256` sort donc avec `0`) | aucune |
| `void` | `0` | aucune |
| tout autre type (`String`, `Long`, `Boolean`, un enregistrement...) | `0` | la valeur, sur une ligne de la sortie standard |

Un `Int` est donc un état, et non une réponse : `return lines.size` dans un tool qui compte n'affiche rien et sort avec un code différent de zéro, qu'un shell ou une étape de CI lit comme un échec. Affichez vous-même la réponse et renvoyez `0` :

```onion
tool count(path: String): Int requires { read(path), console } {
  println(Files::readLines(path).size)
  return 0
}
```

Chaque paramètre de chaque `tool` doit être d'un type convertible depuis la ligne de commande (`String`, `Int`, `Long`, `Double`, `Float`, `Boolean`, `Short`, `Byte`, une énumération ou une `List` de ceux-ci), car il n'existe pas de façon générale d'analyser un type quelconque à partir d'une chaîne. Un `tool` dont un paramètre est d'un autre type (un enregistrement, par exemple) ne compile pas, et le message nomme le tool et le paramètre en cause, au lieu de compiler en silence un script qui ne l'appelle jamais.

Un paramètre de type énumération prend le nom d'une de ses constantes, en majuscules ou en minuscules :

```onion
enum Order { SIZE, NAME, AGE }

tool list(dir: String, order: Order = Order::SIZE) requires { console } {
  println(dir + " by " + order)
}
```

```bash
$ onion list.on src --order name
src by NAME
$ onion list.on src --order color
option `--order`: `color` is not a valid Order (SIZE, NAME, AGE).
```

L'énumération doit être déclarée dans le module du tool, dans n'importe lequel de ses fichiers, et ses constantes ne doivent pas être des `case`. `--help` énumère les constantes, et le contrat les donne sous `"choices"`.

Une `List` accepte plusieurs valeurs. Sans valeur par défaut, elle prend tous les arguments restants ; avec, c'est une option qui peut être répétée :

```onion
tool lines(paths: List[String], skip: List[String] = []) requires { read(paths), console } {
  foreach p in paths {
    if p !in skip { println("#{p}: #{Files::readLines(p).size}") }
  }
}
```

```bash
$ onion lines.on a.txt b.txt c.txt --skip b.txt --skip c.txt
a.txt: 12
```

Une liste sans valeur par défaut doit être le dernier paramètre obligatoire. Son entrée dans le contrat porte `"element":"String","repeated":true` à côté du type.

La ligne des capacités dans `--help` et le champ `capabilities` du contrat ne sont pas de la documentation : ils sont la déclaration vérifiée de la section précédente. Ce que le contrat autorise au tool est ce que le compilateur a prouvé qu'il ne peut pas dépasser.

<!-- en: b7656a8a2d -->
## `--plan` : ce que ferait une exécution, sans la faire

Voici ce que rapportent les capacités vérifiées. Comme le compilateur sait ce que le corps peut faire, la ligne de commande peut dire ce que ferait une *invocation précise*, c'est-à-dire l'ensemble d'effets déclaré avec les valeurs réelles des arguments, puis quitter sans rien en faire :

```bash
$ onion ingest.on access.log /backup/access.log --plan
plan: `ingest` would
  read    derived from src = access.log
  write   derived from dst = /backup/access.log
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Une capacité lie un effet à un *paramètre* ; `write derived from dst = …` dit donc que l'écriture passe par `dst`, et non que l'exécution touche exactement ce chemin, car le corps est libre d'en construire `dst + ".1"`. Les arguments sont analysés exactement comme pour une vraie exécution : une mauvaise valeur fait échouer le plan comme elle ferait échouer l'exécution, et un opérande laissé à sa valeur par défaut montre celle du contrat. Les règles d'honnêteté sont strictes dans les deux sens. Un effet ambiant (`console`, `clock`, `env`, `rand`) est simplement nommé. Un opérande que l'analyse ne peut pas relier à un paramètre est signalé par `(operand not statically known)`, jamais deviné. Et un corps qui porte `unknown` le dit clairement :

```
  unknown  — calls code the analysis cannot characterize; this plan is a lower bound
```

Un plan qui omettrait en silence ce qu'il ne sait pas décrire serait pire que pas de plan du tout. C'est ce qui rend la simulation *digne de confiance* et non décorative : une ligne de commande dérivée d'une signature est chose banale ; un plan dérivé de l'ensemble d'effets vérifié exige de savoir ce que fait le corps.

<!-- en: 31469c8a36 -->
### Les opérandes écrits dans le code source

Une capacité seule (`net`, `exec`, `env`, `read`, `write`) n'est liée à aucun paramètre, mais son opérande figure souvent dans le code source sous forme de littéral : l'hôte de l'API, la commande externe que lance le tool, la variable d'environnement qu'il lit. `--plan` les affiche :

```bash
$ onion digest.on out/digest.md gh --plan
plan: `digest` would
  write   derived from out = out/digest.md
  exec    gh … list --repo onion-lang/onion --state all --search … --json number,…
  net     $SLACK_WEBHOOK_URL
  net     api.github.com
  env     SLACK_WEBHOOK_URL
  env     GITHUB_TOKEN
  clock
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Le compilateur lit, dans chaque appel que le tool peut atteindre (son corps, les fermetures qu'il crée et les méthodes du programme lui-même qu'il appelle, directement ou non) :

| Effet | Opérande affiché | Lu dans |
|--------|---------------|-----------|
| `net` | l'hôte (et le port) | l'URL de `Http::get`/`post`/`put`/`delete`/`postJson`/`getResponse`/`postResponse`/`getBytes`/`download`/`request` (à travers les étapes du constructeur jusqu'à `send()`), une ressource `http"…"`, `Net::connect` |
| `exec` | la commande, avec `…` pour chaque argument non littéral | les mots de la commande de `Proc::capture`/`run`/`exec`, ou ceux qui suivent le répertoire pour `captureIn`/`runIn`/`execIn` |
| `env` | le nom de la variable | `System::getenv("NAME")`, `Config::getEnv("NAME", …)` |
| `read`/`write` | le chemin | l'argument de chemin des opérations de `Files` et de `download`, une ressource `file"…"` |

Un opérande est considéré comme connu quand c'est un littéral de chaîne ; une concaténation ou une interpolation qui *commence* par un littéral (`"https://api.github.com/search?q=" + q` ; d'un tel préfixe, seul l'hôte d'une URL est lu, et seulement si le littéral va au-delà) ; un `val` local affecté une seule fois à partir de l'un ou l'autre ; ou `System::getenv("NAME")`, affiché comme `$NAME` (l'URL d'un webhook gardée dans une variable d'environnement s'affiche `net $SLACK_WEBHOOK_URL`). Les informations d'utilisateur d'une URL (`user:password@`) ne sont jamais affichées. Chaque opérande a sa propre ligne, où le nom de l'effet est répété, dans l'ordre où les appels sont trouvés : d'abord le corps du tool, puis les méthodes qu'il appelle.

Une ligne `exec` montre la commande entière : les arguments littéraux tels quels, et `…` à la place de chaque argument qui n'est pas un littéral exact (un paramètre, une variable de boucle, `"updated:>=" + since`) ; plusieurs à la suite n'en font qu'un. Ainsi, `Proc::capture("gh", kind, "list", "--repo", "onion-lang/onion")` apparaît dans le plan comme `exec    gh … list --repo onion-lang/onion`, et c'est de là que vient la ligne de `digest.on` ci-dessus. Une commande de plus de 72 caractères est coupée et se termine par `…` ; un argument contenant une espace ou un guillemet est affiché entre apostrophes. La même commande atteinte depuis deux endroits n'est citée qu'une fois.

La liste est une **borne inférieure**. Tout le reste (un paramètre, un `var`, une valeur calculée à l'exécution, un littéral passé au paramètre d'une fonction auxiliaire, car les arguments ne sont pas suivis dans la fonction appelée) n'est pas deviné. Quand un appel ayant un certain effet a un opérande que l'analyse n'a pas pu lire, les opérandes connus sont suivis d'une ligne `(operand not statically known)` pour le même effet ; une liste partielle ne passe donc jamais pour complète. Avec une capacité liée à un paramètre (`write(out)`), la ligne `derived from` ne change pas ; les opérandes littéraux du même effet ailleurs dans le corps sont énumérés en dessous.

Les mêmes faits figurent dans `--contract` sous une clé supplémentaire par tool, présente seulement quand quelque chose est connu ; chaque clé existante garde sa valeur et sa place :

```json
"staticOperands":{"net":{"known":["$SLACK_WEBHOOK_URL","api.github.com"],"unresolved":false}}
```

`unresolved` vaut `true` quand au moins un appel ayant cet effet avait un opérande que l'analyse n'a pas pu déterminer. Une entrée `exec` porte aussi `commands`, la liste complète des arguments de chaque appel, avec `null` pour ceux qui ne sont pas des littéraux ; `known` reste la liste des noms de commande :

```json
"exec":{"known":["gh"],"unresolved":false,"commands":[["gh",null,"list","--repo","onion-lang/onion","--state","all","--search",null,"--json","number,title,author,url","--limit","100"]]}
```

<!-- en: 4687f1d1f8 -->
### Une bibliothèque peut classer ses propres appels

Un appel vers le jar d'une bibliothèque est `unknown` tant que rien ne dit le contraire, et la bibliothèque peut elle-même le dire. Un jar du classpath de compilation (`-classpath`, une directive `//> using dep`, les `[dependencies]` d'un projet) peut fournir une table d'effets dans `META-INF/onion/effect-table.txt`, au format de la table intégrée, avec un opérande fixe facultatif par effet :

```text
onion.llm.Llm#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#text=pure
```

Avec ce jar dans le classpath, un tool qui appelle `Llm::ask(...)` déclare `requires { net, env, console }`, sans `unknown`, et son plan nomme l'hôte et la variable alors que ni l'un ni l'autre n'apparaît dans le script :

```bash
$ onion ask.on "What is Onion?" --plan
plan: `ask` would
  net     api.anthropic.com
  env     ANTHROPIC_API_KEY
  console
(nothing was executed; operands are the arguments the effects are
 derived from, not necessarily the exact paths or hosts touched)
```

Les opérandes fixes rejoignent aussi `staticOperands` dans `--contract`, à côté de ceux lus dans des littéraux. Une bibliothèque ne peut classer que des classes dont le fichier de classe est dans son propre jar (les autres lignes sont ignorées, avec l'avertissement W0018) ; pour les classes de `onion.*` et `java.*`, l'entrée intégrée l'emporte toujours ; quand deux jars classent la même classe, celui qui vient en premier dans le classpath est utilisé ; et une table impossible à analyser est ignorée en entier, avec l'avertissement W0017 qui nomme le jar et la ligne. La [référence des effets](../reference/effects.md) donne la grammaire complète des lignes et les règles.
