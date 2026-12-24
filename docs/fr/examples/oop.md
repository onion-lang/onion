<!-- en: b9b4a8a0dd -->
# Exemples orientés objet

Exemples de programmation orientée objet en Onion.

<!-- en: 2885f4e812 -->
## Classes et objets

Définition simple d'une classe :

```onion
class Person {
  val name: String
  var age: Int

  public:
    def this(n: String, a: Int) {
      this.name = n
      this.age = a
    }

    def greet: String = "Hello, I'm " + this.name + " and I'm " + this.age + " years old"

    def haveBirthday: void {
      this.age = this.age + 1
      println("Happy birthday! Now " + this.age)
    }
}

val person: Person = new Person("Alice", 30)
println(person.greet())
person.haveBirthday()
```

**Sortie :**
```
Hello, I'm Alice and I'm 30 years old
Happy birthday! Now 31
```

<!-- en: 0e5254b3da -->
## Héritage

Étendre des classes :

```onion
class Animal {
protected:
  val name: String

  public:
    def this(n: String) {
      this.name = n
    }

    def speak: String = this.name + " makes a sound"
}

class Dog(n: String, val breed: String) extends Animal(n) {
  public:

    def speak: String = this.name + " barks: Woof!"

    def getBreed: String = this.breed
}

val dog: Dog = new Dog("Buddy", "Golden Retriever")
println(dog.speak())
println("Breed: " + dog.getBreed())
```

**Sortie :**
```
Buddy barks: Woof!
Breed: Golden Retriever
```

<!-- en: 1b5cbde2f7 -->
## Interfaces

Implémenter des interfaces Java :

```onion
import {
  java.lang.Comparable;
  java.util.Arrays;
}

class Student conforms Comparable[Object] {
  val name: String
  val grade: Int

  public:
    def this(n: String, g: Int) {
      this.name = n
      this.grade = g
    }

    def compareTo(other: Object): Int {
      val otherStudent: Student = (other as Student)
      return this.grade - otherStudent.grade
    }

    def toString: String = this.name + ": " + this.grade
}

val students: Student[] = new Student[3]
students[0] = new Student("Alice", 85)
students[1] = new Student("Bob", 92)
students[2] = new Student("Charlie", 78)

// Sort students by grade
Arrays::sort(students)

foreach s: Student in students {
  println(s.toString())
}
```

**Sortie :**
```
Charlie: 78
Alice: 85
Bob: 92
```

<!-- en: 3e75155825 -->
## Modèle de délégation

Utiliser `forward` pour déléguer :

**Fichier : `Delegation.on`**
```onion
interface Logger {
  def log(message: String): void
  def count(): Int
}

class BasicLogger conforms Logger {
  var n: Int

  public:
    def this { this.n = 0 }
    def log(message: String): void {
      this.n = this.n + 1
      println(message)
    }
    def count(): Int = n
}

class Delegation conforms Logger {
  forward val delegate: Logger

  public:
    def this {
      this.delegate = new BasicLogger();
    }

    static def main(args: String[]): void {
      val logger: Logger = new Delegation;
      logger.log("a");
      logger.log("b");
      logger.log("c");

      println("total: " + logger.count());
    }
}
```

**Sujets :**
- La directive `forward` délègue les méthodes de l'interface
- Implémenter des interfaces par délégation

<!-- en: b8569fdc78 -->
## Modèle JavaBean

**Fichier : `Bean.on`**
```onion
import {
  java.io.Serializable;
  java.beans.XMLEncoder;
  java.beans.XMLDecoder;
  java.io.ByteArrayOutputStream;
  java.io.ByteArrayInputStream;
}

class ExampleBean conforms Serializable {
  var name: String = ""
  var value: Int

  public:
    def this {
      // Default constructor required for beans
    }

    def this(name: String, value: Int) {
      this.name = name
      this.value = value
    }

    // Getters
    def getName: String = this.name
    def getValue: Int = this.value

    // Setters
    def setName(name: String): void {
      this.name = name
    }

    def setValue(value: Int): void {
      this.value = value
    }

    static def main(args: String[]): void {
      // Create bean
      val bean: ExampleBean = new ExampleBean("Test", 42)

      // Serialize to XML
      val out: ByteArrayOutputStream = new ByteArrayOutputStream
      val encoder: XMLEncoder = new XMLEncoder(out)
      encoder.writeObject(bean)
      encoder.close()

      println("Serialized bean")

      // Deserialize from XML
      val inStream: ByteArrayInputStream = new ByteArrayInputStream(
        out.toByteArray()
      )
      val decoder: XMLDecoder = new XMLDecoder(inStream)
      val restored: ExampleBean = decoder.readObject() as ExampleBean
      decoder.close()

      println("Name: " + restored.getName())
      println("Value: " + restored.getValue())
    }
}
```

**Sujets :**
- Conventions JavaBean
- Méthodes getter et setter
- Sérialisation avec XMLEncoder/XMLDecoder
- Plusieurs constructeurs

<!-- en: 47dcf2cfac -->
## Application graphique

**Fichier : `Calculator.on`** (simplified)
```onion
import {
  javax.swing.JFrame;
  javax.swing.JButton;
  javax.swing.JTextField;
  javax.swing.JPanel;
  java.awt.event.ActionListener;
  java.awt.event.ActionEvent;
  java.awt.GridLayout;
  java.awt.BorderLayout;
}

class Calculator extends JFrame conforms ActionListener {
  val text: JTextField
  var currentValue: Long
  var operator: String?

  public:
    def this {
      setTitle("Simple Calculator")
      setSize(300, 400)
      setLayout(new BorderLayout())

      this.text = new JTextField("0")
      add(this.text, BorderLayout::NORTH)

      val panel: JPanel = new JPanel()
      panel.setLayout(new GridLayout(4, 4))

      val buttons: java.util.List[String] = [
        "7", "8", "9", "/",
        "4", "5", "6", "*",
        "1", "2", "3", "-",
        "0", "C", "=", "+"
      ]

      foreach label: String in buttons {
        val button: JButton = new JButton(label)
        button.addActionListener(this)
        panel.add(button)
      }

      add(panel, BorderLayout::CENTER)

      this.currentValue = 0L
      this.operator = null

      setDefaultCloseOperation(JFrame::EXIT_ON_CLOSE)
      setVisible(true)
    }

    def actionPerformed(event: ActionEvent): void {
      val button: JButton = event.getSource() as JButton
      val label: String = button.getText()

      // Handle button click
      if label == "C" {
        this.text.setText("0")
        this.currentValue = 0L
        this.operator = null
      } else if label == "=" {
        calculate()
      } else if label == "+" || label == "-" ||
                label == "*" || label == "/" {
        this.operator = label
        this.currentValue = JLong::parseLong(this.text.getText())
        this.text.setText("0")
      } else {
        // Number button
        val current: String = this.text.getText()
        if current == "0" {
          this.text.setText(label)
        } else {
          this.text.setText(current + label)
        }
      }
    }

    def calculate: void {
      if this.operator != null {
        val value: Long = JLong::parseLong(this.text.getText())
        var result: Long = 0L

        (this.operator ?: "") match {
          case "+" =>
            result = this.currentValue + value
          case "-" =>
            result = this.currentValue - value
          case "*" =>
            result = this.currentValue * value
          case "/" =>
            result = this.currentValue / value
        }

        this.text.setText(JLong::toString(result))
        this.operator = null
      }
    }

    static def main(args: String[]): void {
      val calc: Calculator = new Calculator
    }
}
```

**Sujets :**
- Une superclasse et une interface ensemble (`extends JFrame conforms ActionListener`)
- Composants graphiques Swing
- Gestion d'événements
- Référence `this`
- Instruction `match` pour les opérations

<!-- en: fc2344d5f9 -->
## Étapes suivantes

- [Programmation fonctionnelle](functional.md) - Lambdas et fermetures
- [Programmes de base](basic.md) - Programmes plus simples
- [Héritage](../guide/inheritance.md) - En savoir plus sur la programmation objet
