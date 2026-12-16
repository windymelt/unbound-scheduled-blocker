#!/bin/sh
# Tests and builds the executable for the current OS, and packs it into a tar.gz under dist/.
# Usage: VERSION=v0.1.0 .github/package-native.sh x86_64-unknown-linux-gnu
set -eu

name="unbound-scheduled-blocker-${VERSION#v}-$1"

sbt -batch blockerNative/test blockerNative/nativeLinkReleaseFast

mkdir -p "dist/$name"
cp native/target/scala-*/unbound-scheduled-blocker README.md LICENSE rules.conf.example "dist/$name/"

actual=$("dist/$name/unbound-scheduled-blocker" rules.conf.example 2026-12-18T00:30)
echo "$actual"
[ "$actual" = "night: api.anthropic.com claude.ai" ]
[ "$("dist/$name/unbound-scheduled-blocker" --version)" = "unbound-scheduled-blocker ${VERSION#v}" ]

# Keep macOS tar from adding extended attributes as files whose names start with ._
COPYFILE_DISABLE=1 tar -czf "dist/$name.tar.gz" -C dist "$name"
rm -r "dist/$name"
