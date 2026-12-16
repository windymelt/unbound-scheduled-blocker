# unbound-scheduled-blocker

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

`rules.conf.example` を `rules.conf` にコピーして書き換えます。1 行が 1 件のルールです。

```
# view  曜日     時間帯        ドメイン(サブドメインも含む)
night   daily    00:00-07:00  claude.ai api.anthropic.com
night   mon-fri  09:00-12:00  youtube.com
```

- 曜日は `daily`、`mon-fri`、`sat,sun` のように書きます
- 開始時刻は含み、終了時刻は含みません
- `fri 23:00-07:00` のように日をまたぐ場合、曜日は開始した日で数えます
- `#` から行末まではコメントです

## ビルド

Scala Native で実行ファイルを作ります。ビルドには [scala-cli](https://scala-cli.virtuslab.org/) と Clang が必要です。
できた実行ファイルの動作に Java は要りません。

```sh
scala-cli package --power --native-mode release-fast . -o unbound-scheduled-blocker
```

Scala Native を使えない環境では、JVM 版(jar)も作れます。実行には Java 17 以降が必要です。

```sh
scala-cli package --power --platform jvm --assembly . -o unbound-scheduled-blocker.jar
```

## 使い方

`unbound-control` が必要です。

```sh
# 指定した日時に制限されるドメインを表示する(unbound は変更しない)
./unbound-scheduled-blocker rules.conf 2026-12-18T00:30

# 現在の時刻に合わせて unbound に反映する
./unbound-scheduled-blocker rules.conf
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

## テスト

```sh
scala-cli test --power --platform native .
scala-cli test --power --platform jvm .
```

## ライセンス

BSD 3-Clause License です。詳しくは [LICENSE](LICENSE) を参照してください。
