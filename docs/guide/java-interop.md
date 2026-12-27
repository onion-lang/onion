# Java Interoperability

One of Onion's key strengths is seamless interoperability with Java. You can use any Java library directly in your Onion code.

## Importing Java Classes

### Import Statement

Use the `import` statement to import Java classes:

```onion
import {
  java.util.ArrayList;
  java.util.HashMap;
  java.io.File;
}

val list: ArrayList[String] = new ArrayList[String]()
val map: HashMap[String, String] = new HashMap[String, String]()
val file: File = new File("data.txt")
```

### Multiple Imports

Group related imports together:

<!-- onion-example: fragment reason="Only the imports" -->
```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}
```

### Fully Qualified Names

You can use fully qualified names without importing:

```onion
val list: java.util.ArrayList[String] = new java.util.ArrayList[String]()
val file: java.io.File = new java.io.File("data.txt")
```

This also works for static members and methods: call them directly on the dotted class name with `::`, no import required:

```onion
val m: Int = java.lang.Math::max(3, 7)             // 7
val s: String = java.lang.Integer::toString(255)   // "255"
val mx: Int = java.lang.Integer::MAX_VALUE         // 2147483647
```

A basic-type keyword (`Long`, `Int`, `Double`, and so on) may also be used as a
static receiver; it maps to its boxed class:

```onion
val s: String = Long::toString(42L)     // "42"  (java.lang.Long)
val n: Int = Int::parseInt("7")         // 7     (java.lang.Integer)
val mx: Long = Long::MAX_VALUE          // 9223372036854775807
```

**Caveat:** this works only for the simple keyword form. A *fully-qualified* path
ending in a keyword — `java.lang.Long::toString(42L)` — does not parse (the `Long`
segment is a keyword, not an identifier). Use the simple `Long::` form above, or
import the class under an alias:

```onion
import { java.lang.Long as JLong; }

val s: String = JLong::toString(42L)  // "42"
```

## Static Imports

Import static methods from Java classes so you can call them without qualification:

```onion
import { java.lang.Math::max; }

println(max(10, 20))  // 20
```

You can also import an entire class's static members:

```onion
import { java.lang.Math }

println(max(10, 20))
println(min(10, 20))
println(abs(-7))
```

Mix type imports and single-method static imports in the same block:

```onion
import {
  java.util.ArrayList;
  java.lang.Math::abs;
}

val xs = new ArrayList[Int]()
xs.add(abs(-5))
```

## Creating Java Objects

### Constructor Calls

Create Java objects with the `new` keyword:

```onion
import {
  java.util.ArrayList;
  java.util.Date;
  java.lang.StringBuilder;
}

val list: ArrayList[String] = new ArrayList[String]()
val date: Date = new Date
val builder: StringBuilder = new StringBuilder("Hello")
```

### Constructor with Parameters

```onion
import {
  java.io.File;
  java.awt.Dimension;
}

val file: File = new File("/path/to/file.txt")
val size: Dimension = new Dimension(800, 600)
```

## Calling Java Methods

### Instance Methods

Call methods on Java objects normally:

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list.add("First")
list.add("Second")
list.add("Third")

val size: Int = list.size()  // 3
val item: Object = list.get(0)  // "First"
val exists: Boolean = list.contains("Second")  // true
```

### Static Methods

Use `::` to call static methods:

```onion
// Math class
val random: Double = Math::random()
val sqrt: Double = Math::sqrt(16.0)
val max: Int = Math::max(10, 20)

// System class
val time: Long = System::currentTimeMillis()
val property: String = System::getProperty("os.name")

// Integer parsing
val number: Int = JInteger::parseInt("42")
```

### Class Literals

`Type::class` is the type's `java.lang.Class` object, like Java's `String.class`:

```onion
val c: Class[String] = String::class
println(c.getName())                        // "java.lang.String"
println(java.util.ArrayList::class)         // "class java.util.ArrayList"
println(Map.Entry::class.getName())         // "java.util.Map$Entry"
```

- The type is `Class[T]`. A generic class gives its raw class: `List::class` is `List.class` in Java.
- An array has a class, too: `Int[]::class` is `int[].class`, and `String[]::class` is `String[].class`.
- A new array of a generic class needs no type arguments: `new Class[0]` is a `Class[?][]`.
- A basic type names its boxed class: `Int::class` is `java.lang.Integer`.
  For the primitive class (`int.class`), use `JInteger::TYPE`.
- The value is a constant (one `ldc` instruction), so no class is looked up by name at run time.

### Method Chaining

```onion
import { java.lang.StringBuilder; }

val result: String = new StringBuilder("Hello")
  .append(" ")
  .append("World")
  .append("!")
  .toString()

println(result)  // "Hello World!"
```

## Working with Java Collections

### ArrayList

```onion
import { java.util.ArrayList; }

val list: ArrayList[String] = new ArrayList[String]()
list << "Apple"     // << operator for add()
list << "Banana"
list << "Cherry"

foreach fruit: String in list {
  println(fruit)
}

val first: String = list.get(0) as String
val size: Int = list.size()
```

### HashMap

```onion
import { java.util.HashMap; }

val map: HashMap[String, Object] = new HashMap[String, Object]()
map.put("name", "Alice")
map.put("age", 30)
map.put("city", "Tokyo")

val name: String = map.get("name") as String
val age: Int = map.get("age") as Int

val hasKey: Boolean = map.containsKey("name")
```

### HashSet

```onion
import { java.util.HashSet; }

val set: HashSet[String] = new HashSet[String]()
set.add("red")
set.add("green")
set.add("blue")
set.add("red")  // Duplicate, won't be added

println(set.size())  // 3
```

## Implementing Java Interfaces

### ActionListener Example

```onion
import {
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
  javax.swing.JButton;
}

class MyButtonHandler conforms ActionListener {
  public:
    def actionPerformed(event: ActionEvent): void {
      println("Button clicked!")
      val source: JButton = event.getSource() as JButton
      println("Button text: " + source.getText())
    }
}

val button: JButton = new JButton("Click me")
val handler: MyButtonHandler = new MyButtonHandler
button.addActionListener(handler)
```

### Runnable Example

```onion
import { java.lang.Runnable; }

class MyTask conforms Runnable {
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def run: void {
      println("Task " + this.name + " is running")
    }
}

val task: MyTask = new MyTask("Background Task")
val thread: Thread = new Thread(task)
thread.start()
```

For an interface with one abstract method, a lambda is enough:

```onion
val thread: Thread = new Thread(() -> println("Task is running"))
thread.start()
```

For several methods, or to extend a Java class, implement it on the spot, as Java's anonymous
classes do ([details](inheritance.md#implementing-on-the-spot)):

```onion
import { java.util.* }

val recent = new LinkedHashMap[String, Int](16, 0.75f, true) {
  override def removeEldestEntry(e: Map.Entry[String, Int]): Boolean = size() > 2
}
recent["a"] = 1
recent["b"] = 2
recent["c"] = 3
println(recent)   // {b=2, c=3}
```

### Comparable Example

```onion
import { java.lang.Comparable; }

class Person conforms Comparable[Object] {
  val name: String
  val age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def compareTo(other: Object): Int {
      val otherPerson: Person = (other as Person)
      return this.age - otherPerson.age
    }
}
```

### A Result That May Be Null

A Java method does not say whether it may return null, so your method may say it:

```onion
class Lookup conforms java.util.concurrent.Callable[String] {
public:
  override def call(): String? = System::getenv("EDITOR")
}
```

## Records in Java Libraries

An Onion record is a Java record: `isRecord()` is true, and it extends `java.lang.Record`.
Libraries that know Java's records, such as Jackson, read and write it as it is:

```onion
//> using dep "com.fasterxml.jackson.core:jackson-databind:2.17.2"
import {
  com.fasterxml.jackson.annotation.JsonProperty
  com.fasterxml.jackson.databind.ObjectMapper
}

record User(id: Int, @JsonProperty("full_name") name: String)

val mapper = new ObjectMapper()
println(mapper.writeValueAsString(new User(1, "Ann")))   // {"id":1,"full_name":"Ann"}
println(mapper.readValue("{\"id\":2,\"full_name\":\"Bob\"}", User::class))   // User(id=2, name=Bob)
```

For JSON in Onion alone, `derive!(Json)` and `shape` need no library.

## Annotations

Write an annotation before what it describes, as in Java. This is a JUnit 5 test class:

```onion
//> using dep "org.junit.jupiter:junit-jupiter:5.10.2"
import {
  org.junit.jupiter.api.*
  org.junit.jupiter.params.ParameterizedTest
  org.junit.jupiter.params.provider.CsvSource
}

@DisplayName("Strings")
class StringTest {
public:
  def this { }

  @Test
  def isEmpty(): void { Assertions::assertTrue("".isEmpty()) }

  @ParameterizedTest
  @CsvSource(["a, 1", "bb, 2"])
  def lengths(s: String, n: Int): void { Assertions::assertEquals(n, s.length()) }
}
```

- An array is a list: `["a, 1", "bb, 2"]`. One value may stand without the brackets.
- An enum constant may be written by its name alone: `@Retention(RUNTIME)`.
- Declare your own with `annotation Route(path: String) on METHOD`.

See [Using Annotations](../reference/specification.md#using-annotations) for every place and value.

## Extending Java Classes

### JFrame Example

```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  java.awt.FlowLayout;
}

class MyWindow extends JFrame {
  public:
    def this {
      setTitle("My Window")
      setSize(400, 300)
      setLayout(new FlowLayout())

      val button: JButton = new JButton("Click me")
      add(button)

      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }
}

val window: MyWindow = new MyWindow
```

## Java I/O

### File Reading

```onion
import {
  java.io.File;
  java.io.FileReader;
  java.io.BufferedReader;
  java.io.IOException;
}

def readFile(filename: String): void {
  try {
    val reader: BufferedReader = new BufferedReader(
      new FileReader(filename)
    )

    var line: String? = null
    while (line = reader.readLine()) != null {
      println(line)
    }

    reader.close()
  } catch e: IOException {
    println("Error reading file: " + e.getMessage())
  }
}

readFile("data.txt")
```

### File Writing

```onion
import {
  java.io.FileWriter;
  java.io.BufferedWriter;
  java.io.IOException;
}

def writeFile(filename: String, content: String): void {
  try {
    val writer: BufferedWriter = new BufferedWriter(
      new FileWriter(filename)
    )

    writer.write(content)
    writer.newLine()
    writer.close()

    println("File written successfully")
  } catch e: IOException {
    println("Error writing file: " + e.getMessage())
  }
}

writeFile("output.txt", "Hello, World!")
```

## Java Swing GUI

### Complete GUI Application

```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  javax.swing.JTextField;
  javax.swing.JPanel;
  java.awt.BorderLayout;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
}

class CalculatorApp extends JFrame conforms ActionListener {
  val textField: JTextField
  var currentValue: Double

  public:
    def this {
      setTitle("Simple Calculator")
      setSize(300, 200)
      setLayout(new BorderLayout())

      this.textField = new JTextField()
      add(this.textField, BorderLayout::NORTH)

      val panel: JPanel = new JPanel()
      val button: JButton = new JButton("Calculate")
      button.addActionListener(this)
      panel.add(button)

      add(panel, BorderLayout::CENTER)

      this.currentValue = 0.0
      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }

    def actionPerformed(event: ActionEvent): void {
      val text: String = this.textField.getText()
      println("Calculating: " + text)
    }
}

val app: CalculatorApp = new CalculatorApp
```

## Type Casting

### Casting Objects

Use the `as` operator to cast Java objects:

```onion
val obj: Object = "Hello"
val str: String = (obj as String)

val list: ArrayList[String] = new ArrayList[String]()
list.add("Item")
val item: String = list.get(0) as String
```

### Numeric Casting

```onion
val random: Double = Math::random()
val randomInt: Int = (random * 100) as Int

val longValue: Long = 123456789L
val intValue: Int = (longValue as Int)
```

## Common Java Classes

### String Operations

```onion
val text: String = "Hello, World!"
val upper: String = text.toUpperCase()
val lower: String = text.toLowerCase()
val length: Int = text.length()
val sub: String = text.substring(0, 5)
val contains: Boolean = text.contains("World")
```

### Integer and Long

```onion
// Parsing
val i: Int = JInteger::parseInt("42")
val l: Long = JLong::parseLong("1234567890")

// Conversion
val iStr: String = JInteger::toString(42)
val lStr: String = JLong::toString(1234567890L)

// Min/Max
val max: Int = JInteger::MAX_VALUE
val min: Int = JInteger::MIN_VALUE
```

### Math Operations

```onion
val abs: Int = Math::abs(-10)        // 10
val ceil: Double = Math::ceil(3.14)   // 4.0
val floor: Double = Math::floor(3.14) // 3.0
val round: Long = Math::round(3.14)   // 3
val pow: Double = Math::pow(2.0, 3.0) // 8.0
```

## Method Handles

`MethodHandle` and `VarHandle` calls use the types written at the call, as in Java.
Write the result's type with `as`:

```onion
import { java.lang.invoke.* }

val length = MethodHandles::lookup().findVirtual(
  String::class, "length", MethodType::methodType(JInteger::TYPE))
println(length.invokeExact("abcd") as Int)   // 4
```

## Calling Onion from Java

`onionc` writes ordinary class files. Put them, and `onion.jar`, on the Java class path:

```onion
module shop

record Item(name: String, price: Int = 0)

class Till(val rate: Double = 0.1) {
public:
  def tax(item: Item, count: Int = 1): Double = item.price() * count * rate
}
```

```java
import shop.Item;
import shop.Till;

Till till = new Till();                      // rate is 0.1
till.tax(new Item("tea", 300));              // count is 1
till.tax(new Item("tea", 300), 2);
```

- `module shop` is the Java package.
- **Default arguments:** the class file has an overload for each trailing default. The compiler leaves one out where a
  method with the same parameters exists, or where it would override an inherited method.
- A record is a `java.lang.Record`, an enum is a `java.lang.Enum`, and a sealed type is sealed for Java, too.
- A top-level function of `prices.on` is a static method of the class `pricesMain`.

### Java and Onion in one project

Put `.java` files beside the `.on` files under `src/`. `onion build`, `run`, `test`, `check` and `package` compile both:

```
src/
  main.on
  till.on             uses shop.Price
  shop/Price.java
  shop/Report.java    uses the class Till of till.on
```

- Each language may use the other's classes. Only a Java class and an Onion class that need each other do not compile:
  put an interface between them.
- It takes a JDK. A JRE has no Java compiler.

## Next Steps

- [Classes and Objects](classes-and-objects.md) - OOP in Onion
- [Inheritance](inheritance.md) - Extending Java classes
- [Examples](../examples/oop.md) - Real-world examples
