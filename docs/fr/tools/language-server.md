<!-- en: 2fb110bd4e -->
# Serveur de langage (`onion-lsp`)

Le serveur de langage d'Onion apporte des fonctions d'IDE aux fichiers `.on`. L'extension VSCode (`vscode-onion/`) l'utilise, et il s'intègre à tout éditeur compatible avec le Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Démarrer le serveur

```bash
onion-lsp
```

Le serveur communique par stdin/stdout avec LSP.

<!-- en: 417a3a7431 -->
## Fonctions prises en charge

| Fonction | Description |
|---------|-------------|
| Diagnostics | Erreurs et avertissements de compilation pendant la frappe, pour tout le projet |
| Survol | La déclaration, le type inféré et le commentaire de documentation d'un nom ; la documentation des mots-clés et des types intégrés |
| Aller à la définition | Va à ce que désigne un nom, dans n'importe quel fichier du projet |
| Trouver les références | Toutes les utilisations d'un nom dans le projet, tests compris |
| Surlignage | Les autres utilisations, dans le fichier, du nom sous le curseur |
| Complétion de code | Les membres après `.`, `?.` et `::` ; ailleurs, les mots-clés, les éléments intégrés, les modules et les symboles de l'utilisateur |
| Symboles du document | Plan des classes, interfaces, méthodes, énumérations, enregistrements et champs |
| Symboles de l'espace de travail | Recherche des symboles dans les documents ouverts et leurs projets |
| Aide sur les signatures | Signatures des méthodes pendant la saisie d'un appel |
| Renommer un symbole | Renomme ce qui est sous le curseur dans tous les fichiers du projet |
| Corrections rapides | Des corrections pour une erreur, comme l'ajout d'une importation |
| Indications en ligne | Types inférés et noms de paramètres, affichés dans le texte |
| Formatage | Normalise les espaces, avec la même implémentation que `onion fmt` |
| Jetons sémantiques | Colore chaque identifiant selon ce que le document déclare qu'il est |

<!-- en: c9dce5a45a -->
### Diagnostics du projet

Un fichier qui a un `onion.toml` dans un répertoire parent est vérifié avec tous les fichiers de `src/`, comme `onion build` les compile. Rien n'a besoin d'être enregistré ou construit avant.

- Un document ouvert dans l'éditeur compte avec son texte non enregistré, nouveaux fichiers compris.
- Quand vous renommez une méthode dans un fichier, ceux qui utilisent encore l'ancien nom affichent l'erreur. Cela vaut aussi pour les fichiers que vous n'avez pas ouverts.
- Les fichiers fermés n'affichent que les erreurs. Les fichiers ouverts affichent aussi les avertissements.
- Tant qu'un fichier ne peut pas être analysé, il affiche ses erreurs de syntaxe. Les autres fichiers continuent d'utiliser sa dernière version analysable.
- Un fichier de `tests/` est vérifié par rapport à `src/` tant qu'il est ouvert.

La vérification se fait en arrière-plan, la frappe n'est donc jamais ralentie.

<!-- en: e590ca1843 -->
### Complétion des membres

Après `.`, `?.` ou `::`, la liste contient les membres de ce qui précède, et rien d'autre.

| Vous tapez | Vous obtenez |
|---|---|
| `s.` avec une `String` | ses méthodes et les méthodes d'extension de `String` |
| `xs.map { x -> x.` | les membres du type de l'élément |
| `this.` | les membres privés aussi |
| `IO::`, `Color::` | méthodes statiques, champs statiques, constantes d'énumération |

- Les types viennent du compilateur : l'inférence et les contrôles de null comptent donc.
- Chaque entrée affiche ses paramètres et son type : `map((Int) -> U): List[U]`.
- Une méthode surchargée n'apparaît qu'une fois, avec le nombre des autres surcharges.
- La ligne peut être inachevée, et les blocs qui l'entourent aussi.
- Quand le type est inconnu, la liste se rabat sur les méthodes et les champs déclarés dans les documents ouverts.

<!-- en: 013fe79784 -->
### Définition et survol

Les deux demandent au compilateur ce que désigne un nom, au lieu de chercher le même mot.

- `a.run()` mène au `run` de la classe de `a`, et à la surcharge que choisissent les arguments.
- Une variable locale, un paramètre ou un paramètre de type mène à la déclaration de sa propre portée.
- Dans un projet, la définition peut se trouver dans un fichier que vous n'avez pas ouvert.
- Un nom de bibliothèque n'a pas de définition où aller. Le survol affiche sa signature.
- Le survol d'une variable déclarée sans type affiche le type inféré par le compilateur.
- Le survol affiche le commentaire `/** … */` placé au-dessus d'une classe, d'une méthode ou d'un champ.

Dans du code que le compilateur ne peut pas encore résoudre, les deux se rabattent sur les déclarations de même nom.

<!-- en: 4d595d9cc9 -->
### Références

La recherche de références liste les endroits qui désignent la même chose, pas le même mot.

- Elle parcourt `src/` et `tests/`, ouverts ou non. Pour un script, elle parcourt le script.
- La méthode d'une interface, les méthodes qui l'implémentent et leurs redéfinitions comptent pour une seule.
- Les commentaires et les chaînes sont exclus ; le code d'une interpolation `#{ … }` compte.

<!-- en: 5a79cc8bb9 -->
### Renommage

Le renommage change un nom partout où il désigne la même chose, dans tous les fichiers du projet, tests compris.

- Une autre variable, un autre champ ou une autre méthode du même nom garde le sien.
- La méthode d'une interface est renommée avec ses implémentations et ses redéfinitions.
- Les commentaires et les chaînes restent tels quels. Le code d'une interpolation `#{ … }` est renommé.
- Un mot réservé s'écrit entre accents graves : `` `class` ``.

**Le résultat est compilé avant que vous ne le voyiez.** Chaque nom doit garder le même sens. Sinon, le renommage est refusé et le message dit pourquoi :

| Refusé quand | Exemple |
|---|---|
| le nouveau nom entre en conflit, ou serait capturé | renommer `a` en `b` là où `b` est un paramètre |
| une bibliothèque déclare le nom, ou une méthode qu'il redéfinit | `toString` |
| un fichier ne peut pas être analysé | corrigez d'abord l'erreur de syntaxe |
| du code avec des erreurs utilise le nom d'une façon inconnue | corrigez d'abord l'erreur |

Le renommage ne voit pas les noms en dehors du code. Vérifiez vous-même une clé JSON ou YAML que `derive!` tire d'un composant d'enregistrement, et une option de ligne de commande tirée d'un paramètre.

<!-- en: c61ecfbc0d -->
### Corrections rapides

Placez le curseur sur une erreur et ouvrez l'ampoule (`Ctrl+.` dans VS Code).

| Erreur | Correction |
|---|---|
| un nom mal orthographié | le remplacer par le nom proche que donne le message |
| E0003, un type inconnu | l'importer, depuis le projet, ses dépendances, la bibliothèque standard ou le JDK |
| `readText(p)`, non importé par défaut | écrire `Files::readText(p)` |
| E0070, une valeur qui peut être null | `?.`, `?[` ou `!!` |
| E0042, un `match` auquel il manque des cas | ajouter les cas |
| E0067, une dernière expression qui n'est pas renvoyée | ajouter `return` |
| E0037, des méthodes abstraites non implémentées | les écrire, avec leurs types et leurs importations |

- Une importation entre dans le `import { … }` du fichier par ordre alphabétique, ou en crée un.
- Une classe a une correction d'importation par paquet qui contient ce nom. Les paquets courants viennent en premier.
- Les cas et les méthodes ajoutés lèvent `UnsupportedOperationException` jusqu'à ce que vous les écriviez.

<!-- en: ea6c7a9559 -->
### Indications en ligne

L'éditeur montre ce que le code omet. Le texte gris ne fait pas partie du fichier.

| Vous écrivez | Vous voyez |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Un type que la ligne montre déjà n'a pas d'indication : `val n = 1`, `val b = new StringBuilder()`.
- Seuls les arguments littéraux reçoivent un nom de paramètre. Un nom d'une seule lettre est omis.
- Le nom d'un paramètre unique est omis aussi, sauf si le littéral est `true`, `false` ou `null`.
- Un nombre venant d'une map ou d'une méthode Java s'affiche comme `Int`, bien qu'il puisse être null.

Pour les désactiver dans VS Code, réglez `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Jetons sémantiques

La coloration propre à un éditeur se fie à l'aspect d'un mot : `Greeter`, `greet` et `count` se ressemblent donc. Le serveur colore chaque nom selon ce que le document déclare qu'il est : classe, interface, énumération, enregistrement, méthode, champ ou variable locale.

- **Un nom dont il n'est pas sûr garde la couleur de l'éditeur.** Cela comprend un mot qui n'est un mot-clé qu'à certains endroits, comme `conforms`.
- **Votre thème doit le prendre en charge.** Dans VS Code, `"editor.semanticHighlighting.enabled": true` l'active pour n'importe quel thème.

<!-- en: d3d3738f47 -->
### Formatage

L'éditeur formate un fichier exactement comme `onion fmt` : un éditeur et un contrôle de CI sont donc toujours d'accord.

- Il resserre la ponctuation. Il ne change pas l'indentation, ne déplace pas de saut de ligne et ne touche pas aux tabulations. [Pourquoi](project-cli.md#onion-fmt)
- Avant de modifier le fichier, il vérifie que le nouveau texte a les mêmes jetons que l'ancien. Sinon, le fichier reste tel quel.

<!-- en: 16588c2b2a -->
### Classpath et dépendances d'un script (`//> using`)

Un fichier qui a un `onion.toml` dans un répertoire parent est validé comme `onion build` le compile : avec les autres sources du projet et les dépendances déclarées dans `onion.toml`. Un fichier qui n'en a pas est un script autonome, validé avec `.` et les jars auxquels aboutissent ses [directives `//> using dep`](script-runner.md) : même analyseur, même résolution et même cache qu'`onion script.on` et `onionc`, l'éditeur voit donc le même classpath qu'une exécution.

- **Un téléchargement ne bloque jamais l'éditeur.** Jusqu'à l'arrivée des bibliothèques, une note sur les lignes des directives le signale et les erreurs du script sont retenues. Le fichier est ensuite vérifié de nouveau.
- **Une directive mal formée** est une erreur à sa ligne et à sa colonne, avec le message qu'affichent `onion` et `onionc`. Le reste du fichier est toujours validé, avec les derniers jars obtenus par le script.
- **Une dépendance impossible à résoudre** est une erreur sur les lignes des directives, avec le message de la résolution, et le fichier est validé sans elle. L'échec est mémorisé au lieu d'être retenté à chaque frappe ; enregistrer le fichier relance l'essai.
- **Dans un projet, les directives ne sont pas utilisées**, car `onion build` ne les utilise pas ; un avertissement sur leurs lignes invite à déclarer la dépendance dans `onion.toml`. (`onion file.on` et `onionc file.on` les lisent toujours quand on leur donne directement le fichier.)

<!-- en: f0f09cdc5b -->
## Débogage

`onion-lsp --debug-adapter` est un débogueur pour les éditeurs. Il parle le [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) par stdin/stdout. Il lui faut un JDK ; un environnement Java sans le module `jdk.jdi` ne suffit pas.

| Vous pouvez | Remarques |
|---------|-------|
| Vous arrêter à une ligne | aussi seulement quand une condition est vraie (`count > 10`), ou pour écrire un message (`count is {count}`) sans vous arrêter |
| Vous arrêter sur une exception | non interceptée par défaut ; interceptée aussi, si vous le demandez |
| Avancer pas à pas | par-dessus, dedans et dehors. La bibliothèque standard et les classes Java sont traversées sans arrêt, mais pas une lambda qu'elles appellent |
| Regarder les variables | les enregistrements, les listes et les maps montrent leur contenu. Une lambda montre aussi les variables qu'elle partage avec la méthode qui l'entoure |
| Évaluer une expression | dans la liste d'espions, au survol ou dans la console : champs, appels de méthodes, opérateurs, indices, `new`. Pas les lambdas |

Une configuration `launch` accepte ces clés :

| Clé | Valeur |
|-----|-------|
| `program` | le script à exécuter |
| `command` | `"run"` ou `"test"` à la place de `program` : exécute le projet ou ses tests |
| `args` | arguments, sous forme de liste |
| `cwd` | le répertoire d'exécution ; par défaut, celui du script |
| `env` | variables d'environnement |
| `classpath` | entrées de classpath supplémentaires pour un script, sous forme de liste |
| `vmArgs` | options pour Java, sous forme de liste |
| `console` | `"internalConsole"` affiche la sortie dans le débogueur. Par défaut, un éditeur qui en est capable ouvre un terminal, où le programme peut aussi lire une saisie |

Une configuration `attach` accepte `host` (`127.0.0.1`), `port` (`5005`) et `cwd`, le répertoire du projet. Démarrez le programme de sorte qu'il [attende un débogueur](../guide/debugging.md#with-jdb). Il continue quand vous vous détachez.

Par exemple, dans Neovim avec [nvim-dap](https://github.com/mfussenegger/nvim-dap) :

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Symboles pris en charge

Le serveur de langage indexe les symboles suivants des documents ouverts :

- Classes, interfaces, énumérations et enregistrements
- Méthodes (`def`)
- Champs de classe (`val` / `var`)
- Arguments de méthode et variables locales

Ils servent à la complétion, aux symboles du document et à ceux de l'espace de travail. Ces derniers couvrent aussi les classes, les méthodes et les champs des autres fichiers du projet d'un document ouvert.

<!-- en: 9caa180455 -->
## Intégration à VSCode

Installez l'[extension Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Elle démarre `onion-lsp` quand vous ouvrez un fichier `.on`, et débogue le fichier quand vous appuyez sur F5 : le `src/` d'un projet comme `onion run`, son `tests/` comme `onion test`, et tout autre fichier comme un script. [Installation](../getting-started/installation.md#visual-studio-code) explique comment l'obtenir.
