use std::collections::HashMap;
fn main() {
    let mut words: Vec<String> = Vec::new();
    let mut seed: i64 = 42;
    for _ in 0..2000000 {
        seed = (seed * 1103515245 + 12345) % 2147483648;
        words.push(format!("w{}", (seed / 65536) % 5000));
    }
    let mut top = String::new();
    for _ in 0..5 {
        let mut counts: HashMap<&str, i32> = HashMap::new();
        for w in &words {
            *counts.entry(w.as_str()).or_insert(0) += 1;
        }
        let mut es: Vec<_> = counts.into_iter().collect();
        es.sort_by(|a, b| b.1.cmp(&a.1).then(a.0.cmp(b.0)));
        top = es[..3]
            .iter()
            .map(|(k, v)| format!("{}={}", k, v))
            .collect::<Vec<_>>()
            .join(" ");
    }
    println!("{}", top);
}
