fn sieve(n: usize) -> i32 {
    let mut c = vec![false; n + 1];
    let mut k = 0;
    for i in 2..=n {
        if !c[i] {
            k += 1;
            let mut j = i * 2;
            while j <= n {
                c[j] = true;
                j += i;
            }
        }
    }
    k
}
fn main() {
    let mut l = 0;
    for _ in 0..5 {
        l = sieve(std::hint::black_box(20000000));
    }
    println!("{}", l);
}
