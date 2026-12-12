---
title: Mines and grades
art: blocks/copper_ore.png
kicker: Mining
lede: "Use /mine to reach your best pit. Each rank-up opens another one, from the Slag Heap at grade 1 to the Core Foundry at grade 25."
---

## Getting around

| Command | What it does |
| --- | --- |
| `/mine` | Takes you to the best mine you've unlocked |
| `/mine <id or grade>` | A specific mine, for example `/mine reactor-6` or `/mine 4` |
| `/mines` | Lists every mine. Click one you've unlocked to go there |
| `/rankup` or `/ru` | Buys your next grade |
| `/grades` or `/ranks` | Lists every grade and what it costs |

You can also walk. The **Mine Lifts** in the north wing have one lift per deck and a lift to your best mine.

## The decks

| Deck | Grades | What it looks like |
| --- | --- | --- |
| <img class="px" src="../../img/blocks/weathered_cut_copper.png" alt=""> Scrapyard | 1 to 5 | Rusted copper hull plates, amber lamps |
| <img class="px" src="../../img/blocks/polished_deepslate.png" alt=""> Reactor Ducts | 6 to 10 | Dark plating, vents, toxic green lamps |
| <img class="px" src="../../img/blocks/packed_ice.png" alt=""> Cryo Vaults | 11 to 15 | Pale panels, frost, cold blue light |
| <img class="px" src="../../img/blocks/cracked_polished_blackstone_bricks.png" alt=""> Hull Breach | 16 to 20 | Cracked black brick, pearl lamps |
| <img class="px" src="../../img/blocks/basalt_side.png" alt=""> Core Foundry | 21 to 25 | Scorched basalt, furnace light |

## Inside a mine

Every mine is a closed room. It has a pit in the middle, a walkway around the edge and a landing pad where you
arrive. You can only break blocks in the pit.

- Every player at that grade **shares** the mine. PvP is off, and you take no fall damage.
- When 80% of the pit is mined, a **one-minute countdown** starts for everyone inside. When it ends, the game moves
  players out of the pit and refills it.
- Each pit wall has three ladders.
- Near the mine, a boss bar shows its name and how much ore is left.
- The door in the north wall leads to the mine's daily [maintenance run](parkour.md).

## What a rank-up costs

Grade g to g+1 costs **4,000 × 1.45^(g−1)** Credits, times **1 + 0.5 × prestige**.

Your second run costs 1.5 times as much per grade, and your third costs 2 times as much. At Prestige 5 it's 3.5 times.
The 24 rank-ups on a first run cost about **66 million Credits** in total.

Each mine's ore sells for about 21% more per block than the mine before it. Each rank-up costs 45% more than the one
before it. Because cost grows faster than income, each grade takes a little longer than the last.

## Every mine

Costs are for Prestige 0. **Avg** is the average sell price of one block, before your sell bonus.

| Grade | Mine | Deck | Next grade | What's in it | Avg |
|---|---|---|---|---|---|
| 1 | Slag Heap | Scrapyard | 4K | Slag 52%, Carbon Slag 33%, Slag Rubble 15% | 2.0 |
| 2 | Rust Pit | Scrapyard | 5.8K | Slag 48%, Carbon Slag 25%, Copper Scrap 14%, Slag Rubble 13% | 2.4 |
| 3 | Wreck Yard | Scrapyard | 8.41K | Slag 41%, Copper Scrap 23%, Carbon Slag 22%, Ash Rock 15% | 2.9 |
| 4 | Hull Graveyard | Scrapyard | 12.19K | Ash Rock 44%, Copper Scrap 21%, Slag 19%, Steel Scrap 12%, Carbon Slag 5% | 3.5 |
| 5 | Smelter Floor | Scrapyard | 17.68K | Ash Rock 62%, Copper Scrap 18%, Steel Scrap 16%, Copper Scrap Bale 4% | 4.3 |
| 6 | Intake Vent | Reactor Ducts | 25.64K | Hull Plating 50%, Plated Steel Scrap 25%, Vent Ash 15%, Plated Copper Scrap 10% | 5.2 |
| 7 | Coolant Line | Reactor Ducts | 37.18K | Hull Plating 44%, Plated Steel Scrap 22%, Conduit Ore 17%, Vent Ash 16% | 6.3 |
| 8 | Turbine Shaft | Reactor Ducts | 53.91K | Hull Plating 54%, Plated Conduit 19%, Vent Ash 15%, Steel Scrap Bale 12% | 7.6 |
| 9 | Core Bypass | Reactor Ducts | 78.16K | Vent Ash 64%, Plated Conduit 19%, Plated Brass 10%, Steel Scrap Bale 7% | 9.2 |
| 10 | Meltdown Chamber | Reactor Ducts | 113.34K | Vent Ash 61%, Plated Conduit 18%, Plated Brass 16%, Brass Bale 5% | 11.1 |
| 11 | Frost Locker | Cryo Vaults | 164.34K | Cryo Panel 49%, Rime Stone 21%, Plated Brass 17%, Cobalt Crystal 13% | 13.5 |
| 12 | Stasis Bay | Cryo Vaults | 238.29K | Cryo Panel 45%, Cobalt Crystal 27%, Rime Stone 16%, Brass Bale 12% | 16.3 |
| 13 | Rime Archive | Cryo Vaults | 345.52K | Deep Cryo Panel 34%, Plated Cobalt 27%, Void Crystal 22%, Rime Stone 18% | 19.7 |
| 14 | Cold Storage | Cryo Vaults | 501.01K | Deep Cryo Panel 59%, Void Crystal 21%, Cobalt Cell 11%, Cryo Crystal 9% | 23.8 |
| 15 | Cryo Core | Cryo Vaults | 726.46K | Deep Cryo Panel 54%, Void Crystal 21%, Cryo Crystal 16%, Plated Cryo Crystal 9% | 28.8 |
| 16 | Breach Edge | Hull Breach | 1.05M | Breach Rock 39%, Frost Quartz 29%, Cryo Crystal 19%, Scorched Basalt 13% | 34.9 |
| 17 | Vacuum Gap | Hull Breach | 1.53M | Gilded Breach Rock 37%, Frost Quartz 30%, Breach Rock 23%, Scorched Basalt 10% | 42.2 |
| 18 | Debris Field | Hull Breach | 2.21M | Scorched Basalt 49%, Gilded Breach Rock 26%, Verdant Crystal 14%, Void Glass 11% | 51.1 |
| 19 | Torn Plating | Hull Breach | 3.21M | Scorched Basalt 51%, Void Glass 18%, Verdant Crystal 14%, Plated Verdant 10%, Quartz Hull 8% | 61.9 |
| 20 | Void Lip | Hull Breach | 4.66M | Breach Rock 50%, Plated Verdant 17%, Void Glass 16%, Weeping Void Glass 11%, Verdant Core 6% | 74.8 |
| 21 | Slag Furnace | Core Foundry | 6.75M | Foundry Slag 53%, Brass Vein 26%, Weeping Void Glass 15%, Verdant Core 6% | 90.6 |
| 22 | Crucible | Core Foundry | 9.79M | Foundry Slag 43%, Brass Vein 24%, Weeping Void Glass 22%, Neutronium 11% | 109.6 |
| 23 | Pour Line | Core Foundry | 14.2M | Foundry Slag 56%, Weeping Void Glass 21%, Neutronium 14%, Cryo Core 8% | 132.6 |
| 24 | Forge Heart | Core Foundry | 20.58M | Foundry Slag 54%, Neutronium 23%, Cryo Core 12%, Verdant Core 11% | 160.2 |
| 25 | Core Foundry | Core Foundry | Prestige | Foundry Slag 55%, Neutronium 26%, Cryo Core 13%, Dense Neutronium 7% | 194.2 |

## What else your grade controls

- your [sell bonus](selling.md): +2% per grade
- which [fishing pool](fishing.md) you can use
- which [workshop machines](workshop.md) you can buy
- where you are in the [story](quests.md)
- whether you can deposit into a [gang bank](gangs.md). From grade 21 you can't.
- whether you can [prestige](prestige.md), at grade 25. Prestige opens the six [Black Sites](perks.md#black-sites),
  which are harder mines with more valuable ore.

Every block you mine also earns Mining XP and counts toward an ore collection. Mining can also start mine events such
as Ore Surge and Gas Leak. [Mining level and events](mining-skill.md) covers these.
