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
median of 3 runs of 3 seconds. Compare the rows with each other, not with other machines.

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion | 115,539 | 33% | 0.52 | 5.56 | 0 |
| 13 bytes of text | nginx | 351,096 | 100% | 0.16 | 0.36 | 0 |
| 13 bytes of text | Go net/http | 117,449 | 33% | 0.52 | 2.77 | 0 |
| JSON, id from the path | Onion | 116,886 | 32% | 0.50 | 11.67 | 0 |
| JSON, id from the path | nginx | 366,538 | 100% | 0.15 | 0.33 | 0 |
| JSON, id from the path | Go net/http | 109,902 | 30% | 0.56 | 3.01 | 0 |
| POST of 1000 bytes, echoed | Onion | 99,862 |  | 0.60 | 14.99 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 99,561 |  | 0.61 | 3.16 | 0 |
| file of 100 KiB | Onion | 47,756 | 45% | 1.28 | 27.64 | 0 |
| file of 100 KiB | nginx | 106,574 | 100% | 0.23 | 42.35 | 0 |
| file of 100 KiB | Go net/http | 52,592 | 49% | 1.15 | 5.06 | 0 |
| a new connection each time | Onion | 43,494 | 66% | 1.21 | 7.53 | 0 |
| a new connection each time | nginx | 65,450 | 100% | 0.27 | 0.82 | 0 |
| a new connection each time | Go net/http | 61,863 | 95% | 0.84 | 4.94 | 0 |
| 1000 connections | Onion | 105,543 | 29% | 8.32 | 21.35 | 0 |
| 1000 connections | nginx | 366,250 | 100% | 2.49 | 3.56 | 0 |
| 1000 connections | Go net/http | 85,921 | 23% | 10.34 | 23.45 | 0 |

- Onion answers short requests about as often as Go. Its slowest answers take longer than Go's.
- With 1000 connections Onion answers more requests than Go, and about as evenly.
- With more than 64 connections, each lets the others go first after every answer. Before that, some
  requests waited for over 2 seconds.
- Go is ahead when every request comes on a new connection.

The same day with JDK 25, the median of 3 runs of 3 seconds:

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion, JDK 25 | 104,314 | 27% | 0.50 | 50.11 | 0 |
| 13 bytes of text | nginx | 384,344 | 100% | 0.15 | 0.27 | 0 |
| 13 bytes of text | Go net/http | 120,722 | 31% | 0.50 | 2.65 | 0 |
| JSON, id from the path | Onion, JDK 25 | 94,483 | 26% | 0.59 | 27.48 | 0 |
| JSON, id from the path | nginx | 368,580 | 100% | 0.15 | 0.25 | 0 |
| JSON, id from the path | Go net/http | 113,519 | 31% | 0.54 | 3.11 | 0 |
| POST of 1000 bytes, echoed | Onion, JDK 25 | 82,211 |  | 0.61 | 11.44 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 100,202 |  | 0.60 | 2.75 | 0 |
| file of 100 KiB | Onion, JDK 25 | 38,696 | 35% | 1.48 | 6.12 | 0 |
| file of 100 KiB | nginx | 109,858 | 100% | 0.25 | 43.00 | 0 |
| file of 100 KiB | Go net/http | 50,939 | 46% | 1.14 | 5.53 | 0 |
| a new connection each time | Onion, JDK 25 | 43,368 | 63% | 1.36 | 2.80 | 0 |
| a new connection each time | nginx | 69,128 | 100% | 0.26 | 0.79 | 0 |
| a new connection each time | Go net/http | 61,428 | 89% | 0.82 | 5.42 | 0 |
| 1000 connections | Onion, JDK 25 | 86,070 | 23% | 11.07 | 18.62 | 0 |
| 1000 connections | nginx | 378,451 | 100% | 2.34 | 2.85 | 0 |
| 1000 connections | Go net/http | 92,502 | 24% | 9.98 | 22.21 | 0 |

- On JDK 24 or later, connections get virtual threads, and short handlers run on them. 1000 connections
  get nearly as many answers as from Go, and lose no request.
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
