use std::collections::HashMap;
#[derive(Clone)]
struct P {
    name: String,
    age: i32,
}
fn main() {
    let mut seed: i64 = 1;
    let xs: Vec<P> = (0..500000)
        .map(|_| {
            seed = (seed * 1103515245 + 12345) % 2147483648;
            P {
                name: format!("n{}", seed % 1000),
                age: (seed / 65536 % 100) as i32,
            }
        })
        .collect();
    let mut last = String::new();
    for _ in 0..5 {
        let mut s: Vec<&P> = xs.iter().collect();
        s.sort_by_key(|p| p.age);
        let mut g: HashMap<i32, Vec<&P>> = HashMap::new();
        for p in &xs {
            g.entry(p.age).or_default().push(p);
        }
        last = format!("{}{}{}", s[0].name, s[499999].age, g.len());
    }
    println!("{}", last);
}
