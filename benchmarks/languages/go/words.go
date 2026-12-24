package main

import (
	"fmt"
	"sort"
	"strconv"
)

func main() {
	var words []string
	seed := int64(42)
	for i := 0; i < 2000000; i++ {
		seed = (seed*1103515245 + 12345) % 2147483648
		words = append(words, "w"+strconv.FormatInt((seed/65536)%5000, 10))
	}
	type E struct {
		k string
		v int
	}
	var top []E
	for r := 0; r < 5; r++ {
		counts := map[string]int{}
		for _, w := range words {
			counts[w]++
		}
		var es []E
		for k, v := range counts {
			es = append(es, E{k, v})
		}
		sort.Slice(es, func(i, j int) bool {
			if es[i].v != es[j].v {
				return es[i].v > es[j].v
			}
			return es[i].k < es[j].k
		})
		top = es[:3]
	}
	fmt.Printf("%s=%d %s=%d %s=%d\n", top[0].k, top[0].v, top[1].k, top[1].v, top[2].k, top[2].v)
}
