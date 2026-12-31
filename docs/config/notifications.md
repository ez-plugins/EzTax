---
title: Notifications
nav_order: 3
parent: Config Reference
description: "Player messages, warnings before the wealth tax and run summaries"
---

# Notifications
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Overview

EzTax can tell players what is happening to their money. There are three kinds of message, all
configured under `notifications:` in `config.yml`. The texts are in `messages.yml`.

| Message | When | Default |
|---|---|---|
| Collection message | A tax or fee was taken from a player who is online | on |
| Warning | The wealth tax is about to run | on |
| Summary broadcast | A scheduled run has finished | off |

```yaml
notifications:
  player-message: true
  offline-summary: true
  alerts:
    displays: []
    seconds: 5
  warnings:
    enabled: true
    lead-times: [3600, 300, 60]
    broadcast: false
    on-join: true
  broadcast:
    wealth-tax: false
    inactivity-fee: false
    minimum-total: 0
```

---

## Options

| Key | Type | Default | Description |
|---|---|---|---|
| `notifications.player-message` | boolean | `true` | Message a player when a wealth tax, inactivity fee or death fee is taken from them while they are online |
| `notifications.offline-summary` | boolean | `true` | Show on join what was taken while the player was offline |
| `notifications.alerts.displays` | list | `[]` | Also show collections and warnings as `bossbar`, `title` or `actionbar`. Needs [EzCountdown](https://modrinth.com/plugin/ezcountdown) |
| `notifications.alerts.seconds` | integer | `5` | How long an alert stays on screen |
| `notifications.warnings.enabled` | boolean | `true` | Warn before each wealth tax run |
| `notifications.warnings.lead-times` | list of seconds | `[3600, 300, 60]` | How long before the run to warn. Entries not shorter than the wealth tax interval are ignored |
| `notifications.warnings.broadcast` | boolean | `false` | Also announce the run to everyone, without amounts |
| `notifications.warnings.on-join` | boolean | `true` | Remind a player who logs in inside the longest lead time |
| `notifications.broadcast.wealth-tax` | boolean | `false` | Broadcast a summary after each scheduled wealth tax run |
| `notifications.broadcast.inactivity-fee` | boolean | `false` | Broadcast a summary after each scheduled inactivity fee run |
| `notifications.broadcast.minimum-total` | double | `0` | Skip a summary when less than this was collected in total |

---

## While you were away

Taxes and fees taken from a player who is offline are added up in `offline-taxes.yml`. When the player joins
they see the totals per kind, and `/tax summary` shows the last one again. Unlike `/tax history`, this works
without MySQL.

---

## Warnings

A warning is personal. Only a player who would actually be charged gets one, and it says how much to
expect and how long is left. A player below the wealth tax threshold, or an exempt player, never sees
it. With `warnings.broadcast: true` everyone also gets a general heads-up without an amount.

The warning times are counted down to the next run. EzTax remembers that time in `schedule.yml`, so
restarting the server or running `/tax reload` does not push the run back, and a warning that had
already passed before the restart is not sent late.

If the server was off when a run was due, the run does not catch up: the next one is a full interval
after the server starts.

Warnings cover the wealth tax only. The inactivity fee is taken from players who are offline, so
there is nobody to warn.

---

## Summaries

After a scheduled run EzTax can broadcast how much it collected and from how many players. Nothing is
sent when nobody was charged. Runs started with `/tax runwealthtax` do not broadcast.

---

## Messages

| Key | Placeholders | Used for |
|---|---|---|
| `wealth-tax`, `inactivity-fee`, `death-fee` | `<tax>` | The collection message |
| `wealth-tax-warning` | `<amount>`, `<time>` | Personal warning |
| `wealth-tax-warning-broadcast` | `<time>` | Server-wide warning |
| `broadcast-wealth-tax`, `broadcast-inactivity-fee` | `<amount>`, `<count>` | Run summary |

A `messages.yml` from an older version is fine: keys it does not have use the bundled English text.
