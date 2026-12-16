---
title: Transaction Tax
nav_order: 1
parent: Tax Types
description: "Configuration for EzTax transaction tax"
---

# Transaction Tax
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Overview

Transaction tax is a small fee applied whenever money changes hands — either through Vault economy
operations or intercepted chat commands (e.g. `/pay`). It acts as an anti-inflation sink that slows
down wealth accumulation without punishing balances directly.

---

## Configuration

```yaml
transaction-tax:
  enabled: true
  apply-on-withdraw: true   # tax the sender
  apply-on-deposit: false   # tax the recipient
  percentage: 1.0           # % of the transferred amount
  minimum-fee: 1.0          # minimum fee to prevent micro-tax noise
  commands:
    - pay                   # command names to intercept (no leading '/')
  capture-commands: false   # true = intercept commands, false = wrap Vault
```

---

## Options

| Key | Type | Default | Description |
|---|---|---|---|
| `enabled` | boolean | `true` | Enable or disable transaction tax |
| `apply-on-withdraw` | boolean | `true` | Tax the player sending the money |
| `apply-on-deposit` | boolean | `false` | Tax the player receiving the money |
| `percentage` | double | `1.0` | Percentage taken from the transferred amount |
| `minimum-fee` | double | `1.0` | Minimum flat fee (avoids tiny taxes on small transfers) |
| `commands` | list | `[pay]` | Chat command names to intercept when `capture-commands` is `true` |
| `capture-commands` | boolean | `false` | When `true`, intercept listed chat commands instead of wrapping Vault |

---

## Progressive brackets

Instead of a flat `percentage`, define tiers. Each tier starts at its `threshold` (the transferred amount)
and applies its `rate` only to the part of the amount inside that tier. The last tier is open-ended.

```yaml
transaction-tax:
  enabled: true
  apply-on-withdraw: true
  minimum-fee: 1.0
  brackets:
    - threshold: 0
      rate: 0.0
    - threshold: 100000
      rate: 5.0
    - threshold: 500000
      rate: 10.0
```

With brackets, amounts that fall entirely in a 0% tier are not taxed; `minimum-fee` only applies once
some tax is due. The named `limit`/`percent` format used by wealth tax also works here.

---

## EzEconomy

With **EzEconomy 3.3.0 or newer** no setup is needed: EzTax adds the tax as a fee to EzEconomy payments
(`/pay`, the pay GUI and pay-all). The sender pays `amount + tax`, the recipient receives `amount`.
`capture-commands` can stay `false`.

- With only `apply-on-deposit`, the tax is collected from the recipient right after the payment.
- Payments in a non-default currency are charged the fee (with `apply-on-withdraw`), but it is removed
  from the economy rather than sent to the tax sink or counted in stats.

On older EzEconomy versions, `/pay` bypasses Vault, so set `capture-commands: true`.

## Other economy plugins whose `/pay` does not use Vault

Set `capture-commands: true`.

---

## Where the tax goes

Collected transaction tax is routed to the configured `tax-sink` (`burn`, `player`, `pool` or `command`).
With the default `burn` the money simply disappears.

---

## Group overrides

When `group-taxes.enabled: true`, the `transaction-tax` rate for a group takes precedence over
the global `percentage`:

```yaml
group-taxes:
  groups:
    vip:
      transaction-tax: 0.5   # VIP players pay only 0.5%
```

---

## Tips

- Set a sensible `minimum-fee` (e.g. `1.0`) to prevent rounding issues on very small transfers.
- If your server uses custom `/pay` variants (e.g. `/pay <player> <amount>`), add each command
  name to the `commands` list.
- Check the `TRANSACTION` sink in `/tax stats` to confirm expected collection amounts.

