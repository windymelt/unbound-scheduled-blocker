# unbound-scheduled-blocker

[English](README.md)

決めた曜日と時間帯だけ、指定したドメインを unbound で「存在しない」(NXDOMAIN)と答えさせるツールです。
unbound の view を使い、対象の端末だけを制限します。

cron などから定期的に実行します。実行のたびに unbound の現在の状態を調べ、ルールとの差分だけを反映します。
unbound の再読み込みで制限が消えても、次の実行で元に戻ります。

## unbound の設定

対象の端末の IP アドレスを view に割り当てます。

```
server:
  access-control-view: 192.168.1.10/32 night

view:
  name: "night"
  view-first: yes

remote-control:
  control-enable: yes
```

## ルール

`rules.conf.example` を `rules.conf` にコピーして書き換えます。タイムゾーンを 1 行で指定し、ほかの行にルールを 1 件ずつ書きます。

```
timezone Asia/Tokyo

# view  曜日     時間帯        ドメイン(サブドメインも含む)
night   daily    00:00-07:00  claude.ai api.anthropic.com
night   mon-fri  09:00-12:00  youtube.com
```

- `timezone` は必須です。ルールの時刻は、OS のタイムゾーンに関係なく、ここで指定したタイムゾーンの時刻として扱います
- タイムゾーンは `Asia/Tokyo` や `UTC` のように、IANA のデータベースにある名前で書きます
- 曜日は `daily`、`mon-fri`、`sat,sun` のように書きます
- 開始時刻は含み、終了時刻は含みません
- `fri 23:00-07:00` のように日をまたぐ場合、曜日は開始した日で数えます
- `#` から行末まではコメントです

## インストール

[Releases](https://github.com/windymelt/unbound-scheduled-blocker/releases) から、使う環境のファイルをダウンロードします。

| 環境 | ファイル名の末尾 | 動作条件 |
|---|---|---|
| Linux x86_64 | `-x86_64-unknown-linux-gnu.tar.gz` | glibc 2.35 以降 (Ubuntu 22.04、Debian 12 など) |
| FreeBSD 14 x86_64 | `-x86_64-unknown-freebsd14.tar.gz` | FreeBSD 14.5 以降 |
| FreeBSD 15 x86_64 | `-x86_64-unknown-freebsd15.tar.gz` | FreeBSD 15.2 以降 |
| macOS arm64 | `-aarch64-apple-darwin.tar.gz` | macOS 15 以降 |
| JVM | `.jar` | Java 17 以降 |

実行ファイルは、OS の `/usr/share/zoneinfo` にあるタイムゾーン情報を使います。ない場合は、`tzdata` などのパッケージで入れてください。

tar.gz は展開して、中の実行ファイルを置きます。

```sh
tar -xzf unbound-scheduled-blocker-*.tar.gz
sudo install -m 755 unbound-scheduled-blocker-*/unbound-scheduled-blocker /usr/local/sbin/
```

JAR は `java -jar` で起動します。引数は実行ファイルと同じです。

```sh
java -jar unbound-scheduled-blocker-0.1.0.jar rules.conf
```

macOS 版は署名していません。起動を拒否されたときは、実行ファイルのあるディレクトリで次を実行します。

```sh
xattr -d com.apple.quarantine unbound-scheduled-blocker
```

## 使い方

`unbound-control` が必要です。

```sh
# rules.conf のタイムゾーンで、指定した日時に制限されるドメインを表示する(unbound は変更しない)
./unbound-scheduled-blocker rules.conf 2026-12-18T00:30

# 現在の時刻に合わせて unbound に反映する
./unbound-scheduled-blocker rules.conf

# バージョンを表示する
./unbound-scheduled-blocker --version
```

root の crontab の例です。

```
PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
*/5 * * * * /usr/local/sbin/unbound-scheduled-blocker /usr/local/etc/rules.conf
```

`unbound.conf` が既定の場所にないときは、環境変数 `UNBOUND_CONF` でパスを指定します。

## 注意

- `rules.conf` に書いた view は、このツール専用にしてください。ルールにない `always_nxdomain` のゾーンは削除します
- ある view のルールをすべて消すと、その view は処理の対象から外れます。制限中に消した場合は、unbound を再読み込みしてください
- IPv6 での問い合わせ、ブラウザの DoH、モバイル回線は、上の設定だけでは制限できません

## ビルド

JDK 17 以降と sbt が必要です。実行ファイルを作るには Clang も必要です。

```sh
# 実行ファイル: native/target/scala-3.9.0/unbound-scheduled-blocker
sbt blockerNative/nativeLinkReleaseFast

# JAR: jvm/target/scala-3.9.0/unbound-scheduled-blocker.jar
sbt blockerJVM/assembly
```

FreeBSD では、Clang は OS に含まれています。JDK と sbt は `pkg install openjdk17 sbt` で入ります。

## テスト

```sh
sbt test
```

## リリース

`main` で `v` から始まるタグを作って push します。

```sh
git tag -s v0.1.0 -m "v0.1.0"
git push origin v0.1.0
```

GitHub Actions がテストとビルドをすべて終えると、GitHub Releases に公開されます。1 つでも失敗すると公開されません。

## ライセンス

BSD 3-Clause License です。詳しくは [LICENSE](LICENSE) を参照してください。
