<!-- en: 2d351b7931 -->
# REPL

REPL Onion diimplementasikan oleh `onion.tools.Repl` dan merupakan shell interaktif utama untuk bahasa ini.

<!-- en: 38da79ee72 -->
## Memulai REPL

Gunakan salah satu titik masuk berikut:

```bash
onion repl
onion-repl

# From a source checkout, after ./build.on build
target/standalone/dist/bin/onion repl
```

<!-- en: c2fe6172ca -->
## Fitur Utama

- Masukan beberapa baris dengan prompt lanjutan
- `module`, `import`, `val`, `var`, `def`, dan deklarasi kelas yang berlaku sepanjang sesi
- Ikatan `resN` yang bertahan untuk ekspresi yang telah dievaluasi
- Riwayat dan penyorotan sintaks melalui JLine 3
- Cache kompilasi sesi untuk pemeriksaan berulang atas keadaan kode sumber yang sama

<!-- en: 49cf5652ad -->
## Perintah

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
## Contoh

<!-- en: 9f780d41e4 -->
### Hasil dan `resN`

```text
onion> 2 + 2
res0: Int = 4

onion> res0 * 10
res1: Int = 40
```

<!-- en: 34aa1e2dd4 -->
### Definisi Beberapa Baris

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
### Memeriksa Tipe dan Bytecode

```text
onion> :type Math::max(1, 2)
Math::max(1, 2): Int

onion> :bytecode 1 + 2
== <generated class> ==
...
```

<!-- en: b514895d24 -->
### Memuat Berkas

```text
onion> :load run/Hello.on
Hello
```

<!-- en: 41181e0b1e -->
## Catatan

- `onion repl` dan `onion-repl` memulai implementasi yang sama.
- `:time` berguna untuk membandingkan latensi kompilasi dan evaluasi REPL saat mengerjakan kinerja kompilator.
- `:bytecode` menampilkan keluaran kelas dengan pelacakan ASM, sehingga kelas pembantu dan kelas closure dapat muncul di samping kelas utama yang dihasilkan.
