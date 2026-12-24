# Hello World

Let's write and run your first Onion program!

## The Classic Hello World

Create a file named `Hello.on`:

```onion
println("Hello, World!")
```

That's it! This single line is a complete Onion program.

## Running Your Program

There are two ways to run Onion programs:

### Method 1: Direct Execution with `onion`

The `onion` command compiles and runs your program in memory:

```bash
onion Hello.on
```

Output:
```
Hello, World!
```

### Method 2: Compilation with `onionc`

Compile to `.class` files and run with Java:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

The statements of `Hello.on` become the class `HelloMain`. `onion.jar` is in the directory where
Onion is installed. On Windows, write `;` instead of `:`.

## Understanding the Code

```onion
println("Hello, World!")
```

- `println()` - Prints a value and a line break. It is short for `IO::println()`
- `IO` - The built-in I/O module
- `::` - Calls a static method, as `.` does in Java
- `"Hello, World!"` - A string literal

## More Examples

### Using Variables

```onion
val message: String = "Hello, Onion!"
println(message)
```

### Getting User Input

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

Run it:
```bash
onion greeting.on
```

Output:
```
What's your name? Alice
Hello, Alice!
```

### With a Main Class

You can also write programs with explicit class definitions:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

This follows the traditional Java main method pattern.

## Command-Line Arguments

Access command-line arguments through the `main` method:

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

Run with arguments:
```bash
onion ArgsDemo.on hello world 123
```

Output:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

## Next Steps

Now that you've written your first Onion program, continue with:

- [Quick Start Guide](quick-start.md) - Learn essential language features
- [Basic Syntax](../guide/basic-syntax.md) - Variables, types, and operators
