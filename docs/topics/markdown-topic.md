**Modern, configurable tax system for Vault-based Minecraft economies**

Paper, Folia and forks, Spigot 1.21.1 – 26.4 • Java 21+ • Vault required • Optional: [EzEconomy](https://modrinth.com/plugin/ezeconomy), [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/), [EzSeasons](https://modrinth.com/plugin/ezseasons), [EzCountdown](https://modrinth.com/plugin/ezcountdown), [EzBoost](https://modrinth.com/plugin/ezboost)

## **Why EzTax?**

* **Transaction Taxes** – Deducts a configurable percentage or flat fee when a player sends money
* **Wealth Tax** – Periodically taxes players above a configurable balance threshold
* **Progressive Tax** – Realistic, tiered tax brackets (like real-world tax systems)
* **Group-Based Taxation** – Apply different tax rates based on player groups or permissions
* **Player Exemptions** – Exempt specific players from taxation
* **Inactivity Fees** – Tax players who have not been online for a set number of days
* **Death Fees** – Charge a percentage of balance on player death (configurable worlds/exemptions)
* **Tax Sinks** – Route collected taxes to a player account, a bank, all online players or a command, or remove them from the economy
* **Tax Account** – `/tax account set <name>` pays all collected tax into one player account from in game
* **Offline Summary** – Players see on join what was taxed while they were away, again with `/tax summary`
* **Screen Alerts** – Show collections and warnings as a boss bar, title or action bar through EzCountdown
* **Bank Support** – Count owned Vault bank balances for the wealth tax, or pay collected tax into a bank
* **Short Money Format** – Show amounts as 1.25K, 3M or 7.5B
* **Tax Boosts** – Sell or hand out temporary tax reductions with an EzBoost `tax_reduction` boost
* **Tax History** – Paginated, per-player transaction history via `/tax history`
* **Stats & Sinks** – View total tax collected and breakdown by type with `/tax stats` and `/tax sinks`
* **In-Game Config GUI** – Edit tax settings live from an inventory GUI
* **Warnings & Broadcasts** – Players get a heads-up with the exact amount before each wealth tax run, plus optional server-wide summaries
* **Pay Ahead** – `/tax pay` can prepay the next wealth tax; the credit is applied automatically when the run happens
* **PlaceholderAPI** – `%eztax_wealth_due%`, `%eztax_next_wealth%`, `%eztax_total_collected%` and more for scoreboards, tab lists and holograms
* **Reloadable Config** – Apply config changes instantly with `/tax reload`
* **Tax Preview** – `/tax preview` shows what the next wealth tax and inactivity fee runs would collect, without charging anyone
* **Setup Presets** – `/tax preset` applies a `pay-only`, `gentle` or `hardcore` setup and backs up your config first
* **Gentle Defaults** – New installs only tax `/pay` (1%) until you switch on more
* **EzSeasons Integration** – Logs a season-reset summary of dates and totals collected
* **Full Vault Compatibility** – Works with any Vault-based economy; [EzEconomy](https://modrinth.com/plugin/ezeconomy) recommended
* **Folia Support** – Region-aware scheduling on Folia and its forks
* **MySQL Support** – Store statistics and tax history in MySQL with automatic schema migration



## **Screenshots**

![Warnings before each run, then the collection summary](https://raw.githubusercontent.com/ez-plugins/EzTax/main/docs/images/warnings-and-collection.png)

![/tax check, paying ahead and PlaceholderAPI values](https://raw.githubusercontent.com/ez-plugins/EzTax/main/docs/images/check-pay-placeholders.png)

![Pay menu](https://raw.githubusercontent.com/ez-plugins/EzTax/main/docs/images/pay-menu.png)

![Tax overview menu](https://raw.githubusercontent.com/ez-plugins/EzTax/main/docs/images/stats-menu.png)

![Admin config menu](https://raw.githubusercontent.com/ez-plugins/EzTax/main/docs/images/admin-config-menu.png)

## **Requirements**

* Java 21 or newer (26.x servers need Java 25)
* Paper, Folia (or a fork of either), or Spigot, Minecraft 1.21.1 – 26.4
* Vault (on Folia: [VaultUnlocked](https://modrinth.com/plugin/vaultunlocked) and an economy with Folia support)
* A Vault-compatible economy plugin ([EzEconomy](https://modrinth.com/plugin/ezeconomy) recommended)


## **Commands**

* **/tax check** – Preview your next tax amounts and outstanding fines
* **/tax pay** – Pay all outstanding taxes immediately
* **/tax payfine** – Pay all outstanding fines immediately
* **/tax show** – Detailed breakdown of your current taxes
* **/tax fines** – Detailed breakdown of your outstanding fines
* **/tax stats** – View server-wide tax statistics
* **/tax history [player]** – View paginated tax transaction history
* **/tax reload** – Reload config (admin)
* **/tax preview** – Show what the next runs would collect (admin)
* **/tax preset <name> confirm** – Apply a ready-made tax setup (admin)
* **/tax summary** – See what was taxed while you were offline
* **/tax account set <name>** – Pay collected tax into one account; `/tax account disable` turns it off (admin)
* **/tax sinks** – View configured tax sink destinations (admin)
* **/tax runwealthtax** – Manually trigger a wealth tax cycle (admin/testing)
* **/tax runtaxpayment** – Manually trigger a tax payment run (admin/testing)
* **/tax exempt/unexempt/exemptions** – Manage player exemptions (admin)
* **/tax settaxrate** – Set global or group tax rates (admin)
* **/tax transactiontax** – View or manage transaction tax settings (admin)


## **Permissions**

* eztax.command.use – Use the /tax command (default: everyone)
* eztax.command.check – Preview next tax amounts (default: everyone)
* eztax.command.paytax – Pay outstanding taxes (default: everyone)
* eztax.command.payfine – Pay outstanding fines (default: everyone)
* eztax.command.showtax – View detailed tax breakdown (default: everyone)
* eztax.command.showfines – View detailed fines breakdown (default: everyone)
* eztax.command.stats – View server-wide stats (default: op)
* eztax.command.history – View own tax history (default: everyone)
* eztax.command.history.others – View any player's tax history (default: op)
* eztax.command.reload – Reload config (default: op)
* eztax.command.preview – Preview the next tax runs (default: op)
* eztax.command.preset – Apply a tax preset (default: op)
* eztax.command.account – Choose the tax account (default: op)
* eztax.command.summary – View what was taxed while offline (default: everyone)
* eztax.command.sinks – View tax sinks (default: op)
* eztax.command.runwealthtax – Trigger wealth tax run (default: op)
* eztax.command.runtaxpayment – Trigger tax payment run (default: op)
* eztax.command.settaxrate – Set tax rates (default: op)
* eztax.command.transactiontax.view – View transaction tax config (default: op)
* eztax.command.transactiontax.manage – Modify transaction tax config (default: op)
* eztax.command.exempt – Exempt a player from taxes (default: op)
* eztax.command.unexempt – Remove player exemption (default: op)
* eztax.command.exemptions – List exempt players (default: op)
* eztax.command.config – Open admin configuration GUI (default: op)
* eztax.exempt – Permanent exemption from all taxes (default: none)


## **Configuration**

* Enable/disable each tax type independently
* Flat or progressive brackets for transaction tax and wealth tax
* Group-based rates and per-player exemptions
* Wealth tax threshold, percentage, and schedule interval
* Inactivity fee: days threshold, flat fee, percentage
* Death fee: percentage, maximum loss, world exemptions
* Tax sink: player account, bank, online players, command or burn
* Money format: your economy's own, or short (1.25K)
* MySQL storage: host, port, database, table prefix
* Notifications: warning lead times, join reminders, broadcast summaries and minimum totals
* Debug mode for troubleshooting


## **Progressive Tax Example**

```yaml
# Rates are percentages: 5 means 5%
wealth-tax:
  enabled: true
  threshold: 10000      # only the balance above this is taxed
  interval: WEEKLY
  brackets:
    - threshold: 0
      rate: 5           # first 10,000 of the taxable amount
    - threshold: 10000
      rate: 10          # next 40,000
    - threshold: 50000
      rate: 15          # everything above 50,000

transaction-tax:
  enabled: true
  brackets:
    - threshold: 0
      rate: 1           # first 5,000 of a payment
    - threshold: 5000
      rate: 3           # next 20,000
    - threshold: 25000
      rate: 5           # everything above 25,000
```

## **Integration**

* **EzEconomy** – [Modern Vault Economy Plugin](https://modrinth.com/plugin/ezeconomy)
* **PlaceholderAPI** – Optional (soft-depend). Placeholders: `wealth_due`, `tax_due`, `fines_due`, `total_collected`, `daily_collected`, `weekly_collected`, `treasury` (each also as `_formatted`), `next_wealth`, `next_inactivity`, `exempt`
* **EzSeasons** – Season-reset summary logged automatically (soft-depend)
* **EzCountdown** – Screen alerts for collections and warnings (soft-depend)
* **EzBoost** – Temporary tax reductions as boosts (soft-depend)
* Works with any Vault provider



## **FAQ**

* **Q: Does EzTax work on Folia?**

* A: Yes, including Folia forks. Install VaultUnlocked instead of Vault, with an economy plugin that supports Folia.

* **Q: Does EzTax require EzEconomy?**

* A: No, but EzEconomy is recommended for best compatibility and features.

* **Q: Can I disable certain taxes?**

* A: Yes, each tax type is independently configurable in config.yml.

* **Q: Where do taxes go?**

* A: Taxes can be routed to a server account or removed from the economy (sink).

* **Q: Does it support MySQL?**

* A: Yes, EzTax can store statistics and tax history in MySQL with automatic schema migration.

* **Q: What changed in 2.4.0?**

* A: `/tax account` to pay collected tax into one account from in game, an offline tax summary, screen alerts, short money amounts, bank support, EzBoost tax reductions, a working `eztax.exempt` permission, and a fix for plugins that kept using old tax settings after `/tax reload`.

* **Q: What changed in 2.3.0?**

* A: `/tax preview`, setup presets, gentler defaults for new installs (existing configs stay as they are), `/pay` goes to EzEconomy 3.3.0+ even if another plugin also has it, and fixes for `/tax reload` and captured `/pay`.

* **Q: What changed in 2.2.0?**

* A: Real `/tax check` and `/tax pay` amounts (including paying ahead), tax warnings and broadcasts, PlaceholderAPI support, persistent run schedules, and fixes for translated messages and menu titles.

* **Q: What changed in 2.1.0?**

* A: Supports Minecraft 1.21.1 – 26.4 on Java 21+, Folia and EzEconomy 3.3 payments, and fixes taxes that were not collected.



## **More plugins by Shadow48402**

* [**EzEconomy – Modern Vault Economy Plugin**](https://modrinth.com/plugin/ezeconomy)
* [**EzShops – Dynamic Shops, Player Shops, Sell Hand/Inv**](https://modrinth.com/plugin/ezshops)
* [**EzAuction – Buy Orders, Advanced GUI, Shop Price**](https://modrinth.com/plugin/ezauction)
* [**EzBounty – Put money on players' heads**](https://modrinth.com/plugin/ezplugins-ezbounty)
* [**EzRTP – Advanced Random Teleport with biome filters and GUI**](https://modrinth.com/plugin/ezplugins-ezrtp)
* [**EzLifesteal – Hearts, leaderboards and auto-ban for Lifesteal servers**](https://modrinth.com/plugin/ezlifesteal)
* [**EzAfk – Modern, lightweight AFK management**](https://modrinth.com/plugin/ezafk)
* [**EzCountdown – Countdowns for sales and events: ActionBar, BossBar, Titles**](https://modrinth.com/plugin/ezcountdown)
* [**EzFlyTime – Sell flight time with vouchers and particles**](https://modrinth.com/plugin/ezflytime)
* [**EzClean – Recurring entity clear and lag prevention**](https://modrinth.com/plugin/ezclean)
* [**EzBoost – Token-based booster system**](https://modrinth.com/plugin/ezboost)
* [**EzMine – Mining ranks, smarter ore drops and custom pickaxes**](https://modrinth.com/plugin/ezmine)
* [**EzGenerators – Fast, upgradeable block generators**](https://modrinth.com/plugin/ezgenerators)
* [**EzSeasons – Advanced resets for your world and other plugins**](https://modrinth.com/plugin/ezseasons)
* [**EzSkills – Skill-based XP, leveling and timed abilities**](https://modrinth.com/plugin/ez-skills)
* [**EzAuth – Authentication with 2FA, synced with Xenforo, WordPress or Laravel**](https://modrinth.com/plugin/ezplugins-ezauth)
* [**Teams API – Passive server-side teams bridge, inspired by Vault**](https://modrinth.com/plugin/teams-api)

All plugins: [modrinth.com/user/Shadow48402](https://modrinth.com/user/Shadow48402)


Developed by Shadow48402 | EzPlugins
Discord: [https://discord.gg/yWP95XfmBS](https://discord.gg/yWP95XfmBS)
