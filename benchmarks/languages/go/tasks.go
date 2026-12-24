package main

import (
	"fmt"
	"time"
)

func main() {
	done := make(chan int, 100000)
	for i := 0; i < 100000; i++ {
		go func() { time.Sleep(100 * time.Millisecond); done <- 1 }()
	}
	n := 0
	for i := 0; i < 100000; i++ {
		n += <-done
	}
	fmt.Println(n)
}
