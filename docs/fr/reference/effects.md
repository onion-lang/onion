<!-- en: 58942a6267 -->
# Effets

Un effet est une chose qu'un appel peut faire au monde extérieur au programme, comme lire un fichier ou utiliser le réseau. Le compilateur détermine les effets de chaque méthode, et `--effects` les affiche :

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` compile et affiche. `onion --effects` affiche, puis exécute le script.

Cette page énumère les effets, dit d'où ils viennent, et ce que l'analyse promet ou ne promet pas. Un `tool` s'en sert pour déclarer ce qu'il a le droit de faire : voir le [guide des tools](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Le vocabulaire

Une méthode a un ensemble d'effets. L'ensemble vide s'affiche `pure`.

| Effet | Ce que l'appel peut faire |
|---|---|
| `read` | Lire le système de fichiers |
| `write` | Écrire dans le système de fichiers. `Files::copy` a à la fois `read` et `write` |
| `net` | Utiliser le réseau, dans un sens ou dans l'autre |
| `exec` | Démarrer, remplacer ou terminer un processus : `Proc::run`, et aussi `System::exit` |
| `env` | Lire l'environnement du processus : variables d'environnement, propriétés système, répertoire de travail, statistiques de la JVM |
| `clock` | Lire l'horloge ou attendre un délai : `DateTime::now`, `Timing::sleep` |
| `rand` | Tirer une valeur d'une source aléatoire |
| `console` | Utiliser l'entrée standard, la sortie standard ou la sortie d'erreur |
| `unknown` | N'importe quoi : le compilateur ne sait rien de cet appel |

Une méthode Java que personne n'a classée est `unknown`, et non `pure`. Un `tool` qui fait un tel appel doit autoriser `unknown` explicitement.

Un autre effet, `mutate`, est interne. Il signifie que l'appel écrit dans une mémoire qui lui survit : un champ, un élément de tableau, une collection, un `StringBuilder`. Il concerne l'état du programme lui-même ; un `tool` ne le déclare donc jamais (`requires { mutate }` donne E0079). Une expression de [contrat](specification.md) ne doit pas l'avoir.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Un constructeur qui remplit son propre `this` ne modifie rien, car personne d'autre ne détient encore l'objet. `new Counter(1)` est donc `pure`.

<!-- en: 69fa931ead -->
## D'où viennent les informations

Le compilateur est livré avec une table, `onion/effect-table.txt`. Chaque ligne classe une méthode, ou une classe entière avec `*`. La ligne d'une méthode l'emporte sur celle de sa classe :

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

La table couvre :

- **Toute la bibliothèque standard.** Les classes qui ont des effets sont `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log` et `ToolCli`. Parmi les méthodes d'extension intégrées, `getOrPut` de `Map` (`onion.prelude.Extension$Map_K_V`) est `mutate`.
- **Les valeurs et collections courantes du JDK**, ainsi que `java.time`, dont les méthodes `now` sont `clock`.
- **L'accès aux fichiers du JDK** : les flux de fichiers et `File` de `java.io`, et `java.nio.file.Files`. Les enveloppes comme `BufferedReader` restent `unknown`, car elles peuvent envelopper une socket ou `System.in`.
- **Les appels du JDK connus pour leurs effets** : `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`, et `PrintStream`, le type de `System::out`.

Pour les classes dont l'état peut changer, comme `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher` et `StringJoiner`, la valeur par défaut est `mutate`. Seules les méthodes connues pour ne pas toucher à l'objet sont marquées `pure`, ainsi que les constructeurs. Une méthode ajoutée par un JDK ultérieur n'est donc jamais `pure` par erreur.

La table connaît des types, pas des objets. Un `PrintStream` compte comme `console` même quand il écrit dans un fichier. Quand cela importe, utilisez `Files` et `IO`.

<!-- en: da175cbc5d -->
## Les bibliothèques peuvent classer leurs propres appels

Le jar d'une bibliothèque peut contenir sa propre table, au même format, à cet endroit :

```text
META-INF/onion/effect-table.txt
```

Le compilateur la lit dans chaque jar du classpath de compilation : `-classpath`, les lignes `//> using dep` d'un script et les `[dependencies]` d'un projet. Un `tool` qui appelle la bibliothèque déclare alors les vrais effets, comme `requires { net, env }`, au lieu de `unknown`.

Un effet peut nommer un opérande fixe, `effect:operand` :

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- L'opérande est tout ce qui va du premier `:` à la `,` suivante, sans les espaces autour.
- Il ne peut pas être vide, et `pure` et `unknown` n'en acceptent aucun.
- `--plan` l'affiche, et `--contract` l'inscrit dans `staticOperands`, pour chaque appel de cette méthode. Il s'ajoute aux opérandes lus dans l'appel lui-même (voir [Les opérandes écrits dans le code source](../guide/tools.md#operands-the-source-spells-out)).

Le compilateur applique ces règles à la table d'une bibliothèque :

- **Seulement ses propres classes.** Une ligne ne compte que si le fichier de la classe est dans le même jar. Les autres lignes sont ignorées, avec un avertissement par jar, **W0018**.
- **La table intégrée l'emporte pour `onion.*` et `java.*`.** Une bibliothèque peut tout de même classer une classe `onion.*` que la table intégrée ne couvre pas, comme `onion.llm.Llm`.
- **Le premier jar du classpath possède la classe.** Quand deux jars classent la même classe, seules les lignes du premier comptent.
- **Une table mal formée est ignorée en entier.** L'avertissement **W0017** nomme le jar et la ligne. Les appels vers ce jar redeviennent `unknown` ; un `tool` qui l'utilise échoue donc avec E0077.

Le compilateur ne lit ces tables que pour un programme qui déclare un `tool`, ou avec `--effects`. Il ne regarde pas dans les répertoires du classpath. `--Wno W0017,W0018` fait taire les deux avertissements.

<!-- en: 3b1b297eb1 -->
## Comment l'ensemble d'une méthode est calculé

Le compilateur examine chaque appel du corps et réunit leurs effets :

- Un appel à une bibliothèque prend ses effets dans la table.
- Un appel à une méthode ou à un constructeur de votre programme prend les effets calculés pour celui-ci, à travers un nombre quelconque d'appels, récursion comprise.
- Un appel que ni l'un ni l'autre n'explique est `unknown`.

Deux cas peuvent vous surprendre :

- **Une lambda** compte pour la méthode qui la crée, pas pour celle qui l'appelle.
- **Un argument par défaut** compte pour chaque appelant qui l'omet. Avec `def f(n: Long = System::currentTimeMillis())`, `f` est `pure` et un appelant de `f()` a `clock`.

Le résultat dit ce qu'une méthode *peut* faire, pas ce qu'elle fera lors d'une exécution donnée. Une branche jamais exécutée compte aussi. La question est « qu'est-ce que j'autorise en exécutant ceci ? » ; un effet en trop est donc sans danger, un effet manquant ne l'est pas.

<!-- en: 5e3e6e11ef -->
## Ce que cela ne promet pas

- **Ce n'est pas un bac à sable.** Rien n'empêche un programme de s'exécuter. Les effets sont là pour que vous, ou un `tool`, puissiez décider s'il le devrait.
- **La réflexion, les chargeurs de classes et le code natif ne sont pas suivis.** L'appel qui les atteint est `unknown`.
- **La table décrit la bibliothèque standard telle qu'elle est livrée.** Si vous fournissez votre propre classe nommée `onion.Files`, la table répond toujours pour elle.
- **Les opérandes sont incomplets.** `--plan` affiche aussi les opérandes qu'il peut lire dans le code source : l'hôte d'une URL littérale, une commande de `Proc`, le nom donné à `System::getenv`, un chemin littéral. Un opérande qui n'est pas un littéral s'affiche `(operand not statically known)` et n'est jamais deviné.
