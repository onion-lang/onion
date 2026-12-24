package main

import "fmt"

type Node struct{ left, right *Node }

func (n *Node) count() int {
	if n.left != nil && n.right != nil {
		return 1 + n.left.count() + n.right.count()
	}
	return 1
}
func make_(d int) *Node {
	if d == 0 {
		return &Node{}
	}
	return &Node{make_(d - 1), make_(d - 1)}
}
func main() {
	const max = 18
	long := make_(max)
	for d := 4; d <= max; d += 4 {
		times := 1 << (max - d + 4)
		total := 0
		for i := 0; i < times; i++ {
			total += make_(d).count()
		}
		fmt.Printf("%d trees of depth %d: %d\n", times, d, total)
	}
	fmt.Println(long.count())
}
