# Changelog

All notable changes to EzTax are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

---

## [2.4.0] — Unreleased

### Added
- `/tax account [set <name>|disable]` (`eztax.command.account`, default op): pay collected tax into one
  player's account from in game. It is a front end for `tax-sink.destination: player`; `set` also stores the
  player's UUID, so the account follows a name change.
- Offline tax summary: on join, players see what was taken while they were away, and `/tax summary`
  (`eztax.command.summary`, default everyone) shows it again. `notifications.offline-summary`.
- Collections and wealth tax warnings as a boss bar, title or action bar through EzCountdown
  (`notifications.alerts`, off by default).
- Short money format (`1.25K`, `3M`, `7.5B`) with `money-format.style: short`.
- `wealth-tax.include-banks`: count money in Vault banks the player owns, and take what the wallet cannot
  cover from them. Off by default.
- `tax-sink.destination: bank` with `tax-sink.target-bank`: pay collected tax into a Vault bank.
- A `tax_reduction` boost effect for EzBoost: the amplifier is the percentage taken off the player's wealth,
  transaction and death taxes while the boost is active.

### Changed
- The tax account is no longer charged taxes or fees, since its money came straight back to it. Balances end
  up the same; statistics, tax history and messages no longer count those charges.

### Fixed
- A deposit into the tax account that the economy refuses is now logged instead of silently losing the money,
  and a hand-configured name that never joined is warned about.
- After `/tax reload` (or any other reload), plugins that had already looked up the Vault economy kept
  taxing with the old settings and could overwrite newer statistics. Only affected servers with
  `transaction-tax.capture-commands: false`.
- The documented `eztax.exempt` permission did nothing. Players who have it are now left out of every tax and
  fee. It is remembered from their last session so it also applies while they are offline. Nobody has it by
  default, but a wildcard grant such as `eztax.*` can include it.
- Players added with `/tax exempt` still paid transaction tax on payments made while they were offline, or by
  plugins that pay by player name.

## [2.3.0] — 2026-12-27

### Added
- `/tax preset <pay-only|gentle|hardcore> confirm` (`eztax.command.preset`, default op): applies a
  ready-made tax setup and keeps a backup of `config.yml`.
- `/tax preview` (`eztax.command.preview`, default op): the totals, player counts and five largest payers of
  the next wealth tax and inactivity fee runs, without charging anyone. A tax that is switched off is shown
  as if it were on, so rates can be checked before enabling it.

### Changed
- With EzEconomy 3.3.0+, `/pay` is handled by EzEconomy even when another plugin owns the command, so the
  payment is taxed through EzEconomy's pay events.
- New installs are gentler: only `/pay` is taxed (1%, no minimum fee, `capture-commands: true`). The wealth
  tax, inactivity fee and death fee are off until enabled. Existing `config.yml` files are not changed.

### Fixed
- `/tax reload` did not re-read `config.yml` from disk, so file edits only applied after a restart. A file
  with a YAML error now leaves the current settings in place.
- Captured `/pay` accepted `NaN` and `Infinity` as amounts, ran for players without permission for the
  command, and ran even when another plugin had cancelled it.
- Captured `/pay` to a mistyped name sent the money to a player who had never joined. Such payments are
  now refused.

### Upgrading
- Your existing tax settings stay as they are. The new defaults only apply to new installs.
- If EzEconomy and another plugin both have `/pay`, players now need EzEconomy's pay permission. Aliases
  such as `/epay` or `/essentials:pay` are not redirected.
- With `capture-commands: true`, `/pay` can no longer pay accounts that never join, such as a town or server
  bank.

---

## [2.2.0] — 2026-12-20

### Added
- **PlaceholderAPI expansion** (`eztax`, optional): `%eztax_wealth_due%`, `%eztax_tax_due%`,
  `%eztax_fines_due%`, `%eztax_next_wealth%`, `%eztax_next_wealth_seconds%`, `%eztax_next_inactivity%`,
  `%eztax_exempt%` and server totals, each amount also as `_formatted`. It registers itself when
  PlaceholderAPI is installed. See [Placeholders](docs/placeholders.md).
- **Warnings before the wealth tax**: players who will be charged get a message with the expected
  amount at the configured `notifications.warnings.lead-times` (default 1 hour, 5 minutes, 1 minute),
  and a reminder when they log in shortly before a run. Optional server-wide announcement.
- **Messages when charged**: a player who is online is told when a wealth tax, inactivity fee or
  death fee is taken (`notifications.player-message`). The `wealth-tax`, `inactivity-fee` and
  `death-fee` messages existed but were never sent.
- **Run summaries**: optional broadcast of how much a scheduled wealth tax or inactivity fee run
  collected (`notifications.broadcast`). Off by default.
- New `notifications` section in `config.yml`, new messages in every bundled language, and
  [Notifications](docs/config/notifications.md) documentation.

### Changed
- The schedule is remembered in `schedule.yml`. Restarting the server or running `/tax reload` no
  longer pushes the next wealth tax or inactivity fee run back by a full interval. A run that was due
  while the server was off does not catch up.
- `/tax pay` and `/tax payfine` now work as prepayments: the amount is taken off what the next
  scheduled run would charge, instead of being charged twice. The pay GUI only takes what is due.
- Messages missing from an older `messages.yml` fall back to the bundled English text instead of
  being empty, and `{placeholder}` style placeholders in the translation files now work.
- Logging: per-player wealth tax and statistics lines are no longer printed at INFO. Set `debug: true`
  to see them.

### Fixed
- `/tax pay` and `/tax payfine` recorded everything as transaction tax or inactivity fee, did not send
  the money to the configured tax sink and left no entry in the tax history.
- `/tax check`, `/tax fines`, `/tax pay` and `/tax payfine` now use the same calculation as the
  scheduled runs, including exemptions and the inactivity period. An active player no longer owes an
  inactivity fee, and `/tax runtaxpayment` no longer charges the inactivity fee to players who are
  not inactive.
- `/eztax pay` for an exempt player or with nothing due no longer takes money.
- The pay, stats and sinks menus showed the raw `msg:gui.menu...` key as their title instead of the
  text from `messages.yml`, and the player selection menu ignored its configured title and size.
- The French translation file contained invalid YAML and could not be loaded.
- `messages.yml` was missing the texts for `/tax reload`, `/tax check`, `/tax runtaxpayment` and
  `/tax transactiontax`, so those commands answered with an empty message.

---

## [2.1.0] — 2026-12-16

### Added
- **EzEconomy 3.3.0+ integration**: the transaction tax is added as a fee to EzEconomy payments
  (`/pay`, the pay GUI and pay-all). No `capture-commands` setup is needed.
- **Tier-list brackets** (`threshold` / `rate`) for `wealth-tax.brackets` and the new
  `transaction-tax.brackets`.
- Startup warnings when an enabled tax is configured so that it would collect nothing.
- **Minecraft 26.4** support.
- **Folia** support: scheduling goes through a platform-aware `PluginScheduler`, and `plugin.yml`
  declares `folia-supported: true`.
- Release workflow that builds, tests and publishes tagged versions.

### Changed
- Minimum server: Paper / Spigot 1.21.1 (`api-version` raised to `1.19`). Java 21 or newer.
- All `net.kyori` Adventure modules (now 5.2.0) are shaded and relocated into the JAR, and
  inventory/item calls use the legacy String-based Bukkit API.
- The Maven group ID is now `com.github.ez-plugins`. Java packages are unchanged.

### Fixed
- EzTax no longer fails to enable when Vault is not installed or not loaded (as on Folia with the
  original Vault); it runs in standby mode.
- Servers without EzSeasons no longer get a `NoClassDefFoundError`; 2.0.0 failed to enable there (#9).
- Collected transaction tax is now sent to the configured `tax-sink` instead of always disappearing.
- Wealth tax withdrawals and tax sink payouts are no longer charged transaction tax.
- `/eztax reload` no longer registers listeners again, which could charge death fees and captured
  `/pay` taxes more than once.
- `NoClassDefFoundError: net/kyori/adventure/text/Component` on Spigot.
- `UnsupportedOperationException` from `Bukkit.getScheduler()` on Folia.
- On Folia, a `command` tax sink now runs on the global region thread, and shared tax data is safe to
  use from several regions at once.
- bStats metrics now work on Folia (bStats 3.1.0).
