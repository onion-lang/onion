# Measuring the web server

Scripts that compare `Server`'s speed, keep it busy for hours, and check it against the
standards. They run by hand, on Linux, from the root of the checkout. CI does not run them.

Build first, and put the result on your PATH:

```bash
./build.on build
export PATH="$PWD/target/standalone/dist/bin:$PATH"
```

| Script | What it does |
|---|---|
| `Compare.on` | Speed next to nginx and Go's `net/http`. Needs `wrk` and `nginx`; `go` is optional. About 6 minutes |
| `Soak.on` | Hours of mixed clients, while memory, threads and connections are watched |
| `Subject.on` | The server both of them measure |
| `Probed.on` | The server for Http11Probe |

## Speed

```bash
onion benchmarks/server/Compare.on --seconds 5 --rounds 3
```

2026-12-22, commit `d9bb44d`, a virtual machine with 4 processors: 2 for the server and 2 for
`wrk`. Compare the rows with each other, not with other machines. nginx and Go are from the run
with JDK 21; "of nginx" compares with nginx in the same run.

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion, JDK 21 | 74,741 | 28% | 0.81 | 21.89 | 0 |
| 13 bytes of text | Onion, JDK 25 | 36,026 | 15% | 1.67 | 8.69 | 0 |
| 13 bytes of text | nginx | 268,578 | 100% | 0.21 | 0.56 | 0 |
| 13 bytes of text | Go net/http | 102,760 | 38% | 0.58 | 2.80 | 0 |
| JSON, id from the path | Onion, JDK 21 | 74,295 | 27% | 0.81 | 21.12 | 0 |
| JSON, id from the path | Onion, JDK 25 | 38,258 | 15% | 1.58 | 6.61 | 0 |
| JSON, id from the path | nginx | 271,200 | 100% | 0.22 | 0.51 | 0 |
| JSON, id from the path | Go net/http | 97,533 | 36% | 0.62 | 2.67 | 0 |
| POST of 1000 bytes, echoed | Onion, JDK 21 | 53,222 |  | 1.06 | 31.33 | 0 |
| POST of 1000 bytes, echoed | Onion, JDK 25 | 32,781 |  | 1.86 | 7.55 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 84,255 |  | 0.71 | 3.11 | 0 |
| file of 100 KiB | Onion, JDK 21 | 19,462 | 21% | 2.64 | 85.36 | 0 |
| file of 100 KiB | Onion, JDK 25 | 13,904 | 16% | 3.93 | 22.12 | 0 |
| file of 100 KiB | nginx | 91,507 | 100% | 0.34 | 42.29 | 0 |
| file of 100 KiB | Go net/http | 44,357 | 48% | 1.31 | 5.89 | 0 |
| a new connection each time | Onion, JDK 21 | 30,975 | 57% | 1.80 | 5.35 | 0 |
| a new connection each time | Onion, JDK 25 | 23,606 | 43% | 2.21 | 8.39 | 0 |
| a new connection each time | nginx | 54,729 | 100% | 0.38 | 1.23 | 0 |
| a new connection each time | Go net/http | 44,895 | 82% | 1.10 | 6.16 | 0 |
| 1000 connections | Onion, JDK 21 | 35,374 | 16% | 28.17 | 334.08 | 153 |
| 1000 connections | Onion, JDK 25 | 38,559 | 15% | 25.01 | 37.51 | 0 |
| 1000 connections | nginx | 226,718 | 100% | 2.84 | 6.92 | 0 |
| 1000 connections | Go net/http | 76,561 | 34% | 12.15 | 26.27 | 0 |

- On JDK 24 or later, connections get virtual threads. The slowest answers come sooner, and 1000
  connections lose no request. In exchange, 64 busy connections get about half as many answers.
- nginx answers text and JSON from its configuration, without running a program.
- Failures are requests that took longer than 2 seconds, or got an error.

## Hours under load

```bash
onion benchmarks/server/Soak.on --minutes 240 --out soak.csv
onion benchmarks/server/Soak.on --minutes 240 --out soak-tls.csv --tls   # over HTTPS; needs openssl
```

- 50 clients send requests, uploads of 1 to 3 MB, WebSocket messages and nonsense, or hang up halfway. 100 more connect and stay silent.
- With `--tls`, 6 more send many requests at once over HTTP/2, and give some up.
- Every answer is checked.
- It fails when an answer is wrong, memory grows, or threads or connections are left over.

2026-12-22, a heap of 256 MiB, on 4 processors. The first two ran at the same time. All passed:

| | HTTP | HTTPS | HTTPS with HTTP/2 |
|---|--:|--:|--:|
| Commit | `33cc24e` | `75fcc29` | `d9bb44d` |
| JDK | not noted | not noted | 25, with virtual threads |
| Lasted | 240 minutes | 240 minutes | 60 minutes |
| Requests answered | 34,831,473 | 34,507,135 | 10,800,635 |
| Of them over HTTP/2 | | | 2,468,844 |
| WebSocket messages | 9,240,571 | 9,179,320 | 2,281,956 |
| Connections opened | 1,236,670 | 1,319,558 | 336,574 |
| Wrong or missing answers | 0 | 0 | 0 |
| Heap in use, second and last quarter | 11 and 11 MiB | 18 and 17 MiB | 25 and 25 MiB |
| Resident memory, second and last quarter | 183 and 183 MiB | 405 and 410 MiB | 393 and 399 MiB |
| Threads before and after | 22 and 20 | 22 and 20 | 29 and 27 |
| Open files before and after | 22 and 24 | 24 and 24 | 30 and 30 |

- The HTTP run had no uploads yet. HTTP/2 is part of every run with `--tls` now.
- HTTP/2 and virtual threads have not run for longer than an hour.
- The load was steady and moderate, 2400 to 3000 requests a second. It is not the most the server can take.

## Standards

**HTTP/1.1**, with [Http11Probe](https://github.com/MDA2AV/Http11Probe) (.NET 10):

```bash
onion benchmarks/server/Probed.on 8080
dotnet run --project src/Http11Probe.Cli -- --host 127.0.0.1 --port 8080   # in its checkout
```

2026-12-22, commit `33cc24e`: 166 of 170 scored tests pass, 21 of them with a warning. The four
others are answered 400 since #3932, tried by hand; the whole tool has not run again since.

| Request | Answer then | Expected |
|---|---|---|
| `Host: user@example.com` | 200 | 400 |
| `Host: example.com/path` | 200 | 400 |
| `Host: a.example, b.example` | 200 | 400 |
| a byte that is not ASCII in the address | 404 | 400 |

**WebSocket**, with [Autobahn|Testsuite](https://pypi.org/project/autobahntestsuite/) (Python 2.7).
Start `Subject.on 8080`, then run `wstest -m fuzzingclient -s spec.json` with this `spec.json`:

```json
{"outdir": "reports", "servers": [{"agent": "Onion", "url": "ws://127.0.0.1:8080/socket"}], "cases": ["*"], "exclude-cases": []}
```

2026-12-22, commit `75fcc29`, 517 cases:

| Result | Cases |
|---|--:|
| Pass | 292 |
| Pass, but bad UTF-8 is noticed at the end of the message, not at once | 4 |
| For information only | 3 |
| Not offered: compression (12 and 13) | 216 |
| Fail | 2 |

9.1.6 and 9.2.6 fail because they send 16 MiB: the server refuses with 1009, since its limit is 10 MiB.
