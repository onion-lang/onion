<!-- en: aa765fafcc -->
# Macros

Une macro, en Onion, est une **définition de syntaxe**. Elle dit à quoi ressemble l'utilisation, quel type a chaque partie et ce que l'ensemble signifie. Vous pouvez vous en servir sans savoir en quoi elle se développe.

```onion
// timing.on
module timing
import { java.time.Duration }

syntax(seconds) n:Expr[Int] "s" : Duration = Duration::ofSeconds(n as Long)

syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = {
  val start = System::nanoTime()
  val result: T = body
  if System::nanoTime() - start > limit.toNanos() { println("too slow") }
  result
}
```

```onion
// main.on
import syntax { timing.* }

val t = 1s
within!(t.plus(2s)) { println("working") }
```

Lancez-le avec `onion main.on` : le module `timing` est trouvé dans `timing.on`, à côté.

<!-- en: eb071df627 -->
## Lire une définition

`syntax(NAME)[T] PATTERN : RESULT = TEMPLATE`

| Partie | Signification |
|---|---|
| `NAME` | nomme la syntaxe, pour `import syntax` et pour d'autres motifs |
| `[T]` | paramètres de type, déduits à chaque utilisation |
| `PATTERN` | l'aspect exact d'une utilisation |
| `RESULT` | le type d'une utilisation |
| `TEMPLATE` | l'expression qu'elle représente |

Dans un motif, `name:Kind` est une variable et `"word"` s'écrit tel quel.

| Sorte | Accepte |
|---|---|
| `Expr[T]` | une expression de type `T`, évaluée une seule fois |
| `Literal[T]` | un littéral de type `T` |
| `Type[T]` | un type, sous forme de `Class[T]` : `make!(User)` |
| `Name` | un nouveau nom, donné au bloc par `with` |
| `Block[T]` | un `{ ... }` dont la valeur est de type `T` |
| `Loop[T]` | un `{ ... }` que le modèle exécute dans une boucle : `break` et `continue` agissent sur cette boucle |
| le nom d'une syntaxe | cette forme uniquement : `limit:seconds` accepte `1s`, pas une variable |

Il y a deux formes d'utilisation :

- **Une expression et un mot**, comme `1s` ou `500ms`. C'est une expression ordinaire, prioritaire sur `+`. Les deux tiennent sur une même ligne.
- **`name!( ... )`**, suivi d'un bloc quand le motif en comporte un.

<!-- en: 406e154b9b -->
## Blocs

Ajoutez une deuxième syntaxe à `timing.on`. Elle relance son bloc quand celui-ci lève une exception :

```onion
syntax(retry)[T] retry!(n:Expr[Int] "times") body:Block[T] : T = {
  var result: T = null
  var done = false
  var left = n
  while !done {
    left -= 1
    try {
      result = body
      done = true
    } catch e: Exception {
      if left <= 0 { throw e }
    }
  }
  result
}
```

`return`, `break` et `continue` dans un bloc agissent sur **votre** code, et non sur le modèle :

```onion
import syntax { timing.retry }

def load(path: String): String {
  retry!(3 times) { return Files::readText(path) }
  return ""
}
```

`with` donne au bloc une variable portant le nom choisi par l'utilisateur :

```onion
syntax(eachLine) eachLine!(line:Name "in" text:Expr[String]) body:Loop[void] with line:String : void = {
  foreach line in text.split("\n") { body }
}
```

```onion
eachLine!(row in "a\nb") { println(row) }
```

Les noms d'un modèle et ceux du lieu d'utilisation n'entrent jamais en conflit, même s'ils sont identiques.

<!-- en: c685e07f86 -->
## Erreurs

Une mauvaise utilisation est une erreur à l'endroit où vous l'avez écrite, avant tout développement :

| Écrit | Erreur |
|---|---|
| `"3"s` | E0123 : Expr[Int] attendu, mais ceci est Literal[String] |
| `retry!(3 time) { }` | E0123 : "times" attendu, mais ceci est `time` |
| `println(1s)` sans l'importation | E0124, avec la ligne à ajouter |

Une définition peut ajouter son propre message. Les définitions de même nom sont essayées de haut en bas :

```onion
syntax(within)[T] within!(limit:Literal[Int]) body:Block[T] : T = error("Write a unit: 3s or 500ms.")
syntax(within)[T] within!(limit:Expr[Duration]) body:Block[T] : T = body
```

`within!(3) { ... }` répond maintenant « Write a unit: 3s or 500ms. » (E0127).

<!-- en: a3422decaa -->
## Examiner ce qui a été écrit

Un modèle peut choisir selon le type syntaxique d'un argument. Le choix se fait à la compilation :

```onion
syntax(seconds) n:Expr[Int] "s" : Duration = n match {
  case k: Literal[Int] if k.value < 0 => error("Write 0 or more seconds.")
  case _ => Duration::ofSeconds(n as Long)
}
```

- Un cas nomme `Literal[T]`, `Name` ou une syntaxe : `case t: seconds =>`.
- Une garde `if` compare la valeur du littéral. Elle ne peut pas appeler vos fonctions.
- `case _` est obligatoire. Une branche égale à `error("...")` refuse l'utilisation (E0127).

`x.text` est le texte source d'un argument :

```onion
syntax(expect) expect!(cond:Expr[Boolean]) : void =
  if !cond { throw new AssertionError("failed: " + cond.text) }
```

`expect!(xs.size == 3)` échoue avec « failed: xs.size == 3 ».

<!-- en: a477da1841 -->
## Importer

- `import syntax { timing.seconds }` apporte une syntaxe, et `timing.*` les apporte toutes.
- Cette ligne se place après `import { ... }`.
- Le module `a.b` est cherché dans les fichiers que vous compilez, puis dans `a/b.on` ou `b.on` à côté du fichier qui importe, puis dans le classpath.
- Un module compilé transporte sa syntaxe ; un jar ou une dépendance de projet fonctionne donc de la même façon.
- Une syntaxe ne peut pas être utilisée dans le fichier qui la définit.
- Quand deux modules offrent la même forme, l'utiliser est une erreur (E0125). Une importation par nom l'emporte sur `.*`.

<!-- en: f8edea6e06 -->
## Règles d'une définition

Le compilateur vérifie une définition même si personne ne l'utilise (E0126, ou les erreurs de type habituelles).

- Le mot qui termine une expression est un seul identificateur. Ce ne peut pas être un suffixe numérique : `3d` est un Double.
- Un mot ou une virgule sépare deux variables.
- Un modèle ne peut utiliser ni `return`, ni `this`, ni `super`, ni une étiquette de boucle.
- Un modèle ne nomme son bloc qu'une fois. Placez-le dans une boucle pour l'exécuter à nouveau.
- Un modèle n'utilise que des membres publics, et aucune classe `internal` : il s'exécute dans d'autres modules.
- Un modèle ne peut pas lire un `val` ou un `var` de premier niveau de son fichier. Les fonctions sont permises.
- `Name` et `Type` ne figurent que dans `name!( ... )`.

<!-- en: fd6bff8b87 -->
## Dans l'éditeur

Le serveur de langage affiche le motif au survol, mène d'une utilisation à sa définition et complète les formes importées et leurs mots. Une syntaxe elle-même ne peut pas y être renommée.
