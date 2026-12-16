# unbound-scheduled-blocker

[日本語](README.ja.md)

A tool that makes unbound answer "does not exist" (NXDOMAIN) for the domains you choose, only on the days and at the times you choose.
It uses unbound views, so only the devices you select are restricted.

Run it periodically, for example from cron. Each run reads the current state of unbound and applies only the differences from your rules.
If reloading unbound clears the restrictions, the next run restores them.

## Configuring unbound

Assign the IP addresses of the devices to a view.

```
server:
  access-control-view: 192.168.1.10/32 night

view:
  name: "night"
  view-first: yes

remote-control:
  control-enable: yes
```

## Rules

Copy `rules.conf.example` to `rules.conf` and edit it. Set the time zone on one line, and write one rule on each of the other lines.

```
timezone Asia/Tokyo

# view  days     time range   domains (including subdomains)
night   daily    00:00-07:00  claude.ai api.anthropic.com
night   mon-fri  09:00-12:00  youtube.com
```

- `timezone` is required. Times in the rules are local times in this time zone, whatever the time zone of the OS is
- Write time zones as names in the IANA database, such as `Asia/Tokyo` or `UTC`
- Write days as `daily`, `mon-fri`, or `sat,sun`
- The start time is included and the end time is excluded
- A range that crosses midnight, such as `fri 23:00-07:00`, belongs to the day it starts on
- Everything from `#` to the end of the line is a comment

## Installation

Download the file for your environment from [Releases](https://github.com/windymelt/unbound-scheduled-blocker/releases).

| Environment | File name ends with | Requirements |
|---|---|---|
| Linux x86_64 | `-x86_64-unknown-linux-gnu.tar.gz` | glibc 2.35 or later (Ubuntu 22.04, Debian 12, etc.) |
| FreeBSD 14 x86_64 | `-x86_64-unknown-freebsd14.tar.gz` | FreeBSD 14.5 or later |
| FreeBSD 15 x86_64 | `-x86_64-unknown-freebsd15.tar.gz` | FreeBSD 15.2 or later |
| macOS arm64 | `-aarch64-apple-darwin.tar.gz` | macOS 15 or later |
| JVM | `.jar` | Java 17 or later |

The executables read the time zone database of the OS in `/usr/share/zoneinfo`. If it is missing, install it, for example with the `tzdata` package.

Extract the tar.gz and install the executable inside it.

```sh
tar -xzf unbound-scheduled-blocker-*.tar.gz
sudo install -m 755 unbound-scheduled-blocker-*/unbound-scheduled-blocker /usr/local/sbin/
```

Start the JAR with `java -jar`. It takes the same arguments as the executable.

```sh
java -jar unbound-scheduled-blocker-0.1.0.jar rules.conf
```

The macOS executable is not signed. If macOS refuses to start it, run this in the directory that contains it.

```sh
xattr -d com.apple.quarantine unbound-scheduled-blocker
```

## Usage

`unbound-control` is required.

```sh
# Show the domains restricted at the given time in the time zone of rules.conf (does not change unbound)
./unbound-scheduled-blocker rules.conf 2026-12-18T00:30

# Apply the rules for the current time to unbound
./unbound-scheduled-blocker rules.conf

# Show the version
./unbound-scheduled-blocker --version
```

An example crontab for root:

```
PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin
*/5 * * * * /usr/local/sbin/unbound-scheduled-blocker /usr/local/etc/rules.conf
```

If `unbound.conf` is not in the default location, set its path in the environment variable `UNBOUND_CONF`.

## Notes

- Use the views named in `rules.conf` only for this tool. It removes `always_nxdomain` zones that are not in the rules
- If you delete every rule for a view, the tool stops managing that view. If you do so while a restriction is active, reload unbound
- The configuration above does not restrict queries over IPv6, DoH in browsers, or mobile networks

## Building

You need JDK 17 or later and sbt. Building the executable also requires Clang.

```sh
# Executable: native/target/scala-3.9.0/unbound-scheduled-blocker
sbt blockerNative/nativeLinkReleaseFast

# JAR: jvm/target/scala-3.9.0/unbound-scheduled-blocker.jar
sbt blockerJVM/assembly
```

FreeBSD includes Clang. Install the JDK and sbt with `pkg install openjdk17 sbt`.

## Testing

```sh
sbt test
```

## Releasing

Create a tag that starts with `v` on `main` and push it.

```sh
git tag -s v0.1.0 -m "v0.1.0"
git push origin v0.1.0
```

GitHub Actions publishes to GitHub Releases after all tests and builds succeed. If any of them fails, nothing is published.

## License

BSD 3-Clause License. See [LICENSE](LICENSE) for details.
