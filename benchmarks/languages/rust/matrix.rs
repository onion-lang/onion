fn mul(a: &Vec<Vec<f64>>, b: &Vec<Vec<f64>>, n: usize) -> Vec<Vec<f64>> {
    let mut c = vec![vec![0.0; n]; n];
    for i in 0..n {
        for k in 0..n {
            let x = a[i][k];
            for j in 0..n {
                c[i][j] += x * b[k][j];
            }
        }
    }
    c
}
fn main() {
    let n = 1000;
    let mut a = vec![vec![0.0; n]; n];
    let mut b = a.clone();
    for i in 0..n {
        for j in 0..n {
            a[i][j] = i as f64 + j as f64 * 0.5;
            b[i][j] = i as f64 - j as f64 * 0.25;
        }
    }
    let mut s = 0.0;
    for t in 1..=5 {
        s += mul(&a, &b, n)[t][t * 2];
    }
    println!("{}", s);
}
