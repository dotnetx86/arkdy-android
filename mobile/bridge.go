package bridge

import (
	"context"
	"errors"
	"strings"

	"github.com/dotnetx86/arkdy/client"
	"github.com/dotnetx86/arkdy/internal/network"
	net "github.com/libp2p/go-libp2p/core/network"
	"github.com/libp2p/go-libp2p/core/peer"
)

// Node exposes only gomobile-compatible types.
type Node struct {
	c      *client.Client
	relay  peer.ID
	stop   func()
}

func Open(relay string) (*Node, error) {
	var cfg network.HostConfig
	if relay != "" {
		info, err := peer.AddrInfoFromString(relay)
		if err != nil {
			return nil, err
		}
		cfg.Relays = []peer.AddrInfo{*info}
	}
	c, err := client.NewClient(context.Background(), cfg)
	if err != nil {
		return nil, err
	}
	n := &Node{c: c}
	if len(cfg.Relays) > 0 {
		n.relay = cfg.Relays[0].ID
	}
	return n, nil
}

func (n *Node) Addresses() string {
	return strings.Join(n.c.Addresses(), "\n\n")
}

func (n *Node) Connect(address string) (string, error) {
	id, err := n.c.Connect(context.Background(), address)
	if err != nil {
		return "", err
	}
	return id.String(), nil
}

type Listener interface {
	Connected(id string)
	Received(id, text string)
}

// Watch registers one observer per host. Include peers already connected at registration.
func (n *Node) Watch(listener Listener) {
	if n.stop != nil {
		n.stop()
	}
	ctx, cancel := context.WithCancel(context.Background())
	notify := func(id peer.ID) {
		if id != n.relay && ctx.Err() == nil {
			listener.Connected(id.String())
		}
	}
	network := n.c.Host.Network()
	hooks := &net.NotifyBundle{
		ConnectedF: func(_ net.Network, c net.Conn) { notify(c.RemotePeer()) },
	}
	network.Notify(hooks)
	n.stop = func() {
		cancel()
		network.StopNotify(hooks)
	}
	for _, id := range network.Peers() {
		notify(id)
	}
	go func() {
		for {
			select {
			case <-ctx.Done():
				return
			case msg := <-n.c.Messages():
				listener.Received(msg.From.String(), msg.Text)
			}
		}
	}()
}

func (n *Node) Send(id, text string) error {
	if len(text) > 1024 {
		return errors.New("message exceeds 1024 bytes")
	}
	target, err := peer.Decode(id)
	if err != nil {
		return err
	}
	return n.c.Send(context.Background(), target, text)
}

func (n *Node) Close() error {
	if n.stop != nil {
		n.stop()
	}
	_ = n.c.Disconnect()
	return n.c.Host.Close()
}
