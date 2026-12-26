<!-- en: ca492e4406 -->
# Resaltado de sintaxis

Dos resaltadores dan color al código de Onion. Ambos siguen al analizador sintáctico del compilador.

| Qué | Archivo | De dónde salen las palabras clave |
|---|---|---|
| **Fuente de referencia** | `TokenKinds.on` y el analizador sintáctico (`src/main/onion-late/onion/compiler/parser/`) | el compilador |
| Este sitio de documentación | `tools/site/src/Highlighter.on` | las palabras clave estrictas y los literales, del analizador léxico del propio compilador; las contextuales, de una lista escrita a mano |
| Gramática TextMate, para VS Code y otros editores | `vscode-onion/syntaxes/onion.tmLanguage.json` | de una lista escrita a mano |

- Una **palabra clave estricta** es una palabra que el escáner siempre lee como palabra clave, como `class`.
- Una **palabra clave contextual** lo es solo en una posición, como `tool` o `shape`. En cualquier otro lugar es un nombre corriente.

<!-- en: d0aca29e08 -->
## Añadir una palabra clave

1. Añade una palabra clave estricta a `TokenKinds.on`, o una contextual al archivo del analizador que la lee.
2. Añádela a `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Añade una palabra clave contextual también a `isSoftKeyword` en `tools/site/src/Highlighter.on`.
4. Construye y después [ejecuta](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Da color a una palabra clave contextual solo donde el analizador la acepta: `val shape = 1` debe quedar sin color. En la gramática TextMate, usa una comprobación anticipada como `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Mantén las reglas de palabras clave de TextMate antes de la regla de las cadenas con prefijo. El compilador lee `return"x"` como una palabra clave y una cadena, no como una llamada a `return`.

El sitio usa el analizador léxico de la semilla. Una palabra clave estricta nueva tendrá color allí después del próximo `./build.on update-seed`.

<!-- en: 459d8782f4 -->
## La prueba de desfase

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` lee las palabras clave del analizador sintáctico y falla cuando:

- a la gramática TextMate le falta una palabra clave, o conserva una que el analizador ya eliminó;
- a la gramática TextMate le faltan las cadenas sin procesar, `|>` o los nombres entre acentos graves;
- al sitio le falta una palabra clave contextual.

<!-- en: 3f9c037110 -->
## Construir la documentación

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Esto escribe el sitio en `site/`. Para verlo, usa el servidor web del JDK 18 o posterior:

```bash
jwebserver -d "$PWD/site"
```

La construcción falla, y nombra el archivo, cuando encuentra:

- un enlace roto;
- una página que falta en la navegación de `docs/site.json`;
- un bloque de código `onion` que el analizador léxico del compilador no puede leer;
- un bloque de código con un nombre de lenguaje desconocido.

`./build.on test-scripts` y `.github/workflows/docs.yml` hacen las mismas comprobaciones.

<!-- en: d0a68d1d7a -->
## GitHub

Los bloques de código `onion` no tienen color en github.com, y este repositorio no puede cambiarlo. GitHub solo resalta los lenguajes que están en [github-linguist](https://github.com/github-linguist/linguist), que exige al menos 2000 archivos repartidos en muchos repositorios.

Los archivos `.on` sí tienen color. `.gitattributes` le dice a GitHub que los muestre como Scala, cuya sintaxis es parecida, y los deja fuera de las estadísticas de lenguajes:

```
*.on linguist-language=Scala linguist-detectable=false
```

Las palabras comunes, como `def`, `val` y `class`, salen bien. Las que son solo de Onion, como `conforms` y `foreach`, quedan sin color.

Mantén la etiqueta `onion` en los bloques de código. Las pruebas que compilan los ejemplos de la documentación los encuentran por esa etiqueta.
