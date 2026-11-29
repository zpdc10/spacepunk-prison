# Companion drones

A drone is a little machine that hovers behind your shoulder. While it's **deployed** it earns XP from whatever you
do, levels up, and gives a bonus for its type. You can own every drone but only one is out at a time.

Open the **Drone Bay** with `/drone`, or use the Drone Bay terminal on the Crew Deck.

## The drones

| Drone | Bonus | At level 1 | At level 100 | Cost | Needs |
| --- | --- | --- | --- | --- | --- |
| **Prospector** | Ore sells for more | +0.2% | +20% | Free | Grade 2 |
| **Trawler** | Chance per fish caught to find 1-3 Scales | 0.4% | 40% | 600 Tokens | Grade 3 |
| **Siphon** | Extra Tokens on every Token find (mining, fishing, workshop) | +0.4% | +40% | 800 Tokens | Grade 4 |
| **Scavenger** | Extra scrap part roll on every block you mine by hand | 0.6% of the normal chance | 60% | 1,500 Tokens | Grade 6 |
| **Borer** | Lasers a block out of the mine wall near you | every 9.9 s | every 3 s | 4,000 Tokens + 10 Shards | Grade 10 |

Grade requirements don't apply once you've prestiged. Bonuses grow evenly with level.

## Levelling

The deployed drone earns XP from what you do:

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

Each drone has a **favoured** activity that gives 1.5x XP: mining for the Prospector, Siphon and Borer, fishing for the
Trawler, scrap finds for the Scavenger. The next level needs `150 x 1.06^(level - 1)` XP, so level 25 takes about
10,000 XP and level 100 about a million.

## Marks

A drone's **mark** sets its level cap. When it hits the cap, right-click it in the Drone Bay to upgrade:

| Mark | Level cap | Upgrade cost |
| --- | --- | --- |
| Mk I | 25 | (new drone) |
| Mk II | 50 | 25 Shards + 3,000 Tokens |
| Mk III | 75 | 60 Shards + 10,000 Tokens |
| Mk IV | 100 | 120 Shards + 30,000 Tokens |

Marks and levels are permanent: prestige doesn't touch them.

## Handy to know

- Your deployed drone's level shows on the sidebar.
- **Hide** your drone (button in the Drone Bay, or `/drone hide`) if you'd rather not see it. It keeps working.
- `/drone recall` puts it away.
