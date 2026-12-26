<!-- en: 3e830ef17f -->
# Guia de desenvolvimento

Como mudar o compilador, a biblioteca ou a documentação, e como conferir a mudança.

<!-- en: c6144136c5 -->
## Primeiros passos

<!-- en: 7d19e7915b -->
### Pré-requisitos

- JDK 17 ou posterior
- Git
- Um editor de texto. A extensão do VS Code em `vscode-onion/` colore os arquivos `.on`

<!-- en: f915ecbf92 -->
### Clonar o repositório

```bash
git clone https://github.com/onion-lang/onion.git
cd onion
```

<!-- en: a8f178ac89 -->
### Construir o projeto

```bash
./build.on build
```

Isso baixa as dependências e constrói o compilador em `target/standalone/dist`. No Windows, execute `java -jar bootstrap/seed/onion-seed.jar build.on build`. [Compilar a partir do código-fonte](building.md) lista todas as tarefas.

<!-- en: 0beceb94d8 -->
## Estrutura do projeto

```
onion/
├── build.on                 # The build, an Onion script
├── bootstrap/seed/          # The compiler that starts the build
├── src/
│   ├── main/
│   │   ├── onion/           # Trees, scanner, standard library and other early sources
│   │   └── onion-late/      # Compiler phases, CLI entry points and other late sources
│   └── test/
│       ├── onion/
│       │   ├── src/         # Shared test helpers
│       │   └── tests/       # Test suites, *_test.on
│       └── run/             # Programs the tests use
├── batteries/               # Optional libraries
├── tools/site/              # The documentation site generator
├── run/                     # Example Onion programs
└── docs/                    # Documentation
```

<!-- en: e6944ed08e -->
## Fluxo de desenvolvimento

<!-- en: 36218d9ec0 -->
### 1. Crie um branch para a mudança

```bash
git checkout -b feature/my-new-feature
```

<!-- en: 4b9ec5e013 -->
### 2. Faça as mudanças

Escreva em Onion as mudanças do compilador e os testes. Adicione um teste que falhe sem a sua mudança.

<!-- en: febd6eea24 -->
### 3. Faça o build

```bash
./build.on build
```

<!-- en: 12e523e77c -->
### 4. Execute os testes

Enquanto trabalha, [execute as suítes em que você mexeu](building.md#one-suite). Antes de abrir um PR, execute tudo:

```bash
./build.on test
```

<!-- en: 7077923d57 -->
### 5. Teste manualmente

```bash
# Run a script
target/standalone/dist/bin/onion run/Hello.on

# Or compile it to class files
target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 6f791bd859 -->
### 6. Siga o estilo

Siga o código ao redor: 2 espaços de recuo e linhas de até 120 caracteres.

<!-- en: 4a5fb4daa1 -->
### 7. Faça o commit das mudanças

```bash
git add .
git commit -m "fix(server): answer HEAD for a file"
```

<!-- en: ccaa147498 -->
### 8. Envie o branch e crie o PR

```bash
git push origin feature/my-new-feature
```

Depois crie um Pull Request no GitHub.

<!-- en: 93e0241dcd -->
## Tarefas comuns de desenvolvimento

<!-- en: 567ef6380b -->
### Modificar o analisador sintático

Altere o arquivo que contém a regra, em `src/main/onion-late/onion/compiler/parser/`. Depois faça o build e execute `FastPathParserParity_test.on` e `ErrorRecoveryParity_test.on`.

<!-- en: e15621b8b6 -->
### Adicionar um recurso à linguagem

1. Altere o arquivo de `parser/` que contém a regra.
2. Altere `AST.on` e, se necessário, `TypedAST.on`.
3. Altere a verificação de tipos em `Typing.on` e `typing/`.
4. Altere a geração de bytecode em `backend/BytecodeGenerationPhase.on` e `backend/asm/`.
5. Adicione testes e execute `./build.on test-bootstrap`.

Antes de usar uma sintaxe nova no próprio compilador, construa um compilador que a aceite e renove a semente com `./build.on update-seed`.

<!-- en: 6a46ef35d0 -->
### Adicionar um teste

Crie `src/test/onion/tests/MyFeature_test.on`. O build executa todos os arquivos `*_test.on` desse diretório.

```onion
import { regression.ShellSuite }

class MyFeatureSpec extends ShellSuite {
public:
  def this {
    test("returns the result of main") {
      val source = """
class Answer {
public:
  static def main(args: String[]): Int = 42
}
"""
      assertSuccess(42, runScript(source, "Answer.on"))
    }

    test("rejects a String where an Int is expected") {
      val codes = errorCodes("val x: Int = \"hello\"", "Wrong.on", 10)
      assert(codes.contains("E0000"), codes.toString())
    }
  }
}

new MyFeatureSpec().run()
```

Construa o compilador e depois execute o teste:

```bash
cd src/test/onion
bin=../../../target/standalone/dist/bin
$bin/onionc -d ../../../target/test-helpers src/*.on
$bin/onion -classpath ../../../target/test-helpers tests/MyFeature_test.on
```

<!-- en: 9169eb11fc -->
### Depurar o compilador

Veja o que uma fase produziu:

| Comando | O que mostra |
|---|---|
| `onionc --dump-ast file.on` | A árvore depois da análise sintática |
| `onionc --dump-typed-ast file.on` | Um resumo da árvore depois da verificação de tipos |
| `onionc --profile-compile file.on` | O tempo que cada fase levou |
| `javap -c -p Name.class` | O bytecode |

Um erro com o código `I0000` é um bug do compilador. A mensagem informa a fase que falhou.

Você também pode conectar um depurador da JVM. Isto espera por um na porta 5005:

```bash
ONION_JAVA_OPTS=-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005 \
  target/standalone/dist/bin/onionc -d /tmp run/Hello.on
```

<!-- en: 1079f1f0d1 -->
## Organização do código

[Arquitetura do compilador](../reference/compiler-architecture.md) percorre as fases uma a uma e informa os arquivos de cada uma.

<!-- en: 966372983f -->
## Estratégia de testes

Os testes são classes Onion baseadas em `onion.test.FunSuite`. As classes auxiliares em `src/test/onion/src` a estendem:

| Estenda | Para testar |
|---|---|
| `ShellSuite` | O que um programa retorna (`runScript`) ou imprime (`captureScript`) |
| `CompilerSuite` | Diagnósticos: `errorCodes`, `errorMessages`, `errors` |
| `HintSuite` | Uma dica nas mensagens em inglês e em japonês |
| `CliSuite` | Uma ferramenta de linha de comando |
| `CorpusSuite` | Arquivos deste repositório, como `run/` e `docs/` |

As mensagens de erro seguem a localidade, e a CI roda a suíte em inglês e em japonês. Verifique códigos de erro como `E0000`, não o texto da mensagem.

A execução completa também compila os programas de exemplo e os exemplos da documentação.

<!-- en: 060d66a4f3 -->
## Documentação

<!-- en: db6d50f783 -->
### Documentação do código

Use comentários de documentação nas APIs públicas do Onion.

```onion
/** Return generated classes or diagnostics for the given files. */
def compile(fileNames: String[]): CompilationOutcome = compileDetailed(fileNames).toOutcome()
```

<!-- en: 0c598335f6 -->
### Documentação para o usuário

Altere a página em `docs/` e a página japonesa em `docs/ja/` no mesmo PR. Dê um exemplo de código onde ele ajudar; os testes o compilam.

<!-- en: 966f6ea5e7 -->
### Traduções

Edite a página em inglês e a japonesa, e não mexa nos outros idiomas. Eles seguem o inglês seção por seção:

- Cada seção traduzida indica o texto em inglês de que foi feita: `<!-- en: 0123456789 -->`.
- Quando a seção em inglês muda, o site mostra ali o novo texto em inglês.
- Assim, uma tradução nunca fica desatualizada e nunca trava o seu PR.

Compile uma vez a ferramenta do site e use o comando `translate` dela:

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
alias site='java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main'
site translate                                # what is left to translate, by language
site translate es                             # put the new English text into the Spanish pages
site translate es guide/shapes.md             # start a new page
site build                                    # check and write the site
```

1. `translate` marca com `todo` cada seção a traduzir: `<!-- en: 0123456789 todo -->`.
2. Traduza o texto abaixo da marca e apague a palavra `todo`. Mantenha o resto da marca.
3. Deixe como estão o código, os links e os níveis dos títulos. Os comentários no código podem ser traduzidos. `site build` avisa sobre qualquer outra diferença.

**Um idioma novo** precisa de três coisas: seu código em `translations` no `docs/site.json`, um `docs/<code>/language.json` com o nome, as palavras do menu e os títulos das páginas, e um `docs/<code>/index.md`.

<!-- en: 5eba3c031f -->
## Commits e Pull Requests

[CONTRIBUTING.md](https://github.com/onion-lang/onion/blob/main/CONTRIBUTING.md) explica como nomear um commit, do que um Pull Request precisa e o que acontece com ele. Informe um problema de segurança como diz o [SECURITY.md](https://github.com/onion-lang/onion/blob/main/SECURITY.md), nunca em uma issue.

<!-- en: fe87a5f758 -->
## Processo de lançamento

[RELEASING.md](../RELEASING.md) lista os passos.

<!-- en: 28b031ee7a -->
## Próximos passos

- [Compilar a partir do código-fonte](building.md) - Instruções detalhadas de build
- [Arquitetura do compilador](../reference/compiler-architecture.md) - O interior do compilador
- [Especificação da linguagem](../reference/specification.md) - Detalhes da linguagem
