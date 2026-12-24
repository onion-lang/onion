<!-- en: 1bbcc0bc8b -->
# Olá, mundo

Vamos escrever e executar seu primeiro programa em Onion!

<!-- en: dc07e289ba -->
## O clássico Olá, mundo

Crie um arquivo chamado `Hello.on`:

```onion
println("Hello, World!")
```

É só isso! Essa única linha é um programa Onion completo.

<!-- en: 7f62667b08 -->
## Executando o programa

Há duas formas de executar programas Onion:

<!-- en: 2e5fd3af08 -->
### Método 1: execução direta com `onion`

O comando `onion` compila e executa seu programa na memória:

```bash
onion Hello.on
```

Saída:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Método 2: compilação com `onionc`

Compile para arquivos `.class` e execute com Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Os comandos de `Hello.on` viram a classe `HelloMain`. `onion.jar` está no diretório em que o Onion foi instalado. No Windows, escreva `;` no lugar de `:`.

<!-- en: 34f9ce5e40 -->
## Entendendo o código

```onion
println("Hello, World!")
```

- `println()` - Imprime um valor e uma quebra de linha. É a forma curta de `IO::println()`
- `IO` - O módulo embutido de entrada e saída
- `::` - Chama um método estático, como o `.` em Java
- `"Hello, World!"` - Um literal de string

<!-- en: 45d2dd9add -->
## Mais exemplos

<!-- en: 0619721c19 -->
### Usando variáveis

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Lendo a entrada do usuário

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Execute:
```bash
onion greeting.on
```

Saída:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Com uma classe principal

Você também pode escrever programas com definições de classe explícitas:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Isso segue o padrão tradicional do método main de Java.

<!-- en: 1af0271313 -->
## Argumentos da linha de comando

Acesse os argumentos da linha de comando pelo método `main`:

```onion
class ArgsDemo {
  public:
    static def main(args: String[]): void {
      println("Number of arguments: " + args.length)
      for var i: Int = 0; i < args.length; i = i + 1 {
        println("Arg " + i + ": " + args[i])
      }
    }
}
```

Execute com argumentos:
```bash
onion ArgsDemo.on hello world 123
```

Saída:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Próximos passos

Agora que você escreveu seu primeiro programa em Onion, continue com:

- [Início rápido](quick-start.md) - Aprenda o essencial da linguagem
- [Sintaxe básica](../guide/basic-syntax.md) - Variáveis, tipos e operadores
