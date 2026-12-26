<!-- en: ca492e4406 -->
# 구문 강조

두 가지 강조기가 Onion 코드에 색을 입힙니다. 둘 다 컴파일러의 파서를 따릅니다.

| 대상 | 파일 | 키워드의 출처 |
|---|---|---|
| **기준이 되는 원본** | `TokenKinds.on`과 파서(`src/main/onion-late/onion/compiler/parser/`) | 컴파일러 |
| 이 문서 사이트 | `tools/site/src/Highlighter.on` | 하드 키워드와 리터럴은 컴파일러의 어휘 분석기에서, 소프트 키워드는 손으로 작성한 목록에서 |
| VS Code와 다른 편집기를 위한 TextMate 문법 | `vscode-onion/syntaxes/onion.tmLanguage.json` | 손으로 작성한 목록 |

- **하드 키워드**는 `class`처럼 스캐너가 언제나 키워드로 읽는 단어입니다.
- **소프트 키워드**는 `tool`이나 `shape`처럼 한 위치에서만 키워드인 단어입니다. 다른 곳에서는 평범한 이름입니다.

<!-- en: d0aca29e08 -->
## 키워드 추가하기

1. 하드 키워드는 `TokenKinds.on`에, 소프트 키워드는 그것을 읽는 파서 파일에 추가합니다.
2. `vscode-onion/syntaxes/onion.tmLanguage.json`에 추가합니다.
3. 소프트 키워드는 `tools/site/src/Highlighter.on`의 `isSoftKeyword`에도 추가합니다.
4. 빌드한 다음 `SyntaxHighlightingDrift_test.on`을 [실행](building.md#one-suite)합니다.

소프트 키워드는 파서가 받아들이는 곳에서만 색을 입히세요. `val shape = 1`에는 색이 없어야 합니다. TextMate 문법에서는 `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()` 같은 전방 탐색을 사용하세요.

TextMate 문법에서는 키워드 규칙을 접두사가 붙은 문자열의 규칙보다 앞에 두세요. 컴파일러는 `return"x"`를 `return` 호출이 아니라 키워드와 문자열로 읽습니다.

사이트는 시드에 들어 있는 어휘 분석기를 사용합니다. 새 하드 키워드는 다음 `./build.on update-seed` 이후에 사이트에서 색이 입혀집니다.

<!-- en: 459d8782f4 -->
## 불일치 테스트

`src/test/onion/tests/SyntaxHighlightingDrift_test.on`은 파서에서 키워드를 읽고, 다음 경우에 실패합니다.

- TextMate 문법에 키워드가 빠져 있거나, 파서에서 없어진 키워드가 남아 있을 때
- TextMate 문법에 원시 문자열, `|>`, 백틱으로 감싼 이름이 빠져 있을 때
- 사이트에 소프트 키워드가 빠져 있을 때

<!-- en: 3f9c037110 -->
## 문서 빌드하기

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

사이트는 `site/`에 저장됩니다. 미리 보려면 JDK 18 이상에 들어 있는 웹 서버를 사용하세요.

```bash
jwebserver -d "$PWD/site"
```

다음을 발견하면 빌드는 파일 이름을 알려 주고 실패합니다.

- 깨진 링크
- `docs/site.json`의 내비게이션에 없는 페이지
- 컴파일러의 어휘 분석기가 읽지 못하는 `onion` 코드 블록
- 언어 이름을 알 수 없는 코드 블록

`./build.on test-scripts`와 `.github/workflows/docs.yml`도 같은 검사를 합니다.

<!-- en: d0a68d1d7a -->
## GitHub

github.com에서는 `onion` 코드 블록에 색이 없으며, 이 저장소에서 바꿀 수 없습니다. GitHub는 [github-linguist](https://github.com/github-linguist/linguist)에 있는 언어만 강조하고, 등록하려면 여러 저장소에 걸쳐 파일이 2000개 이상 있어야 합니다.

`.on` 파일에는 색이 있습니다. `.gitattributes`가 GitHub에 구문이 비슷한 Scala로 표시하라고 알리고, 언어 통계에서는 제외합니다.

```
*.on linguist-language=Scala linguist-detectable=false
```

`def`, `val`, `class`처럼 공통된 단어는 제대로 표시됩니다. `conforms`, `foreach`처럼 Onion에만 있는 단어에는 색이 없습니다.

코드 블록의 태그는 `onion`으로 유지하세요. 문서의 예제를 컴파일하는 테스트가 이 태그로 예제를 찾습니다.
