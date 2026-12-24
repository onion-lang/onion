// The standard library has no channel with several receivers, so a queue with a lock stands in.
use std::{
    collections::VecDeque,
    sync::{Arc, Condvar, Mutex},
    thread,
};
struct Chan {
    q: Mutex<VecDeque<i32>>,
    arrived: Condvar,
    freed: Condvar,
}
fn main() {
    let ch = Arc::new(Chan {
        q: Mutex::new(VecDeque::with_capacity(1024)),
        arrived: Condvar::new(),
        freed: Condvar::new(),
    });
    for _ in 0..4 {
        let ch = ch.clone();
        thread::spawn(move || {
            for i in 0..500000 {
                let mut q = ch.q.lock().unwrap();
                while q.len() == 1024 {
                    q = ch.freed.wait(q).unwrap();
                }
                q.push_back(i);
                ch.arrived.notify_one();
            }
        });
    }
    let readers: Vec<_> = (0..4)
        .map(|_| {
            let ch = ch.clone();
            thread::spawn(move || {
                let mut s = 0i64;
                for _ in 0..500000 {
                    let mut q = ch.q.lock().unwrap();
                    while q.is_empty() {
                        q = ch.arrived.wait(q).unwrap();
                    }
                    s += q.pop_front().unwrap() as i64;
                    ch.freed.notify_one();
                }
                s
            })
        })
        .collect();
    println!(
        "{}",
        readers.into_iter().map(|r| r.join().unwrap()).sum::<i64>()
    );
}
