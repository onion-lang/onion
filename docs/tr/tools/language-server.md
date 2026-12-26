<!-- en: 2fb110bd4e -->
# Dil Sunucusu (`onion-lsp`)

Onion dil sunucusu `.on` dosyaları için IDE özellikleri sağlar. VSCode uzantısı (`vscode-onion/`) onu kullanır; Language Server Protocol destekleyen her düzenleyiciyle de bütünleştirilebilir.

<!-- en: c19d43c8e5 -->
## Sunucuyu başlatma

```bash
onion-lsp
```

Sunucu, LSP kullanarak stdin/stdout üzerinden iletişim kurar.

<!-- en: 417a3a7431 -->
## Desteklenen özellikler

| Özellik | Açıklama |
|---------|-------------|
| Tanılamalar | Siz yazarken bütün projenin derleme hataları ve uyarıları |
| Üzerine gelme bilgisi | Bir adın bildirimi, çıkarılan tipi ve belge yorumu; anahtar sözcükler ve yerleşik tipler için belgeler |
| Tanıma git | Bir adın gösterdiği şeye, projenin herhangi bir dosyasında atlar |
| Başvuruları bul | Bir adın projedeki her kullanımı, testler dahil |
| Vurgular | İmleçteki adın dosyadaki diğer kullanımları |
| Kod tamamlama | `.`, `?.` ve `::` sonrasında üyeler; başka yerlerde anahtar sözcükler, yerleşikler, modüller ve kullanıcı tanımlı simgeler |
| Belge simgeleri | Sınıfların, arayüzlerin, metotların, enum'ların, record'ların ve alanların anahat görünümü |
| Çalışma alanı simgeleri | Açık belgelerde ve onların projelerinde simge arama |
| İmza yardımı | Bir çağrı yazılırken metot imzaları |
| Simgeyi yeniden adlandırma | İmlecin üzerinde olduğu şeyi projenin her dosyasında yeniden adlandırma |
| Hızlı düzeltmeler | İçe aktarma eklemek gibi, bir hata için düzeltmeler |
| Satır içi ipuçları | Metnin içinde gösterilen çıkarılmış tipler ve parametre adları |
| Biçimlendirme | Boşlukları düzenler; uygulaması `onion fmt` ile ortaktır |
| Anlamsal belirteçler | Her tanımlayıcıyı, belgenin onu ne olarak bildirdiğine göre renklendirir |

<!-- en: c9dce5a45a -->
### Proje tanılamaları

Üst dizinlerinden birinde `onion.toml` olan bir dosya, `onion build` onları nasıl derliyorsa öyle, `src/` altındaki her dosyayla birlikte denetlenir. Önce bir şeyin kaydedilmesi veya derlenmesi gerekmez.

- Düzenleyicide açık bir belge, yeni dosyalar dahil, kaydedilmemiş metniyle hesaba katılır.
- Bir dosyada bir metodu yeniden adlandırdığınızda, eski adı hâlâ kullanan dosyalar hatayı gösterir. Buna açmadığınız dosyalar da dahildir.
- Kapalı dosyalar yalnızca hataları gösterir. Açık dosyalar uyarıları da gösterir.
- Bir dosya ayrıştırılamadığı sürece söz dizimi hatalarını gösterir. Diğer dosyalar onun ayrıştırılabilen son sürümünü kullanmayı sürdürür.
- `tests/` altındaki bir dosya, açık olduğu sürece `src/` ile birlikte denetlenir.

Denetim arka planda çalışır; bu yüzden yazmanız asla engellenmez.

<!-- en: e590ca1843 -->
### Üye tamamlama

`.`, `?.` veya `::` sonrasında liste, öncesindeki şeyin üyelerini içerir; başka bir şey içermez.

| Yazdığınız | Aldığınız |
|---|---|
| `s.`, `String` olan bir `s` ile | metotları ve `String` için uzantı metotları |
| `xs.map { x -> x.` | öğe tipinin üyeleri |
| `this.` | özel üyeler de |
| `IO::`, `Color::` | statik metotlar, statik alanlar, enum sabitleri |

- Tipler derleyiciden gelir; bu yüzden tip çıkarımı ve null denetimleri hesaba katılır.
- Her giriş parametrelerini ve tipini gösterir: `map((Int) -> U): List[U]`.
- Aşırı yüklenmiş bir metot, diğer aşırı yüklemelerin sayısıyla birlikte bir kez listelenir.
- Satır da çevresindeki bloklar da tamamlanmamış olabilir.
- Tip bilinmiyorsa liste, açık belgelerin bildirdiği metotlara ve alanlara döner.

<!-- en: 013fe79784 -->
### Tanım ve üzerine gelme bilgisi

İkisi de aynı sözcüğü aramak yerine, bir adın neyi gösterdiğini derleyiciye sorar.

- `a.run()`, `a` değerinin sınıfındaki `run` metoduna ve argümanların seçtiği aşırı yüklemeye götürür.
- Yerel bir değişken, bir parametre veya bir tip parametresi, kendi kapsamındaki bildirime götürür.
- Bir projede tanım, açmadığınız bir dosyada olabilir.
- Bir kütüphane adının atlanacak tanımı yoktur. Üzerine gelince imzası gösterilir.
- Tipsiz bildirilmiş bir değişkenin üzerine gelince derleyicinin çıkardığı tip gösterilir.
- Üzerine gelince bir sınıfın, metodun veya alanın üstündeki `/** … */` yorumu gösterilir.

Derleyicinin henüz çözemediği kodda ikisi de aynı adlı bildirimlere döner.

<!-- en: 4d595d9cc9 -->
### Başvurular

Başvuruları bul, aynı sözcüğü değil, aynı şeyi adlandıran yerleri listeler.

- Açık olsun olmasın `src/` ve `tests/` içinde arar. Bir betik için betiğin içinde arar.
- Bir arayüzün metodu, onu gerçekleyen metotlar ve onları geçersiz kılanlar tek sayılır.
- Yorumlar ve dizeler dışarıda bırakılır; `#{ … }` ara değerlemesindeki kod sayılır.

<!-- en: 5a79cc8bb9 -->
### Yeniden adlandırma

Yeniden adlandırma, bir adı aynı şeyi gösterdiği her yerde, testler dahil projenin her dosyasında değiştirir.

- Aynı adı taşıyan başka bir değişken, alan veya metot adını korur.
- Bir arayüzün metodu, gerçeklemeleri ve onları geçersiz kılanlarla birlikte yeniden adlandırılır.
- Yorumlar ve dizeler olduğu gibi kalır. `#{ … }` ara değerlemesindeki kod yeniden adlandırılır.
- Ayrılmış bir sözcük ters tırnak içinde yazılır: `` `class` ``.

**Sonuç, siz görmeden önce derlenir.** Her ad hâlâ önceki anlamını taşımalıdır. Taşımıyorsa yeniden adlandırma reddedilir ve ileti nedenini söyler:

| Reddedildiği durum | Örnek |
|---|---|
| yeni ad çakışıyor veya başka bir bildirim tarafından yakalanacak | `b` bir parametreyken `a` adını `b` yapmak |
| adı veya geçersiz kıldığı metodu bir kütüphane bildiriyor | `toString` |
| bir dosya ayrıştırılamıyor | önce söz dizimi hatasını giderin |
| hatalı kod, adı bilinmeyen bir biçimde kullanıyor | önce hatayı giderin |

Yeniden adlandırma, kod dışındaki adları görmez. Şunları kendiniz denetleyin: `derive!` makrosunun bir record bileşeninden aldığı JSON veya YAML anahtarı ve bir parametreden alınan komut satırı bayrağı.

<!-- en: c61ecfbc0d -->
### Hızlı düzeltmeler

İmleci bir hatanın üzerine koyup ampulü açın (VS Code'da `Ctrl+.`).

| Hata | Düzeltme |
|---|---|
| yanlış yazılmış bir ad | iletinin verdiği benzer ada değiştirme |
| E0003, bilinmeyen bir tip | onu projeden, bağımlılıklarından, standart kütüphaneden veya JDK'dan içe aktarma |
| `readText(p)`, varsayılan olarak içe aktarılmaz | `Files::readText(p)` yazma |
| E0070, null olabilecek bir değer | `?.`, `?[` veya `!!` |
| E0042, durumları eksik bir `match` | durumları ekleme |
| E0067, döndürülmeyen bir son ifade | `return` ekleme |
| E0037, gerçeklenmemiş soyut metotlar | onları tipleri ve içe aktarmalarıyla yazma |

- Bir içe aktarma, dosyanın `import { … }` bölümüne alfabetik sırayla girer; bölüm yoksa yenisi başlatılır.
- Bir sınıfın, o adı içeren her paket için bir içe aktarma düzeltmesi vardır. Günlük kullanılan paketler önce gelir.
- Eklenen durumlar ve metotlar, siz yazana kadar `UnsupportedOperationException` fırlatır.

<!-- en: ea6c7a9559 -->
### Satır içi ipuçları

Düzenleyici, kodun yazmadığı şeyleri gösterir. Gri metin dosyanın parçası değildir.

| Yazdığınız | Gördüğünüz |
|---|---|
| `val ys = xs.map { x -> x.length() }` | `val ys: List[Int] = xs.map { x: String -> x.length() }` |
| `foreach (k, v) in m { … }` | `foreach (k: String, v: Int) in m { … }` |
| `connect("db", 3, true)` | `connect(host: "db", retries: 3, verbose: true)` |

- Satırın zaten gösterdiği bir tip için ipucu verilmez: `val n = 1`, `val b = new StringBuilder()`.
- Yalnızca sabit argümanlar parametre adı alır. Tek harfli bir ad gösterilmez.
- Tek parametrenin adı da gösterilmez; sabit `true`, `false` veya `null` ise gösterilir.
- Bir map'ten veya Java metodundan gelen sayı, null olabilse de `Int` olarak görünür.

VS Code'da kapatmak için `"editor.inlayHints.enabled": "off"` ayarlayın.

<!-- en: cefc433f2e -->
### Anlamsal belirteçler

Düzenleyicinin kendi renklendirmesi sözcüğün görünüşüne bakar; bu yüzden `Greeter`, `greet` ve `count` birbirine benzer. Sunucu her adı, belgenin onu ne olarak bildirdiğine göre renklendirir: sınıf, arayüz, enum, record, metot, alan veya yerel değişken.

- **Emin olmadığı bir ad, düzenleyicinin rengini korur.** `conforms` gibi yalnızca bazı yerlerde anahtar sözcük olan sözcükler de buna dahildir.
- **Temanız bunu desteklemelidir.** VS Code'da `"editor.semanticHighlighting.enabled": true` bunu her tema için açar.

<!-- en: d3d3738f47 -->
### Biçimlendirme

Düzenleyici bir dosyayı tam olarak `onion fmt` gibi biçimlendirir; bu yüzden düzenleyici ile CI denetimi her zaman aynı sonucu verir.

- Noktalama çevresindeki boşlukları sıkılaştırır. Yeniden girintileme yapmaz, satır sonlarını taşımaz ve sekmelere dokunmaz. [Neden](project-cli.md#onion-fmt)
- Dosyayı değiştirmeden önce, yeni metnin eskisiyle aynı simgelere sahip olduğunu denetler. Değilse dosya olduğu gibi kalır.

<!-- en: 16588c2b2a -->
### Sınıf yolu ve betik bağımlılıkları (`//> using`)

Üst dizinlerinden birinde `onion.toml` olan bir dosya, `onion build` onu nasıl derliyorsa öyle doğrulanır: projenin diğer kaynakları ve `onion.toml` dosyasının bildirdiği bağımlılıklarla. Olmayan bir dosya bağımsız bir betiktir ve `.` ile [`//> using dep` yönergelerinin](script-runner.md) çözümlendiği jar'lara göre doğrulanır. Ayrıştırıcı, çözümleyici ve önbellek `onion script.on` ve `onionc` ile aynıdır; böylece düzenleyici, çalıştırmanın gördüğü sınıf yolunu görür.

- **İndirme, düzenleyiciyi asla engellemez.** Kütüphaneler gelene kadar yönerge satırlarındaki bir not bunu söyler ve betiğin hataları bekletilir. Ardından dosya yeniden denetlenir.
- **Bozuk bir yönerge**, kendi satırında ve sütununda, `onion` ve `onionc` komutlarının yazdırdığı iletiyle bir hatadır. Dosyanın geri kalanı yine de betiğin en son çözümlediği jar'lara göre doğrulanır.
- **Çözümlenemeyen bir bağımlılık**, yönerge satırlarında çözümleyicinin iletisiyle bir hatadır ve dosya onsuz doğrulanır. Başarısızlık her tuş vuruşunda yeniden denenmez, hatırlanır; dosyayı kaydetmek yeniden dener.
- **Bir projenin içinde yönergeler kullanılmaz**, çünkü `onion build` da kullanmaz; yönerge satırlarındaki bir uyarı, bağımlılığı `onion.toml` içinde bildirmenizi söyler. (`onion file.on` ve `onionc file.on`, dosya doğrudan verildiğinde onları yine okur.)

<!-- en: f0f09cdc5b -->
## Hata ayıklama

`onion-lsp --debug-adapter`, düzenleyiciler için bir hata ayıklayıcıdır. stdin/stdout üzerinden [Debug Adapter Protocol](https://microsoft.github.io/debug-adapter-protocol/) kullanır. JDK gerektirir; `jdk.jdi` modülü olmayan bir Java çalışma ortamı yeterli değildir.

| Yapabilecekleriniz | Notlar |
|---------|-------|
| Bir satırda durma | yalnızca bir koşul sağlandığında durma (`count > 10`) veya durmadan ileti yazma (`count is {count}`) da mümkündür |
| Bir istisnada durma | varsayılan olarak yakalanmamış olanda; isterseniz yakalananlarda da |
| Adımlama | üzerinden, içine ve dışına. Standart kütüphane ve Java sınıfları atlanır, ama onların çağırdığı bir lambda atlanmaz |
| Değişkenlere bakma | record'lar, listeler ve map'ler içeriklerini gösterir. Bir lambda, çevresindeki metotla paylaştığı değişkenleri de gösterir |
| Bir ifadeyi değerlendirme | izleme listesinde, üzerine gelince veya konsolda: alanlar, metot çağrıları, işleçler, dizinler, `new`. Lambda'lar değil |

Bir `launch` yapılandırması şu anahtarları kabul eder:

| Anahtar | Değer |
|-----|-------|
| `program` | çalıştırılacak betik |
| `command` | `program` yerine `"run"` veya `"test"`: projeyi veya testlerini çalıştırır |
| `args` | argümanlar, liste olarak |
| `cwd` | çalıştırılacağı dizin; varsayılan olarak betiğin kendi dizini |
| `env` | ortam değişkenleri |
| `classpath` | bir betik için ek sınıf yolu girişleri, liste olarak |
| `vmArgs` | Java seçenekleri, liste olarak |
| `console` | `"internalConsole"` çıktıyı hata ayıklayıcıda gösterir. Varsayılan olarak, bunu yapabilen bir düzenleyici bir terminal açar; program orada girdi de okuyabilir |

Bir `attach` yapılandırması `host` (`127.0.0.1`), `port` (`5005`) ve projenin dizini olan `cwd` anahtarlarını kabul eder. Programı [hata ayıklayıcı bekleyecek](../guide/debugging.md#with-jdb) biçimde başlatın. Bağlantıyı kestiğinizde çalışmayı sürdürür.

Örneğin Neovim'de [nvim-dap](https://github.com/mfussenegger/nvim-dap) ile:

```text
local dap = require("dap")
dap.adapters.onion = { type = "executable", command = "onion-lsp", args = { "--debug-adapter" } }
dap.configurations.onion = {
  { type = "onion", request = "launch", name = "Script", program = "${file}" },
  { type = "onion", request = "launch", name = "Tests", command = "test", cwd = "${workspaceFolder}" },
}
```

<!-- en: 540d16fc15 -->
## Simge desteği

Dil sunucusu, açık belgelerdeki şu simgeleri dizine ekler:

- Sınıflar, arayüzler, enum'lar ve record'lar
- Metotlar (`def`)
- Sınıf düzeyindeki alanlar (`val` / `var`)
- Metot argümanları ve yerel değişkenler

Bunlar tamamlama, belge simgeleri ve çalışma alanı simgeleri için kullanılır. Çalışma alanı simgeleri, açık bir belgenin projesindeki diğer dosyaların sınıflarını, metotlarını ve alanlarını da kapsar.

<!-- en: 9caa180455 -->
## VSCode ile bütünleştirme

[Onion Language uzantısını](https://marketplace.visualstudio.com/items?itemName=onion-lang.onion-lang) kurun. Bir `.on` dosyası açtığınızda `onion-lsp` sunucusunu başlatır ve F5'e bastığınızda dosyada hata ayıklar: bir projenin `src/` dizinini `onion run`, `tests/` dizinini `onion test` gibi, diğer her dosyayı ise betik olarak. Nasıl edinileceğini [Kurulum](../getting-started/installation.md#visual-studio-code) anlatır.
