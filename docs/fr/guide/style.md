<!-- en: 58be0c6754 -->
# Guide de style

Comment écrire du Onion que les autres lisent sans effort. `onion fmt` s'occupe des espaces. Le reste est ici.

<!-- en: da5e860cd5 -->
## Noms

| Quoi | Comment | Exemple |
|---|---|---|
| Classe, enregistrement, interface, enum, trait | `UpperCamelCase`, un nom commun | `OrderStore` |
| Fonction, méthode, variable, paramètre | `lowerCamelCase` | `findOrder`, `lineCount` |
| Constante (`static val`), constante d'enum | `UPPER_CASE` | `MAX_RETRIES` |
| Paramètre de type | une lettre majuscule | `T`, `K`, `V` |
| Module | minuscules, avec des points | `shop.orders` |
| Fichier | minuscules ; selon son contenu, et non un fichier par classe | `orders.on` |
| Fichier de test | le même nom avec `_test` | `orders_test.on` |

- Une fonction qui répond par oui ou par non se lit comme une question : `isEmpty`, `hasNext`.
- Dans un motif, une minuscule initiale crée un nouveau nom et une majuscule compare. Respectez donc ces règles, sinon `case limit =>` ne fera pas ce qu'il semble faire.

<!-- en: 26de7d6002 -->
## Mise en page

- Indentez de 2 espaces. Limitez les lignes à 120 caractères.
- Omettez les points-virgules.
- Placez `public:` et `private:` au niveau de la classe. Les membres situés avant le premier sont privés.
- Écrivez une seule expression courte après `=`. Utilisez des accolades pour tout ce qui est plus long.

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
## Choisir la forme simple

| Situation | Écrivez |
|---|---|
| Une valeur qui ne change pas | `val`. N'utilisez `var` que si vous réaffectez |
| Le type est évident d'après le côté droit | `val name = "ann"`, sans le type |
| Une fonction publique | Les types de ses paramètres et de retour, toujours |
| Des données | Un `record`, pas une classe avec des champs |
| Une sorte parmi plusieurs | Une `sealed interface` ou un `enum` avec `case`, et `match` |
| Transformer une liste en une autre | `map`, `filter`, `fold` |
| Faire quelque chose pour chaque élément | `foreach` |
| Une fonction auxiliaire sans état | Une fonction de premier niveau, pas une classe de méthodes `static` |
| Du texte contenant des valeurs | `"#{name}: #{count}"`, pas `+` |

<!-- en: 7fff87fb20 -->
## Valeurs absentes et erreurs

| Situation | Écrivez |
|---|---|
| Une valeur peut manquer, et l'appelant sait pourquoi | Renvoyez `T?` |
| L'appelant doit savoir ce qui s'est mal passé | Renvoyez `Result[T, E]` |
| Lire quelque chose de l'extérieur | Un shape, qui renvoie un `Outcome` avec toutes les raisons |
| Le programme lui-même est faux, ou ne peut pas continuer | `throw` |

- N'utilisez `!!` que là où vous pouvez dire pourquoi la valeur est présente. Le plus souvent, `?:`, `?.` ou `if x != null` convient mieux.
- Interceptez l'exception que vous savez traiter. Un `catch e: Exception` a sa place au bord du programme, là où il est journalisé.
- Ne laissez jamais un `catch` vide.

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
## Projets

- **Commencez chaque fichier par un `module`** dès que le projet en compte plus que quelques-uns. Deux fichiers ayant une classe du même nom n'entrent alors pas en conflit.
- **Découpez par sujet :** `shop.orders`, `shop.billing`. Pas par nature, comme `models` et `utils`.
- **Passez ce dont une classe a besoin** à son constructeur : la base de données, l'horloge. Les tests peuvent alors [le remplacer](testing.md#replace-what-a-test-cannot-use).
- **Gardez `src/main.on` court.** Il lit les réglages, assemble les parties et les démarre.
- **`internal`** cache un membre ou une classe aux autres modules.

<!-- en: 06d4d2e255 -->
## Commentaires

- Dites pourquoi, pas quoi. Le quoi, c'est le code qui le dit.
- `/** ... */` devant une classe ou une fonction publique constitue sa documentation. `onion doc` et l'éditeur l'affichent. La première phrase doit se suffire à elle-même.

<!-- en: 9a5adedeaa -->
## Laisser les outils vérifier

```bash
onion fmt                         # tidy the spacing of src/ and tests/
onion fmt --check                 # in CI: fail if something is not tidy
onion check --deny-warnings       # treat every warning as an error
```

Corrigez un avertissement plutôt que de le cacher. Là où il se trompe, désactivez seulement cette sorte avec `--Wno` et son code.

<!-- en: 7cbbafe8aa -->
## Étapes suivantes

- [Tests](testing.md)
- [Sûreté face à null](null-safety.md)
- [Classes et objets](classes-and-objects.md)
