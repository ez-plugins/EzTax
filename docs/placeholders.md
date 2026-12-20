---
title: Placeholders
nav_order: 7
description: "PlaceholderAPI placeholders provided by EzTax"
---

# Placeholders
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Overview

When [PlaceholderAPI](https://www.spigotmc.org/resources/placeholderapi.6245/) is installed, EzTax
registers the `eztax` expansion on its own. There is nothing to download with `/papi ecloud`. Use the
placeholders in scoreboards, tab lists, holograms and chat formats.

EzTax logs `PlaceholderAPI detected` at startup when the expansion was registered. PlaceholderAPI is
optional: without it EzTax works as before.

---

## Player placeholders

Amounts are what the **next scheduled run would take from the player right now**, from their current
balance and rank. Anything they already paid with `/tax pay` or `/tax payfine` is taken off.

| Placeholder | Example | Description |
|---|---|---|
| `%eztax_wealth_due%` | `1250.00` | Wealth tax at the next run |
| `%eztax_tax_due%` | `1250.00` | All taxes at the next run |
| `%eztax_fines_due%` | `0.00` | All fines at the next run |
| `%eztax_exempt%` | `false` | `true` when the player is exempt from taxes |

Transaction tax is taken at each payment and a death fee when the player dies, so neither is ever
"due".

## Schedule placeholders

| Placeholder | Example | Description |
|---|---|---|
| `%eztax_next_wealth%` | `5h 2m` | Time until the next wealth tax run, `-` when it is off |
| `%eztax_next_wealth_seconds%` | `18120` | The same in seconds, `-1` when it is off |
| `%eztax_next_inactivity%` | `3h 40m` | Time until the next inactivity fee run |
| `%eztax_next_inactivity_seconds%` | `13200` | The same in seconds |

## Server placeholders

| Placeholder | Description |
|---|---|
| `%eztax_total_collected%` | Everything collected so far |
| `%eztax_daily_collected%` | Collected today |
| `%eztax_weekly_collected%` | Collected this week |
| `%eztax_treasury%` | Server treasury balance |

---

## Formatted amounts

Add `_formatted` to any amount to get it formatted by your economy plugin, with currency symbol and
separators. Without it you get a plain number with two decimals.

| Placeholder | Example |
|---|---|
| `%eztax_wealth_due_formatted%` | `$1,250.00` |
| `%eztax_total_collected_formatted%` | `$48,200.00` |

Placeholders are not case sensitive. An unknown placeholder is left as it was typed.
