---
layout: home
title: EzTax Documentation
nav_order: 1
description: "EzTax — Vault economy taxation and inflation control for Paper and Folia servers"
---

# EzTax Documentation

Economy taxation and inflation control plugin for Paper, Folia and Spigot 1.21+ servers using Vault (VaultUnlocked on Folia).

---

## Getting Started

- [Getting Started](getting-started.md) — Installation, requirements, and first-run setup

---

## Server Owner Guides

- [Commands](Commands.md) — All `/tax` subcommands and their permissions
- [Permissions](Permissions.md) — Full permission node reference

---

## Configuration Reference

- [Configuration Overview](Configuration.md) — Global options, treasury, and storage
- [Transaction Tax](type/transaction-tax.md) — Fee on player-to-player transfers
- [Wealth Tax](type/wealth-tax.md) — Periodic balance-based tax with bracket support
- [Inactivity Fee](type/inactivity-fee.md) — Charge inactive players
- [Death Fee](type/death-tax.md) — Charge on player death
- [Tax Sink Destination](config/tax-sink.md) — Where collected money goes
- [Storage](config/storage.md) — YAML and MySQL storage options

---

## Developer Guides

- [Developer Guide](developer-guide.md) — Architecture overview, Jaloquent integration, and contribution workflow
