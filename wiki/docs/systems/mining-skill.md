---
title: Mining level and events
art: items/ui/rank.png
kicker: Mining
lede: Every block you mine earns Mining XP and counts toward an ore collection. Mines with players in them start random events that pay everyone who helps.
---

`/mining` shows your level, perks and stats. `/mining collections` shows your ore collections. `/mining events` lists
what each event does and which mines have one running. In a mine, the sidebar shows your level and any running event.

## Mining level

Mining levels go from 1 to 50. Prestige **doesn't reset** them.

| You get | XP |
| --- | --- |
| A block broken by hand | 1 |
| A block broken by an enchant or module, such as Shaped Charge or Jackhammer | 0.2 |
| Deeper mines | ×1.04 per grade above 1, so grade 25 pays about 2.5× grade 1 |
| Mining during an Ore Surge | ×2 |
| Being part of any mine event | +100 when it ends |

Level L to L+1 costs `200 × 1.13^(L−1)` XP. This table shows about how long each level takes if you mine without stopping:

| Level | Total XP | Time |
| --- | --- | --- |
| 10 | 3,083 | 45 minutes |
| 20 | 14,150 | 3 hours |
| 30 | 51,717 | 10 hours |
| 40 | 179,238 | 35 hours |
| 50 | 612,123 | 100+ hours |

Each level raises the price of mined ore by **0.4%**, so level 50 gives +19.6%. Workshop goods get half of that
bonus. Mining is one of the ten [skills](skills.md), and it counts toward Station Rank.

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
| 50 | Foreman | Another +5% on mined ore, and chat announces it to the server |

## Ore collections

Every block type in the mines has a collection. A block counts when you break it by hand or with an enchant. Yield
doesn't add to the count.

| Tier | Blocks | Mining XP | Tokens |
| --- | --- | --- | --- |
| 1 | 250 | 150 | 5 |
| 2 | 2,500 | 750 | 15 |
| 3 | 10,000 | 3,000 | 40 |
| 4 | 50,000 | 12,000 | 100 |
| 5 | 200,000 | 40,000 | 250 |
| 6 | 1,000,000 | 120,000 | 600 |

Token rewards get the normal grade and prestige scaling. Each tier also permanently raises the price of **that ore** by 2%, so tier
6 gives +12%.

## Mine events

Every minute, each mine with players in it has a 15% chance to start an event. After an event ends, the mine waits
5 minutes before it can start another. A mine with players in it has about one event every 7 minutes. Events can't
damage you. The worst an event does is add drill heat.

When an event starts, everyone in the mine sees a title and a chat message. The sidebar counts down the time left.

### Ore Surge

About 1.2% of the pit turns into the mine's **richest ore**, up to 600 blocks. The new blocks glow. For **90 seconds**,
every block mined in that mine gives **+50% ore** and **double Mining XP**. The new ore stays until the next refill.

### Gas Leak

Three **ruptured valves** appear on the walkway. Each valve is a glowing green rod with a label. Until the valves are
sealed, every block you mine by hand adds 0.4% extra heat.

- **Right-click a valve** to turn it. Four turns seal it, and any player can turn it.
- Each player who helped seal a valve gets **3 to 6 Tokens**, scaled, and **150 Mining XP**.
- If all three valves are sealed within **2 minutes**, the mine gets **+25% ore for 60 seconds**.
- If nobody seals them, the gas clears after a while and nobody gets paid.

### Cave-In

Dust falls over the most mined-out part of the pit. **Five seconds later**, rubble fills a column with a radius of 5
blocks.

- Players under the rubble move up to the top and get Slowness for 3 seconds. They take no damage.
- A **buried supply crate** sits on the rubble for 90 seconds. Each player can right-click it once for 4 to 8 Tokens,
  scaled, 200 Mining XP and two scrap part rolls.

### Patrol Drone

A red security drone flies around the pit for up to **2.5 minutes**. Every 6 seconds it **jams** one player's drill,
which adds 15% heat.

- **Hit the drone** with left-click or right-click. It has 30 hull points, plus 15 for each player in the mine after
  the first.
- When the drone breaks, each player with **3 or more hits** gets 6 to 12 Tokens, scaled, 400 Mining XP and three scrap
  part rolls at triple chance. The player with the most hits gets double Tokens.
- If nobody breaks the drone, it leaves.
