package main

import (
	"fmt"
	"math"
)

type Body struct{ x, y, z, vx, vy, vz, mass float64 }

func advance(bs []Body, dt float64) {
	for i := range bs {
		a := &bs[i]
		for j := i + 1; j < len(bs); j++ {
			b := &bs[j]
			dx, dy, dz := a.x-b.x, a.y-b.y, a.z-b.z
			d2 := dx*dx + dy*dy + dz*dz
			mag := dt / (d2 * math.Sqrt(d2))
			a.vx -= dx * b.mass * mag
			a.vy -= dy * b.mass * mag
			a.vz -= dz * b.mass * mag
			b.vx += dx * a.mass * mag
			b.vy += dy * a.mass * mag
			b.vz += dz * a.mass * mag
		}
	}
	for i := range bs {
		b := &bs[i]
		b.x += dt * b.vx
		b.y += dt * b.vy
		b.z += dt * b.vz
	}
}
func energy(bs []Body) float64 {
	e := 0.0
	for i := range bs {
		a := &bs[i]
		e += 0.5 * a.mass * (a.vx*a.vx + a.vy*a.vy + a.vz*a.vz)
		for j := i + 1; j < len(bs); j++ {
			b := &bs[j]
			dx, dy, dz := a.x-b.x, a.y-b.y, a.z-b.z
			e -= a.mass * b.mass / math.Sqrt(dx*dx+dy*dy+dz*dz)
		}
	}
	return e
}
func main() {
	sm := 4 * math.Pi * math.Pi
	const dp = 365.24
	bs := []Body{{0, 0, 0, 0, 0, 0, sm},
		{4.84143144246472090, -1.16032004402742839, -0.103622044471123109, 0.00166007664274403694 * dp, 0.00769901118419740425 * dp, -0.0000690460016972063023 * dp, 0.000954791938424326609 * sm},
		{8.34336671824457987, 4.12479856412430479, -0.403523417114321381, -0.00276742510726411004 * dp, 0.00499852801234917238 * dp, 0.0000230417297573763929 * dp, 0.000285885980666130812 * sm},
		{12.8943695621391310, -15.1111514016986312, -0.223307578892655734, 0.00296460137564761618 * dp, 0.00237847173959480950 * dp, -0.0000296589568540237556 * dp, 0.0000436624404335156298 * sm},
		{15.3796971148509165, -25.9193146099879641, 0.179258772950371181, 0.00268067772490389322 * dp, 0.00162824170038242295 * dp, -0.0000951592254519715870 * dp, 0.0000515138902046611451 * sm}}
	for i := 0; i < 10000000; i++ {
		advance(bs, 0.01)
	}
	fmt.Println(math.Round(energy(bs) * 1e6))
}
