<!-- en: ca492e4406 -->
# Realce de sintaxe

Dois realçadores colorem o código Onion. Ambos seguem o analisador sintático do compilador.

| O quê | Arquivo | De onde vêm as palavras-chave |
|---|---|---|
| **Fonte de referência** | `TokenKinds.on` e o analisador sintático (`src/main/onion-late/onion/compiler/parser/`) | o compilador |
| Este site de documentação | `tools/site/src/Highlighter.on` | palavras-chave rígidas e literais, do analisador léxico do próprio compilador; palavras-chave contextuais, de uma lista feita à mão |
| Gramática TextMate, para o VS Code e outros editores | `vscode-onion/syntaxes/onion.tmLanguage.json` | de uma lista feita à mão |

- Uma **palavra-chave rígida** é uma palavra que o scanner sempre lê como palavra-chave, como `class`.
- Uma **palavra-chave contextual** só é palavra-chave em uma posição, como `tool` ou `shape`. Em qualquer outro lugar, é um nome comum.

<!-- en: d0aca29e08 -->
## Adicionar uma palavra-chave

1. Adicione uma palavra-chave rígida a `TokenKinds.on`, ou uma contextual ao arquivo do analisador que a lê.
2. Adicione-a a `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Adicione uma palavra-chave contextual também a `isSoftKeyword` em `tools/site/src/Highlighter.on`.
4. Faça o build e depois [execute](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Dê cor a uma palavra-chave contextual só onde o analisador a aceita: `val shape = 1` deve ficar sem cor. Na gramática TextMate, use uma verificação à frente como `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Mantenha as regras de palavras-chave do TextMate antes da regra das strings com prefixo. O compilador lê `return"x"` como uma palavra-chave e uma string, não como uma chamada a `return`.

O site usa o analisador léxico da semente. Uma palavra-chave rígida nova ganha cor ali depois do próximo `./build.on update-seed`.

<!-- en: 459d8782f4 -->
## O teste de divergência

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` lê as palavras-chave do analisador sintático e falha quando:

- falta uma palavra-chave na gramática TextMate, ou ela ainda tem uma que o analisador abandonou;
- faltam na gramática TextMate as strings brutas, `|>` ou os nomes entre crases;
- falta no site uma palavra-chave contextual.

<!-- en: 3f9c037110 -->
## Construir a documentação

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Isso grava o site em `site/`. Para visualizá-lo, use o servidor web do JDK 18 ou posterior:

```bash
jwebserver -d "$PWD/site"
```

O build falha, e informa o arquivo, quando encontra:

- um link quebrado;
- uma página ausente da navegação em `docs/site.json`;
- um bloco de código `onion` que o analisador léxico do compilador não consegue ler;
- um bloco de código com um nome de linguagem desconhecido.

`./build.on test-scripts` e `.github/workflows/docs.yml` fazem as mesmas verificações.

<!-- en: d0a68d1d7a -->
## GitHub

Os blocos de código `onion` não têm cor no github.com, e este repositório não pode mudar isso. O GitHub só colore as linguagens do [github-linguist](https://github.com/github-linguist/linguist), que exige pelo menos 2000 arquivos em muitos repositórios.

Já os arquivos `.on` têm cor. `.gitattributes` diz ao GitHub para mostrá-los como Scala, cuja sintaxe é parecida, e os deixa fora das estatísticas de linguagens:

```
*.on linguist-language=Scala linguist-detectable=false
```

As palavras em comum, como `def`, `val` e `class`, saem certas. As que só existem no Onion, como `conforms` e `foreach`, ficam sem cor.

Mantenha a etiqueta `onion` nos blocos de código. Os testes que compilam os exemplos da documentação os encontram por ela.
