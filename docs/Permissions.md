---
title: Permissions
nav_order: 4
description: "Reference for all EzTax permission nodes"
---

# EzTax Permissions
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Overview

EzTax uses granular permission nodes. Assign them to players and groups using your
permissions plugin (e.g. [LuckPerms](https://luckperms.net)).

---

## Player Permissions

Granted to regular players by default (`default: true`).

| Permission | Description |
|---|---|
| `eztax.command.check` | Use `/tax check` — view own taxes and fines |
| `eztax.command.paytax` | Use `/tax pay` — pay outstanding taxes |
| `eztax.command.payfine` | Use `/tax payfine` — pay outstanding fines |
| `eztax.command.showtax` | Use `/tax show` — detailed tax breakdown |
| `eztax.command.showfines` | Use `/tax fines` — detailed fines breakdown |
| `eztax.command.stats` | Use `/tax stats` — server tax statistics |
| `eztax.command.summary` | Use `/tax summary` — what was taxed while offline |

---

## Admin Permissions

Restricted to operators (`default: op`).

| Permission | Description |
|---|---|
| `eztax.command.reload` | Use `/tax reload` — reload configuration |
| `eztax.command.sinks` | Use `/tax sinks` — view sink destinations |
| `eztax.command.account` | Use `/tax account` — choose the account that collected tax is paid into |
| `eztax.command.preset` | Use `/tax preset` — replace the tax rules with a ready-made setup |
| `eztax.command.preview` | Use `/tax preview` — see what the next runs would collect |
| `eztax.command.runtaxpayment` | Use `/tax runtaxpayment` — force a tax run |
| `eztax.command.runwealthtax` | Use `/tax runwealthtax` — force a wealth tax cycle |

---

## Exemption

Players with the `eztax.exempt` permission are excluded from all taxes and fees. Nobody has it by default,
operators included. You can also exempt a single player with `/tax exempt <player>`.

| Permission | Description |
|---|---|
| `eztax.exempt` | Exempt this player from all EzTax taxes and fees |

Offline players have no permissions in Bukkit, so EzTax remembers who had `eztax.exempt` when they were last
online:

- A player given the permission while offline is taxed until they next join.
- A player who loses it while offline stays exempt until they next join. For a rank that expires, this means a
  player who never returns is never charged the inactivity fee.
- `/tax exemptions` lists only players added with `/tax exempt`, and `/tax unexempt` does not override the
  permission.

---

## Tips

- Grant `eztax.*` to admins for full access. With permission plugins that expand wildcards, such as
  LuckPerms, this includes `eztax.exempt`, so set `eztax.exempt` to `false` for admins who should still pay.
- To exempt a rank from specific taxes only, customise the config group rates to `0` instead of
  using the exemption permission.

