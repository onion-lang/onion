package main

import "fmt"

func nw(n int) [][]float64 {
	m := make([][]float64, n)
	for i := range m {
		m[i] = make([]float64, n)
	}
	return m
}
func mul(a, b [][]float64, n int) [][]float64 {
	c := nw(n)
	for i := 0; i < n; i++ {
		for k := 0; k < n; k++ {
			x := a[i][k]
			for j := 0; j < n; j++ {
				c[i][j] += x * b[k][j]
			}
		}
	}
	return c
}
func main() {
	n := 1000
	a, b := nw(n), nw(n)
	for i := 0; i < n; i++ {
		for j := 0; j < n; j++ {
			a[i][j] = float64(i) + float64(j)*0.5
			b[i][j] = float64(i) - float64(j)*0.25
		}
	}
	s := 0.0
	for t := 1; t <= 5; t++ {
		s += mul(a, b, n)[t][t*2]
	}
	fmt.Println(int64(s))
}
