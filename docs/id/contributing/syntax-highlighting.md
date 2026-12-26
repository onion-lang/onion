<!-- en: ca492e4406 -->
# Penyorotan Sintaks

Dua penyorot mewarnai kode Onion. Keduanya mengikuti parser kompilator.

| Apa | Berkas | Asal kata kuncinya |
|---|---|---|
| **Sumber acuan** | `TokenKinds.on` dan parser (`src/main/onion-late/onion/compiler/parser/`) | kompilator |
| Situs dokumentasi ini | `tools/site/src/Highlighter.on` | kata kunci keras dan literal dari lexer kompilator sendiri; kata kunci lunak didaftar dengan tangan |
| Tata bahasa TextMate, untuk VS Code dan editor lain | `vscode-onion/syntaxes/onion.tmLanguage.json` | didaftar dengan tangan |

- **Kata kunci keras** adalah kata yang selalu dibaca pemindai sebagai kata kunci, seperti `class`.
- **Kata kunci lunak** hanya menjadi kata kunci di satu posisi, seperti `tool` atau `shape`. Di tempat lain, kata itu nama biasa.

<!-- en: d0aca29e08 -->
## Menambahkan Kata Kunci

1. Tambahkan kata kunci keras ke `TokenKinds.on`, atau yang lunak ke berkas parser yang membacanya.
2. Tambahkan ke `vscode-onion/syntaxes/onion.tmLanguage.json`.
3. Tambahkan kata kunci lunak juga ke `isSoftKeyword` di `tools/site/src/Highlighter.on`.
4. Build, lalu [jalankan](building.md#one-suite) `SyntaxHighlightingDrift_test.on`.

Warnai kata kunci lunak hanya di tempat parser menerimanya: `val shape = 1` harus tetap tanpa warna. Dalam tata bahasa TextMate, gunakan pemeriksaan ke depan seperti `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()`.

Letakkan aturan kata kunci TextMate sebelum aturan untuk string berawalan. Kompilator membaca `return"x"` sebagai kata kunci dan string, bukan sebagai pemanggilan `return`.

Situs memakai lexer di dalam benih. Kata kunci keras yang baru mendapat warna di sana setelah `./build.on update-seed` berikutnya.

<!-- en: 459d8782f4 -->
## Tes Ketidakselarasan

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` membaca kata kunci dari parser dan gagal ketika:

- tata bahasa TextMate kekurangan sebuah kata kunci, atau masih memuat kata kunci yang sudah dibuang parser;
- tata bahasa TextMate tidak punya string mentah, `|>`, atau nama dalam tanda backtick;
- situs kekurangan sebuah kata kunci lunak.

<!-- en: 3f9c037110 -->
## Mem-build Dokumentasi

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Perintah ini menulis situs ke `site/`. Untuk melihatnya, gunakan server web di JDK 18 atau yang lebih baru:

```bash
jwebserver -d "$PWD/site"
```

Build gagal, dan menyebutkan berkasnya, ketika menemukan:

- tautan rusak;
- halaman yang tidak ada dalam navigasi di `docs/site.json`;
- blok kode `onion` yang tidak dapat dibaca lexer kompilator;
- blok kode dengan nama bahasa yang tidak dikenal.

`./build.on test-scripts` dan `.github/workflows/docs.yml` menjalankan pemeriksaan yang sama.

<!-- en: d0a68d1d7a -->
## GitHub

Blok kode `onion` tidak berwarna di github.com, dan repositori ini tidak dapat mengubahnya. GitHub hanya mewarnai bahasa yang ada di [github-linguist](https://github.com/github-linguist/linguist), yang mensyaratkan sedikitnya 2000 berkas di banyak repositori.

Berkas `.on` tetap berwarna. `.gitattributes` meminta GitHub menampilkannya sebagai Scala, yang sintaksnya mirip, dan tidak memasukkannya ke statistik bahasa:

```
*.on linguist-language=Scala linguist-detectable=false
```

Kata yang sama-sama ada, seperti `def`, `val`, dan `class`, tampil benar. Kata yang hanya ada di Onion, seperti `conforms` dan `foreach`, tetap tanpa warna.

Pertahankan label `onion` pada blok kode. Tes yang mengompilasi contoh dokumentasi menemukannya lewat label itu.
