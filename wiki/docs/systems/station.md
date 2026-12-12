---
title: The hub
art: items/ui/info.png
kicker: Station life
lede: "From spawn, head north for the Mine Lifts, east to sell, west to find a crew or south to catch a shuttle."
---

<figure markdown>
![Cutaway of the station hub](../img/station-hub-cutaway.png)
<figcaption>A cutaway of the hub, rendered from its layout file. In game the blocks have more wear and dirt.</figcaption>
</figure>

## Layout

The **concourse** is a domed room around the reactor core. Four short corridors lead from it to the wings.

At the end of each corridor, look for a lodestone console with a button. Right-click either part to use the terminal.

### Mine Lifts { #mine-lifts }

**North.** Take the lift to your best [mine](mines.md) or pick one of the five decks. The mine directory and the [parkour board](parkour.md) are here too.

### Exchange { #exchange }

**East.** This is where you [sell ore](selling.md), upgrade your cargo hold and [drill](drill.md), and buy your next grade. Look for Auction Claims next to the [Black Market](black-market.md). You’ll also find Salvage, the Cosmetics Boutique and the Longest Sentences board in this wing.

### Crew Deck { #crew-deck }

**West.** Pick up [contracts](quests.md), find your [gang](gangs.md) or talk to the story characters in the lounge. The Records Office tracks achievements. The Drone Bay, Wardrobe and Top Crews board are here too.

### Shuttle Bay { #shuttle-bay }

**South.** Take the airlocks to the [fishing pools](fishing.md) or [your workshop](workshop.md). Check the Rustbucket stall for the traveling merchant. The Guard Checkpoint off this wing leads to the [Undercroft](undercroft.md).

## Leaderboards

Four holo-projectors on the concourse, one on the Crew Deck and one in the middle of the Exchange show top-10
boards. They update every 30 seconds.
Right-click the console under a projector, or type `/top`, to see every board and your place on it.

| Board | What counts | Resets |
| --- | --- | --- |
| **Top Earners** | Credits the server pays you, such as ore sales, quests, contracts and parkour. Trades and auctions don't count | Every Monday, 00:00 UTC |
| **Deepest Diggers** | Blocks you mine, including blocks from enchant procs | Every Monday |
| **Top Anglers** | Fish you've caught | Never |
| **Most Decorated** | Prestige, then grade | Never |
| **Top Crews** | Your gang's weekly contract points | Every Monday |
| **Longest Sentences** | Hours you have spent online on the server, counted from your first join. The board also shows the total hours of every player combined | Never |

The weekly boards also show last week's top three until the next reset.

## The traveling merchant

**The Rustbucket** is Juno Vex's stall on the west side of the Shuttle Bay. Juno docks for **3 hours** and then leaves
for **1 hour**. Each visit has **6 new offers**. Every player sees the same offers. Chat announces when the ship
docks, and the sign over the stall shows how long it stays.

- Right-click Juno or the counter console to shop. `/merchant` tells you if the ship is docked.
- Each offer has a limit **per player per visit**, usually 1 or 2.
- One offer each visit is the **Deal of the Visit**. It costs 30% less, and its icon glows.
- Credit prices are a percentage of **your next rank-up cost**, so the price grows with your grade. Other offers
  cost Tokens, and a few cost Shards.

Each visit picks 6 offers from this list:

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

Crates, bait and parts appear on most visits. The Vault Core, the Quantum Core, the Twin Hook and the Shard appear
less often.

## Commands

| Command | What it does |
| --- | --- |
| `/hub` (`/spawn`, `/station`) | Back to the concourse |
| `/warps` (`/shuttle`) | Open the Shuttle Board |
| `/warp <id>` | Travel to a warp by id |
| `/top` (`/lb`, `/leaderboard`) | All the leaderboards and your rank |
| `/merchant` | Whether the traveling merchant is docked, and for how long |

## Warps

Each zone adds its own warps to the Shuttle Board.

| Warp | Where it goes |
| --- | --- |
| `fishing` | The Bilge Hub in the station waters |
| `fishing-<pool>` | A fishing pool, for example `fishing-cryo` |
| `workshop` | Your own hull bay. The game builds it the first time you go |
| `undercroft` | The Undercroft's Guard Checkpoint |
| `parkour-<mine>` | A mine's maintenance run, for example `parkour-scrapyard-1` |

The Shuttle Board lists **planetside** and **danger** destinations. `/warps` also lists parkour and station warps.
Your workshop is private. Go there with its terminal or with `/warp workshop`.

## Who's who

The story characters stand on the Crew Deck. They are Foreman Rusk, Tech Vell, Archivist Nhem, Kade and the Warden.
Right-click one to open your quest log.
