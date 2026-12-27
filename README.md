# EzTax

> A professional, highly configurable tax and fine management plugin for Paper, Folia and Spigot 1.21+ servers.

[![Paper](https://img.shields.io/badge/Paper-1.21.1%2B-brightgreen)](https://papermc.io)
[![Folia](https://img.shields.io/badge/Folia-supported-brightgreen)](https://papermc.io/software/folia)
[![Java](https://img.shields.io/badge/Java-21%2B-blue)](https://adoptium.net)
[![Vault](https://img.shields.io/badge/Requires-Vault-orange)](https://www.spigotmc.org/resources/vault.34315/)

---

## Features

| Feature | Description |
|---|---|
| Transaction tax | Percentage cut applied to every `/pay` transfer |
| Wealth tax | Periodic bracket-based tax on player balances |
| Inactivity fee | Flat or percentage fee charged to offline players |
| Death fee | Flat or percentage deduction on player death |
| Warnings and broadcasts | Personal warning before the wealth tax, messages when charged, optional run summaries |
| PlaceholderAPI | `%eztax_wealth_due%`, `%eztax_next_wealth%` and more |
| Tax sink | Route collected tax to `burn`, a specific `player`, an online player `pool`, or a custom `command` |
| Jaloquent storage | YAML and MySQL backends through a unified repository layer |
| Multi-language | Bundled translations: EN, DE, ES, FR, JA, NL, RU, ZH |
| bStats | Built-in anonymous metrics |

---

## Requirements

| Dependency | Version |
|---|---|
| [Paper](https://papermc.io), Folia or a fork, or Spigot | 1.21.1 – 26.4 |
| Java | 21+ (25 for 26.x servers) |
| [Vault](https://www.spigotmc.org/resources/vault.34315/) | Any |
| Economy plugin | Any Vault-compatible plugin |

**Folia and forks:** the original Vault does not load on Folia. Use
[VaultUnlocked](https://modrinth.com/plugin/vaultunlocked) with an economy plugin that supports Folia, such as
[EzEconomy](https://modrinth.com/plugin/ezeconomy). See [Folia](docs/getting-started.md#folia).

---

## Installation

1. Download `EzTax.jar` and place it in your server's `plugins/` folder.
2. Install [Vault](https://www.spigotmc.org/resources/vault.34315/) and a compatible economy plugin.
3. Start the server — `plugins/EzTax/config.yml` is generated automatically.
4. Edit `config.yml` to configure tax rates, intervals, and sink destination.
5. Run `/tax reload` to apply changes without a restart.

---

## Quick start

```yaml
# config.yml — a new install only taxes /pay; other taxes are off
transaction-tax:
  enabled: true
  percentage: 5.0    # 5% on every /pay (default 1%)
  capture-commands: true

tax-sink:
  destination: burn  # burn | player | pool | command
```

---

## Documentation

| Page | Description |
|---|---|
| [Getting Started](docs/getting-started.md) | Installation and first-run setup |
| [Commands](docs/Commands.md) | Full command reference |
| [Permissions](docs/Permissions.md) | Permission node reference |
| [Configuration](docs/Configuration.md) | All config keys explained |
| [Tax Sink](docs/config/tax-sink.md) | Sink destination options |
| [Notifications](docs/config/notifications.md) | Messages, warnings and broadcasts |
| [Placeholders](docs/placeholders.md) | PlaceholderAPI placeholders |
| [Storage](docs/config/storage.md) | YAML and MySQL storage setup |
| [Tax Types](docs/type/transaction-tax.md) | In-depth per-type documentation |
| [Developer Guide](docs/developer-guide.md) | Architecture and contribution notes |

---

## Building from source

Building needs JDK 25 and Maven. The tests use MockBukkit 26.4, which is not released yet, so build it into your
local Maven repository first (once). Maven needs it even when tests are skipped.

```bash
git clone https://github.com/MockBukkit/MockBukkit.git
cd MockBukkit
git checkout 0be79e60abe7aff020ddda097034a3119e835ad2
./gradlew publishToMavenLocal -x test -x javadoc
```

Then build EzTax:

```bash
git clone https://github.com/ez-plugins/EzTax.git
cd EzTax
mvn package
# Output: target/EzTax-<version>.jar
```

---

## License

See [LICENSE](LICENSE) for details.
