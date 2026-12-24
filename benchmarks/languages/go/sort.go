package main

import (
	"fmt"
	"sort"
)

type P struct {
	name string
	age  int
}

func main() {
	seed := int64(1)
	xs := make([]*P, 0)
	for i := 0; i < 500000; i++ {
		seed = (seed*1103515245 + 12345) % 2147483648
		xs = append(xs, &P{fmt.Sprint("n", seed%1000), int(seed / 65536 % 100)})
	}
	l := ""
	for r := 0; r < 5; r++ {
		s := append([]*P(nil), xs...)
		sort.SliceStable(s, func(i, j int) bool { return s[i].age < s[j].age })
		l = fmt.Sprint(s[0].name, s[499999].age)
		g := map[int][]*P{}
		for _, p := range xs {
			g[p.age] = append(g[p.age], p)
		}
		l += fmt.Sprint(len(g))
	}
	fmt.Println(l)
}
