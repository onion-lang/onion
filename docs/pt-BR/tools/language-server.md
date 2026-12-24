<!-- en: 2fb110bd4e -->
# Servidor de linguagem (`onion-lsp`)

O servidor de linguagem do Onion oferece recursos de IDE para arquivos `.on`. A extensão do VSCode (`vscode-onion/`) o usa, e ele pode ser integrado a qualquer editor compatível com o Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Iniciar o servidor

```bash
onion-lsp
```

O servidor se comunica por stdin/stdout usando LSP.

<!-- en: 417a3a7431 -->
## Recursos disponíveis

| Recurso | Descrição |
|---------|-------------|
| Diagnósticos | Erros e avisos de compilação enquanto você digita, para o projeto inteiro |
| Informação ao passar o cursor | A declaração, o tipo inferido e o comentário de documentação de um nome; documentação de palavras-chave e tipos embutidos |
| Ir para a definição | Salta para o que um nome designa, em qualquer arquivo do projeto |
| Localizar referências | Todos os usos de um nome no projeto, incluindo os testes |
| Realces | Os outros usos, no arquivo, do nome sob o cursor |
| Autocompletar | Membros depois de `.`, `?.` e `::`; nos demais lugares, palavras-chave, itens embutidos, módulos e símbolos do usuário |
| Símbolos do documento | Estrutura de classes, interfaces, métodos, enums, registros e campos |
| Símbolos do espaço de trabalho | Procura símbolos nos documentos abertos e em seus projetos |
| Ajuda de assinatura | Assinaturas de métodos enquanto você digita uma chamada |
| Renomear símbolo | Renomeia o que está sob o cursor em todos os arquivos do projeto |
| Correções rápidas | Correções para um erro, como acrescentar uma importação |
| Dicas embutidas | Tipos inferidos e nomes de parâmetros, mostrados no texto |
| Formatação | Normaliza os espaços, com a mesma implementação de `onion fmt` |
| Tokens semânticos | Colore cada identificador conforme o que o documento declara que ele é |

<!-- en: c9dce5a45a -->
### Diagnósticos do projeto

Um arquivo com um `onion.toml` em um diretório acima é verificado junto com todos os arquivos de `src/`, como `onion build` os compila. Não é preciso salvar nem construir nada antes.

- Um documento aberto no editor conta com o texto ainda não salvo, inclusive arquivos novos.
- Quando você renomeia um método em um arquivo, os que ainda usam o nome antigo mostram o erro. Isso inclui arquivos que você não abriu.
- Arquivos fechados mostram só erros. Os abertos mostram também avisos.
- Enquanto um arquivo não pode ser analisado, ele mostra seus erros de sintaxe. Os outros arquivos continuam usando a última versão dele que pôde ser analisada.
- Um arquivo de `tests/` é verificado contra `src/` enquanto está aberto.

A verificação roda em segundo plano, então nunca atrapalha a digitação.

<!-- en: e590ca1843 -->
### Completar membros

Depois de `.`, `?.` ou `::`, a lista traz os membros do que vem antes, e nada mais.

| Você digita | Você recebe |
|---|---|
| `s.` com uma `String` | seus métodos e os métodos de extensão de `String` |
| `xs.map { x -> x.` | os membros do tipo do elemento |
| `this.` | também os membros privados |
| `IO::`, `Color::` | métodos estáticos, campos estáticos, constantes de enum |

- Os tipos vêm do compilador, então a inferência e as verificações de null contam.
- Cada entrada mostra seus parâmetros e seu tipo: `map((Int) -> U): List[U]`.
- Um método sobrecarregado aparece uma só vez, com o número das outras sobrecargas.
- A linha pode estar incompleta, e os blocos ao redor também.
- Quando o tipo é desconhecido, a lista recorre aos métodos e campos declarados nos documentos abertos.

<!-- en: 013fe79784 -->
### Definição e informação do cursor

As duas perguntam ao compilador o que um nome designa, em vez de procurar a mesma palavra.

- `a.run()` leva ao `run` da classe de `a`, e à sobrecarga escolhida pelos argumentos.
- Uma variável local, um parâmetro ou um parâmetro de tipo leva à declaração do seu próprio escopo.
- Em um projeto, a definição pode estar em um arquivo que você não abriu.
- Um nome de biblioteca não tem definição para onde saltar. Passar o cursor mostra a assinatura.
- Passar o cursor sobre uma variável declarada sem tipo mostra o tipo que o compilador inferiu.
- Também aparece o comentário `/** … */` que está acima de uma classe, um método ou um campo.

Em código que o compilador ainda não consegue resolver, as duas recorrem às declarações de mesmo nome.

<!-- en: 4d595d9cc9 -->
### Referências

Localizar referências lista os lugares que designam a mesma coisa, e não a mesma palavra.

- Procura em `src/` e `tests/`, abertos ou não. Em um script, procura no script.
- O método de uma interface, os métodos que o implementam e suas sobrescritas contam como um só.
- Comentários e strings ficam de fora; o código de uma interpolação `#{ … }` conta.

<!-- en: 5a79cc8bb9 -->
### Renomear

Renomear troca um nome em todos os lugares onde ele designa a mesma coisa, em todos os arquivos do projeto, incluindo os testes.

- Outra variável, campo ou método de mesmo nome mantém o seu.
- O método de uma interface é renomeado junto com suas implementações e sobrescritas.
- Comentários e strings ficam como estão. O código de uma interpolação `#{ … }` é renomeado.
- Uma palavra reservada é escrita entre crases: `` `class` ``.

**O resultado é compilado antes que você o veja.** Cada nome precisa continuar significando o mesmo. Caso contrário, a troca é recusada e a mensagem diz por quê:

| Recusado quando | Exemplo |
|---|---|
| o nome novo entra em conflito, ou seria capturado | renomear `a` para `b` onde `b` é um parâmetro |
| uma biblioteca declara o nome, ou um método que ele sobrescreve | `toString` |
| um arquivo não pode ser analisado | corrija antes o erro de sintaxe |
| código com erros usa o nome de uma forma desconhecida | corrija antes o erro |

Renomear não enxerga nomes fora do código. Verifique você mesmo uma chave JSON ou YAML que `derive!` toma de um componente de registro, e uma opção de linha de comando tomada de um parâmetro.

<!-- en: c61ecfbc0d -->
### Correções rápidas

Ponha o cursor em um erro e abra a lâmpada (`Ctrl+.` no VS Code).

| Erro | Correção |
|---|---|
| um nome escrito errado | trocá-lo pelo nome parecido que a mensagem dá |
| E0003, um tipo desconhecido | importá-lo, do projeto, das dependências, da biblioteca padrão ou do JDK |
| `readText(p)`, que não é importado por padrão | escrever `Files::readText(p)` |
| E0070, um valor que pode ser null | `?.`, `?[` ou `!!` |
| E0042, um `match` em que faltam casos | acrescentar os casos |
| E0067, uma última expressão que não é retornada | acrescentar `return` |
| E0037, métodos abstratos não implementados | escrevê-los, com seus tipos e importações |

- Uma importação entra no `import { … }` do arquivo em ordem alfabética, ou cria um.
- Uma classe tem uma correção de importação para cada pacote que contém esse nome. Os pacotes do dia a dia vêm primeiro.
- Os casos e métodos acrescentados lançam `UnsupportedOperationException` até que você os escreva.

<!-- en: ea6c7a9559 -->
### Dicas embutidas

O editor mostra o que o código omite. O texto cinza não faz parte do arquivo.

| Você escreve | Você vê |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Um tipo que a linha já mostra não recebe dica: `val n = 1`, `val b = new StringBuilder()`.
- Só argumentos literais recebem o nome do parâmetro. Um nome de uma letra é omitido.
- O nome de um parâmetro único também é omitido, a menos que o literal seja `true`, `false` ou `null`.
- Um número vindo de um mapa ou de um método Java aparece como `Int`, embora possa ser null.

Para desativá-las no VS Code, defina `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Tokens semânticos

As cores do próprio editor seguem a aparência de uma palavra, então `Greeter`, `greet` e `count` parecem iguais. O servidor colore cada nome conforme o que o documento declara que ele é: classe, interface, enum, registro, método, campo ou variável local.

- **Um nome sobre o qual ele não tem certeza mantém a cor do editor.** Isso inclui uma palavra que só é chave em alguns lugares, como `conforms`.
- **Seu tema precisa dar suporte.** No VS Code, `"editor.semanticHighlighting.enabled": true` ativa o recurso com qualquer tema.

<!-- en: d3d3738f47 -->
### Formatação

O editor formata um arquivo exatamente como `onion fmt`, então um editor e uma verificação de CI sempre concordam.

- Ele ajusta os espaços da pontuação. Não muda a indentação, não move quebras de linha nem mexe em tabulações. [Por quê](project-cli.md#onion-fmt)
- Antes de mudar o arquivo, ele confere se o texto novo tem os mesmos tokens do antigo. Se não tiver, o arquivo fica como está.

<!-- en: 16588c2b2a -->
### Classpath e dependências de um script (`//> using`)

Um arquivo com um `onion.toml` em um diretório acima é validado como `onion build` o compila: com os outros arquivos-fonte do projeto e as dependências declaradas em `onion.toml`. Um arquivo sem ele é um script independente, validado contra `.` e os jars a que levam suas [diretivas `//> using dep`](script-runner.md): o mesmo analisador, a mesma resolução e o mesmo cache de `onion script.on` e `onionc`, então o editor vê o mesmo classpath que uma execução.

- **Um download nunca bloqueia o editor.** Até as bibliotecas chegarem, uma nota nas linhas das diretivas avisa disso, e os erros do script ficam retidos. Depois, o arquivo é verificado de novo.
- **Uma diretiva malformada** é um erro em sua linha e coluna, com a mensagem que `onion` e `onionc` imprimem. O resto do arquivo continua sendo validado, contra os últimos jars que o script resolveu.
- **Uma dependência que não pode ser resolvida** é um erro nas linhas das diretivas, com a mensagem da resolução, e o arquivo é validado sem ela. A falha é lembrada em vez de tentada de novo a cada tecla; salvar o arquivo tenta de novo.
- **Dentro de um projeto, as diretivas não são usadas**, porque `onion build` também não as usa; um aviso nas linhas delas diz para declarar a dependência em `onion.toml`. (`onion file.on` e `onionc file.on` ainda as leem quando recebem o arquivo diretamente.)

<!-- en: f0f09cdc5b -->
## Depuração

`onion-lsp --debug-adapter` é um depurador para editores. Ele fala o [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) por stdin/stdout. Precisa de um JDK; um ambiente Java sem o módulo `jdk.jdi` não basta.

| Você pode | Observações |
|---------|-------|
| Parar em uma linha | também só quando uma condição vale (`count > 10`), ou escrever uma mensagem (`count is {count}`) sem parar |
| Parar em uma exceção | por padrão, em uma não capturada; se você pedir, também nas capturadas |
| Avançar passo a passo | por cima, para dentro e para fora. A biblioteca padrão e as classes do Java são atravessadas sem parar, mas uma lambda chamada por elas, não |
| Ver variáveis | registros, listas e mapas mostram seu conteúdo. Uma lambda mostra também as variáveis que compartilha com o método em volta |
| Avaliar uma expressão | na lista de inspeção, ao passar o cursor ou no console: campos, chamadas de métodos, operadores, índices, `new`. Lambdas, não |

Uma configuração `launch` aceita estas chaves:

| Chave | Valor |
|-----|-------|
| `program` | o script a executar |
| `command` | `"run"` ou `"test"` no lugar de `program`: executa o projeto ou seus testes |
| `args` | argumentos, como lista |
| `cwd` | o diretório de execução; por padrão, o do script |
| `env` | variáveis de ambiente |
| `classpath` | entradas adicionais de classpath para um script, como lista |
| `vmArgs` | opções para o Java, como lista |
| `console` | `"internalConsole"` mostra a saída no depurador. Por padrão, um editor capaz disso abre um terminal, onde o programa também pode ler entrada |

Uma configuração `attach` aceita `host` (`127.0.0.1`), `port` (`5005`) e `cwd`, o diretório do projeto. Inicie o programa de modo que ele [espere por um depurador](../guide/debugging.md#with-jdb). Ele continua quando você se desconecta.

Por exemplo, no Neovim com [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Símbolos aceitos

O servidor de linguagem indexa os seguintes símbolos dos documentos abertos:

- Classes, interfaces, enums e registros
- Métodos (`def`)
- Campos de classe (`val` / `var`)
- Argumentos de métodos e variáveis locais

Eles são usados para autocompletar, para os símbolos do documento e para os do espaço de trabalho. Estes últimos abrangem também as classes, os métodos e os campos dos outros arquivos do projeto de um documento aberto.

<!-- en: 9caa180455 -->
## Integração com o VSCode

Instale a [extensão Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Ela inicia o `onion-lsp` quando você abre um arquivo `.on`, e depura o arquivo quando você pressiona F5: o `src/` de um projeto como `onion run`, o `tests/` como `onion test`, e qualquer outro arquivo como script. Em [Instalação](../getting-started/installation.md#visual-studio-code) você vê como obtê-la.
