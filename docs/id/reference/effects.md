<!-- en: 58942a6267 -->
# Efek

Efek adalah sesuatu yang dapat dilakukan sebuah pemanggilan terhadap dunia di luar program, seperti membaca berkas atau memakai jaringan. Kompilator menghitung efek setiap metode, dan `--effects` mencetaknya:

```bash
$ onionc --effects Report.on
Report#main(java.lang.String[]): console,read
Report#readCfg(java.lang.String): read
Report#<init>(): pure
```

`onionc --effects` mengompilasi dan mencetak. `onion --effects` mencetak, lalu menjalankan skrip.

Halaman ini mencantumkan efek-efek itu, menjelaskan asalnya, dan menyatakan apa yang dijanjikan dan tidak dijanjikan analisisnya. Sebuah `tool` memakainya untuk mendeklarasikan apa yang boleh dilakukannya: lihat [panduan tool](../guide/tools.md).

<!-- en: a3866f3c85 -->
## Kosakatanya

Sebuah metode memiliki himpunan efek. Himpunan kosong dicetak sebagai `pure`.

| Efek | Yang dapat dilakukan pemanggilan |
|---|---|
| `read` | Membaca sistem berkas |
| `write` | Menulis sistem berkas. `Files::copy` memiliki `read` dan `write` |
| `net` | Memakai jaringan, ke arah mana pun |
| `exec` | Memulai, mengganti, atau mengakhiri proses: `Proc::run`, dan juga `System::exit` |
| `env` | Membaca lingkungan proses: variabel lingkungan, properti sistem, direktori kerja, statistik JVM |
| `clock` | Membaca jam atau menunggunya: `DateTime::now`, `Timing::sleep` |
| `rand` | Mengambil dari sumber acak |
| `console` | Memakai stdin, stdout, atau stderr |
| `unknown` | Apa saja: kompilator tidak memiliki informasi tentang pemanggilan ini |

Metode Java yang belum diklasifikasikan siapa pun adalah `unknown`, bukan `pure`. `tool` yang melakukan pemanggilan seperti itu harus mengizinkan `unknown` secara eksplisit.

Satu efek lagi, `mutate`, bersifat internal. Artinya pemanggilan itu menulis memori yang hidup lebih lama darinya: sebuah field, elemen array, koleksi, `StringBuilder`. Efek ini menyangkut keadaan program itu sendiri, jadi `tool` tidak pernah mendeklarasikannya (`requires { mutate }` adalah E0079). Ekspresi [kontrak](specification.md) harus bebas darinya.

```
$ onionc --effects Counter.on
Counter#set(int): mutate
Counter#get(): pure
Counter#<init>(int): pure
```

Konstruktor yang mengisi `this` miliknya sendiri tidak mengubah apa pun, karena belum ada pihak lain yang memegang objek itu. Jadi `new Counter(1)` adalah `pure`.

<!-- en: 69fa931ead -->
## Dari mana informasinya

Kompilator menyertakan sebuah tabel, `onion/effect-table.txt`. Setiap baris mengklasifikasikan satu metode, atau seluruh kelas dengan `*`. Baris untuk satu metode mengalahkan baris untuk kelasnya:

```
onion.DateTime#*=pure
onion.DateTime#now=clock
onion.Files#copy=read,write
onion.Cli#parse=console,exec
```

Tabel itu mencakup:

- **Seluruh pustaka standar.** Kelas yang memiliki efek adalah `Files`, `FileWatcher`, `FileResource`, `Proc`, `Http`, `HttpResource`, `Config`, `IO`, `Terminal`, `Cli`, `DateTime`, `Timing`, `Rand`, `OnionMath`, `Archive`, `Db`, `Migration`, `Migrations`, `Schema`, `Seeds`, `Net`, `Server`, `WebApi`, `Sessions`, `RateLimit`, `Hash`, `Crypt`, `Retry`, `Cache`, `Future`, `Concurrent`, `Log`, dan `ToolCli`. Di antara metode ekstensi bawaan, `getOrPut` pada `Map` (`onion.prelude.Extension$Map_K_V`) adalah `mutate`.
- **Nilai dan koleksi JDK yang umum**, serta `java.time`, yang metode `now`-nya adalah `clock`.
- **Akses berkas JDK**: aliran berkas dan `File` di `java.io`, serta `java.nio.file.Files`. Pembungkus seperti `BufferedReader` tetap `unknown`, karena mungkin membungkus soket atau `System.in`.
- **Pemanggilan JDK yang terkenal dan memiliki efek**: `System::getenv`, `System::exit`, `Runtime::exec`, `Thread::sleep`, dan `PrintStream`, tipe dari `System::out`.

Untuk kelas yang menyimpan keadaan yang dapat berubah, seperti `List`, `Map`, `Set`, `StringBuilder`, `Iterator`, `Matcher`, dan `StringJoiner`, bawaannya adalah `mutate`. Hanya metode yang diketahui tidak menyentuh objek yang dicantumkan sebagai `pure`, begitu pula konstruktornya. Karena itu, metode yang ditambahkan JDK di kemudian hari tidak pernah keliru dianggap `pure`.

Tabel itu mengenal tipe, bukan objek. `PrintStream` dihitung sebagai `console` meskipun menulis ke berkas. Jika itu penting, gunakan `Files` dan `IO`.

<!-- en: da175cbc5d -->
## Pustaka dapat mengklasifikasikan pemanggilannya sendiri

Jar sebuah pustaka boleh membawa tabelnya sendiri, dengan format yang sama, di:

```text
META-INF/onion/effect-table.txt
```

Kompilator membacanya dari setiap jar di classpath kompilasi: `-classpath`, baris `//> using dep` sebuah skrip, dan `[dependencies]` sebuah proyek. `tool` yang memanggil pustaka itu kemudian mendeklarasikan efek yang sebenarnya, seperti `requires { net, env }`, bukan `unknown`.

Sebuah efek dapat menyebutkan operan tetap, `effect:operand`:

```text
# Class#method=effect[:operand][,effect[:operand]...]   or   Class#method=pure
onion.llm.Claude#ask=net:api.anthropic.com,env:ANTHROPIC_API_KEY
onion.llm.Llm#claude=pure
```

- Operannya adalah segala sesuatu dari `:` pertama sampai `,` berikutnya, tanpa spasi di sekitarnya.
- Operan tidak boleh kosong, dan `pure` serta `unknown` tidak menerimanya.
- `--plan` menampilkannya, dan `--contract` mencantumkannya di `staticOperands`, untuk setiap pemanggilan metode itu. Operan ini ditambahkan ke operan yang dibaca dari pemanggilannya sendiri (lihat [Operan yang tertulis di kode sumber](../guide/tools.md#operands-the-source-spells-out)).

Kompilator menerapkan aturan berikut pada tabel sebuah pustaka:

- **Hanya kelasnya sendiri.** Sebuah baris hanya berlaku jika berkas kelasnya ada di jar yang sama. Baris lain diabaikan, dengan satu peringatan per jar, **W0018**.
- **Tabel bawaan menang untuk `onion.*` dan `java.*`.** Pustaka tetap boleh mengklasifikasikan kelas `onion.*` yang tidak dicakup tabel bawaan, seperti `onion.llm.Llm`.
- **Jar pertama di classpath memiliki sebuah kelas.** Jika dua jar mengklasifikasikan kelas yang sama, hanya baris dari yang pertama yang berlaku.
- **Tabel yang rusak diabaikan seluruhnya.** Peringatan **W0017** menyebutkan jar dan barisnya. Pemanggilan ke jar itu kembali menjadi `unknown`, sehingga `tool` yang memakainya gagal dengan E0077.

Kompilator membaca tabel-tabel ini hanya untuk program yang mendeklarasikan `tool`, atau dengan `--effects`. Direktori di classpath tidak dilihat. `--Wno W0017,W0018` meredam kedua peringatan.

<!-- en: 3b1b297eb1 -->
## Cara menghitung himpunan sebuah metode

Kompilator melihat setiap pemanggilan dalam isi metode dan menggabungkan efeknya:

- Pemanggilan ke pustaka mengambil efeknya dari tabel.
- Pemanggilan ke metode atau konstruktor program Anda mengambil efek yang dihitung untuknya, melalui berapa pun jumlah pemanggilan, termasuk rekursi.
- Pemanggilan yang tidak dijelaskan keduanya adalah `unknown`.

Dua kasus mungkin mengejutkan Anda:

- **Lambda** dihitung untuk metode yang membuatnya, bukan untuk yang memanggilnya.
- **Argumen bawaan** dihitung untuk setiap pemanggil yang tidak menuliskannya. Dengan `def f(n: Long = System::currentTimeMillis())`, `f` adalah `pure` dan pemanggil `f()` memiliki `clock`.

Hasilnya menyatakan apa yang *dapat* dilakukan sebuah metode, bukan apa yang akan dilakukannya dalam satu kali jalan. Cabang yang tidak pernah dijalankan tetap dihitung. Pertanyaannya adalah «apa yang saya izinkan ketika menjalankan ini?», jadi efek yang berlebih tidak berbahaya, sedangkan yang kurang berbahaya.

<!-- en: 5e3e6e11ef -->
## Yang tidak dijanjikan

- **Ini bukan sandbox.** Tidak ada yang mencegah sebuah program berjalan. Efek ada agar Anda, atau sebuah `tool`, dapat memutuskan apakah program itu sebaiknya dijalankan.
- **Refleksi, class loader, dan kode native tidak ditelusuri.** Pemanggilan yang mencapainya adalah `unknown`.
- **Tabel itu menggambarkan pustaka standar sebagaimana dirilis.** Jika Anda menyediakan kelas sendiri bernama `onion.Files`, tabel itu tetap menjawab untuknya.
- **Operannya tidak lengkap.** `--plan` juga menampilkan operan yang dapat dibacanya di kode sumber: host dari URL literal, perintah `Proc`, nama yang diberikan ke `System::getenv`, jalur literal. Operan yang bukan literal dicetak sebagai `(operand not statically known)`, dan tidak pernah ditebak.
