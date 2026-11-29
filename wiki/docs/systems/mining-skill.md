---
title: Mining level and events
art: items/ui/rank.png
kicker: Mining
lede: Every block also earns Mining XP and fills an ore collection. Busy mines throw random events that pay anyone who joins in.
---

`/mining` opens your level, perks and stats. `/mining collections` shows ore collections and `/mining events` lists
what each event does and where one is running. In a mine room your sidebar shows your level and any live event.

## Mining level

Levels go from 1 to 50 and **never reset**, not even on prestige.

| You get | XP |
| --- | --- |
| A block broken by hand | 1 |
| A block broken by an enchant or module (Shaped Charge, Jackhammer...) | 0.2 |
| Deeper mines | ×1.04 per grade above 1, so grade 25 pays about 2.5× grade 1 |
| Mining during an Ore Surge | ×2 |
| Being part of any mine event | +100 when it ends |

Level L to L+1 costs `200 × 1.13^(L−1)` XP. For steady mining that's roughly:

| Level | Total XP | Time |
| --- | --- | --- |
| 10 | 3,083 | 45 minutes |
| 20 | 14,150 | 3 hours |
| 30 | 51,717 | 10 hours |
| 40 | 179,238 | 35 hours |
| 50 | 612,123 | 100+ hours |

Each level makes mined ore sell for **+0.4%** (+19.6% at 50), and half of that also applies to workshop goods. Mining
is one of the ten [skills](skills.md) and counts toward Station Rank.

### Perks

| Level | Perk | Does |
| --- | --- | --- |
| 5 | Prospector | 2% chance for double ore on a hand-mined block, +0.1% per level after 5 (6.5% at 50) |
| 10 | Respirator | Gas leaks don't heat your drill, and sealing a valve pays 50% more |
| 15 | Token Nose | 0.2% per hand-mined block to find 2 to 4 extra Tokens (scaled) |
| 20 | Seismic Sense | Cave-ins can't daze you, and buried crates pay 50% more |
| 25 | Drone Hunter | Your hits on patrol drones count double, and scrapped drones pay 50% more |
| 30 | Surge Rider | Ore Surges give you +100% ore instead of +50% |
| 35 | Vein Instinct | Prospector gives triple ore instead of double |
| 40 | Geologist | Ore collections fill 25% faster |
| 50 | Foreman | Another +5% on mined ore, and the station hears about it |

## Ore collections

Every block type in the mines has a collection. Blocks count when you break them, by hand or by enchant, before Yield.

| Tier | Blocks | Mining XP | Tokens |
| --- | --- | --- | --- |
| 1 | 250 | 150 | 5 |
| 2 | 2,500 | 750 | 15 |
| 3 | 10,000 | 3,000 | 40 |
| 4 | 50,000 | 12,000 | 100 |
| 5 | 200,000 | 40,000 | 250 |
| 6 | 1,000,000 | 120,000 | 600 |

Token rewards get the usual grade and prestige scaling. Each tier also makes **that ore** sell for +2% more, forever
(+12% at tier 6).

## Mine events

Every minute, a mine with players in it has a 15% chance to start an event. After one ends the mine stays quiet for
5 minutes, so a busy mine sees one about every 7 minutes. Nothing in an event can hurt you: the worst it does is heat
your drill and waste your time.

Everyone in the room gets a title and a chat message when one starts, and the sidebar counts it down.

### Ore Surge

Seams of the mine's **richest ore** light up across the pit, about 1.2% of it (up to 600 blocks). For **90 seconds**,
everything mined in that mine gives **+50% ore** and **double Mining XP**. The surged blocks stay until the next reset,
so there's no rush to dig them out first.

### Gas Leak

Three **ruptured valves** (green glowing rods with a label) appear on the walkway. Until they're sealed, every block you
mine by hand adds 0.4% extra heat.

- **Right-click a valve** to turn it. Four turns seals it, and anyone can chip in.
- Everyone who helped seal one gets **3 to 6 Tokens** (scaled) and **150 Mining XP**.
- Seal all three within **2 minutes** and the mine gets **+25% ore for 60 seconds**.
- Leave them and the gas clears on its own. Nobody gets paid.

### Cave-In

Dust starts falling over the most dug-out part of the pit. **Five seconds later**, rubble fills a radius-5 column with
fresh blocks.

- Anyone under it gets lifted to the top and slowed for 3 seconds. No damage.
- A **buried supply crate** sits on the rubble for 90 seconds. Everyone can right-click it once for 4 to 8 Tokens
  (scaled), 200 Mining XP and two scrap part rolls.

### Patrol Drone

A red security drone circles the pit for up to **2.5 minutes**. Every 6 seconds it **jams** someone's drill for +15% heat.

- **Hit it** with left or right click. It has 30 hull points, plus 15 for each extra player in the mine.
- When it goes down, everyone with **3 or more hits** gets 6 to 12 Tokens (scaled), 400 Mining XP and three scrap part
  rolls at triple chance. Whoever hit it most gets double Tokens.
- If nobody takes it down, it leaves.
