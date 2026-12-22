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

2026-12-22, commit `33cc24e`, JDK 21, a virtual machine with 4 processors: 2 for the server and
2 for `wrk`. Compare the rows with each other, not with other machines.

| Traffic | Server | Requests/s | of nginx | Median ms | 99% ms | Failures |
|---|---|--:|--:|--:|--:|--:|
| 13 bytes of text | Onion | 60,767 | 23% | 0.95 | 30.53 | 0 |
| 13 bytes of text | nginx | 260,314 | 100% | 0.18 | 1.08 | 0 |
| 13 bytes of text | Go net/http | 93,008 | 36% | 0.64 | 3.06 | 0 |
| JSON, id from the path | Onion | 58,114 | 23% | 0.99 | 31.28 | 0 |
| JSON, id from the path | nginx | 257,553 | 100% | 0.18 | 0.52 | 0 |
| JSON, id from the path | Go net/http | 88,205 | 34% | 0.69 | 3.28 | 0 |
| POST of 1000 bytes, echoed | Onion | 46,694 |  | 1.21 | 37.45 | 0 |
| POST of 1000 bytes, echoed | Go net/http | 77,380 |  | 0.77 | 3.73 | 0 |
| file of 100 KiB | Onion | 13,928 | 16% | 3.50 | 127.25 | 0 |
| file of 100 KiB | nginx | 87,377 | 100% | 0.41 | 41.97 | 0 |
| file of 100 KiB | Go net/http | 38,618 | 44% | 1.52 | 7.16 | 0 |
| a new connection each time | Onion | 31,276 | 54% | 1.84 | 5.38 | 0 |
| a new connection each time | nginx | 58,083 | 100% | 0.37 | 1.26 | 0 |
| a new connection each time | Go net/http | 45,247 | 78% | 1.04 | 5.59 | 0 |
| 1000 connections | Onion | 55,929 | 24% | 2.91 | 1660.00 | 298 |
| 1000 connections | nginx | 231,223 | 100% | 3.15 | 7.09 | 0 |
| 1000 connections | Go net/http | 68,079 | 29% | 13.81 | 28.11 | 0 |

- nginx answers text and JSON from its configuration, without running a program.
- Failures are requests that took longer than 2 seconds, or got an error.

## Hours under load

```bash
onion benchmarks/server/Soak.on --minutes 240 --out soak.csv
onion benchmarks/server/Soak.on --minutes 240 --out soak-tls.csv --tls   # over HTTPS; needs openssl
```

- 50 clients send requests, uploads of 1 to 3 MB, WebSocket messages and nonsense, or hang up halfway. 100 more connect and stay silent.
- Every answer is checked.
- It fails when an answer is wrong, memory grows, or threads or connections are left over.

2026-12-22, a heap of 256 MiB, both runs at once on 4 processors. Both passed:

| | HTTP | HTTPS |
|---|--:|--:|
| Commit | `33cc24e` | `75fcc29` |
| Lasted | 240 minutes | 240 minutes |
| Requests answered | 34,831,473 | 34,507,135 |
| WebSocket messages | 9,240,571 | 9,179,320 |
| Connections opened | 1,236,670 | 1,319,558 |
| Wrong or missing answers | 0 | 0 |
| Heap in use, second and last hour | 11 and 11 MiB | 18 and 17 MiB |
| Resident memory, second and last hour | 183 and 183 MiB | 405 and 410 MiB |
| Threads before and after | 22 and 20 | 22 and 20 |
| Open files before and after | 22 and 24 | 24 and 24 |

- The HTTP run had no uploads yet. HTTP/2 has not been part of a run.
- The load was steady and moderate, about 2400 requests a second. It is not the most the server can take.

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
