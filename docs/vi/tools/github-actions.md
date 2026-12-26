<!-- en: e444bf45dc -->
# Tích hợp liên tục

Kiểm tra mọi lần push trên GitHub bằng một bước cài Onion, rồi đến các lệnh mà chính bạn vẫn dùng.

<!-- en: f2994efee7 -->
## Workflow cho dự án

Lưu nội dung này thành `.github/workflows/ci.yml`:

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

- `onion fmt --check` thất bại khi có tệp chưa được định dạng, và liệt kê tệp đó.
- `onion check --format github` hiển thị từng lỗi và cảnh báo tại đúng dòng trong pull request. Thêm `--deny-warnings` để thất bại cả khi có cảnh báo.
- `onion test` thất bại khi có bài kiểm thử thất bại. Báo cáo ở dạng JUnit XML mà hầu hết công cụ CI hiển thị được.
- Hãy commit `onion.lock`. Khi đó bản dựng dùng cùng các thư viện như của bạn, được kiểm tra bằng SHA-256.

<!-- en: 5125b1ee4c -->
## `setup-onion`

Bước này cài một JDK, tải bản phát hành, kiểm tra nó với `checksums.txt` của bản phát hành, và đưa `onion`, `onionc`, `onionjar`, `onion-lsp` vào `PATH`. Nó chạy trên Linux, macOS và Windows.

| Đầu vào | Mặc định | Ý nghĩa |
|---|---|---|
| `version` | `latest` | Bản phát hành Onion. Hãy chỉ rõ một bản, để bản phát hành mới không làm hỏng bản dựng của bạn |
| `java-version` | `21` | JDK cần cài (Temurin). `''` dùng Java 17 trở lên đã có sẵn |
| `cache` | `true` | Giữ các thư viện đã tải giữa các lần chạy |

- **Đầu ra:** `version` là phiên bản đã cài.
- **Phần sau `@`** là phiên bản của chính bước này. Các bản phát hành có nó từ `v0.171.0` trở đi. Nó cũng cài được các bản cũ hơn.
- **Trên Windows,** hãy giữ shell mặc định. Trong `shell: bash`, hãy viết `onion.bat`.

<!-- en: 046b303853 -->
## Nhiều hệ thống và phiên bản Java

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
## Script thay vì dự án

Script không cần bước dựng. Hãy chạy nó, hoặc chỉ biên dịch để kiểm tra kiểu:

```yaml
      - run: onionc -d "$RUNNER_TEMP/out" scripts/report.on
      - run: onion scripts/report.on --dry-run
```

<!-- en: f33dc0a719 -->
## Các dịch vụ CI khác

Dùng một image có Java 17 trở lên, và trình cài đặt. Đây là GitLab CI:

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
## Bước tiếp theo

- [CLI dự án](project-cli.md) - Từng lệnh làm gì
- [Trình biên dịch (onionc)](compiler.md) - Các tùy chọn như `--warn error`
