// Command peer runs a temporary loopback peer for the Android emulator.
package main

import (
	"fmt"
	"strings"
	"time"

	bridge "github.com/dotnetx86/arkdy/android"
)

func main() {
	node, err := bridge.Open("")
	if err != nil {
		panic(err)
	}
	defer node.Close()
	for _, addr := range strings.Split(node.Addresses(), "\n\n") {
		if strings.HasPrefix(addr, "/ip4/127.0.0.1/tcp/") {
			fmt.Println(strings.Replace(addr, "127.0.0.1", "10.0.2.2", 1))
			time.Sleep(time.Minute)
			return
		}
	}
	panic("no TCP listener")
}
