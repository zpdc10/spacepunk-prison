# Maintenance runs (daily parkour)

Every mine has a **maintenance run**: a parkour course of catwalks, pipes and gantries in the void just north of the
mine room, through a doorway in its north wall. Finish it for a **reward roll once a day per course**.

On top of that, every mine has:

- an **[expert run](#expert-runs)** floating high above the normal one, with its own better daily roll,
- a **[weekly time trial](#weekly-time-trials)** on every run, with Token and Shard prizes every Monday,
- **[hidden data cores](#hidden-data-cores)** tucked on side ledges, collectibles with milestone rewards.

## Commands

| Command | What it does |
| --- | --- |
| `/parkour` (`/pk`, `/runs`) | Menu: today's status, best times, weekly place, data cores. Click to go, right-click for the expert run, shift-click for the weekly board |
| `/parkour go <mine>` | Travel to a mine's run |
| `/parkour expert <mine>` | Travel to a mine's expert run (after you've finished its normal run once) |
| `/parkour top <mine> [expert]` | This week's time-trial board for a run (no mine = the run you're on) |
| `/parkour cp` | Back to your last checkpoint |
| `/parkour leave` | Quit the run |

Each run is also a warp, `parkour-<mine>` (for example `/warp parkour-cryo-11`). The Mine Lifts wing has a parkour
board.

## How a run works

1. Step on the **iron plate** to start. The clock runs on your action bar.
2. **Gold plates** are checkpoints. Falling puts you back on the last one.
3. The last gold plate is the finish. Two seconds later you're sent back to the mine.

- Runs grow from **14 jumps** in the first mine to **38** in the last (+1 per grade).
- Checkpoints come every 5 to 7 jumps.
- Every jump is possible on a vanilla client. A 3-block gap is a full sprint jump.
- You can run a course as often as you like for a better time, but it only pays **one roll a day** (resets at
  midnight server time). Personal bests and course records are kept.

## Difficulty by deck

| Deck | Course style | Gaps | Platforms |
| --- | --- | --- | --- |
| Scrapyard Gantries | Wide and forgiving, no diagonals | 1 to 2 | Mostly 2 to 3 block lines, some wide |
| Reactor Pipework | Some diagonals | 1 to 3 | Lines, singles, slabs |
| Cryo Catwalks | 15% diagonals | 2 to 3 | Singles, slabs, trapdoors |
| Hull Scaffolds | 25% diagonals | 2 to 3 | Mostly single blocks and trapdoors |
| Foundry Rigging | 30% diagonals, highest climbs | 2 to 3 | Half single blocks, trapdoors |

## Daily reward roll

One line is picked by weight. "Credits" are a share of **your next rank-up cost**, so the roll stays useful at any
grade, and they count as server income.

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~55%) | 4% rank-up + 4-8 Tokens | 4% + 6-12 | 4% + 8-16 | 4% + 10-20 | 4% + 12-24 |
| Tokens (30%) | 12-24 Tokens | 18-32 | 25-45 | 32-55 | 40-70 |
| Good (12%) | 12% rank-up + 8-12 Tokens | 12% + 10-16 | 12% + 14-22 | 12% + 18-28 | 12% + 22-34 |
| Rare: Token cache | 120-200 (2%) | 180-300 (2%) | 250-400 (3%) | 350-550 (3%) | 500-800 (3%) |
| Rare: Shards | | | | 3 Shards (1%) | 5 Shards (2%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

Every rewarded run also gives **2 [scrap parts](rare-drops.md#scrap-parts)**. The Gyro Stabilizer part only comes from
parkour.

Rare rolls are announced to the server.

## Expert runs

Each mine has a second, harder course whose start pad floats **50 blocks above** the normal one. It unlocks once
you've finished that mine's normal run. Get there with `/parkour expert <mine>` or right-click the mine in `/parkour`.

- **18 jumps** in the first mine up to **42** in the last, with checkpoints only every 8 to 10 jumps.
- Mostly single blocks, slabs and trapdoors, more climbs and more diagonals than the normal run.
  Foundry Crown (Core Foundry) uses full 3-block sprint gaps on every flat jump.
- It has its **own daily reward roll** (about twice the normal one, with better rare odds), its own course record
  and its own weekly board.

| Deck | Expert course | Checkpoint every | Diagonals |
| --- | --- | --- | --- |
| Scrapyard | Scrapyard Overhead | 8 | 15% |
| Reactor Ducts | Reactor Stacks | 8 | 20% |
| Cryo Vaults | Cryo Spires | 9 | 30% |
| Hull Breach | Hull Exterior | 9 | 35% |
| Core Foundry | Foundry Crown | 10 | 40% |

Expert daily roll (one line picked by weight):

| Roll | Scrapyard | Reactor Ducts | Cryo Vaults | Hull Breach | Core Foundry |
| --- | --- | --- | --- | --- | --- |
| Common (~50%) | 8% rank-up + 10-18 Tokens | 8% + 14-26 | 8% + 18-34 | 8% + 22-42 | 8% + 26-50 |
| Tokens (30%) | 28-50 Tokens | 40-70 | 55-95 | 70-115 | 85-145 |
| Good (13%) | 20% rank-up + 16-24 Tokens | 20% + 22-34 | 20% + 30-46 | 20% + 38-58 | 20% + 46-70 |
| Rare: Token cache (4%) | 250-400 | 360-600 | 500-800 | 700-1,100 | 1,000-1,600 |
| Rare: Shards | | | 2 Shards (1%) | 5 Shards (2%) | 8 Shards (3%) |
| Rare: module (1%) | Coolant Loop | Magnet Coil | Scavenger Rig | Plasma Cutter | Token Condenser |

## Weekly time trials

Every run, normal and expert, keeps a board of each player's **best time this week**. Any finish counts, not just
your rewarded one, so you can keep shaving time all week. Your place shows when you finish, in the `/parkour` menu
and on `/parkour top <mine>`.

The week runs **Monday 00:00 to Sunday** (server time). When it turns, the top places on every board are paid and the
boards start fresh. If you're offline you get your prizes the next time you join.

| Place | Prize (Scrapyard run) |
| --- | --- |
| 1st | 250 Tokens + 2 Shards |
| 2nd | 150 Tokens + 1 Shard |
| 3rd | 100 Tokens |
| 4th to 10th | 40 Tokens |

- Tokens are multiplied by the deck: **x1** Scrapyard, **x1.6** Reactor Ducts, **x2.4** Cryo Vaults, **x3.4** Hull
  Breach, **x4.5** Core Foundry. Expert boards pay **double** that. Shards are not multiplied.
  First place on a Core Foundry expert board is 2,250 Tokens + 2 Shards.
- A board only pays if at least **3 different players** set a time on it that week.
- Rebuilding a course (staff only) wipes its board for that week.

## Hidden data cores

Each normal run hides **3 data cores** and each expert run **2**: small heavy-core blocks on short side ledges one
jump off the main line. Make the detour jump and walk into the core (or click it) to recover it. Each core is yours
once, for good. Cores you haven't found give off faint **sparks** when you're within about 14 blocks.

- Each core pays **20-35 Tokens** x the deck multiplier above (x1.5 more on expert runs), plus a scrap part roll.
- Recovering every core on one run pays a **75 Token** bonus.
- Milestones count every core you've recovered across all runs (125 with all 25 mines built):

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

## How it ties into progression

Five minutes a day per mine for Credits, Tokens and a shot at modules and Shards, twice if you can handle the expert
run. The weekly boards reward getting genuinely fast, and the data cores reward exploring each course once.
Finishing runs also counts toward [contracts](quests.md) and [gang contracts](gangs.md). Every reward roll also has a 12% chance at an
[Exo-Rig](exo-rig.md) module.
- **Agility skill:** every finish trains Agility (the daily reward run most), and so do data cores. Its perks make daily rewards bigger, can roll them twice, speed you up after a fall and on the hub, and help you find data cores. See [Skills](skills.md).
