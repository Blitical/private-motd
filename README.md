<h1><img src="docs/assets/icon.png" alt="icon" width="64" height="64" align="absmiddle"> Private MOTD</h1>

Your server. Your hardware. **Your rules.**

Block port scanners, non-whitelisted players, and "specific enforcement requests" from viewing your server's
MOTD *(Message Of The Day)*.

## ✨Features

- **Ignore untrusted pings:** No reply at all, the same as a server that is turned off.
- **Ignore untrusted logins:** While the whitelist is on, strangers never see "You are not whitelisted", hiding your
  server from existence.
- **Trust by player:** Players are recognized from the IP addresses that they joined from.
  Trust specific players through server whitelists, operators, permissions, and more.
- **Trust by address or hostname:** Such as your home network or a secret `XYZ.play.example.com` address.
- **Profiles:** Switch everything at once, such as `default` and `maintenance`, with a command or on a schedule.
- **MOTDs:** Customize MOTDs with weighted random picks, `<online>`/`<max>`, and conditions on time, day, date and
  player counts.
- **Player count and hover** can be hidden or replaced, and the version text can read "Maintenance".

## 👁️ Showcase

Untrusted players see:

![Untrusted Player MOTD](docs/assets/untrustedMOTD.png)

When they try to join, they are stuck on:

![Untrusted Player Joining Server](docs/assets/untrustedConnection.png)

However, trusted players see:

![Trusted Player MOTD](docs/assets/trustedMOTD.png)

And trusted players can join flawlessly.

## 👋 Getting Started

1. Install the plugin for your platform inside your `plugins/` folder and start the server.
2. Choose who is trusted in `plugins/PrivateMOTD/config.yml`.
3. Edit what trusted and untrusted players see in `plugins/PrivateMOTD/profiles/`.
4. Run `/pmotd reload` to apply any changes.

## ❔ How trust works

Players who join your server carry an IP address. And so do pings.

Thus, we can trust specific IP addresses when they ping our server. We can choose whether to reply to the ping or
completely ignore it.

Use `/pmotd check <player|address>` to see exactly why something is or is not trusted.

## 📋 Commands

All management commands need `privatemotd.admin` (operators by default). The alias is `/pmotd`.

| Command                             | Description                                        |
|-------------------------------------|----------------------------------------------------|
| `/pmotd help`                       | List every command                                 |
| `/pmotd reload`                     | Reload every config file                           |
| `/pmotd profile [name]`             | Show or switch the active profile                  |
| `/pmotd profiles`                   | List every profile                                 |
| `/pmotd status`                     | Show the active profile, storage and record counts |
| `/pmotd check <player\|address>`    | Explain whether a player or address is trusted     |
| `/pmotd trust <player>` / `untrust` | Trust a player who has joined before, or stop      |
| `/pmotd deny <player>` / `undeny`   | Never trust a player or their addresses, or stop   |

`privatemotd.trusted` marks players as trusted when `trust.players.permission` is enabled inside the config.

## ➕ Compatibility

| Server                                                      | What works                                                                          |
|-------------------------------------------------------------|-------------------------------------------------------------------------------------|
| Paper 1.20.6 to 26.x                                        | Everything: through the Paper API plus the network layer                            |
| Spigot, Paper and forks 1.8.8 to 1.20.4, and Spigot 1.20.6+ | Everything: hover lines, version text and hidden counts come from the network layer |
| Velocity 4.4                                                | Everything except the rules a proxy has no data for (see below)                     |

If PrivateMOTD can not plug itself into the server's networking, then the following may not work as expected:

- Strangers may still get the `You are not whitelisted` message.
- (Paper 1.21.6+) Ignored pings get closed, meaning a port scanner can see that something responded.
- ⚠️ (Spigot & Paper 1.21.6-) **The API can NOT refuse the ping at all. Thus, untrusted pings get a reply with:**
  the`untrusted` MOTD and players inside the selected profile.

Compatible with ViaVersion and ViaBackwards.

Hex colors are rounded to the nearest legacy color for clients older than 1.16.

### On a Velocity proxy

PrivateMOTD supports Velocity as well.A proxy has no whitelist, operators or bans, so the following may not function as
expected:

- The `whitelist`, `operators`, `banned_players` and `banned_addresses` trust and deny rules.
    - Use `manual`, `permission`, `joined`, `trust.addresses` and `trust.hostnames` instead.
- `untrusted_logins`, which only applies while a whitelist is on. Untrusted pings are still ignored.
- With the default `SQLITE` storage, records are saved as files in `plugins/privatemotd/data/` instead *(as Velocity
  bundles no SQLite driver)*. However, `MYSQL` and `MARIADB` work as usual.

## 🤝 Sharing between servers

PrivateMOTD can now support sharing the following between servers:
- Known addresses
- Players
- Playtime
- `/pmotd trust` and `/pmotd deny` player lists

To enable this, set `storage.type` to `MYSQL` or `MARIADB` **on every server** and point them to the same database. 

By default, each server keeps its own active profile. Give servers the same `storage.server_name` in the config to switch their profile together.

⚠️ If the database can not be reached while a server starts, that server uses its own local storage until it is restarted.

## ⚠️ Limits

PrivateMOTD makes a server look switched off. It cannot make the port disappear. Be aware of these limits:

- **The TCP port still accepts connections:** A scanner can see that something is listening, just not that it is
  Minecraft. Use a firewall if the port itself must be hidden.
- **Query and RCON are separate:** Turn off `enable-query` in `server.properties`, and keep RCON firewalled.
- **Backend servers behind a proxy:** Every connection comes from the proxy's address, so PrivateMOTD on a backend
  server cannot tell players apart. Install it on the Velocity proxy instead. BungeeCord and the HAProxy PROXY
  protocol are not supported.
- **Login Start is unauthenticated:** A stranger who knows the name or UUID of a whitelisted player gets as far as
  the authentication step, where the server answers. They still cannot join.
- **New addresses start untrusted:** A trusted player on a new network sees nothing until they join once, unless
  `trust.hostnames` or `trust.addresses` covers them. Joining works, because login filtering only ignores players who
  are not whitelisted.
- **Bedrock players:** through Geyser are not covered.
- **Past responses:** Server lists and scanners may have stored your MOTD before PrivateMOTD was installed.

## 🔨 Building

- Build with the `./gradlew build` task.
- This outputs two files inside of `build/libs/`:
    - `PrivateMOTD-1.0.0.jar` - The paper/bukkit plugin
    - `PrivateMOTD-Velocity-1.0.0.jar` - The velocity plugin
- Both include [MariaDB Connector/J](https://github.com/mariadb-corporation/mariadb-connector-j) (LGPL 2.1 or later).
- You can test with:
    - `./gradlew runServer` (latest)
    - `./gradlew runServer-1.8.8` (version-specific)
        - RunServer testable versions: `1.12.2`, `1.16.5`, `1.20.6`, `1.21.11`
    - `./gradlew :adapter-velocity:runVelocity` runs a velocity test server
