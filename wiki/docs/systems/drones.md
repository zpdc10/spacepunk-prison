---
title: Drones
art: items/drone/prospector.png
kicker: Station life
lede: A drone follows you and gives one bonus. It levels up from almost everything you do. Only one drone works at a time.
---

You can own every drone, but only your deployed drone gives its bonus. Open the **Drone Bay** with `/drone` or at its
terminal on the Crew Deck.

## The drones

| Drone | Bonus | At level 1 | At level 100 | Cost | Needs |
| --- | --- | --- | --- | --- | --- |
| **Prospector** | Ore sells for more | +0.2% | +20% | Free | Grade 2 |
| **Trawler** | Chance per fish caught to find 1-3 Scales | 0.4% | 40% | 600 Tokens | Grade 3 |
| **Siphon** | Extra Tokens on every Token find (mining, fishing, workshop) | +0.4% | +40% | 800 Tokens | Grade 4 |
| **Scavenger** | Extra scrap part roll on every block you mine by hand | 0.6% of the normal chance | 60% | 1,500 Tokens | Grade 6 |
| **Borer** | Lasers a block out of the mine wall near you | every 9.9 s | every 3 s | 4,000 Tokens + 10 Shards | Grade 10 |

After your first prestige, grade requirements no longer apply. Each bonus grows by the same amount every level.

The Prospector is free at grade 2, so deploy it when you reach grade 2. If you want Tokens more than Credits, switch to
the Siphon when you can afford it.

## Levelling

Only the deployed drone earns XP:

| Activity | XP |
| --- | --- |
| Each block broken in a mine | 0.2 |
| Each fish caught | 20 |
| Each workshop item produced | 0.5 |
| Contract completed | 150 |
| Parkour course finished | 100 |
| Rare drop found | 30 |
| Scrap part found | 5 |
| Undercroft fight won | 60 |
| Contraband smuggled (per item) | 40 |
| Each minute played | 2 |

Each drone gets 1.5 times the XP from one activity. The Prospector, Siphon and Borer get it from mining. The Trawler
gets it from fishing, and the Scavenger from scrap finds. Each level costs `150 × 1.06^(level − 1)` XP. Level 25 takes
about 10,000 XP in total, and level 100 takes about 1,000,000.

## Marks

A drone's **mark** sets its level cap. When the drone reaches the cap, right-click it in the Drone Bay to upgrade it:

| Mark | Level cap | Upgrade cost |
| --- | --- | --- |
| Mk I | 25 | (new drone) |
| Mk II | 50 | 25 Shards + 3,000 Tokens |
| Mk III | 75 | 60 Shards + 10,000 Tokens |
| Mk IV | 100 | 120 Shards + 30,000 Tokens |

Prestige doesn't reset marks or levels.

## Managing your drone

- The sidebar shows your deployed drone's level.
- To hide your drone, click the button in the Drone Bay or type `/drone hide`. A hidden drone still gives its bonus.
- `/drone recall` puts your drone away.
