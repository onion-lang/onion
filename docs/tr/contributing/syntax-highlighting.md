<!-- en: ca492e4406 -->
# Söz Dizimi Renklendirme

Onion kodunu iki renklendirici boyar. İkisi de derleyicinin ayrıştırıcısını izler.

| Ne | Dosya | Anahtar sözcüklerin geldiği yer |
|---|---|---|
| **Asıl kaynak** | `TokenKinds.on` ve ayrıştırıcı (`src/main/onion-late/onion/compiler/parser/`) | derleyici |
| Bu belge sitesi | `tools/site/src/Highlighter.on` | katı anahtar sözcükler ve sabitler derleyicinin kendi sözcük çözümleyicisinden; bağlamsal anahtar sözcükler elle yazılmış listeden |
| VS Code ve başka düzenleyiciler için TextMate dilbilgisi | `vscode-onion/syntaxes/onion.tmLanguage.json` | elle yazılmış liste |

- **Katı anahtar sözcük**, `class` gibi, tarayıcının her zaman anahtar sözcük olarak okuduğu sözcüktür.
- **Bağlamsal anahtar sözcük**, `tool` veya `shape` gibi, yalnızca tek bir konumda anahtar sözcüktür. Başka her yerde sıradan bir addır.

<!-- en: d0aca29e08 -->
## Anahtar Sözcük Ekleme

1. Katı bir anahtar sözcüğü `TokenKinds.on` dosyasına, bağlamsal olanı ise onu okuyan ayrıştırıcı dosyasına ekleyin.
2. Onu `vscode-onion/syntaxes/onion.tmLanguage.json` dosyasına ekleyin.
3. Bağlamsal bir anahtar sözcüğü `tools/site/src/Highlighter.on` içindeki `isSoftKeyword` işlevine de ekleyin.
4. Derleyin, sonra `SyntaxHighlightingDrift_test.on` testini [çalıştırın](building.md#one-suite).

Bağlamsal bir anahtar sözcüğü yalnızca ayrıştırıcının kabul ettiği yerde renklendirin: `val shape = 1` renksiz kalmalıdır. TextMate dilbilgisinde `\btool\b(?=\s+[a-zA-Z_]\w*\s*\()` gibi bir ileri bakış kullanın.

TextMate anahtar sözcük kurallarını, önekli karakter dizilerinin kuralından önce tutun. Derleyici `return"x"` ifadesini `return` çağrısı olarak değil, bir anahtar sözcük ve bir karakter dizisi olarak okur.

Site, tohumdaki sözcük çözümleyiciyi kullanır. Yeni bir katı anahtar sözcük orada bir sonraki `./build.on update-seed` çalıştırmasından sonra renklenir.

<!-- en: 459d8782f4 -->
## Uyumsuzluk Testi

`src/test/onion/tests/SyntaxHighlightingDrift_test.on` anahtar sözcükleri ayrıştırıcıdan okur ve şu durumlarda başarısız olur:

- TextMate dilbilgisinde bir anahtar sözcük eksikse veya ayrıştırıcının bıraktığı bir sözcük hâlâ duruyorsa;
- TextMate dilbilgisinde ham karakter dizileri, `|>` veya ters tırnak içindeki adlar eksikse;
- sitede bağlamsal bir anahtar sözcük eksikse.

<!-- en: 3f9c037110 -->
## Belgeleri Oluşturma

```bash
java -cp bootstrap/seed/onion-seed.jar onion.tools.CompilerFrontend -d target/site-tool tools/site/src/*.on
java -cp bootstrap/seed/onion-seed.jar:target/site-tool onion.site.Main build
```

Bu, siteyi `site/` içine yazar. Önizlemek için JDK 18 veya daha yenisindeki web sunucusunu kullanın:

```bash
jwebserver -d "$PWD/site"
```

Oluşturma işlemi şunlardan birini bulunca başarısız olur ve dosyanın adını verir:

- bozuk bir bağlantı;
- `docs/site.json` içindeki gezinmede bulunmayan bir sayfa;
- derleyicinin sözcük çözümleyicisinin okuyamadığı bir `onion` kod bloğu;
- dil adı bilinmeyen bir kod bloğu.

`./build.on test-scripts` ve `.github/workflows/docs.yml` aynı denetimleri yapar.

<!-- en: d0a68d1d7a -->
## GitHub

`onion` kod blokları github.com'da renksizdir ve bu depo bunu değiştiremez. GitHub yalnızca [github-linguist](https://github.com/github-linguist/linguist) içindeki dilleri renklendirir; oraya girmek için birçok depoya yayılmış en az 2000 dosya gerekir.

`.on` dosyaları ise renklidir. `.gitattributes`, GitHub'a onları söz dizimi yakın olan Scala olarak göstermesini söyler ve dil istatistiklerinin dışında tutar:

```
*.on linguist-language=Scala linguist-detectable=false
```

`def`, `val` ve `class` gibi ortak sözcükler doğru görünür. `conforms` ve `foreach` gibi yalnızca Onion'da olanlar renksiz kalır.

Kod bloklarının etiketini `onion` olarak bırakın. Belgelerdeki örnekleri derleyen testler onları bu etiketle bulur.
