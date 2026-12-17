# Android bindings

From this directory, with the Arkdy checkout at the relative path in go.mod, Go, gomobile, Android SDK and NDK installed, run

```sh
go test .
gomobile bind -ldflags="-checklinkname=0 -s -w" -target=android/arm64,android/amd64 -androidapi 24 -o ../app/libs/arkdy-mobile.aar .
```

The anet dependency accesses net.zoneCache. Go 1.26 requires the linker compatibility flag above for this dependency. Retest on Android after Go or dependency upgrades.

The AAR supports arm64 and x86_64. The Go host generates a fresh identity on every open. Relay configuration restarts the host. A configured relay does not guarantee a reservation.
