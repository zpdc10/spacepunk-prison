---
title: The Undercroft
art: items/stim/overdrive.png
kicker: Fighting
lede: The sewers under the station, and the only place on the server with PvP. You mine hot ore, cook stims, and try to get out alive.
---

None of the core loop needs it. It's here for people who want the risk: hot ore and stims sell for far more than
anything legal, and gangs fight over the labs.

## Commands

| Command | Does |
| --- | --- |
| `/undercroft` (`/uc`) | Go down to the Guard Checkpoint |
| `/undercroft leave` | Leave (only from the checkpoint) |
| `/fence` | Sell contraband (only outside the Undercroft) |
| `/gunsmith` (`/guns`) | Buy guns and ammo |

On the station, the gate terminal is at the **Guard Checkpoint** off the Shuttle Bay (warp `undercroft`).

## The rings

You arrive at the **Guard Checkpoint**, which is safe. Walk east through the scanner arch and you're in. Each ring is
richer and nastier than the last, and the deeper two need prestige.

| Ring | Needs | Hot ore | Drug lab |
| --- | --- | --- | --- |
| 1. Outer Bilge | Grade 1 | Hot Scrap (30 at grade 1) | Bilge Still: Rust, Overdrive |
| 2. Smuggler's Run | Prestige 1 | Hot Crystal (70) | Rustworks: Rust, Overdrive, Coldsleep |
| 3. The Sump | Prestige 3 | Hot Core Slag (160) | Sump Kitchen: Overdrive, Coldsleep, Static |

## Getting around

It's a maze of old sewer tunnels: blind corners, long sightlines down the main drains, lots of places to get jumped.

- **The main sewer** is the wide vaulted tunnel with sludge down the middle and a copper curb either side. It always
  runs from one ring's blast door to the next, so if you're lost, find it and follow it.
- **Side tunnels** branch off. Some loop round for a flank, some end in a chamber.
- **Maintenance ducts** are low copper crawlways. Quick way around a fight, terrible place to meet a shotgun.
- **Hanging signs** at junctions point back to the checkpoint, and along the main sewer they also point deeper.
- **Blast doors** (yellow and black frames) are the only way between rings. The sign says which ring is ahead and
  what prestige it needs.
- Sludge is shallow enough to wade but slows you down. In **the Sump** it sits on magma and **burns**.

### Chambers

| Chamber | What it's like |
| --- | --- |
| **Drug labs** | One per ring, a big chamber around the brewing stand, with tanks and benches for cover |
| **Cistern halls** | Tall halls where the drains meet in a pool. Ladders lead up to a catwalk around the walls |
| **Pump rooms** | Old pump engines and pipes |
| **Smuggler stashes** | Dead-end rooms full of barrels and crates |
| **Collapsed rooms** | Rubble mounds and dripping stalactites |
| **Sludge basins** | Flooded rooms crossed by grate walkways |
| **Junction rooms** | Small chambers where several tunnels meet |
| **The Core** | The deepest chamber in the Sump: a reactor on an island in a burning pool |

Hot ore veins are in the tunnel walls, mostly in chambers, ducts and dead ends. Supply drops can land on any tunnel
floor in their ring, so knowing the coordinates is only half of it: you still have to find the way there.

## Rules

!!! danger "You can die here, and you drop everything"
    Everything except your drill drops on death. You wake up back on the station. Only bring what you're willing to
    lose.

- **Grace:** leaving the checkpoint gives you **10 seconds** where you can't hurt or be hurt. New players (Prestige 0,
  grade 5 or lower) get **30**.
- **Combat tag:** hitting or getting hit tags you for **15 seconds**. While tagged, most commands don't work (messages,
  `/gunsmith` and `/undercroft` still do), the checkpoint won't let you in, and **logging out kills you**.
- **The only way out is the checkpoint:** its gate terminal, `/undercroft leave`, or a warp from there. Teleporting
  out of the rings is blocked.
- No mobs, and natural regeneration is on.

## Contraband

| Item | Where from | What for |
| --- | --- | --- |
| Hot ore | Glowing veins in each ring; they regrow a minute after you mine them | Sell at the fence for far more than normal ore |
| Stim ingredients: Toxic Sludge, Rust Flakes, Cryo Gel, Volt Salt | A chance from hot ore veins (rarer kinds deeper), supply drops | Cooking stims |
| Stims | Cooked at drug labs | A strong timed boost, or sell at the fence (150 to 260 at grade 1) |
| Bounty tags | Dropped by players you kill (not again for the same player within 30 minutes) | Credits at the fence, plus gang points |
| Smuggled Tech Crate | Supply drops | Open outside the Undercroft for gun parts, rare guns, Tokens and drill modules |

Fence prices and bribes go up ×1.21 per grade. Fence money counts as income.

## Stims and drug labs

Right-click a lab's brewing stand, pick a **batch size** on the bottom row (1×, 2×, 4×, 8× or Max), then click a recipe
you have the ingredients for. Shift-click cooks as many batches as you can afford. Your batch size is remembered.

| Lab | Most batches per cook |
| --- | --- |
| Bilge Still (Outer Bilge) | 4 |
| Rustworks (Smuggler's Run) | 6 |
| Sump Kitchen (The Sump) | 8 |

The first batch takes the full cook time and **each extra batch adds half**, so eight batches of Rust take 90 seconds
instead of 160. You still need ingredients for every batch. Deeper labs make one extra dose per batch for each ring
down.

**You don't have to stand there.** Start a cook and go do something else. A sign over the lab tells everyone what's
cooking, how long is left, how many doses are ready and whose cook it is, and the whole zone gets told when a cook
starts. You can pick up finished doses while the rest is still going. One cook per player, and a lab can't start a
new one until its still is empty. Cooks survive server restarts.

**Anything sitting in a still can be stolen.** Anyone outside your gang can crack it by staying within 4 blocks for
8 seconds without taking damage. You get warned the moment they start (so does the whole zone), so get back there and
hit them, or collect first. If they finish, they take every waiting dose. A finished cook left for 10 minutes can be
taken by anyone, instantly.

| Stim | Recipe | Doses | Cook time | High | Comedown |
| --- | --- | --- | --- | --- | --- |
| Rust | 2 Rust Flakes + 1 Sludge | 3 | 20 s | Sell price ×1.3 for 4 min | Sell ×0.85 and Hunger for 2 min |
| Overdrive | 2 Volt Salt + 1 Sludge | 3 | 25 s | +60% mining speed and Speed for 4 min | Mining Fatigue and Slowness for 2 min |
| Coldsleep | 2 Cryo Gel + 1 Rust Flakes | 2 | 30 s | Resistance and Regeneration for 90 s | Weakness and Slowness for 60 s |
| Static | 1 Volt Salt + 1 Cryo Gel + 1 Sludge | 2 | 35 s | Gun damage ×1.2 and Strength for 90 s | Weakness and Glowing for 60 s |

One stim at a time. Taking another during a comedown stacks the comedowns, which is as bad as it sounds.

If a [gang](gangs.md) holds the lab, it takes 25% of every dose pulled out of a still there, collected or stolen,
unless it's your gang.

## Smuggling it out

The fence only buys **outside**, so everything has to get past the checkpoint scanner. Each contraband stack it can
see has a **40% chance** of being taken.

Two ways to beat it: a **Smuggler's Lining** hides **3 stacks** (25,000 Credits at grade 1 from the fence, or from
supply drops), or **bribe the guard** for 3,000 plus 30% of what you're carrying. Pack fewer, bigger stacks.

## Supply drops

Every **12 minutes**, if anyone's in the zone, the whole server gets coordinates for a drop. It lands 30 seconds later
as a chest and vanishes after 4 minutes. Expect company. Deeper rings get fewer drops with more in them: gun parts,
ammo, stim ingredients, a Smuggler's Lining, Smuggled Tech Crates, sometimes a Scrap SMG or Breach Shotgun.

**Smuggled Tech Crates** open outside for two rolls from: 4 to 10 gun parts, a Bolt Rifle, a Plasma Lance, 2,000 to
8,000 Tokens, or a Plasma Cutter, Coolant Loop or Overcharger module.

## Scrap parts

Downing a player has a 25% chance of a [scrap part](rare-drops.md#scrap-parts), and a smuggling run that gets
something out has 60%. Military Relays, which the Overcharger and Singularity Core need, only come from here.

## Bounties

Every kill adds 250 Credits (at the killer's grade) to the killer's own bounty. The tag you drop is worth 400 at your
grade plus your bounty, and 1 gang point, at the fence. The more you kill, the more you're worth.

## Skills

Collecting your own cooks trains **Chemistry**, and getting contraband out trains **Smuggling**. Their perks make
cooks faster and bigger, scans less likely and the fence more generous. See [Skills](skills.md).

## Weapons

[Guns](guns.md) for range, [melee weapons](melee.md) from the `/armory` up close. Both drop when you die.
