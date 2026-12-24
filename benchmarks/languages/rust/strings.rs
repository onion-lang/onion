use std::fmt::Write;
fn main() {
    let mut hits = 0;
    for _ in 0..20 {
        let mut sb = String::new();
        for i in 0..200000 {
            write!(sb, "item-{};", i).unwrap();
        }
        for p in sb.split(';') {
            if p.ends_with('7') {
                let q = p.to_uppercase().replace("ITEM", "X");
                if q.starts_with("X-1") {
                    hits += 1;
                }
            }
        }
    }
    println!("{}", hits);
}
