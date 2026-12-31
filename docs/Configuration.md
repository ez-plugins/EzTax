---
title: Configuration
nav_order: 5
description: "Complete configuration reference for EzTax"
---

# Configuration
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Overview

EzTax is configured through `config.yml` in the plugin data folder
(`plugins/EzTax/config.yml`). Run `/tax reload` after any change to apply it
without restarting the server.

---

## File layout

```
plugins/EzTax/
├── config.yml          ← main configuration
├── messages.yml        ← message overrides
├── messages/           ← per-locale message files
│   ├── messages_en.yml
│   └── ...
├── gui.yml             ← GUI item configuration
├── stats.yml           ← persisted statistics (YAML storage)
├── schedule.yml        ← when the next wealth tax / inactivity fee run is due
└── prepaid.yml         ← amounts players paid ahead with /tax pay and /tax payfine
```

---

## Global options

| Key | Type | Default | Description |
|---|---|---|---|
| `debug` | boolean | `false` | Log extra debug output to console |

---

## Group taxes

Override per-rank tax rates when using a Vault permissions plugin.

| Key | Type | Default | Description |
|---|---|---|---|
| `group-taxes.enabled` | boolean | `false` | Enable group-based rate overrides |
| `group-taxes.fallback-rate` | double | `1.0` | Rate for players not matched by any group (`-1` = use global rate) |
| `group-taxes.groups.<name>.transaction-tax` | double | — | Transaction tax rate for this group |
| `group-taxes.groups.<name>.wealth-tax` | double | — | Wealth tax rate for this group |

---

## Tax types

Detailed configuration for each tax type is documented separately:

- [Transaction Tax](type/transaction-tax.md) — applied to transfers and commands
- [Wealth Tax](type/wealth-tax.md) — periodic balance-based tax, supports brackets
- [Inactivity Fee](type/inactivity-fee.md) — charges inactive players
- [Death Fee](type/death-tax.md) — charges on player death

---

## Money format

| Key | Type | Default | Description |
|---|---|---|---|
| `money-format.style` | string | `economy` | `economy`: as the economy plugin formats amounts (bare numbers show `1250.00`). `short`: `950`, `1.25K`, `3M`, `7.5B` |
| `money-format.symbol` | string | `""` | Put in front of short amounts, for example `$` |

Placeholders without `_formatted` always stay plain numbers.

---

## Banks

| Key | Type | Default | Description |
|---|---|---|---|
| `wealth-tax.include-banks` | boolean | `false` | Count money in Vault banks the player owns |

The tax comes out of the wallet first and then out of the owned banks; if a bank refuses, nothing is taken.
Banks the player is only a member of are not counted, and neither is the bank set as `tax-sink.target-bank`.
This needs an economy with Vault bank support, such as EzEconomy. Banking plugins that keep money outside
Vault banks are not counted. Which banks a player owns is remembered for a minute.

---

## EzBoost tax reductions

With [EzBoost](https://modrinth.com/plugin/ezboost) installed, EzTax adds the boost effect `tax_reduction`.
The amplifier is the percentage taken off. Add a boost to EzBoost's `boosts.yml`:

```yaml
boosts:
  taxbreak:
    display-name: "<gold>Tax Break"
    icon: GOLD_INGOT
    effects:
      - type: tax_reduction
        amplifier: 50
    duration: 3600
    cooldown: 86400
    cost: 5000
    permission: ezboost.taxbreak
```

The reduction applies to transaction, wealth and death taxes while the player is online with the boost
active, not to offline charges such as the inactivity fee. A boost that ends on death may not reduce that
death fee.

---

## Server treasury

| Key | Type | Default | Description |
|---|---|---|---|
| `server-treasury.enabled` | boolean | `true` | Track cumulative collected amounts in stats |

---

## Notifications

Player messages, warnings before the wealth tax and run summaries.
See [docs/config/notifications.md](config/notifications.md) for full documentation.

| Key | Type | Default | Description |
|---|---|---|---|
| `notifications.player-message` | boolean | `true` | Message a player when a tax or fee is taken from them while online |
| `notifications.warnings.enabled` | boolean | `true` | Warn before each wealth tax run |
| `notifications.warnings.lead-times` | list | `[3600, 300, 60]` | Seconds before the run to warn at |
| `notifications.warnings.broadcast` | boolean | `false` | Also announce the run to the whole server |
| `notifications.warnings.on-join` | boolean | `true` | Remind players who log in shortly before a run |
| `notifications.broadcast.wealth-tax` | boolean | `false` | Broadcast a summary after each wealth tax run |
| `notifications.broadcast.inactivity-fee` | boolean | `false` | Broadcast a summary after each inactivity fee run |
| `notifications.broadcast.minimum-total` | double | `0` | Skip summaries below this total |
| `notifications.offline-summary` | boolean | `true` | Show on join what was taken while offline |
| `notifications.alerts.displays` | list | `[]` | `bossbar`, `title`, `actionbar`; needs EzCountdown |
| `notifications.alerts.seconds` | integer | `5` | How long an alert stays |

---

## Tax sink destination

Configure where collected money actually goes after being withdrawn.
See [docs/config/tax-sink.md](config/tax-sink.md) for full documentation.

| Key | Type | Default | Description |
|---|---|---|---|
| `tax-sink.destination` | string | `burn` | `burn` / `player` / `bank` / `pool` / `command` |
| `tax-sink.target-player` | string | `""` | Player name — used with `destination: player` |
| `tax-sink.target-uuid`, `tax-sink.target-uuid-name` | string | `""` | Written by `/tax account set`; leave empty when editing by hand |
| `tax-sink.target-bank` | string | `""` | Vault bank name — used with `destination: bank` |
| `tax-sink.command` | string | `""` | Console command with `%amount%` placeholder — used with `destination: command` |

---

## Storage

See [docs/config/storage.md](config/storage.md) for full documentation.

| Key | Type | Default | Description |
|---|---|---|---|
| `storage.type` | string | `yml` | `yml` or `mysql` |
| `storage.file` | string | `stats.yml` | Filename for YAML storage |
| `storage.mysql.host` | string | `localhost` | MySQL host |
| `storage.mysql.port` | int | `3306` | MySQL port |
| `storage.mysql.database` | string | `eztax` | MySQL database name |
| `storage.mysql.user` | string | `root` | MySQL username |
| `storage.mysql.password` | string | `""` | MySQL password |
| `storage.mysql.table` | string | `eztax_stats` | Stats table name |

