package main

import (
	"fmt"
	"strings"
)

func main() {
	h := 0
	for r := 0; r < 20; r++ {
		var sb strings.Builder
		for i := 0; i < 200000; i++ {
			fmt.Fprintf(&sb, "item-%d;", i)
		}
		for _, p := range strings.Split(sb.String(), ";") {
			if strings.HasSuffix(p, "7") {
				q := strings.ReplaceAll(strings.ToUpper(p), "ITEM", "X")
				if strings.HasPrefix(q, "X-1") {
					h++
				}
			}
		}
	}
	fmt.Println(h)
}
