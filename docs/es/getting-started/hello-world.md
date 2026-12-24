<!-- en: 1bbcc0bc8b -->
# Hola, mundo

¡Vamos a escribir y ejecutar tu primer programa en Onion!

<!-- en: dc07e289ba -->
## El clásico Hola, mundo

Crea un archivo llamado `Hello.on`:

```onion
println("Hello, World!")
```

¡Eso es todo! Esa única línea es un programa completo de Onion.

<!-- en: 7f62667b08 -->
## Ejecutar el programa

Hay dos formas de ejecutar programas de Onion:

<!-- en: 2e5fd3af08 -->
### Método 1: ejecución directa con `onion`

El comando `onion` compila y ejecuta tu programa en memoria:

```bash
onion Hello.on
```

Salida:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### Método 2: compilación con `onionc`

Compila a archivos `.class` y ejecuta con Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

Las sentencias de `Hello.on` se convierten en la clase `HelloMain`. `onion.jar` está en el directorio donde se instaló Onion. En Windows, escribe `;` en lugar de `:`.

<!-- en: 34f9ce5e40 -->
## Entender el código

```onion
println("Hello, World!")
```

- `println()` - Imprime un valor y un salto de línea. Es la forma corta de `IO::println()`
- `IO` - El módulo integrado de entrada y salida
- `::` - Llama a un método estático, como `.` en Java
- `"Hello, World!"` - Un literal de cadena

<!-- en: 45d2dd9add -->
## Más ejemplos

<!-- en: 0619721c19 -->
### Usar variables

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### Leer la entrada del usuario

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Ejecútalo:
```bash
onion greeting.on
```

Salida:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### Con una clase principal

También puedes escribir programas con definiciones de clase explícitas:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Sigue el patrón tradicional del método main de Java.

<!-- en: 1af0271313 -->
## Argumentos de la línea de comandos

Accede a los argumentos a través del método `main`:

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

Ejecuta con argumentos:
```bash
onion ArgsDemo.on hello world 123
```

Salida:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## Siguientes pasos

Ya has escrito tu primer programa en Onion. Continúa con:

- [Inicio rápido](quick-start.md) - Aprende lo esencial del lenguaje
- [Sintaxis básica](../guide/basic-syntax.md) - Variables, tipos y operadores
