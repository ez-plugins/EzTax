---
title: Getting Started
nav_order: 2
description: "Installation and first-run setup for EzTax"
---

# Getting Started
{: .no_toc }

## Table of contents
{: .no_toc .text-delta }

1. TOC
{:toc}

---

## Requirements

| Requirement | Version |
|---|---|
| Paper, Folia (or a fork of either), or Spigot | 1.21.1+ |
| Java | 21+ |
| Vault | Latest |
| Economy plugin | Any Vault-compatible (EssentialsX, CMI, etc.) |

> **Note for Forge/Fabric/hybrid servers:** EzTax targets Paper (and its forks). Hybrid
> platforms (Mohist, Arclight, etc.) may work but are not officially supported.

---

## Folia

EzTax runs on Folia and Folia-based forks. It detects Folia at startup and logs
`Folia detected: using region-aware schedulers.`

Every other plugin involved must support Folia too:

| Instead of | Use |
|---|---|
| Vault | [VaultUnlocked](https://modrinth.com/plugin/vaultunlocked) (installs as `Vault`) |
| An economy plugin without Folia support | [EzEconomy](https://modrinth.com/plugin/ezeconomy) 3.3.0+, or any economy that declares Folia support |

With a `command` tax sink, the command runs on the global region thread.

---

## Installation

1. Download the latest `EzTax-x.x.x.jar` from the releases page.
2. Place the JAR in your server's `plugins/` folder.
3. Start (or restart) the server.
4. Edit `plugins/EzTax/config.yml` to configure taxes as needed.
5. Run `/tax reload` to apply your changes.

---

## First-run checklist

After the first start, work through these steps:

1. **Confirm Vault is hooked** — check the console for `[EzTax] Vault economy hooked`.
2. **Enable the tax types you want** — each tax type defaults to either `true` or `false`;
   check [Configuration](Configuration.md) for defaults.
3. **Set rates** — configure `percentage` / `flat-fee` values for each enabled tax type.
4. **Choose a sink destination** — decide where collected money goes:
   `burn` (destroy), `player`, `pool`, or `command`. See [Tax Sink](config/tax-sink.md).
5. **Configure storage** — `yml` (default) requires no setup; `mysql` needs host/database/credentials.
   See [Storage](config/storage.md).
6. **Test** — use `/tax runtaxpayment` and `/tax runwealthtax` on a test account to verify
   rates before going live.

---

## Building from source

Building needs JDK 25, Maven and a locally built MockBukkit 26.4. See
[Building from source](https://github.com/ez-plugins/EzTax#building-from-source) in the README.

---

## Updating

1. Stop the server.
2. Replace the old JAR with the new one.
3. Start the server.

Your existing `config.yml` and `stats.yml` are preserved. Check the release notes for any new
config keys to add manually.

---

## Version compatibility

| EzTax version | Minecraft version | Paper API |
|---|---|---|
| **2.2.x** (current) | 1.21.1 up to 26.4 | 26.4 (runs on 1.21+) |
| **2.1.x** | 1.21.1 up to 26.4 | 26.4 (runs on 1.21+) |
| **2.0.x** (legacy) | 1.21.4 and later | 26.1 |
| **1.x** (legacy) | 1.20.x and earlier | — |

EzTax 2.2.0 runs on Paper 1.21.1 and later, including 26.4, with Java 21 or newer (26.x servers need Java 25).
It no longer requires the Paper 26.x platform versioning introduced in 1.21.4.

EzTax 1.x will continue to receive critical bug fixes but no new features.
