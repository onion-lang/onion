<!-- en: e444bf45dc -->
# Sürekli Entegrasyon

Onion'ı kuran tek bir adımla ve ardından kendi kullandığınız komutlarla GitHub'daki her push'u denetleyin.

<!-- en: f2994efee7 -->
## Proje için bir workflow

Bunu `.github/workflows/ci.yml` olarak kaydedin:

```yaml
name: ci
on:
  pull_request:
  push:
    branches: [main]

permissions:
  contents: read

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - uses: onion-lang/onion/setup-onion@v0.171.0
        with:
          version: 0.171.0
      - run: onion fmt --check
      - run: onion check --format github
      - run: onion test --report-xml target/test-reports/junit.xml
      - run: onion package
      - uses: actions/upload-artifact@v7
        if: always()
        with:
          name: build
          path: |
            target/test-reports/
            target/*.jar
```

- `onion fmt --check`, biçimlendirilmemiş dosya olduğunda başarısız olur ve onu listeler.
- `onion check --format github` her hata ve uyarıyı pull request'teki satırında gösterir. Uyarıda da başarısız olması için `--deny-warnings` ekleyin.
- `onion test`, bir test başarısız olduğunda başarısız olur. Rapor, çoğu CI aracının gösterebildiği JUnit XML biçimindedir.
- `onion.lock`'u commit edin. Derleme o zaman sizinkiyle aynı kütüphaneleri, SHA-256 ile denetleyerek kullanır.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Adım bir JDK kurar, sürümü indirir, onu sürümün `checksums.txt` dosyasıyla denetler ve `onion`, `onionc`, `onionjar` ile `onion-lsp`'yi `PATH`'e koyar. Linux, macOS ve Windows'ta çalışır.

| Girdi | Varsayılan | Anlamı |
|---|---|---|
| `version` | `latest` | Onion sürümü. Yeni bir sürüm derlemenizi bozmasın diye birini belirtin |
| `java-version` | `21` | Kurulacak JDK (Temurin). `''`, zaten bulunan Java 17 veya üstünü kullanır |
| `cache` | `true` | İndirilen kütüphaneleri çalıştırmalar arasında saklar |

- **Çıktı:** `version`, kurduğu sürümdür.
- **`@`'den sonraki kısım**, adımın kendi sürümüdür. Sürümlerde `v0.171.0`'dan itibaren bulunur. Daha eski sürümleri de kurabilir.
- **Windows'ta** varsayılan kabuğu koruyun. `shell: bash` içinde `onion.bat` yazın.

<!-- en: 046b303853 -->
## Birden çok sistem ve Java sürümü

```yaml
jobs:
  test:
    strategy:
      matrix:
        os: [ubuntu-latest, macos-latest, windows-latest]
        java: ['17', '25']
    runs-on: ${{ matrix.os }}
    steps:
      - uses: actions/checkout@v7
      - uses: onion-lang/onion/setup-onion@v0.171.0
        with:
          version: 0.171.0
          java-version: ${{ matrix.java }}
      - run: onion test
```

<!-- en: c641f3ec2f -->
## Proje yerine betik

Betik derleme adımı gerektirmez. Onu çalıştırın veya tiplerini denetlemek için yalnızca derleyin:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Diğer CI hizmetleri

Java 17 veya üstü olan bir imaj ve kurulum programını kullanın. Bu, GitLab CI:

```yaml
test:
  image: eclipse-temurin:21
  script:
    - curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --version=v0.171.0
    - export PATH="$HOME/.local/bin:$PATH"
    - onion test --coverage --report-xml target/junit.xml
  coverage: '/Line coverage: ([0-9.]+)%/'
  artifacts:
    when: always
    reports:
      junit: target/junit.xml
      coverage_report:
        coverage_format: cobertura
        path: target/coverage/cobertura.xml
```

<!-- en: 5b796c2ed5 -->
## Sonraki Adımlar

- [Proje CLI](project-cli.md) - Her komutun yaptığı
- [Derleyici (onionc)](compiler.md) - `--warn error` gibi seçenekler
