package main

import (
	"encoding/json"
	"fmt"
	"strings"
)

func main() {
	var sb strings.Builder
	sb.WriteString("[")
	for i := 0; i < 100000; i++ {
		if i > 0 {
			sb.WriteString(",")
		}
		fmt.Fprintf(&sb, `{"id":%d,"name":"user %d","score":%d.25,"ok":true,"tags":["a","b"]}`, i, i, i)
	}
	sb.WriteString("]")
	t := []byte(sb.String())
	n := 0
	for r := 0; r < 5; r++ {
		var v any
		json.Unmarshal(t, &v)
		b, _ := json.Marshal(v)
		n += len(b)
	}
	fmt.Println(n)
}
