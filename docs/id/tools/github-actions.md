<!-- en: e444bf45dc -->
# Integrasi Berkelanjutan

Periksa setiap push di GitHub dengan satu langkah yang memasang Onion, lalu perintah yang Anda gunakan sendiri.

<!-- en: f2994efee7 -->
## Workflow untuk proyek

Simpan ini sebagai `.github/workflows/ci.yml`:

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

- `onion fmt --check` gagal jika ada berkas yang belum diformat, dan menampilkannya.
- `onion check --format github` menampilkan setiap kesalahan dan peringatan di barisnya pada pull request. Tambahkan `--deny-warnings` agar gagal juga saat ada peringatan.
- `onion test` gagal jika ada pengujian yang gagal. Laporannya berupa JUnit XML, yang dapat ditampilkan sebagian besar alat CI.
- Commit `onion.lock`. Build kemudian menggunakan pustaka yang sama dengan milik Anda, diperiksa dengan SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Langkah ini memasang JDK, mengunduh rilis, memeriksanya dengan `checksums.txt` milik rilis tersebut, dan menaruh `onion`, `onionc`, `onionjar`, serta `onion-lsp` di `PATH`. Langkah ini berjalan di Linux, macOS, dan Windows.

| Masukan | Bawaan | Arti |
|---|---|---|
| `version` | `latest` | Rilis Onion. Sebutkan satu, agar rilis baru tidak dapat merusak build Anda |
| `java-version` | `21` | JDK yang dipasang (Temurin). `''` menggunakan Java 17 atau lebih baru yang sudah ada |
| `cache` | `true` | Menyimpan pustaka yang diunduh di antara eksekusi |

- **Keluaran:** `version` adalah versi yang dipasang.
- **Bagian setelah `@`** adalah versi langkah itu sendiri. Rilis memuatnya sejak `v0.171.0`. Langkah ini juga dapat memasang rilis yang lebih lama.
- **Di Windows,** pertahankan shell bawaan. Dalam `shell: bash`, tulis `onion.bat`.

<!-- en: 046b303853 -->
## Beberapa sistem dan versi Java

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
## Skrip, bukan proyek

Skrip tidak memerlukan build. Jalankan, atau cukup kompilasi untuk memeriksa tipenya:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Layanan CI lainnya

Gunakan image dengan Java 17 atau lebih baru, dan pemasangnya. Ini GitLab CI:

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
## Langkah Berikutnya

- [CLI Proyek](project-cli.md) - Fungsi setiap perintah
- [Kompilator (onionc)](compiler.md) - Opsi seperti `--warn error`
