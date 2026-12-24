<!-- en: a6574fc9ea -->
# Exemplos de tratamento de erros

O Onion oferece os tipos `Option` e `Result` para tratar erros de forma explícita e combinável, sem depender só de exceções.

<!-- en: 1701cbbf0c -->
## Option

`Option[T]` representa um valor que pode faltar.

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

`Result[T, E]` representa um valor de sucesso ou um valor de erro.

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
## Notação do para Result

Encadeie operações que podem falhar com `do[Result]`.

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
## Exemplo completo: validação com Result

**`ResultValidation.on`** valida a entrada do usuário com `Option` e `Result`.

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

Saída:

```
OK(Alice, 30, alice@example.com)
ERR(name is required)
ERR(invalid age: abc)
ERR(invalid email: not-an-email)
```

<!-- en: 08d1d5966e -->
## Combinar Option e Result

Converta um `Option` em um `Result` para dar uma mensagem de erro própria.

```onion
def optionToResult(opt: Option[String], error: String): Result[String, String] {
  if opt.isEmpty() {
    return Result::err(error)
  }
  return Result::ok(opt.get())
}
```

<!-- en: 4235d450cb -->
## Próximos passos

- [Assincronia e concorrência](async.md) - Tratamento de erros com futures
- [Scripts e linha de comando](scripting.md) - Validar a entrada da linha de comando
- [Biblioteca padrão](../reference/stdlib.md) - API completa de Option/Result
