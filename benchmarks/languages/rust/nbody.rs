struct Body {
    x: f64,
    y: f64,
    z: f64,
    vx: f64,
    vy: f64,
    vz: f64,
    mass: f64,
}
fn b(x: f64, y: f64, z: f64, vx: f64, vy: f64, vz: f64, mass: f64) -> Body {
    Body {
        x,
        y,
        z,
        vx,
        vy,
        vz,
        mass,
    }
}
fn advance(bs: &mut Vec<Body>, dt: f64) {
    let n = bs.len();
    for i in 0..n {
        let (l, r) = bs.split_at_mut(i + 1);
        let a = &mut l[i];
        for b in r.iter_mut() {
            let (dx, dy, dz) = (a.x - b.x, a.y - b.y, a.z - b.z);
            let d2 = dx * dx + dy * dy + dz * dz;
            let mag = dt / (d2 * d2.sqrt());
            a.vx -= dx * b.mass * mag;
            a.vy -= dy * b.mass * mag;
            a.vz -= dz * b.mass * mag;
            b.vx += dx * a.mass * mag;
            b.vy += dy * a.mass * mag;
            b.vz += dz * a.mass * mag;
        }
    }
    for b in bs.iter_mut() {
        b.x += dt * b.vx;
        b.y += dt * b.vy;
        b.z += dt * b.vz;
    }
}
fn energy(bs: &Vec<Body>) -> f64 {
    let mut e = 0.0;
    for i in 0..bs.len() {
        let a = &bs[i];
        e += 0.5 * a.mass * (a.vx * a.vx + a.vy * a.vy + a.vz * a.vz);
        for b in &bs[i + 1..] {
            let (dx, dy, dz) = (a.x - b.x, a.y - b.y, a.z - b.z);
            e -= a.mass * b.mass / (dx * dx + dy * dy + dz * dz).sqrt();
        }
    }
    e
}
fn main() {
    let sm = 4.0 * std::f64::consts::PI * std::f64::consts::PI;
    let dp = 365.24;
    let mut bs = vec![
        b(0.0, 0.0, 0.0, 0.0, 0.0, 0.0, sm),
        b(
            4.84143144246472090,
            -1.16032004402742839,
            -0.103622044471123109,
            0.00166007664274403694 * dp,
            0.00769901118419740425 * dp,
            -0.0000690460016972063023 * dp,
            0.000954791938424326609 * sm,
        ),
        b(
            8.34336671824457987,
            4.12479856412430479,
            -0.403523417114321381,
            -0.00276742510726411004 * dp,
            0.00499852801234917238 * dp,
            0.0000230417297573763929 * dp,
            0.000285885980666130812 * sm,
        ),
        b(
            12.8943695621391310,
            -15.1111514016986312,
            -0.223307578892655734,
            0.00296460137564761618 * dp,
            0.00237847173959480950 * dp,
            -0.0000296589568540237556 * dp,
            0.0000436624404335156298 * sm,
        ),
        b(
            15.3796971148509165,
            -25.9193146099879641,
            0.179258772950371181,
            0.00268067772490389322 * dp,
            0.00162824170038242295 * dp,
            -0.0000951592254519715870 * dp,
            0.0000515138902046611451 * sm,
        ),
    ];
    for _ in 0..10000000 {
        advance(&mut bs, 0.01);
    }
    println!("{}", (energy(&bs) * 1e6).round());
}
