package main

import (
	"encoding/json"
	"fmt"
)

type Item struct {
	Id    int      `json:"id"`
	Name  string   `json:"name"`
	Price float64  `json:"price"`
	Tags  []string `json:"tags"`
}

func main() {
	it := Item{7, "widget \"x\"", 12.5, []string{"a", "b", "c"}}
	t := 0.0
	s := 0
	for i := 0; i < 300000; i++ {
		b, _ := json.Marshal(it)
		s += len(b)
		var o Item
		if json.Unmarshal(b, &o) == nil {
			t += o.Price
		}
	}
	fmt.Println(s, int64(t))
}
