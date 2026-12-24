package main

import "fmt"

func sieve(n int) int {
	c := make([]bool, n+1)
	k := 0
	for i := 2; i <= n; i++ {
		if !c[i] {
			k++
			for j := i * 2; j <= n; j += i {
				c[j] = true
			}
		}
	}
	return k
}
func main() {
	l := 0
	for i := 0; i < 5; i++ {
		l = sieve(20000000)
	}
	fmt.Println(l)
}
