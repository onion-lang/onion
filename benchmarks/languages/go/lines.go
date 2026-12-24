package main

import (
	"bufio"
	"fmt"
	"os"
	"regexp"
	"strconv"
)

func main() {
	re := regexp.MustCompile(`^(\w+) (\w+)=(\d+)$`)
	f, _ := os.Open(os.Args[1])
	s := bufio.NewScanner(f)
	m := map[string]int64{}
	for s.Scan() {
		if g := re.FindStringSubmatch(s.Text()); g != nil {
			n, _ := strconv.ParseInt(g[3], 10, 64)
			m[g[2]] += n
		}
	}
	var t int64
	for _, n := range m {
		t += n
	}
	fmt.Println(t, "in", len(m))
}
