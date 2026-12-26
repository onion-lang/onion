<!-- en: 046cef0142 -->
# Kurulum

Bu kılavuz, Onion programlama dilini sisteminize kurmanıza ve ayarlamanıza yardımcı olur.

<!-- en: baa24277b8 -->
## Kurma

Tek bir komut yeter. Ne Java ne de yönetici yetkisi gerekir; yepyeni bir makinede de çalışır.

**Linux ve macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Yeni bir terminal açıp deneyin:

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Kurulum programının yaptıkları:

- **Onion:** en son sürümü indirir ve o sürümün sağlama toplamlarıyla karşılaştırır. `onion`, `onionc`, `onion-repl` ve düzenleyiciler için `onion-lsp` kurulur.
- **Java:** sizdeki JDK 17 veya üstünü kullanır. Yoksa, yalnızca Onion'ın kullandığı bir JDK ([Eclipse Temurin](https://adoptium.net/)) indirir. Kendi Java'nız olduğu gibi kalır.
- **PATH:** komutları, kabuğunuzun başlangıç dosyasında veya Windows kullanıcı ayarlarınızda `PATH`'e ekler.

|  | Linux ve macOS | Windows |
|---|---|---|
| Nereye kurulur | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Güncelleme | Aynı komutu yeniden çalıştırın | Aynı komutu yeniden çalıştırın |
| Başka bir yer | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Belirli bir sürüm | `--version=0.170.0` | `-Version 0.170.0` |
| JDK indirmeden | `--no-jdk` | `-NoJdk` |
| VS Code uzantısını ekleme | `--vscode` | `-VSCode` |
| `PATH`'e dokunmama | `--no-modify-path` | `-NoModifyPath` |
| Onion'ı kaldırma | `--uninstall` | `-Uninstall` |

Seçenekler sona yazılır:

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Diğer Kurulum Yolları

<!-- en: 8dae5e9d9c -->
### ZIP'i İndirme

Bunun için JDK 17 veya üstü gerekir.

1. [Sürümler sayfasından](https://github.com/onion-lang/onion/releases) `onion-dist-<version>.zip` dosyasını indirin.
2. Arşivi açın:
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. İçindeki `bin` dizinini `PATH`'inize ekleyin.

<!-- en: d096ce56f4 -->
### Kaynaktan Derleme

Bunun için JDK 17 veya üstü gerekir, başka bir şey gerekmez.

1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Dağıtımı derleyin. İlk çalıştırma, sürümleri sabitlenmiş bağımlılıkları indirir.
   ```bash
   ./build.on dist
   ```

   Windows'ta bunun yerine `java -jar bootstrap/seed/onion-seed.jar build.on dist` komutunu çalıştırın.

   Arşiv `target/standalone/onion-dist.zip` dosyasıdır. `target/standalone/dist/bin` dizinini doğrudan PATH'e de ekleyebilirsiniz.

3. Derleyiciyi ve bağımlılıklarını tek bir JAR'da paketlemek için şunu çalıştırın
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Kabuk komutlarını `~/.local/bin` içinde istiyorsanız yerel kurulum programını çalıştırın:
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Kurulumu Doğrulama

Onion'ın doğru kurulduğunu denetleyin:

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: ee2d96d297 -->
## Başlangıç Süresi ve JVM Seçenekleri

Onion her çağrıda bir JVM başlatır ve bu sürenin büyük bölümü derleyicinin yüklenmesine gider. Onion bu sınıfları bir başlangıç arşivinde tutar ([sınıf verisi paylaşımı](https://docs.oracle.com/en/java/javase/21/vm/class-data-sharing.html)). Böylece `run/Hello.on` programını çalıştırma süresi yaklaşık 0,32 saniyeden 0,15 saniyeye iner (JDK 21).

Bunun için bir şey yapmanız gerekmez:

- İlk çalıştırma arşivi arka planda oluşturur. Bu yaklaşık iki saniye sürer.
- Onion veya JDK yükseltildikten sonra, bir sonraki çalıştırma yenisini oluşturur.
- Arşiv, `onion.jar` yanındaki `lib/onion.jsa` dosyasıdır (yaklaşık 20 MB). Oraya yazamıyorsanız Onion'ın önbellek dizinine konur (`$ONION_CACHE_DIR`, Linux'ta ise `~/.cache/onion`).

`ONION_CDS_ARCHIVE=<path>` arşivi başka bir yere koyar, `ONION_CDS_ARCHIVE=off` ise kapatır.

Ek JVM seçenekleri `ONION_JAVA_OPTS` içine yazılır:

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

`ONION_DEBUG_STARTUP=1`, başlatıcının JVM'nin sınıf paylaşımı iletilerini gizlemesini durdurur. Bir arşivin neden yok sayıldığını böyle öğrenebilirsiniz.

<!-- en: 994d935ab4 -->
### Konsol kodlaması (Windows)

Windows'ta `onion`, `onionc`, `onion repl` ve proje komutları, çıktı bir Windows konsoluna gitmiyorsa çıktılarını ve tanı iletilerini UTF-8 ile yazar: örneğin bir boru, bir dosya veya Git Bash (mintty) gibi bir terminal. Gerçek bir konsol (cmd.exe, PowerShell, Windows Terminal, VS Code terminali) kendi kod sayfasını korur; zaten onu doğru gösterir. stdout ve stderr ayrı ayrı değerlendirilir; bu yüzden `onion script.on > out.txt` dosyaya UTF-8 yazarken konsoldaki tanı iletileri okunur kalır. Diğer platformlarda yalnızca yerel ayarın eksik olması önemlidir: bir kapsayıcıda veya cron altında Java, çıktıda, argümanlarda ve dosya adlarında her `é` harfini `?` yapardı. Onion orada UTF-8 kullanır. Kaynak dosyalar, `-encoding` başka bir şey belirtmedikçe UTF-8 olarak okunur.

Standart girdi de aynı kurala uyar: `IO::readLine` ve diğer `IO` okuyucuları, boruyu veya dosyayı UTF-8 olarak (`echo 日本語 | onion script.on`), Windows konsolunu ise kendi kod sayfasıyla çözer; bu JDK 17'de de JDK 18+ sürümlerinde de böyledir. Diğer platformlar, JDK 18+ sürümlerinin zaten yaptığı gibi stdin'i UTF-8 olarak okur. `onion.Files` ve `file"…"`, platformun karakter kümesi ne olursa olsun metni her zaman UTF-8 olarak okur ve yazar; başka kodlamalar için `Files::readText`/`writeText` bir `java.nio.charset.Charset` alır.

`ONION_CONSOLE_ENCODING` bu seçimi değiştirir:

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Ayarlanmamışsa veya `auto` ise yukarıda anlatılan davranış geçerlidir. Başka bir kodlamayı sabitlemek için `native` değerini `ONION_JAVA_OPTS` içindeki JVM seçenekleriyle birlikte kullanın: JDK 19+ için `-Dstdout.encoding=...` ve `-Dstderr.encoding=...`, JDK 17 ve 18 için `-Dsun.stdout.encoding=...` ve `-Dsun.stderr.encoding=...`. Standart girdi `-Donion.stdin.encoding=...` ile sabitlenir ve başlatıcılar bunu olduğu gibi bırakır; `native` ile stdin, eskisi gibi JVM'nin varsayılan karakter kümesiyle çözülür.

<!-- en: ba97e5b705 -->
### Derleme arka plan süreci

Her `onionc` çalıştırması, sıra dosyanıza gelmeden önce bir JVM başlatır, derleyiciyi yükler ve onu çalışma anında derler. `ONION_DAEMON=1` ile `onionc` bunun yerine komut satırını bellekte kalan bir derleyici sürecine verir, onun çıktısını ve çıkış kodunu size aktarır. Bu süreç ilk kullanımda başlar; her kullanıcı, JDK ve Onion kurulumu için bir tane vardır. Isınmış derleyiciyi çalıştırmalar arasında tuttuğu için, sıradan tek dosyalık bir derleme eskisinin küçük bir bölümü kadar sürer:

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Süreç, 30 dakika iş gelmezse kendiliğinden durur; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (veya `status`) onu elle yönetir. Yalnızca sizin okuyabildiğiniz bir dizindeki Unix alan soketini dinler (`$XDG_RUNTIME_DIR` veya geçici dizin; `ONION_DAEMON_SOCKET` ile değiştirilir), bu yüzden Java 16 veya üstü gerekir. Sürece ulaşılamadığında veya başlatılamadığında `onionc` eskisi gibi kendi sürecinde derler. `ONION_DAEMON_JAVA_OPTS`, arka plan sürecinin kendisine JVM seçenekleri ekler. `onion script.on` da onu kullanır: arka plan süreci derler ve sınıfları geri verir, program ise her zamanki gibi sizin sürecinizde çalışır.

<!-- en: 663008ccfa -->
## IDE Ayarları

<!-- en: 0ea7605785 -->
### Visual Studio Code

Uzantılar görünümünde "Onion Language" diye arayın veya [Marketplace sayfasını](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang) açın. VSCodium, Cursor ve Windsurf onu [Open VSX](https://open-vsx.org/extension/onion-lang/onion-lang) üzerinde bulur. Bir `.on` dosyası açtığınızda uzantı Onion'ı da kurmayı önerir.

Terminalde `--vscode`, kurulum programının uzantıyı da eklemesini sağlar; bu, bu düzenleyicilerin hepsinde geçerlidir.

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --vscode
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -VSCode
```

Bir `.on` dosyası açın, kesme noktası koymak için satır numarasının soluna tıklayın ve F5'e basın. Hata bildirimleri, tamamlama, başvurular ve bir hata ayıklayıcı elde edersiniz ([dil sunucusu](../tools/language-server.md)).

- **Onion başka bir yerdeyse,** `ONION_HOME` değişkenini `bin` dizinini içeren dizine ayarlayın veya VS Code'da `onion.serverPath` ayarına `onion-lsp` yolunu yazın.
- **Uzantıyı elle eklemek için,** dağıtımdan `editors/onion-lang.vsix` dosyasını alın ve `code --install-extension onion-lang.vsix` komutunu çalıştırın. Bu dosya 0.171.0 sürümünden itibaren yayımlanan sürümlerde bulunur.

<!-- en: 2d5c74c8b5 -->
### Diğer düzenleyiciler

Language Server Protocol destekleyen her düzenleyici `onion-lsp` programını başlatabilir. Program standart girdi ve çıktı üzerinden konuşur. Bkz. [Dil Sunucusu](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Onion derleyicisinin kendisini geliştirmek için:

Deponun kök dizinini açın ve bir JDK ayarlayın. Bağımlılıkları indirmek, derlemek ve Onion testlerini çalıştırmak için terminalde `./build.on test` komutunu çalıştırın.

<!-- en: 455dc78d44 -->
## Sonraki Adımlar

- [Hello World Eğitimi](hello-world.md) - İlk Onion programınızı yazın
- [Hızlı Başlangıç Kılavuzu](quick-start.md) - Temel özellikleri öğrenin
- [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) veya [Python](../guide/from-python.md) bilenler için
