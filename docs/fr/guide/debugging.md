<!-- en: 6e6b808c1d -->
# Débogage

Commencez par ce que dit le rapport d'erreur. Ensuite, affichez des valeurs ; n'arrêtez le programme avec un débogueur qu'en dernier.

<!-- en: cd37de43b2 -->
## Lire le rapport

Un script nomme la ligne qui a échoué et la montre. `onion run` aussi, avec les appels qui y ont mené :

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Vous avez lancé | Pour la trace complète |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | la ligne en échec est dans le rapport ; `--verbose` montre aussi ce que les tests ont affiché |
| `java -jar app.jar` | elle est toujours affichée |

Dans une trace, cherchez vos propres fichiers :

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Les fonctions de `cart.on` sont dans la classe `cartMain`. Le code d'une lambda a sa propre classe, comme `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Afficher et journaliser

- **`println(x)`** est le plus rapide. Les enregistrements, listes et maps montrent leur contenu.
- **`Log::debug("cache", ["size": n])`** peut rester dans le programme. Il n'affiche rien sans `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Demander un type

Quand le compilateur n'est pas d'accord avec vous sur un type, interrogez-le. `:type` dans le REPL n'exécute pas le code :

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Un éditeur équipé du [serveur de langage](../tools/language-server.md) l'affiche quand vous pointez un nom.

<!-- en: 3df8af2856 -->
## Voir les variables sans avancer pas à pas

`onion debug` exécute le programme une fois et écrit un rapport. Personne n'a besoin de rester devant un débogueur : cela convient à un agent IA, à un journal et aux urgences. Une exception est accompagnée des variables de chaque appel :

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Pour voir comment une valeur a été obtenue, suivez une fonction. Chaque ligne montre ce qu'elle a changé :

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Vous voulez | Option |
|---|---|
| Les variables à une ligne ou dans une fonction | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Seulement le passage intéressant | `--at "7 if sum > 100"` |
| Quelques expressions au lieu de toutes les variables | `--at 7 --show "i.name()" --show "sum / 2"` |
| Toutes les lignes d'une fonction | `--trace total` |
| Aussi les exceptions que le programme intercepte | `--caught` |
| Plus que les 5 premiers passages à un endroit | `--hits 50` |
| Une réponse avant 60 secondes | `--timeout 5` |

- **Cela fonctionne avec** un script, avec un projet par `onion debug run -- <arguments>`, et avec ses tests par `onion debug test <name>`. Les options se placent avant ces mots.
- **Un programme qui ne se termine pas** est arrêté à la limite. Le rapport dit alors où se trouve chaque thread, avec ses variables, et, en cas d'interblocage, qui détient le verrou.
- **Ce que le programme affiche** apparaît à sa place entre les arrêts, après `out|` ou `err|`. D'une longue sortie, seules les premières et les dernières lignes sont gardées.
- **Montrer une valeur** exécute son `toString()`. Un `--show` ou un `if` peut aussi appeler les méthodes du programme.
- **Le code de sortie** est `0` quand le programme a pu être exécuté. Celui du programme lui-même est à la dernière ligne.

<!-- en: 10c394a06e -->
## S'arrêter à une ligne

Dans VS Code avec l'[extension Onion](../tools/language-server.md#vscode-integration), cliquez dans la marge à côté de la ligne et appuyez sur F5. Le programme s'y arrête et montre ses variables.

D'autres éditeurs compatibles avec le Debug Adapter Protocol, comme Neovim ou Emacs, peuvent faire de même. [Configurez-les](../tools/language-server.md#debugging) avec `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Avec jdb

Tout débogueur JVM peut arrêter un programme Onion et montrer ses variables. Démarrez le programme de sorte qu'il en attende un :

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Connectez-vous depuis un autre terminal. `jdb` est fourni avec le JDK :

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Commande | Effet |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | pose un point d'arrêt, par ligne ou par méthode |
| `locals`, `print i` | montre les variables, ou une seule valeur |
| `next`, `step`, `cont` | va à la ligne suivante, entre dans un appel ou continue |
| `catch java.lang.IllegalArgumentException` | s'arrête là où elle est levée |

- Pour un jar, passez la même option à Java : `java -agentlib:jdwp=... -jar app.jar`.
- Lancez `unset ONION_JAVA_OPTS` quand vous avez fini. Sinon, chaque commande `onion` attendra un débogueur.
- **Gardez l'adresse `127.0.0.1`.** Quiconque peut atteindre le port peut exécuter du code en votre nom.

<!-- en: 6fdef30d5e -->
## Un programme bloqué ou lent

Les outils du JDK fonctionnent sur un programme Onion en cours d'exécution :

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` nomme vos fonctions et vos lignes, comme une trace. Lancez-le deux fois, à quelques secondes d'intervalle : la ligne présente les deux fois est celle où le programme attend.

Pour voir où passe le temps, enregistrez l'exécution avec Flight Recorder et ouvrez le fichier dans [JDK Mission Control](https://jdk.java.net/jmc/) :

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Pour chronométrer une seule partie, utilisez `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Seulement en production

- Journalisez avec des champs, pour pouvoir chercher : `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` donne à chaque requête un `id`. La ligne d'une exception porte le même.
- [En production](production.md) traite des journaux, des métriques et des contrôles de santé.

<!-- en: e5c4aa8ce5 -->
## Le compilateur se trompe

S'il plante, ou si un programme fait autre chose que ce que dit son code, c'est un bug d'Onion. Raccourcissez le programme autant que possible et [signalez-le](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Étapes suivantes

- [Lanceur de scripts](../tools/script-runner.md) - Toutes les options d'`onion`
- [Codes d'erreur](../reference/error-codes.md) - Ce que signifie une erreur de compilation
