---
title: Drones
art: items/drone/prospector.png
kicker: Station life
lede: A little machine that floats behind you, levels up from whatever you do, and boosts one thing. One out at a time.
---

You can own every drone, but only the deployed one works. Open the **Drone Bay** with `/drone` or at its terminal on
the Crew Deck.

## The drones

| Drone | Bonus | At level 1 | At level 100 | Cost | Needs |
| --- | --- | --- | --- | --- | --- |
| **Prospector** | Ore sells for more | +0.2% | +20% | Free | Grade 2 |
| **Trawler** | Chance per fish caught to find 1-3 Scales | 0.4% | 40% | 600 Tokens | Grade 3 |
| **Siphon** | Extra Tokens on every Token find (mining, fishing, workshop) | +0.4% | +40% | 800 Tokens | Grade 4 |
| **Scavenger** | Extra scrap part roll on every block you mine by hand | 0.6% of the normal chance | 60% | 1,500 Tokens | Grade 6 |
| **Borer** | Lasers a block out of the mine wall near you | every 9.9 s | every 3 s | 4,000 Tokens + 10 Shards | Grade 10 |

Grade requirements stop applying once you've prestiged. Bonuses grow in a straight line with level.

The Prospector is free at grade 2, so deploy it right away. Swap to the Siphon once you can afford it and care more
about Tokens than Credits.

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

Each drone gets 1.5× XP from its favourite activity: mining for the Prospector, Siphon and Borer, fishing for the
Trawler, scrap finds for the Scavenger. The next level costs `150 × 1.06^(level − 1)` XP. Level 25 is about 10,000 XP
total, level 100 about a million.

## Marks

The **mark** is the level cap. At the cap, right-click the drone in the Drone Bay to upgrade it:

| Mark | Level cap | Upgrade cost |
| --- | --- | --- |
| Mk I | 25 | (new drone) |
| Mk II | 50 | 25 Shards + 3,000 Tokens |
| Mk III | 75 | 60 Shards + 10,000 Tokens |
| Mk IV | 100 | 120 Shards + 30,000 Tokens |

Prestige doesn't touch marks or levels.

## Good to know

- Your deployed drone's level shows on the sidebar.
- **Hide** your drone (button in the Drone Bay, or `/drone hide`) if you'd rather not see it. It keeps working.
- `/drone recall` puts it away.
