<!-- en: ca492e4406 -->
# Coloration syntaxique

Deux outils colorent le code Onion. Tous deux suivent l'analyseur syntaxique du compilateur.

| Quoi | Fichier | D'où viennent les mots-clés |
|---|---|---|
| **Source de référence** | `TokenKinds.on` et l'analyseur syntaxique (`src/main/onion-late/onion/compiler/parser/`) | le compilateur |
| Ce site de documentation | `tools/site/src/Highlighter.on` | mots-clés stricts et littéraux tirés de l'analyseur lexical du compilateur ; mots-clés contextuels énumérés à la main |
| Grammaire TextMate, pour VS Code et d'autres éditeurs | `vscode-onion/syntaxes/onion.tmLanguage.json` | énumérés à la main |

- Un **mot-clé strict** est un mot que l'analyseur lexical lit toujours comme un mot-clé, tel que `class`.
- Un **mot-clé contextuel** n'est un mot-clé qu'à une seule position, tel que `tool` ou `shape`. Partout ailleurs, c'est un nom ordinaire.

<!-- en: d0aca29e08 -->
## Ajouter un mot-clé

1. Ajoutez un mot-clé strict à `TokenKinds.on`, ou un mot-clé contextuel au fichier de l'analyseur qui le lit.
2. Ajoutez-le à `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Ajoutez aussi un mot-clé contextuel à `isSoftKeyword` dans `tools/site/src/Highlighter.on`.
4. Construisez, puis [exécutez](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Ne colorez un mot-clé contextuel que là où l'analyseur l'accepte : `val shape = 1` doit rester sans couleur. Dans la grammaire TextMate, utilisez une anticipation telle que `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Gardez les règles de mots-clés de TextMate avant celle des chaînes préfixées. Le compilateur lit `return"x"` comme un mot-clé et une chaîne, pas comme un appel à `return`.

Le site utilise l'analyseur lexical du compilateur d'amorçage. Un nouveau mot-clé strict y prend sa couleur après le prochain `./build.on update-seed`.

<!-- en: 459d8782f4 -->
## Le test de décalage

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` lit les mots-clés dans l'analyseur syntaxique et échoue quand :

- il manque un mot-clé à la grammaire TextMate, ou elle en garde un que l'analyseur a abandonné ;
- il manque à la grammaire TextMate les chaînes brutes, `|>` ou les noms entre accents graves ;
- il manque au site un mot-clé contextuel.

<!-- en: 3f9c037110 -->
## Construire la documentation

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Le site est écrit dans `site/`. Pour l'afficher, utilisez le serveur web du JDK 18 ou ultérieur :

```bash
jwebserver -d "$PWD/site"
```

La construction échoue, et nomme le fichier, quand elle trouve :

- un lien rompu ;
- une page absente de la navigation dans `docs/site.json` ;
- un bloc de code `onion` que l'analyseur lexical du compilateur ne peut pas lire ;
- un bloc de code dont le nom de langage est inconnu.

`./build.on test-scripts` et `.github/workflows/docs.yml` font les mêmes vérifications.

<!-- en: d0a68d1d7a -->
## GitHub

Les blocs de code `onion` n'ont pas de couleur sur github.com, et ce dépôt ne peut rien y changer. GitHub ne colore que les langages de [github-linguist](https://github.com/github-linguist/linguist), qui exige au moins 2000 fichiers répartis dans de nombreux dépôts.

Les fichiers `.on`, eux, sont colorés. `.gitattributes` demande à GitHub de les afficher comme du Scala, dont la syntaxe est proche, et les écarte des statistiques de langages :

```
*.on linguist-language=Scala linguist-detectable=false
```

Les mots communs, comme `def`, `val` et `class`, ressortent bien. Les mots propres à Onion, comme `conforms` et `foreach`, restent sans couleur.

Gardez l'étiquette `onion` sur les blocs de code. Les tests qui compilent les exemples de la documentation les trouvent grâce à elle.
