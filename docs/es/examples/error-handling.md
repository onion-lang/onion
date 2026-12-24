<!-- en: a6574fc9ea -->
# Ejemplos de manejo de errores

Onion ofrece los tipos `Option` y `Result` para tratar errores de forma explícita y componible, sin depender solo de las excepciones.

<!-- en: 1701cbbf0c -->
## Option

`Option[T]` representa un valor que puede faltar.

```onion
record User(id: Int, name: String)

def findUser(id: Int): Option[User] {
  if id > 0 {
    return Option::some(new User(id, "Alice"))
  }
  return Option::none()
}

val user = findUser(1)
if user.isEmpty() {
  println("not found")
} else {
  println("found " + user.get().name())
}

// Provide a fallback with getOrElse.
val name = user.map((u: User) -> { return u.name() }).getOrElse("guest")
```

<!-- en: 881babf4eb -->
## Result

`Result[T, E]` representa un valor de éxito o un valor de error.

```onion
def parseAge(raw: String): Result[Int, String] {
  try {
    val age = JInteger::parseInt(raw)
    if age >= 0 && age <= 150 {
      return Result::ok(age)
    }
    return Result::err("age out of range")
  } catch e: NumberFormatException {
    return Result::err("invalid age")
  }
}

val age = parseAge("30")
if age.isOk() {
  println("age=" + age.getOrElse(0))
} else {
  println("error=" + age.getError())
}
```

<!-- en: 25fa95d189 -->
## Notación do para Result

Encadena operaciones que pueden fallar con `do[Result]`.

```onion
def validate(input: UserInput): Result[UserInput, String] {
  return do[Result] {
    name <- optionToResult(nonEmpty(input.name()), "name is required")
    age <- parseAge(input.age())
    email <- validateEmail(input.email())
    yield new UserInput(name, "" + age, email)
  }
}
```

<!-- en: 0a47d01e1b -->
## Ejemplo completo: validación con Result

**`ResultValidation.on`** valida la entrada del usuario con `Option` y `Result`.

```onion
record UserInput(name: String, age: String, email: String)

def nonEmpty(value: String): Option[String] {
  if value != null && value.trim().length() > 0 {
    return Option::some(value.trim())
  }
  return Option::none()
}

def optionToResult(opt: Option[String], error: String): Result[String, String] {
  if opt.isEmpty() {
    return Result::err(error)
  }
  return Result::ok(opt.get())
}

def parseAge(raw: String): Result[Int, String] {
  try {
    val age = JInteger::parseInt(raw)
    if age >= 0 && age <= 150 {
      return Result::ok(age)
    }
    return Result::err("age out of range: " + raw)
  } catch e: NumberFormatException {
    return Result::err("invalid age: " + raw)
  }
}

def validateEmail(raw: String): Result[String, String] {
  val trimmed = raw.trim()
  if trimmed.indexOf("@") > 0 && trimmed.indexOf(".") > trimmed.indexOf("@") {
    return Result::ok(trimmed)
  }
  return Result::err("invalid email: " + raw)
}

def validateDo(input: UserInput): Result[UserInput, String] {
  return do[Result] {
    name <- optionToResult(nonEmpty(input.name()), "name is required")
    age <- parseAge(input.age())
    email <- validateEmail(input.email())
    yield new UserInput(name, "" + age, email)
  }
}

def formatResult(r: Result[UserInput, String]): String {
  if r.isOk() {
    val u = r.get()
    return "OK(" + u.name() + ", " + u.age() + ", " + u.email() + ")"
  }
  return "ERR(" + r.getError() + ")"
}

val good = new UserInput("Alice", "30", "alice@example.com")
val noName = new UserInput("", "30", "alice@example.com")
val badAge = new UserInput("Alice", "abc", "alice@example.com")
val badEmail = new UserInput("Alice", "30", "not-an-email")
println(formatResult(validateDo(good)))
println(formatResult(validateDo(noName)))
println(formatResult(validateDo(badAge)))
println(formatResult(validateDo(badEmail)))
```

Salida:

```
OK(Alice, 30, alice@example.com)
ERR(name is required)
ERR(invalid age: abc)
ERR(invalid email: not-an-email)
```

<!-- en: 08d1d5966e -->
## Combinar Option y Result

Convierte un `Option` en un `Result` para dar un mensaje de error propio.

```onion
def optionToResult(opt: Option[String], error: String): Result[String, String] {
  if opt.isEmpty() {
    return Result::err(error)
  }
  return Result::ok(opt.get())
}
```

<!-- en: 4235d450cb -->
## Próximos pasos

- [Asincronía y concurrencia](async.md) - Manejo de errores con futures
- [Scripting y línea de comandos](scripting.md) - Validar la entrada de la línea de comandos
- [Biblioteca estándar](../reference/stdlib.md) - API completa de Option/Result
