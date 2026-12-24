# Onion next to Go and Rust

`Compare.on` runs the same 14 small programs in Onion, Go and Rust. It runs by hand, from the root
of the checkout. CI does not run it.

```bash
./build.on build
export PATH="$PWD/target/standalone/dist/bin:$PATH"
onion benchmarks/languages/Compare.on --rounds 5      # about 4 minutes
```

`--only fib,words` runs some of them. Go and Rust are optional.

## Results

Milliseconds for the whole process, the median of 5 runs. 2026-12-24, JDK 21.0.13, Go 1.27.5,
Rust 1.97.0, a virtual machine with 4 processors. Compare the columns with each other, not with
other machines.

| Program | Onion, first run | Onion, later runs | Go | Rust |
|---|--:|--:|--:|--:|
| print one line | 152 | 68 | 3 | 3 |
| calls of a small function (fib 42) | 1,672 | 1,690 | 1,638 | 1,198 |
| arithmetic on objects, 10 million steps | 972 | 884 | 1,016 | 426 |
| allocating binary trees | 599 | 435 | 918 | 868 |
| primes below 20 million, 5 times | 1,007 | 866 | 851 | 890 |
| product of two 1000 x 1000 matrices, 5 times | 1,953 | 1,604 | 6,230 | 4,389 |
| counting 2 million words, 5 times | 960 | 842 | 524 | 331 |
| sorting and grouping 500,000 records, 5 times | 998 | 748 | 1,037 | 160 |
| building, splitting and changing text | 655 | 465 | 627 | 187 |
| 300,000 records to JSON and back | 966 | 759 | 748 |  |
| a 7 MB JSON document, read and written 5 times | 1,271 | 1,128 | 2,140 |  |
| a regular expression on each of 2 million lines | 970 | 753 | 1,255 |  |
| 2 million items through a channel, 8 threads | 656 | 465 | 208 | 2,369 |
| 100,000 tasks that wait 0.1 s, all at once | 659 | 547 | 230 |  |

- **First run** includes compiling the script. **Later runs** reuse its classes.
- Go and Rust programs were compiled before, with `go build` and `rustc -O`. That time is not shown.
- An empty Rust cell: the program needs JSON, regular expressions or light threads, which Rust's
  standard library does not have.

## What the numbers say

- **Long calculations are as fast as Go.** Onion's later runs beat Go in 7 of the 14 rows, and are
  within 3% of it in 3 more.
- **Starting takes about 70 ms, and Go takes 3.** Most of that is the JVM itself: an empty Java
  program takes about 35 ms here.
- Rust is well ahead in text, sorting and floating-point work.
- Onion trails Go in counting with a map, channels and light tasks.

## What is not equal

- The programs are written the plain way in each language, not tuned.
- The JVM probably vectorises the matrix product, and the other two do not in this form. That was not
  checked.
- `sort` in Onion and Go sorts references. So does the Rust version.
- The channel of the Rust version is a queue with a lock.
- Memory is not measured. A JVM uses more of it than a Go or Rust program.
