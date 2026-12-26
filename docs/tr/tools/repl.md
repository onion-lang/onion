<!-- en: 2d351b7931 -->
# REPL

Onion REPL'i `onion.tools.Repl` tarafından sağlanır ve dilin başlıca etkileşimli kabuğudur.

<!-- en: 38da79ee72 -->
## REPL'i Başlatma

Aşağıdaki giriş noktalarından birini kullanın:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Temel Özellikler

- Devam istemleriyle çok satırlı girdi
- Oturum boyunca geçerli `module`, `import`, `val`, `var`, `def` ve sınıf bildirimleri
- Değerlendirilen ifadeler için kalıcı `resN` bağları
- JLine 3 ile geçmiş ve sözdizimi vurgulama
- Aynı kaynak durumunun yinelenen incelemeleri için oturum derleme önbelleği

<!-- en: 49cf5652ad -->
## Komutlar

```text
:help                 Show help
:quit / :exit / :q    Exit the REPL
:clear                Clear the terminal
:history              Show input history
:imports              Show current module/imports
:type <expr>          Show the inferred type of an expression
:ast <expr>           Dump the parsed AST for an expression
:typed <expr>         Dump the typed AST summary for an expression
:bytecode <expr>      Dump generated JVM bytecode for an expression
:load <file>          Load a file into the current session
:time [on|off]        Toggle compile/eval timing
:classpath            Show the active classpath
:reset                Reset the session
:paste                Enter paste mode
```

<!-- en: 0d19ab4631 -->
## Örnekler

<!-- en: 9f780d41e4 -->
### Sonuçlar ve `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Çok Satırlı Tanımlar

```text
onion> def factorial(n: Int): Int {
     |   if n <= 1 {
     |     return 1;
     |   } else {
     |     return n * factorial(n - 1);
     |   }
     | }
```

<!-- en: d2dc29c166 -->
### Tipleri ve Bytecode'u İnceleme

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Dosya Yükleme

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Notlar

- `onion repl` ve `onion-repl` aynı gerçekleştirimi başlatır.
- `:time`, derleyici başarımı üzerinde çalışırken REPL'in derleme ve değerlendirme gecikmesini karşılaştırmak için yararlıdır.
- `:bytecode` sınıf çıktısını ASM izlemesiyle gösterir; bu yüzden üretilen ana sınıfın yanında yardımcı ve closure sınıfları da görünebilir.
