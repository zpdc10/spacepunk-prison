---
title: Maintenance runs
art: items/raredrop/valve_wheel.png
kicker: Side work
lede: Every mine has a parkour course through the door in its north wall. Finish it once a day for a free reward roll.
---

Each mine also has a harder **[expert run](#expert-runs)** above the normal one, a **[weekly time trial](#weekly-time-trials)**
on every course, and **[data cores](#hidden-data-cores)** hidden on side ledges.

## Commands

| Command | Does |
| --- | --- |
| `/parkour` (`/pk`, `/runs`) | Menu: today's status, best times, weekly place, data cores. Click to go, right-click for the expert run, shift-click for the weekly board |
| `/parkour go <mine>` | Travel to a mine's run |
| `/parkour expert <mine>` | Travel to a mine's expert run (after you've finished its normal run once) |
| `/parkour top <mine> [expert]` | This week's time-trial board for a run (no mine = the run you're on) |
| `/parkour cp` | Back to your last checkpoint |
| `/parkour leave` | Quit the run |

Each run is also a warp, `parkour-<mine>` (like `/warp parkour-cryo-11`), and the Mine Lifts wing has a parkour board.

## Running one

Step on the **iron plate** to start; the clock runs on your action bar. **Gold plates** are checkpoints, and falling
puts you back on the last one you touched. The final gold plate is the finish, and two seconds later you're back in
the mine.

Runs go from **14 jumps** in the first mine to **38** in the last, one more per grade, with a checkpoint every 5 to 7
jumps. Nothing needs mods or tricks: the longest gap is 3 blocks, which is a normal sprint jump.

Run it as often as you like, but it only pays **one roll a day** per course (resets at midnight, server time). Your
personal best and the course record are saved either way.

## Difficulty by deck

| Deck | Course style | Gaps | Platforms |
| --- | --- | --- | --- |
| Scrapyard Gantries | Wide and forgiving, no diagonals | 1 to 2 | Mostly 2 to 3 block lines, some wide |
| Reactor Pipework | Some diagonals | 1 to 3 | Lines, singles, slabs |
| Cryo Catwalks | 15% diagonals | 2 to 3 | Singles, slabs, trapdoors |
| Hull Scaffolds | 25% diagonals | 2 to 3 | Mostly single blocks and trapdoors |
| Foundry Rigging | 30% diagonals, highest climbs | 2 to 3 | Half single blocks, trapdoors |

## Daily reward roll

One line gets picked. Credits are a share of **your next rank-up cost**, so a run is worth the same effort at any
grade.

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~55%) | 4% rank-up + 4-8 Tokens | 4% + 6-12 | 4% + 8-16 | 4% + 10-20 | 4% + 12-24 |
| Tokens (30%) | 12-24 Tokens | 18-32 | 25-45 | 32-55 | 40-70 |
| Good (12%) | 12% rank-up + 8-12 Tokens | 12% + 10-16 | 12% + 14-22 | 12% + 18-28 | 12% + 22-34 |
| Rare: Token cache | 120-200 (2%) | 180-300 (2%) | 250-400 (3%) | 350-550 (3%) | 500-800 (3%) |
| Rare: Shards | | | | 3 Shards (1%) | 5 Shards (2%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

Every rewarded run also gives **2 [scrap parts](rare-drops.md#scrap-parts)** and has a 12% chance of an
[Exo-Rig](exo-rig.md) module. Gyro Stabilizers only come from parkour. Rare rolls get announced.

## Expert runs

A second course starts **50 blocks above** the normal one. Finish a mine's normal run once to unlock its expert run,
then use `/parkour expert <mine>` or right-click the mine in `/parkour`.

Expert runs are 18 jumps in the first mine up to 42 in the last, with checkpoints only every 8 to 10. Expect single
blocks, slabs, trapdoors, more climbing and more diagonals. Foundry Crown makes every flat jump a full 3-block sprint
gap.

The payoff is a **separate daily roll** worth about double, with better rare odds, plus its own record and weekly board.

| Deck | Expert course | Checkpoint every | Diagonals |
| --- | --- | --- | --- |
| Scrapyard | Scrapyard Overhead | 8 | 15% |
| Reactor Ducts | Reactor Stacks | 8 | 20% |
| Cryo Vaults | Cryo Spires | 9 | 30% |
| Hull Breach | Hull Exterior | 9 | 35% |
| Core Foundry | Foundry Crown | 10 | 40% |

Expert daily roll:

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~50%) | 8% rank-up + 10-18 Tokens | 8% + 14-26 | 8% + 18-34 | 8% + 22-42 | 8% + 26-50 |
| Tokens (30%) | 28-50 Tokens | 40-70 | 55-95 | 70-115 | 85-145 |
| Good (13%) | 20% rank-up + 16-24 Tokens | 20% + 22-34 | 20% + 30-46 | 20% + 38-58 | 20% + 46-70 |
| Rare: Token cache (4%) | 250-400 | 360-600 | 500-800 | 700-1,100 | 1,000-1,600 |
| Rare: Shards | | | 2 Shards (1%) | 5 Shards (2%) | 8 Shards (3%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

## Weekly time trials

Every course, normal and expert, ranks everyone's **best time this week**. Any finish counts, not only your rewarded
one, so keep shaving seconds all week. You see your place when you finish, in `/parkour`, and on `/parkour top <mine>`.

Weeks run Monday 00:00 to Sunday, server time. At the turn, the top places on every board get paid and the boards
clear. Offline winners get paid when they next join.

| Place | Prize (Scrapyard run) |
| --- | --- |
| 1st | 250 Tokens + 2 Shards |
| 2nd | 150 Tokens + 1 Shard |
| 3rd | 100 Tokens |
| 4th to 10th | 40 Tokens |

Tokens get a deck multiplier: ×1 Scrapyard, ×1.6 Reactor Ducts, ×2.4 Cryo Vaults, ×3.4 Hull Breach, ×4.5 Core
Foundry, and expert boards double that. Shards don't scale. So first place on the Core Foundry expert board is
2,250 Tokens and 2 Shards.

A board only pays out if at least **3 different players** set a time that week. If staff rebuild a course, its board
resets for the week.

## Hidden data cores

Normal runs hide **3 data cores** and expert runs **2**. They're small heavy-core blocks on side ledges, one jump off
the main line. Jump over and walk into one (or click it) to grab it. Each core only counts once. Ones you haven't
found give off faint **sparks** within about 14 blocks, so look around when you see them.

A core pays **20 to 35 Tokens** times the deck multiplier (×1.5 more on expert runs) and a scrap part roll. Clearing
every core on a run adds a **75 Token** bonus. Milestones count your total across all runs, 125 in all:

| Cores | Reward |
| --- | --- |
| 5 | 150 Tokens |
| 15 | 400 Tokens + 1 Shard |
| 30 | 800 Tokens + 2 Shards |
| 50 | 1,500 Tokens + 3 Shards |
| 75 | 2,500 Tokens + 4 Shards |
| 100 | 4,000 Tokens + 5 Shards |
| 125 (all of them) | 6,000 Tokens + 8 Shards |

The `/parkour` menu shows how many cores you've found on each run and your total.

Five minutes per mine per day, and the rolls scale with your grade, so it's one of the best returns on your time
anywhere on the station. Finished runs also count toward [contracts](quests.md) and [gang contracts](gangs.md), and
they train the Agility [skill](skills.md), whose perks make the daily rolls bigger.
