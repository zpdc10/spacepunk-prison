---
title: Maintenance runs
art: items/raredrop/valve_wheel.png
kicker: Side work
lede: "Look for the door in the north wall of any mine. The first time you finish that course each day, you get a reward roll."
---

Each mine also has a harder **[expert run](#expert-runs)** above the normal one. Every course has a
**[weekly time trial](#weekly-time-trials)**, and **[data cores](#hidden-data-cores)** sit on side ledges along each
course.

## Commands

| Command | What it does |
| --- | --- |
| `/parkour` (`/pk`, `/runs`) | Menu: today's status, best times, weekly place, data cores. Click to go, right-click for the expert run, shift-click for the weekly board |
| `/parkour go <mine>` | Travel to a mine's run |
| `/parkour expert <mine>` | Travel to a mine's expert run (after you've finished its normal run once) |
| `/parkour top <mine> [expert]` | This week's time-trial board for a run (no mine = the run you're on) |
| `/parkour cp` | Back to your last checkpoint |
| `/parkour leave` | Quit the run |

Each run is also a warp named `parkour-<mine>`, for example `/warp parkour-cryo-11`. The Mine Lifts wing has a parkour
board.

## How a run works

Step on the **iron plate** to start. The action bar shows your time. **Gold plates** are checkpoints. If you fall, you
go back to the last checkpoint you touched, standing still, with no speed boost. The last gold plate is the finish. Two seconds after you finish, the game
sends you back to the mine.

The run in the first mine has **14 jumps**. Each grade adds one, so the run in the last mine has **38**. A checkpoint
comes every 5 to 7 jumps. The longest gap is 3 blocks, which a normal sprint jump clears.

You can run a course as many times as you want. Each course pays **one roll a day**, and the count resets at midnight
server time. The game saves your personal best and the course record on every finish.

## Difficulty by deck

| Deck | Course style | Gaps | Platforms |
| --- | --- | --- | --- |
| Scrapyard Gantries | Wide and forgiving, no diagonals | 1 to 2 | Mostly 2 to 3 block lines, some wide |
| Reactor Pipework | Some diagonals | 1 to 3 | Lines, singles, slabs |
| Cryo Catwalks | 15% diagonals | 2 to 3 | Singles, slabs, trapdoors |
| Hull Scaffolds | 25% diagonals | 2 to 3 | Mostly single blocks and trapdoors |
| Foundry Rigging | 30% diagonals, highest climbs | 2 to 3 | Half single blocks, trapdoors |

## Daily reward roll

The game picks one line from this table. Credits are a percentage of **your next rank-up cost**, so the reward grows
with your grade.

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~55%) | 4% rank-up + 4-8 Tokens | 4% + 6-12 | 4% + 8-16 | 4% + 10-20 | 4% + 12-24 |
| Tokens (30%) | 12-24 Tokens | 18-32 | 25-45 | 32-55 | 40-70 |
| Good (12%) | 12% rank-up + 8-12 Tokens | 12% + 10-16 | 12% + 14-22 | 12% + 18-28 | 12% + 22-34 |
| Rare: Token cache | 120-200 (2%) | 180-300 (2%) | 250-400 (3%) | 350-550 (3%) | 500-800 (3%) |
| Rare: Shards | | | | 3 Shards (1%) | 5 Shards (2%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

Every rewarded run also gives **2 [scrap parts](rare-drops.md#scrap-parts)** and has a 12% chance to give an
[Exo-Rig](exo-rig.md) module. Gyro Stabilizers only drop from parkour. Chat announces rare rolls to the server.

## Expert runs

The expert course starts **50 blocks above** the normal one. Finish a mine's normal run once to unlock its expert run.
Then use `/parkour expert <mine>`, or right-click the mine in `/parkour`.

Expert runs have 18 jumps in the first mine and 42 in the last. Checkpoints come every 8 to 10 jumps. The courses use
single blocks, slabs and trapdoors, with more climbs and more diagonal jumps. On Foundry Crown, every flat jump is a
3-block sprint gap.

An expert run has its own daily roll, which pays about twice as much and has better rare odds. It also has its own
record and weekly board.

| Deck | Expert course | Checkpoint every | Diagonals |
| --- | --- | --- | --- |
| Scrapyard | Scrapyard Overhead | 8 | 15% |
| Reactor Ducts | Reactor Stacks | 8 | 20% |
| Cryo Vaults | Cryo Spires | 9 | 30% |
| Hull Breach | Hull Exterior | 9 | 35% |
| Core Foundry | Foundry Crown | 10 | 40% |

The expert daily roll pays this:

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~50%) | 8% rank-up + 10-18 Tokens | 8% + 14-26 | 8% + 18-34 | 8% + 22-42 | 8% + 26-50 |
| Tokens (30%) | 28-50 Tokens | 40-70 | 55-95 | 70-115 | 85-145 |
| Good (13%) | 20% rank-up + 16-24 Tokens | 20% + 22-34 | 20% + 30-46 | 20% + 38-58 | 20% + 46-70 |
| Rare: Token cache (4%) | 250-400 | 360-600 | 500-800 | 700-1,100 | 1,000-1,600 |
| Rare: Shards | | | 2 Shards (1%) | 5 Shards (2%) | 8 Shards (3%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

## Weekly time trials

Every course, normal and expert, ranks each player's **best time this week**. Every finish counts, including finishes
after your daily roll. The game shows your place when you finish. You can also check it in `/parkour` and with
`/parkour top <mine>`.

A week starts Monday at 00:00 server time. When a new week starts, the game pays the top places on every board and
clears the boards. Winners who are offline get paid when they next join.

| Place | Prize (Scrapyard run) |
| --- | --- |
| 1st | 250 Tokens + 2 Shards |
| 2nd | 150 Tokens + 1 Shard |
| 3rd | 100 Tokens |
| 4th to 10th | 40 Tokens |

Each deck multiplies the Token prizes. The multiplier is ×1 on Scrapyard, ×1.6 on Reactor Ducts, ×2.4 on Cryo Vaults,
×3.4 on Hull Breach and ×4.5 on Core Foundry. Expert boards pay twice that. Shard prizes don't change. First place on
the Core Foundry expert board pays 2,250 Tokens and 2 Shards.

A board pays only if **3 or more players** set a time on it that week. If staff rebuild a course, its board resets for
that week.

## Hidden data cores

Each normal run has **3 data cores**, and each expert run has **2**. A data core is a small heavy core block on a side
ledge, one jump off the course. Jump to the ledge and walk into the core or click it. Each core counts once. Cores you
haven't collected give off **sparks** that you can see from about 14 blocks away.

A core pays **20 to 35 Tokens**, times the deck multiplier, and a scrap part roll. Expert cores pay 1.5 times as much.
Collecting every core on a run adds **75 Tokens**. There are 125 cores in total. Milestones count your total across
all runs:

| Cores | Reward |
| --- | --- |
| 5 | 150 Tokens |
| 15 | 400 Tokens + 1 Shard |
| 30 | 800 Tokens + 2 Shards |
| 50 | 1,500 Tokens + 3 Shards |
| 75 | 2,500 Tokens + 4 Shards |
| 100 | 4,000 Tokens + 5 Shards |
| 125 (all of them) | 6,000 Tokens + 8 Shards |

The `/parkour` menu shows how many cores you've collected on each run and in total.

## Why run them

A run takes about five minutes, and the rolls grow with your grade. For the time it takes, a daily run pays more than
most other activities. Finished runs count toward [contracts](quests.md) and [gang contracts](gangs.md). They also
train the Agility [skill](skills.md), whose perks raise the daily rolls.
