package bridge

import (
	"os"
	"strings"
	"testing"
	"time"
)

type observer chan string

func (o observer) Connected(id string)      { o <- id }
func (o observer) Received(id, text string) { o <- id + ":" + text }

func (o observer) expect(t *testing.T, want string) {
	t.Helper()
	select {
	case got := <-o:
		if got != want {
			t.Fatalf("got %q, want %q", got, want)
		}
	case <-time.After(5 * time.Second):
		t.Fatalf("missing event %q", want)
	}
}

func TestLocalConnection(t *testing.T) {
	if invalid, err := Open("invalid"); err == nil {
		invalid.Close()
		t.Fatal("accepted malformed relay")
	}
	a, err := Open("")
	if err != nil {
		t.Fatal(err)
	}
	defer a.Close()
	b, err := Open("")
	if err != nil {
		t.Fatal(err)
	}
	defer b.Close()
	out, in := make(observer, 8), make(observer, 8)
	a.Watch(out)
	b.Watch(in)
	if _, err := a.Connect("invalid"); err == nil {
		t.Fatal("accepted malformed peer")
	}
	for _, addr := range strings.Split(b.Addresses(), "\n\n") {
		if strings.HasPrefix(addr, "/ip4/127.0.0.1/tcp/") {
			id, err := a.Connect(addr)
			if err != nil || id != b.c.Host.ID().String() {
				t.Fatalf("unexpected peer %q: %v", id, err)
			}
			out.expect(t, id)
			in.expect(t, a.c.Host.ID().String())
			if err := a.Send(id, "hello"); err != nil {
				t.Fatal(err)
			}
			in.expect(t, a.c.Host.ID().String()+":hello")
			if err := b.Send(a.c.Host.ID().String(), "reply"); err != nil {
				t.Fatal(err)
			}
			out.expect(t, id+":reply")
			return
		}
	}
	t.Fatal("missing loopback address")
}

// TestAndroidChat uses an explicitly supplied local adb forward to the app.
func TestAndroidChat(t *testing.T) {
	addr := os.Getenv("ARKDY_EMULATOR_ADDR")
	if !strings.HasPrefix(addr, "/ip4/127.0.0.1/tcp/") {
		t.Skip("set ARKDY_EMULATOR_ADDR to a forwarded emulator multiaddress")
	}
	node, err := Open("")
	if err != nil {
		t.Fatal(err)
	}
	defer node.Close()
	id, err := node.Connect(addr)
	if err != nil {
		t.Fatal(err)
	}
	time.Sleep(time.Second)
	if err := node.Send(id, "Hello from the local test peer"); err != nil {
		t.Fatal(err)
	}
	time.Sleep(time.Second)
}
