#!/bin/sh
# 実行中の OS 向けの実行ファイルをテスト・ビルドし、配布用の tar.gz を dist/ に作る。
# 使い方: VERSION=v0.1.0 .github/package-native.sh x86_64-unknown-linux-gnu
set -eu

name="unbound-scheduled-blocker-${VERSION#v}-$1"

sbt -batch blockerNative/test blockerNative/nativeLinkReleaseFast

mkdir -p "dist/$name"
cp native/target/scala-*/unbound-scheduled-blocker README.md LICENSE rules.conf.example "dist/$name/"

actual=$("dist/$name/unbound-scheduled-blocker" rules.conf.example 2026-12-18T00:30)
echo "$actual"
[ "$actual" = "night: api.anthropic.com claude.ai" ]

# macOS の tar が拡張属性を ._ で始まるファイルとして含めるのを防ぐ
COPYFILE_DISABLE=1 tar -czf "dist/$name.tar.gz" -C dist "$name"
rm -r "dist/$name"
