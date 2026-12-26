<!-- en: 2fb110bd4e -->
# Server Bahasa (`onion-lsp`)

Server bahasa Onion menyediakan fitur IDE untuk berkas `.on`. Server ini dipakai oleh ekstensi VSCode (`vscode-onion/`) dan dapat diintegrasikan dengan editor apa pun yang mendukung Language Server Protocol.

<!-- en: c19d43c8e5 -->
## Menjalankan server

```bash
onion-lsp
```

Server berkomunikasi melalui stdin/stdout menggunakan LSP.

<!-- en: 417a3a7431 -->
## Fitur yang didukung

| Fitur | Deskripsi |
|---------|-------------|
| Diagnostik | Kesalahan dan peringatan kompilasi selagi Anda mengetik, untuk seluruh proyek |
| Info saat penunjuk diarahkan | Deklarasi, tipe hasil inferensi, dan komentar dokumentasi sebuah nama; dokumentasi untuk kata kunci dan tipe bawaan |
| Buka definisi | Melompat ke hal yang dirujuk sebuah nama, di berkas mana pun dalam proyek |
| Cari referensi | Setiap penggunaan sebuah nama dalam proyek, termasuk pengujian |
| Sorotan | Penggunaan lain, dalam berkas, dari nama di posisi kursor |
| Pelengkapan kode | Anggota setelah `.`, `?.`, dan `::`; di tempat lain kata kunci, bawaan, modul, dan simbol yang didefinisikan pengguna |
| Simbol dokumen | Tampilan kerangka kelas, antarmuka, metode, enum, record, dan field |
| Simbol ruang kerja | Mencari simbol di dokumen yang terbuka dan proyeknya |
| Bantuan tanda tangan | Tanda tangan metode saat mengetik pemanggilan |
| Ganti nama simbol | Mengganti nama hal di posisi kursor, di setiap berkas proyek |
| Perbaikan cepat | Perbaikan untuk sebuah kesalahan, seperti menambahkan impor |
| Petunjuk sebaris | Tipe hasil inferensi dan nama parameter, ditampilkan di dalam teks |
| Pemformatan | Merapikan spasi, dengan implementasi yang sama dengan `onion fmt` |
| Token semantik | Mewarnai setiap pengenal menurut cara dokumen mendeklarasikannya |

<!-- en: c9dce5a45a -->
### Diagnostik proyek

Berkas yang memiliki `onion.toml` di direktori atasnya diperiksa bersama setiap berkas di bawah `src/`, seperti cara `onion build` mengompilasinya. Tidak ada yang perlu disimpan atau dibangun lebih dahulu.

- Dokumen yang terbuka di editor dihitung dengan teksnya yang belum disimpan, termasuk berkas baru.
- Jika Anda mengganti nama metode di satu berkas, berkas yang masih memakai nama lama menampilkan kesalahannya. Itu termasuk berkas yang belum Anda buka.
- Berkas yang tertutup hanya menampilkan kesalahan. Berkas yang terbuka juga menampilkan peringatan.
- Selama sebuah berkas tidak dapat di-parse, berkas itu menampilkan kesalahan sintaksnya. Berkas lain tetap memakai versi terakhirnya yang dapat di-parse.
- Berkas di bawah `tests/` diperiksa terhadap `src/` selama berkas itu terbuka.

Pemeriksaan berjalan di latar belakang, jadi pengetikan tidak pernah terhambat.

<!-- en: e590ca1843 -->
### Pelengkapan anggota

Setelah `.`, `?.`, atau `::`, daftarnya memuat anggota dari apa yang ada di depannya, dan tidak ada yang lain.

| Anda mengetik | Anda mendapat |
|---|---|
| `s.` dengan sebuah `String` | metode-metodenya, dan metode ekstensi untuk `String` |
| `xs.map { x -> x.` | anggota tipe elemennya |
| `this.` | juga anggota privat |
| `IO::`, `Color::` | metode statis, field statis, konstanta enum |

- Tipe berasal dari kompilator, jadi inferensi dan pemeriksaan null ikut diperhitungkan.
- Setiap entri menampilkan parameter dan tipenya: `map((Int) -> U): List[U]`.
- Metode yang di-overload dicantumkan sekali, dengan jumlah overload lainnya.
- Barisnya boleh belum selesai, begitu pula blok di sekitarnya.
- Jika tipenya tidak diketahui, daftar beralih ke metode dan field yang dideklarasikan dokumen yang terbuka.

<!-- en: 013fe79784 -->
### Definisi dan info saat penunjuk diarahkan

Keduanya menanyakan kepada kompilator apa yang dirujuk sebuah nama, bukan mencari kata yang sama.

- `a.run()` mengarah ke `run` milik kelas `a`, dan ke overload yang dipilih oleh argumennya.
- Variabel lokal, parameter, atau parameter tipe mengarah ke deklarasi dalam cakupannya sendiri.
- Dalam proyek, definisinya mungkin berada di berkas yang belum Anda buka.
- Nama dari pustaka tidak memiliki definisi untuk dituju. Mengarahkan penunjuk menampilkan tanda tangannya.
- Mengarahkan penunjuk ke variabel yang dideklarasikan tanpa tipe menampilkan tipe hasil inferensi kompilator.
- Mengarahkan penunjuk menampilkan komentar `/** … */` di atas kelas, metode, atau field.

Dalam kode yang belum dapat diselesaikan kompilator, keduanya beralih ke deklarasi dengan nama yang sama.

<!-- en: 4d595d9cc9 -->
### Referensi

Cari referensi mencantumkan tempat yang menyebut hal yang sama, bukan kata yang sama.

- Pencariannya mencakup `src/` dan `tests/`, terbuka atau tidak. Untuk skrip, pencariannya di dalam skrip itu.
- Metode sebuah antarmuka, metode yang mengimplementasikannya, dan override-nya dihitung sebagai satu.
- Komentar dan string tidak disertakan; kode dalam interpolasi `#{ … }` dihitung.

<!-- en: 5a79cc8bb9 -->
### Ganti nama

Ganti nama mengubah sebuah nama di setiap tempat yang merujuk ke hal yang sama, di setiap berkas proyek, termasuk pengujian.

- Variabel, field, atau metode lain dengan nama yang sama tetap memakai namanya.
- Metode sebuah antarmuka diganti namanya bersama implementasi dan override-nya.
- Komentar dan string tetap apa adanya. Kode dalam interpolasi `#{ … }` diganti namanya.
- Kata yang dicadangkan ditulis dalam backtick: `` `class` ``.

**Hasilnya dikompilasi sebelum Anda melihatnya.** Setiap nama harus tetap berarti sama seperti sebelumnya. Jika tidak, penggantian nama ditolak, dan pesannya menjelaskan alasannya:

| Ditolak jika | Contoh |
|---|---|
| nama barunya bentrok, atau akan tertangkap deklarasi lain | mengganti nama `a` menjadi `b` di tempat `b` adalah parameter |
| pustaka mendeklarasikan nama itu, atau metode yang ditimpanya | `toString` |
| sebuah berkas tidak dapat di-parse | perbaiki kesalahan sintaksnya lebih dahulu |
| kode yang mengandung kesalahan memakai nama itu dengan cara yang tidak diketahui | perbaiki kesalahannya lebih dahulu |

Ganti nama tidak melihat nama di luar kode. Periksa sendiri hal-hal ini: kunci JSON atau YAML yang diambil `derive!` dari komponen record, dan flag baris perintah yang diambil dari sebuah parameter.

<!-- en: c61ecfbc0d -->
### Perbaikan cepat

Letakkan kursor pada sebuah kesalahan dan buka ikon lampu (`Ctrl+.` di VS Code).

| Kesalahan | Perbaikan |
|---|---|
| nama yang salah eja | mengubahnya menjadi nama mirip yang diberikan pesan |
| E0003, tipe yang tidak dikenal | mengimpornya dari proyek, dependensinya, pustaka standar, atau JDK |
| `readText(p)`, tidak diimpor secara bawaan | menulis `Files::readText(p)` |
| E0070, nilai yang mungkin null | `?.`, `?[`, atau `!!` |
| E0042, `match` yang melewatkan beberapa kasus | menambahkan kasus-kasusnya |
| E0067, ekspresi terakhir yang tidak dikembalikan | menambahkan `return` |
| E0037, metode abstrak yang belum diimplementasikan | menuliskannya, dengan tipe dan impornya |

- Sebuah impor masuk ke `import { … }` berkas menurut urutan abjad, atau memulai yang baru.
- Sebuah kelas memiliki satu perbaikan impor untuk setiap paket yang memiliki nama itu. Paket yang sering dipakai muncul lebih dahulu.
- Kasus dan metode yang ditambahkan melempar `UnsupportedOperationException` sampai Anda menuliskannya.

<!-- en: ea6c7a9559 -->
### Petunjuk sebaris

Editor menampilkan apa yang tidak dituliskan dalam kode. Teks abu-abu bukan bagian dari berkas.

| Anda menulis | Anda melihat |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Tipe yang sudah terlihat di barisnya tidak mendapat petunjuk: `val n = 1`, `val b = new StringBuilder()`.
- Hanya argumen literal yang mendapat nama parameter. Nama satu huruf dihilangkan.
- Begitu pula nama parameter tunggal, kecuali jika literalnya `true`, `false`, atau `null`.
- Angka dari map atau metode Java ditampilkan sebagai `Int`, meskipun mungkin null.

Untuk mematikannya di VS Code, atur `"editor.inlayHints.enabled": "off"`.

<!-- en: cefc433f2e -->
### Token semantik

Pewarnaan bawaan editor didasarkan pada bentuk kata, jadi `Greeter`, `greet`, dan `count` tampak serupa. Server mewarnai setiap nama menurut cara dokumen mendeklarasikannya: kelas, antarmuka, enum, record, metode, field, atau variabel lokal.

- **Nama yang tidak dapat dipastikannya tetap memakai warna editor.** Itu termasuk kata yang hanya menjadi kata kunci di tempat tertentu, seperti `conforms`.
- **Tema Anda harus mendukungnya.** Di VS Code, `"editor.semanticHighlighting.enabled": true` mengaktifkannya untuk tema apa pun.

<!-- en: d3d3738f47 -->
### Pemformatan

Editor memformat berkas persis seperti `onion fmt`, jadi editor dan pemeriksaan CI selalu sependapat.

- Pemformatan merapatkan tanda baca. Indentasi tidak diubah, pergantian baris tidak dipindahkan, dan tab tidak disentuh. [Alasannya](project-cli.md#onion-fmt)
- Sebelum mengubah berkas, server memeriksa bahwa teks baru memiliki token yang sama dengan yang lama. Jika tidak, berkas tetap apa adanya.

<!-- en: 16588c2b2a -->
### Classpath dan dependensi skrip (`//> using`)

Berkas yang memiliki `onion.toml` di direktori atasnya divalidasi seperti cara `onion build` mengompilasinya: dengan kode sumber lain dalam proyek dan dependensi yang dideklarasikan `onion.toml`. Berkas yang tidak memilikinya adalah skrip mandiri, divalidasi terhadap `.` ditambah jar hasil penyelesaian [direktif `//> using dep`](script-runner.md)-nya. Parser, penyelesai, dan cache-nya sama dengan `onion script.on` dan `onionc`, jadi editor melihat classpath yang dilihat saat program dijalankan.

- **Unduhan tidak pernah menghambat editor.** Sampai pustakanya tiba, sebuah catatan pada baris direktif menyatakannya, dan kesalahan skrip ditahan. Setelah itu berkas diperiksa lagi.
- **Direktif yang rusak** adalah kesalahan pada baris dan kolomnya, dengan pesan yang dicetak `onion` dan `onionc`. Bagian lain berkas tetap divalidasi, terhadap jar yang terakhir diselesaikan skrip itu.
- **Dependensi yang tidak dapat diselesaikan** adalah kesalahan pada baris direktif dengan pesan dari penyelesai, dan berkas divalidasi tanpanya. Kegagalan itu diingat, bukan dicoba ulang pada setiap ketukan tombol; menyimpan berkas akan mencobanya lagi.
- **Di dalam proyek, direktif tidak digunakan**, karena `onion build` juga tidak menggunakannya; sebuah peringatan pada baris direktif meminta Anda mendeklarasikan dependensi di `onion.toml`. (`onion file.on` dan `onionc file.on` tetap membacanya jika diberi berkas itu secara langsung.)

<!-- en: f0f09cdc5b -->
## Debugging

`onion-lsp --debug-adapter` adalah debugger untuk editor. Debugger ini menggunakan [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) melalui stdin/stdout. JDK diperlukan; runtime Java tanpa modul `jdk.jdi` tidak cukup.

| Anda dapat | Catatan |
|---------|-------|
| Berhenti di sebuah baris | juga hanya jika suatu kondisi terpenuhi (`count > 10`), atau untuk menulis pesan (`count is {count}`) tanpa berhenti |
| Berhenti pada exception | secara bawaan yang tidak ditangkap; juga yang ditangkap jika Anda memintanya |
| Melangkah | melewati, masuk, dan keluar. Pustaka standar dan kelas-kelas Java dilewati, tetapi lambda yang dipanggilnya tidak |
| Melihat variabel | record, list, dan map menampilkan isinya. Lambda juga menampilkan variabel yang dipakainya bersama metode di sekelilingnya |
| Mengevaluasi ekspresi | di daftar pantauan, saat penunjuk diarahkan, atau di konsol: field, pemanggilan metode, operator, indeks, `new`. Lambda tidak didukung |

Konfigurasi `launch` menerima kunci-kunci ini:

| Kunci | Nilai |
|-----|-------|
| `program` | skrip yang dijalankan |
| `command` | `"run"` atau `"test"` sebagai pengganti `program`: menjalankan proyek, atau pengujiannya |
| `args` | argumen, sebagai list |
| `cwd` | direktori tempat menjalankannya; bawaannya direktori skrip itu sendiri |
| `env` | variabel lingkungan |
| `classpath` | entri classpath tambahan untuk skrip, sebagai list |
| `vmArgs` | opsi untuk Java, sebagai list |
| `console` | `"internalConsole"` menampilkan keluaran di debugger. Secara bawaan, editor yang mampu akan membuka terminal, tempat program juga dapat membaca masukan |

Konfigurasi `attach` menerima `host` (`127.0.0.1`), `port` (`5005`), dan `cwd`, yaitu direktori proyek. Jalankan program agar [menunggu debugger](../guide/debugging.md#with-jdb). Program terus berjalan ketika Anda melepaskan sambungan.

Misalnya, di Neovim dengan [nvim-dap](https://github.com/mfussenegger/nvim-dap):

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Dukungan simbol

Server bahasa mengindeks simbol berikut dari dokumen yang terbuka:

- Kelas, antarmuka, enum, dan record
- Metode (`def`)
- Field tingkat kelas (`val` / `var`)
- Argumen metode dan variabel lokal

Simbol itu digunakan untuk pelengkapan, simbol dokumen, dan simbol ruang kerja. Simbol ruang kerja juga mencakup kelas, metode, dan field di berkas lain dalam proyek dokumen yang terbuka.

<!-- en: 9caa180455 -->
## Integrasi dengan VSCode

Pasang [ekstensi Onion Language](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang). Ekstensi ini menjalankan `onion-lsp` ketika Anda membuka berkas `.on`, dan men-debug berkas ketika Anda menekan F5: `src/` sebuah proyek seperti `onion run`, `tests/`-nya seperti `onion test`, dan berkas lain mana pun sebagai skrip. [Instalasi](../getting-started/installation.md#visual-studio-code) menjelaskan cara mendapatkannya.
