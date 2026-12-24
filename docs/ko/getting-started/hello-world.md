<!-- en: 1bbcc0bc8b -->
# Hello World

첫 Onion 프로그램을 작성하고 실행해 봅시다!

<!-- en: dc07e289ba -->
## 고전적인 Hello World

`Hello.on`이라는 파일을 만듭니다:

```onion
println("Hello, World!")
```

이게 전부입니다! 이 한 줄이 완전한 Onion 프로그램입니다.

<!-- en: 7f62667b08 -->
## 프로그램 실행하기

Onion 프로그램을 실행하는 방법은 두 가지입니다:

<!-- en: 2e5fd3af08 -->
### 방법 1: `onion`으로 바로 실행

`onion` 명령은 프로그램을 메모리에서 컴파일하고 실행합니다:

```bash
onion Hello.on
```

출력:
```
Hello, World!
```

<!-- en: 105bb8f8e9 -->
### 방법 2: `onionc`로 컴파일

`.class` 파일로 컴파일한 뒤 Java로 실행합니다:

```bash
# Compile
onionc Hello.on

# Run with Java
java -cp "/path/to/onion.jar:." HelloMain
```

`Hello.on`의 문장들은 `HelloMain` 클래스가 됩니다. `onion.jar`는 Onion을 설치한 디렉터리에 있습니다. Windows에서는 `:` 대신 `;`을 쓰세요.

<!-- en: 34f9ce5e40 -->
## 코드 이해하기

```onion
println("Hello, World!")
```

- `println()` - 값과 줄바꿈을 출력합니다. `IO::println()`의 줄임입니다
- `IO` - 내장 입출력 모듈
- `::` - 정적 메서드를 호출합니다. Java의 `.`과 같습니다
- `"Hello, World!"` - 문자열 리터럴

<!-- en: 45d2dd9add -->
## 더 많은 예제

<!-- en: 0619721c19 -->
### 변수 사용하기

```onion
val message: String = "Hello, Onion!"
println(message)
```

<!-- en: df9b4d9b53 -->
### 사용자 입력 받기

```onion
val name: String = IO::readln("What's your name? ")
println("Hello, " + name + "!")
```

실행:
```bash
onion greeting.on
```

출력:
```
What's your name? Alice
Hello, Alice!
```

<!-- en: c261b08f36 -->
### 메인 클래스 사용하기

클래스를 명시적으로 정의해서 프로그램을 작성할 수도 있습니다:

```onion
class HelloWorld {
  public:
    static def main(args: String[]): void {
      println("Hello, World!")
    }
}
```

Java의 전통적인 main 메서드 방식과 같습니다.

<!-- en: 1af0271313 -->
## 명령줄 인수

`main` 메서드로 명령줄 인수를 받습니다:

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

인수를 넣어 실행:
```bash
onion ArgsDemo.on hello world 123
```

출력:
```
Number of arguments: 3
Arg 0: hello
Arg 1: world
Arg 2: 123
```

<!-- en: dccb266dee -->
## 다음 단계

첫 Onion 프로그램을 작성했으니 다음 문서로 이어 가세요:

- [빠른 시작](quick-start.md) - 언어의 핵심 기능 배우기
- [기본 문법](../guide/basic-syntax.md) - 변수, 타입, 연산자
