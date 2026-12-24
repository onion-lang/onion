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

2026-12-24, JDK 21, a virtual machine with 4 processors: 2 for the server and 2 for `wrk`, the
median of 3 runs. Compare the rows with each other, not with other machines.

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion | 96,952 | 38% | 0.60 | 12.63 | 0 |
| 13 bytes of text | nginx | 254,202 | 100% | 0.20 | 0.59 | 0 |
| 13 bytes of text | Go net/http | 102,010 | 40% | 0.59 | 3.15 | 0 |
| JSON, id from the path | Onion | 106,404 | 39% | 0.55 | 11.17 | 0 |
| JSON, id from the path | nginx | 271,793 | 100% | 0.19 | 0.46 | 0 |
| JSON, id from the path | Go net/http | 99,121 | 36% | 0.60 | 3.18 | 0 |
| POST of 1000 bytes, echoed | Onion | 84,931 |  | 0.68 | 19.41 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 84,026 |  | 0.72 | 3.54 | 0 |
| file of 100 KiB | Onion | 36,476 | 48% | 1.51 | 40.43 | 0 |
| file of 100 KiB | nginx | 75,591 | 100% | 0.38 | 42.75 | 0 |
| file of 100 KiB | Go net/http | 41,624 | 55% | 1.39 | 6.98 | 0 |
| a new connection each time | Onion | 36,932 | 76% | 1.50 | 4.70 | 0 |
| a new connection each time | nginx | 48,551 | 100% | 0.39 | 1.37 | 0 |
| a new connection each time | Go net/http | 43,518 | 90% | 1.12 | 6.17 | 0 |
| 1000 connections | Onion | 36,731 | 15% | 28.61 | 79.88 | 375 |
| 1000 connections | nginx | 241,360 | 100% | 2.60 | 5.81 | 0 |
| 1000 connections | Go net/http | 65,658 | 27% | 14.43 | 31.58 | 0 |

- Onion answers short requests about as often as Go. Its slowest answers take longer than Go's.
- Go is still well ahead with 1000 connections.
- With 1000 connections and JDK 21, some requests take over 2 seconds in about one run of three. JDK 25 has not shown that.

The same day with JDK 25, the median of 3 runs of 3 seconds:

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion, JDK 25 | 86,054 | 37% | 0.61 | 10.17 | 0 |
| 13 bytes of text | nginx | 229,780 | 100% | 0.24 | 0.76 | 0 |
| 13 bytes of text | Go net/http | 102,781 | 45% | 0.59 | 3.35 | 0 |
| JSON, id from the path | Onion, JDK 25 | 85,453 | 33% | 0.60 | 10.19 | 0 |
| JSON, id from the path | nginx | 260,964 | 100% | 0.18 | 0.47 | 0 |
| JSON, id from the path | Go net/http | 89,892 | 34% | 0.67 | 3.70 | 0 |
| POST of 1000 bytes, echoed | Onion, JDK 25 | 66,327 |  | 0.82 | 42.15 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 78,596 |  | 0.74 | 3.28 | 0 |
| file of 100 KiB | Onion, JDK 25 | 32,080 | 44% | 1.76 | 7.73 | 0 |
| file of 100 KiB | nginx | 73,708 | 100% | 0.41 | 42.60 | 0 |
| file of 100 KiB | Go net/http | 45,247 | 61% | 1.30 | 6.58 | 0 |
| a new connection each time | Onion, JDK 25 | 43,057 | 79% | 1.18 | 3.44 | 0 |
| a new connection each time | nginx | 54,400 | 100% | 0.34 | 1.20 | 0 |
| a new connection each time | Go net/http | 47,255 | 87% | 1.03 | 5.84 | 0 |
| 1000 connections | Onion, JDK 25 | 67,709 | 29% | 13.95 | 29.16 | 0 |
| 1000 connections | nginx | 237,054 | 100% | 3.15 | 6.50 | 0 |
| 1000 connections | Go net/http | 70,378 | 30% | 13.26 | 30.25 | 0 |

- On JDK 24 or later, connections get virtual threads, and short handlers run on them. 1000 connections
  get as many answers as from Go, and lose no request.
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
