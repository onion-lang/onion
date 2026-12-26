<!-- en: b887ec83ad -->
# Derleyici Mimarisi

Onion derleyicisi `.on` dosyalarını yedi aşamada JVM bayt koduna dönüştürür. Kendisi de Onion ile yazılmıştır.

<!-- en: c2585966fd -->
## Genel Bakış

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` aşamaları sırayla çalıştırır. Hata bulan bir aşama derlemeyi durdurur. Çöken bir aşama, adıyla birlikte `I0000` olarak bildirilir.

Her aşamanın aldığı süreyi görmek için `--profile-compile` ile derleyin.

<!-- en: 88821731d4 -->
## Kaynağın Yeri

Derleyici iki ağaca ayrılmıştır, çünkü [derleme](../contributing/building.md#how-the-build-works) birini öbüründen önce derler:

| Ağaç | İçeriği |
|---|---|
| `src/main/onion/onion/compiler/` | Tarayıcı, iki söz dizimi ağacı, sınıf arama, hata değerleri |
| `src/main/onion-late/onion/compiler/` | Aşamaların kendisi |

Aşağıdaki yollar, ikisinden birindeki `onion/compiler/` dizininden başlar.

<!-- en: 9fd482972c -->
## Aşama 1: Ayrıştırma

Ayrıştırıcı, elle yazılmış bir özyinelemeli iniş ayrıştırıcısıdır. `parser/OnionScanner.on` içindeki tarayıcının simgelerini okur ve `AST.on` içinde tanımlanan tipsiz AST'yi kurar.

Dilbilgisi `parser/` içindeki dosyalara bölünmüştür:

| Dosya | Neyi ayrıştırır |
|---|---|
| `TypeParser.on` | Tipler ve parametreler |
| `LiteralParser.on` | Sayılar ve karakter dizileri |
| `ExpressionParser.on` | İşleçler, çağrılar, lambdalar |
| `StatementParser.on` | Bloklar, denetim akışı, örüntüler |
| `DeclarationParser.on` | İşlevler, tipler, üyeler |
| `OnionFastParser.on` | Dosyanın tamamı ve içe aktarmaları |

Ayrıştırıcı başarısız olunca `OnionSourceParsing.on` onu kurtarma kipinde yeniden çalıştırır. Bu tur yalnızca ilkini değil, birden çok söz dizimi hatasını toplar.

<!-- en: 9676dbb48f -->
## Aşama 2: Yeniden Yazma

`rewrite/OnionRewriting.on`, henüz hiçbir tip bilinmezken kullanışlı söz dizimini daha yalın bir söz dizimine dönüştürür:

| Yazılan | Dönüştürüldüğü dosya |
|---|---|
| Parametreli `main`, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Trait örnekleri | `TraitRewriting.on` |
| `case` içeren bir `enum` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Aşama 3: Tip Denetimi

`typing/TypingRun.on` bütün dosyaların üzerinden dört kez geçer:

1. `OnionHeaderPass.on` sınıfları, arayüzleri, record'ları, enum'ları ve takma adları kaydeder.
2. `OnionOutlinePass.on` üyeleri, üst tipleri ve tip parametrelerini çözümler.
3. `TypingBodyPass.on` metotların ve kurucuların gövdelerini denetler ve tipleri çıkarır.
4. `OnionDuplicationPass.on` yinelenen üyeleri ve tip silme sonucunda aynı hale gelen metotları bulur.

Ardından etkileri ve sözleşmeleri denetler. Sonuç, `TypedAST.on` içinde tanımlanan tipli AST'dir: her ifadenin bir tipi vardır ve her ad, anlamına karşılık gelen şeyi gösterir.

`typing/` içinde bilinmesi gereken dosyalar:

| Dosya | Ne yapar |
|---|---|
| `OnionExpressionDispatch.on` | Her ifade türünü, ona tip veren koda gönderir |
| `OnionNameResolution.on` | Bir adın belirttiği tipi bulur |
| `MethodResolution.on` | Aşırı yüklemeler arasından seçer |
| `GenericMethodTypeArguments.on` | Bir çağrının tip argümanlarını çıkarır |
| `OnionMethodCalls.on` | Metot çağrılarına tip verir |

Sınıflar `ClassTable.on`, yerel değişkenler `LocalContext.on` üzerinden aranır.

<!-- en: 67be83bc16 -->
## Aşama 4: Kuyruk Çağrısı Eniyilemesi

`optimization/OnionTailCallOptimization.on`, kuyruk konumunda kendisini çağıran bir metodu döngüye dönüştürür. Metot, hiçbir şeyin geçersiz kılamayacağı bir metot olmalıdır: private, static, final veya hiçbir şeyin genişletemeyeceği bir sınıfta.

<!-- en: 2afd6b3975 -->
## Aşama 5: Karşılıklı Özyineleme Eniyilemesi

`optimization/OnionMutualRecursionOptimization.on`, birbirini çağıran bir grup `@TailRecursive` metodu tek bir döngüye dönüştürür. Bir grup koşulları sağlamazsa `W0016` uyarısı verir.

<!-- en: 1b7f753a7e -->
## Aşama 6: Kod Üretimi

`backend/asm/OnionCodeGeneration.on`, sınıf dosyalarını [ASM](https://asm.ow2.io/) kütüphanesiyle yazar. Dosyalar Java 17 veya daha yenisinde çalışır.

| `backend/asm/` içindeki dosya | Ne yapar |
|---|---|
| `OnionCodeVisitor.on` | Tipli AST'nin her düğümünü, onu üreten koda gönderir |
| `MethodEmitter.on` | Bir metodu yazar |
| `OnionLocalSlots.on` | Yerel değişkenlere yuvalarını verir |
| `AsmUtil.on` | Onion tiplerini JVM tipleriyle eşler |

<!-- en: 4a30e2176c -->
## Aşama 7: Sözleşme Denetimleri

`verification/OnionContractChecks.on`, az önce derlenen programın bazı bölümlerini çalıştırır:

- bir `history` yan tümcesine karşı örnek;
- `ensures result` içeren bir yüklem, örnek değerlerle;
- her `Shape`: yazdırdığı şey, geri okunduğunda aynı değeri vermelidir.

Yalnızca dışarıya etkisi olmayan kod çalıştırılır.

<!-- en: 162a4d4b9f -->
## Sonuçlar ve Hatalar

Araçlar derleyiciye `OnionCompiler.on` üzerinden girer. `compile` bir `CompilationOutcome` döndürür:

- `Success(classes)`: bellekteki sınıf dosyaları;
- `Failure(errors)`: bir `CompileError` listesi.

`compileDetailed` ayrıca uyarıları, süreleri ve ağaçları verir.

`CompilationReporter.on` bir hatayı koduyla, yeriyle ve çoğu zaman bir ipucuyla yazdırır:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Hata Kodları](error-codes.md) her kodu açıklar.

<!-- en: dc785b21c2 -->
## Araçlar

Komutlar aynı derleyiciyi paylaşır. Giriş noktaları `src/main/onion-late/onion/tools/` içindedir:

| Komut | Dosya |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | Betikleri `OnionScriptRunner.on` üzerinden çalıştıran `OnionShell.on` |
| `onion repl` | `Repl.on` |

`onion`, bir betiğin sınıflarını bellekte tutar ve `OnionClassLoader.on` ile yükler.

<!-- en: dbdbc5822d -->
## Kendi Kendini Derleme

Kendi diliyle yazılmış bir derleyicinin başlamak için kendisinin daha eski bir kopyasına ihtiyacı vardır. O kopya tohumdur: `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap`, yeni derleyicinin kendi sınıf dosyalarını baytı baytına yeniden ürettiğini denetler.

<!-- en: 83ffe8871c -->
## Sonraki Adımlar

- [Dil Belirtimi](specification.md) - Dilin ayrıntıları
- [Kaynaktan Derleme](../contributing/building.md) - Derleyiciyi derleme
- [Geliştirme Kılavuzu](../contributing/development.md) - Derleyiciyi değiştirme
