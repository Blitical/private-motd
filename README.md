# PrivateMOTD

Hide your Minecraft server from port scanners and strangers. Players you trust see your real MOTD. Everyone else
gets no reply at all, so the server looks switched off. You can also show them a decoy instead.

One jar runs on **Spigot, Paper and their forks from 1.8.8 to 26.x**, and a second jar runs on the **Velocity**
proxy.

## Features

- **Ignore untrusted pings.** No reply at all, the same as a server that is turned off. Old `0xFE` pings from
  1.6 and earlier clients and from scanners are ignored too.
- **Ignore untrusted logins** while the whitelist is on. Strangers never see "You are not whitelisted", which
  would prove the server exists.
- **Trust by player.** Players are recognized by the addresses they joined from. Trust whitelisted players,
  operators, a permission, manual `/pmotd trust`, or anyone who has played long enough.
- **Trust by address or hostname**, such as your home network or a secret `play.example.com` address.
- **Deny rules** that always win: banned players, banned addresses, manual `/pmotd deny`, address ranges.
- **Profiles.** Switch everything at once, such as `default` and `maintenance`, with a command or on a schedule.
- **MOTDs** in MiniMessage or legacy `&` codes, with hex colors, weighted random picks, `<online>`/`<max>`, and
  conditions on time, day, date and player count.
- **Player count and hover** can be hidden (`???`) or replaced, and the version text can read "Maintenance".
- **SQLite or MySQL** storage, with plain files as a fallback. Every message is configurable in `messages.yml`.

## Installing

1. Put `PrivateMOTD-<version>.jar` in your `plugins/` folder and restart the server. On Velocity, use
   `PrivateMOTD-Velocity-<version>.jar` instead; its files are in `plugins/privatemotd/`.
2. Add your own address to `trust.addresses` in `plugins/PrivateMOTD/config.yml`, or join once while whitelisted.
3. Run `/pmotd reload` after editing any file.

The default profile ignores untrusted pings and shows trusted players the real MOTD.

## How trust works

A ping only carries an IP address, so PrivateMOTD remembers which players joined from which addresses. An address
is trusted when:

1. no deny rule matches it, and
2. it is in `trust.addresses`, or the client connected through a hostname in `trust.hostnames`, or
3. a trusted player joined from it recently (`forget_after_days`). `shared_addresses` decides what happens when
   several accounts share an address, and `player_addresses` whether only each player's latest address counts.

Use `/pmotd check <player|address>` to see exactly why something is or is not trusted.

## Commands

All commands need `privatemotd.admin` (operators by default). The alias is `/pmotd`.

| Command | Description |
|---|---|
| `/pmotd reload` | Reload every config file |
| `/pmotd profile [name]` | Show or switch the active profile |
| `/pmotd profiles` | List every profile |
| `/pmotd status` | Show the active profile, storage and record counts |
| `/pmotd check <player\|address>` | Explain whether a player or address is trusted |
| `/pmotd trust <player>` / `untrust` | Trust a player who has joined before, or stop |
| `/pmotd deny <player>` / `undeny` | Never trust a player or their addresses, or stop |

`privatemotd.trusted` marks players as trusted when `trust.players.permission` is enabled.

## Compatibility

| Server | What works |
|---|---|
| Paper 1.20.6 to 26.x | Everything, through the Paper API plus the network layer |
| Spigot, Paper and forks 1.8.8 to 1.20.4, and Spigot 1.20.6+ | Everything; hover lines, version text and hidden counts come from the network layer |
| Velocity 4.4 | Everything except the rules a proxy has no data for (see below) |

The network layer hooks into the server's own connection handling. If a future server version changes it beyond
recognition, PrivateMOTD logs a warning and falls back to the server API. Pings are then answered, and only the MOTD
and player count change on servers older than Paper 1.20.6.

ViaVersion and ViaBackwards work. Hex colors are rounded to the nearest legacy color for clients older than 1.16.

### On a Velocity proxy

Install PrivateMOTD on the proxy rather than on the backend servers, because only the proxy sees players' real
addresses. A proxy has no whitelist, operators or bans, so these parts do nothing there:

- the `whitelist`, `operators`, `banned_players` and `banned_addresses` trust and deny rules. Use `manual`,
  `permission`, `joined`, `trust.addresses` and `trust.hostnames` instead.
- `untrusted_logins`, which only applies while a whitelist is on. Untrusted pings are still ignored.

Velocity bundles no database drivers, so records are saved as files in `plugins/privatemotd/data/`.

## What it cannot hide

PrivateMOTD makes a server look switched off. It cannot make the port disappear. Be aware of these limits:

- **The TCP port still accepts connections.** A scanner can see that something is listening, just not that it is
  Minecraft. Use a firewall if the port itself must be hidden.
- **Query and RCON are separate.** Turn off `enable-query` in `server.properties`, and keep RCON firewalled.
- **Backend servers behind a proxy.** Every connection comes from the proxy's address, so PrivateMOTD on a backend
  server cannot tell players apart. Install it on the Velocity proxy instead. BungeeCord and the HAProxy PROXY
  protocol are not supported.
- **Login Start is unauthenticated.** A stranger who knows the name or UUID of a whitelisted player gets as far as
  the authentication step, where the server answers. They still cannot join.
- **New addresses start untrusted.** A trusted player on a new network sees nothing until they join once, unless
  `trust.hostnames` or `trust.addresses` covers them. Joining works, because login filtering only ignores players who
  are not whitelisted.
- **Bedrock players** through Geyser are not covered.
- **Past responses.** Server lists and scanners may have stored your MOTD before PrivateMOTD was installed.

## Building

```shell
./gradlew build
```

Both jars are written to `build/libs/`. JDK 25 builds them; the server jar runs on Java 8 and newer, and the
Velocity jar on Java 21 and newer. Run a test server with `./gradlew runServer` (latest) or
`./gradlew runServer-1.8.8`, and likewise for `1.12.2`, `1.16.5`, `1.20.6` and `1.21.11`. Run a test proxy with
`./gradlew :adapter-velocity:runVelocity`.
