struct Node {
    left: Option<Box<Node>>,
    right: Option<Box<Node>>,
}
impl Node {
    fn count(&self) -> i32 {
        match (&self.left, &self.right) {
            (Some(l), Some(r)) => 1 + l.count() + r.count(),
            _ => 1,
        }
    }
}
fn make(d: i32) -> Box<Node> {
    if d == 0 {
        Box::new(Node {
            left: None,
            right: None,
        })
    } else {
        Box::new(Node {
            left: Some(make(d - 1)),
            right: Some(make(d - 1)),
        })
    }
}
fn main() {
    let max = 18;
    let long = make(max);
    let mut d = 4;
    while d <= max {
        let times = 1 << (max - d + 4);
        let mut total = 0;
        for _ in 0..times {
            total += make(d).count();
        }
        println!("{} trees of depth {}: {}", times, d, total);
        d += 4;
    }
    println!("{}", long.count());
}
