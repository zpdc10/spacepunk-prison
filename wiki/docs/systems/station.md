# Station hub and warps

The station is the hub of the server. You join and respawn on its concourse, and every other place (mines, fishing
pools, your workshop, the Undercroft) is reached from here by **terminals** and **shuttle warps**.

![Cutaway of the station hub](../img/station-hub-cutaway.png)

*Render made from the hub's layout code. In game the resource pack makes it grungier.*

## Layout

A domed **concourse** rings the reactor core in the middle. Four short corridors lead to four wings.

| Wing | Where | What's there |
| --- | --- | --- |
| **Mine Lifts** | North | A lift per deck (Scrapyard, Reactor Ducts, Cryo Vaults, Hull Breach, Core Foundry), a "best mine" lift, the mine directory and the parkour board |
| **Exchange** | East | Sell, Cargo, Drill, Rank Up, Grades, Black Market, Auction Claims and Salvage terminals, and the Cosmetics Boutique corner |
| **Crew Deck** | West | Quests, Contracts and Gang terminals, the Records Office (achievements), Drone Bay and Wardrobe, a bar and lounge, the story characters, and the Top Crews projector |
| **Shuttle Bay** | South | The Shuttle Board, the Fishing airlock, the Workshop airlock, and the Rustbucket (the traveling merchant's stall) |
| **Guard Checkpoint** | Off the Shuttle Bay | The Undercroft gate |

**Terminals** are lodestone consoles with a button. Right-click either to use it. Every terminal just runs the
matching command, so you can always type the command instead.

## Leaderboards

Four holo-projectors stand on the concourse and one more in the Crew Deck. Each shows a live top 10, updated every
30 seconds. Right-click the console under a projector, or type `/top`, to see every board and **your own rank**.

| Board | What counts | Resets |
| --- | --- | --- |
| **Top Earners** | Credits you earn from the station (selling ore, quests, contracts, parkour...). Trades and auctions don't count. | Every Monday, 00:00 UTC |
| **Deepest Diggers** | Blocks you mine, enchant procs included | Every Monday |
| **Top Anglers** | Fish you've caught | Never |
| **Most Decorated** | Prestige, then grade | Never |
| **Top Crews** | Your gang's weekly contract points | Every Monday |

Last week's top three stay on the weekly boards until the next reset.

## The traveling merchant

**The Rustbucket** is a trader's stall on the west side of the Shuttle Bay. Its owner, Juno Vex, docks for
**3 hours**, then leaves for **1 hour**, and brings **6 new offers** every visit. The whole server sees the same
stock, and the chat tells everyone when the ship docks. The sign over the stall says whether it's open and for how long.

- Right-click Juno or the counter console to shop. `/merchant` tells you if it's docked, from anywhere.
- Each offer has a limit **per player per visit** (usually 1 or 2).
- One offer per visit is the **Deal of the Visit**, 30% off (it glows).
- Prices in Credits scale with you: they're a share of your **next rank-up cost**, so they stay fair at every grade.
  Other offers cost Tokens or, rarely, Prestige Shards.

What can show up (6 of these each visit):

| Offer | Price | Limit |
| --- | --- | --- |
| Sealed Supply Crate | 4% of your next rank-up (min 1.5K Credits) | 2 |
| Armored Strongbox | 10% of your next rank-up (min 5K) | 1 |
| Warden's Vault Core (Grade 10+) | 30% of your next rank-up (min 20K) | 1 |
| Token Bundle (40 Tokens) | 12% of your next rank-up (min 4K) | 1 |
| Common Module Blueprint | 35 Tokens | 1 |
| Rare Module Blueprint (Grade 8+) | 110 Tokens | 1 |
| Working Servo Motors x2 | 6% of your next rank-up (min 2K) | 2 |
| Working Power Cells x2 | 6% of your next rank-up (min 2K) | 2 |
| Pristine Circuit Board | 60 Tokens | 1 |
| Working Quantum Core (Prestige 1+) | 3 Shards | 1 |
| Glow Worms bait x32 | 3% of your next rank-up (min 600) | 2 |
| Deep Hook lure | 50 Tokens | 1 |
| Twin Hook lure | 140 Tokens | 1 |
| Wiring Harness x8 | 5% of your next rank-up (min 1.5K) | 1 |
| Prestige Shard (Prestige 1+) | 400 Tokens | 1 |

Common offers (crates, bait, parts) come up most visits; the Vault Core, Quantum Core, Twin Hook and the Shard are rare.

## Commands

| Command | What it does |
| --- | --- |
| `/hub` (`/spawn`, `/station`) | Back to the concourse |
| `/warps` (`/shuttle`) | Open the Shuttle Board |
| `/warp <id>` | Travel to a warp by id |
| `/top` (`/lb`, `/leaderboard`) | All the leaderboards and your rank |
| `/merchant` | Is the traveling merchant docked, and for how long |

## Warps

Every zone registers its own destinations, and they show up on the boards automatically.

| Warp | Where it goes |
| --- | --- |
| `fishing` | The Bilge Hub in the station waters |
| `fishing-<pool>` | A fishing pool, e.g. `fishing-cryo` |
| `workshop` | Your own hull bay (built on the spot the first time) |
| `undercroft` | The Undercroft's Guard Checkpoint |
| `parkour-<mine>` | A mine's maintenance run, e.g. `parkour-scrapyard-1` |

The Shuttle Board lists **planetside** and **danger** destinations; `/warps` also lists parkour and station warps.
Private warps like your workshop are only reached through their terminal or `/warp`.

## How it ties into progression

The hub is where you sell, rank up, upgrade the drill, take quests, and reach every other system. The story
characters (Foreman Rusk, Tech Vell, Archivist Nhem, Kade and the Warden) stand on the Crew Deck; right-click one to
open your quest log.
