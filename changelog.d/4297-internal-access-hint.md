### Fixed

- **E0013 on a library's `internal` function says so, and names its module.**
  - Before: "this member is not public, and its class comes from a library".
  - Now: "`helper` is `internal` to module `geo` ... only code in that module can use it."
