package main

import "fmt"

func main() {
	ch := make(chan int, 1024)
	done := make(chan int64)
	for p := 0; p < 4; p++ {
		go func() {
			for i := 0; i < 500000; i++ {
				ch <- i
			}
		}()
	}
	for c := 0; c < 4; c++ {
		go func() {
			var s int64
			for i := 0; i < 500000; i++ {
				s += int64(<-ch)
			}
			done <- s
		}()
	}
	var t int64
	for c := 0; c < 4; c++ {
		t += <-done
	}
	fmt.Println(t)
}
