---
title: Cargo and selling
art: items/ui/cargo.png
kicker: Mining
lede: "Your inventory can look empty while your hold is full. Check /cargo for ore and use /sell to cash it in."
---

## Commands

| Command | What it does |
| --- | --- |
| `/sell` or `/sellall` | Sells everything in the hold |
| `/cargo` (also `/hold`, `/bp`) | Opens the hold: contents, upgrades, Auto-Seller |
| `/autosell` | Installs or toggles the Auto-Seller |
| `/bal` | Your Credits, Tokens and Shards |

The Exchange in the east wing has a Sell terminal and a Cargo terminal that do the same things.

## The hold

The hold starts at **500 blocks**. Each upgrade makes it 1.5 times bigger. The last upgrade is level 12, which holds
about 64,900 blocks. An upgrade from level L costs **1,500 × 2.4^L** Credits.

When the hold is full, ore you mine doesn't go in, and a "cargo hold full" warning plays every 4 seconds. The bar on
the sidebar turns yellow at 60% and red at 90%.

Prestige keeps your upgrades and removes the ore in the hold.

| Level | Holds | Next upgrade |
| --- | --- | --- |
| 0 | 500 | 1.5K |
| 1 | 750 | 3.6K |
| 2 | 1.12K | 8.64K |
| 3 | 1.69K | 20.74K |
| 4 | 2.53K | 49.77K |
| 5 | 3.8K | 119.44K |
| 6 | 5.7K | 286.65K |
| 7 | 8.54K | 687.97K |
| 8 | 12.81K | 1.65M |
| 9 | 19.22K | 3.96M |
| 10 | 28.83K | 9.51M |
| 11 | 43.25K | 22.83M |
| 12 | 64.87K | max |

## Auto-Seller

The Auto-Seller sells ore as you mine it, so the hold never fills. It needs **grade 8** and costs **50,000 Credits**
once. It pays **90%** of the normal price. Turn it on or off with `/autosell` or in `/cargo`.

At grade 8 a full hold takes a few minutes to fill, so the Auto-Seller saves you a stop every few minutes. Turn it off
when you want to keep ore for the [workshop](workshop.md).

The **Magnet Coil** drill module also sells ore as you mine. It pays the full price plus 3%, and it cuts your mining
Tokens by 70%.

## What ore sells for

One block pays **base price × your sell multiplier**.

Your multiplier is **1 + 0.02 × (grade − 1) + 0.10 × prestige**. These bonuses change it:

| Bonus | Effect |
| --- | --- |
| Gang Fence Network upgrade | +2% a level, up to +10% |
| Finished relic sets | +2% to +10% each, permanent |
| Rust stim (Undercroft) | ×1.3 for 4 minutes, then ×0.85 for 2 minutes |
| Scavenger Rig module | −15% |

Grade 25 at Prestige 0 gives 1.48. The same grade at Prestige 5 gives 1.98.

At grade 10 your multiplier is 1.18. Ore in the Meltdown Chamber sells for 11.1 a block on average. A level 6 hold
holds 5,700 blocks, so a full hold from that mine sells for about 74,600 Credits.

## Base prices

These tables show Credits per block before the multiplier. Each ore is listed under the deck where it first appears.
Ore that isn't listed sells for 1.

| Scrapyard | ¢ | Reactor Ducts | ¢ | Cryo Vaults | ¢ |
| --- | --- | --- | --- | --- | --- |
| Slag | 1 | Hull Plating | 3 | Cryo Panel | 8 |
| Slag Rubble | 1 | Vent Ash | 3 | Rime Stone | 9 |
| Ash Rock | 2 | Plated Copper Scrap | 7 | Deep Cryo Panel | 11 |
| Carbon Slag | 4 | Plated Steel Scrap | 10 | Cobalt Crystal | 22 |
| Copper Scrap | 6 | Conduit Ore | 13 | Plated Cobalt | 26 |
| Steel Scrap | 9 | Plated Conduit | 15 | Void Crystal | 34 |
| Copper Scrap Bale | 14 | Steel Scrap Bale | 22 | Cobalt Cell | 45 |
| | | Plated Brass | 28 | Cryo Crystal | 60 |
| | | Brass Bale | 45 | Plated Cryo Crystal | 70 |

| Hull Breach | ¢ | Core Foundry | ¢ |
| --- | --- | --- | --- |
| Breach Rock | 20 | Foundry Slag | 50 |
| Scorched Basalt | 20 | Brass Vein | 110 |
| Frost Quartz | 45 | Neutronium | 260 |
| Gilded Breach Rock | 60 | Cryo Core | 420 |
| Void Glass | 80 | Dense Neutronium | 700 |
| Quartz Hull | 95 | | |
| Verdant Crystal | 120 | | |
| Plated Verdant | 135 | | |
| Weeping Void Glass | 150 | | |
| Verdant Core | 220 | | |

## Other things to do with ore

- Send it to your [workshop](workshop.md). A Cargo Intake pulls ore from your hold, and the goods the workshop makes
  sell for more than the ore.
- Hand it in for [contracts](quests.md) that ask for ore from your hold.

Credits from selling ore count as income for gang points and "earn Credits" quests.
