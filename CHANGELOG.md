# Changelog

All notable changes to EzTax are documented here.
The format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/).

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
