---
title: The Undercroft
art: items/stim/overdrive.png
kicker: Fighting
lede: The Undercroft is the sewer under the station, and the only PvP zone on the server. You mine hot ore, cook stims and carry them out past a scanner.
---

You don't need the Undercroft to progress. Hot ore and stims sell for much more than legal ore, and you can lose your
gear to other players. Gangs fight for control of the labs.

## Commands

| Command | Does |
| --- | --- |
| `/undercroft` (`/uc`) | Go down to the Guard Checkpoint |
| `/undercroft leave` | Leave. Only works at the checkpoint |
| `/fence` | Sell contraband. Only works outside the Undercroft |
| `/gunsmith` (`/guns`) | Buy guns and ammo |

On the station, the gate terminal is at the **Guard Checkpoint** next to the Shuttle Bay. The warp is `undercroft`.

## The rings

You arrive at the **Guard Checkpoint**. Nobody can fight there. Walk east through the scanner arch to enter the first
ring. Each ring pays more than the one before and is harder. The two deeper rings need prestige.

| Ring | Needs | Hot ore | Drug lab |
| --- | --- | --- | --- |
| 1. Outer Bilge | Grade 1 | Hot Scrap (30 at grade 1) | Bilge Still: Rust, Overdrive |
| 2. Smuggler's Run | Prestige 1 | Hot Crystal (70) | Rustworks: Rust, Overdrive, Coldsleep |
| 3. The Sump | Prestige 3 | Hot Core Slag (160) | Sump Kitchen: Overdrive, Coldsleep, Static |

## Getting around

The Undercroft is a maze of sewer tunnels with blind corners and long straight drains.

- **The main sewer** is a wide tunnel with an arched roof, sludge in the middle and a copper curb on each side. It
  always runs from one ring's blast door to the next. If you're lost, find the main sewer and follow it.
- **Side tunnels** branch off the main sewer. Some loop back to it, and some end in a chamber.
- **Maintenance ducts** are low copper crawlways. They are a short way around a fight, but there is no room to dodge
  in them.
- **Hanging signs** at junctions point back to the checkpoint. Signs along the main sewer also point to the next ring.
- **Blast doors** have yellow and black frames. They are the only way between rings. The sign on each door names the
  next ring and the prestige it needs.
- You can walk through sludge, but it slows you. In **the Sump**, the sludge sits on magma and **burns** you.

### Chambers

| Chamber | What it's like |
| --- | --- |
| **Drug labs** | One per ring. A large chamber around the brewing stand, with tanks and benches for cover |
| **Cistern halls** | Tall halls where the drains meet in a pool. Ladders lead up to a catwalk around the walls |
| **Pump rooms** | Old pump engines and pipes |
| **Smuggler stashes** | Dead-end rooms full of barrels and crates |
| **Collapsed rooms** | Rubble mounds and dripping stalactites |
| **Sludge basins** | Flooded rooms crossed by grate walkways |
| **Junction rooms** | Small chambers where several tunnels meet |
| **The Core** | The deepest chamber in the Sump. A reactor stands on an island in a burning pool |

Hot ore veins are in the tunnel walls, most of them in chambers, ducts and dead ends. A supply drop can land on any
tunnel floor in its ring. Chat gives the coordinates, and you still have to find a route through the tunnels.

## Rules

!!! danger "You can die here, and you drop everything"
    When you die, you drop everything except your drill. You respawn on the station. Bring only items you can afford
    to lose.

- **Grace.** When you leave the checkpoint, you get **10 seconds** where you can't hurt anyone and nobody can hurt
  you. Players at Prestige 0 and grade 5 or lower get **30 seconds**.
- **Combat tag.** When you hit a player or a player hits you, you're tagged for **15 seconds**. While you're tagged,
  most commands don't work, the checkpoint won't let you in, and **logging out kills you**. Messages, `/gunsmith` and
  `/undercroft` still work.
- **Ring locks.** A blast door won't open for you until you have the ring's prestige. Teleports into a locked ring
  are blocked too, and anyone found inside one is sent back to the checkpoint.
- **Exit.** You can only leave from the checkpoint, with its gate terminal, `/undercroft leave` or a warp. The game
  blocks teleports out of the rings.
- No mobs spawn, and natural regeneration is on.

## Contraband

| Item | Where from | What for |
| --- | --- | --- |
| Hot ore | Glowing veins in each ring. A vein grows back a minute after you mine it | Sell at the fence for much more than normal ore |
| Stim ingredients: Toxic Sludge, Rust Flakes, Cryo Gel, Volt Salt | Hot ore veins, at a chance. Rarer kinds drop in deeper rings. Also supply drops | Cooking stims |
| Stims | Cooked at drug labs | A strong timed boost. The fence pays 150 to 260 each at grade 1 |
| Bounty tags | Players you kill drop one. The same player can't drop another for you within 30 minutes | Credits at the fence, plus gang points |
| Smuggled Tech Crate | Supply drops | Open outside the Undercroft for gun parts, rare guns, Tokens and drill modules |

Fence prices and bribes rise 1.21 times per grade. Credits from the fence count as income.

## Stims and drug labs

Right-click a lab's brewing stand. Pick a **batch size** on the bottom row: 1×, 2×, 4×, 8× or Max. Then click a recipe
that you have the ingredients for. Shift-click a recipe to cook as many batches as you have ingredients for. The lab
remembers your batch size.

| Lab | Most batches per cook |
| --- | --- |
| Bilge Still (Outer Bilge) | 4 |
| Rustworks (Smuggler's Run) | 6 |
| Sump Kitchen (The Sump) | 8 |

The first batch takes the full cook time, and **each extra batch adds half of it**. Eight batches of Rust take
90 seconds instead of 160. Each batch still needs its own ingredients. Each ring deeper adds one dose to every batch.

**You can leave while a cook runs.** A sign over the lab shows what's cooking, the time left, the doses ready and the
player who started it. Chat tells everyone in the zone when a cook starts. You can collect finished doses while the
rest of the cook runs. Each player can run one cook at a time. A lab can't start a new cook until its still is empty.
Cooks continue after a server restart.

**Other players can steal from a still.** A player outside your gang can crack it by standing within 4 blocks for
8 seconds without taking damage. You get a warning when they start, and so does everyone in the zone. Go back and hit
them, or collect your doses first. If they finish, they take every dose in the still. After a cook has been finished
for 10 minutes, any player can take it at once.

| Stim | Recipe | Doses | Cook time | High | Comedown |
| --- | --- | --- | --- | --- | --- |
| Rust | 2 Rust Flakes + 1 Sludge | 3 | 20 s | Sell price ×1.3 for 4 min | Sell ×0.85 and Hunger for 2 min |
| Overdrive | 2 Volt Salt + 1 Sludge | 3 | 25 s | +60% mining speed and Speed for 4 min | Mining Fatigue and Slowness for 2 min |
| Coldsleep | 2 Cryo Gel + 1 Rust Flakes | 2 | 30 s | Resistance and Regeneration for 90 s | Weakness and Slowness for 60 s |
| Static | 1 Volt Salt + 1 Cryo Gel + 1 Sludge | 2 | 35 s | Gun damage ×1.2 and Strength for 90 s | Weakness and Glowing for 60 s |

You can have one stim active at a time. If you take another stim during a comedown, the two comedowns stack.

If a [gang](gangs.md) holds the lab, it takes 25% of every dose that leaves a still there, collected or stolen.
Members of that gang don't pay it.

## Smuggling it out

The fence only buys contraband **outside** the Undercroft, so you have to carry it past the checkpoint scanner. The
scanner takes each contraband stack it finds at a **40% chance**.

You have two ways past the scanner:

- A **Smuggler's Lining** hides **3 stacks**. The fence sells one for 25,000 Credits at grade 1, and supply drops can
  hold one.
- **Bribe the guard** for 3,000 Credits plus 30% of the value you're carrying.

The scanner checks stacks, so carry fewer, larger stacks.

## Supply drops

Every **12 minutes**, if a player is in the zone, chat sends the whole server the coordinates of a supply drop. A
chest lands there 30 seconds later and disappears after 4 minutes. Other players get the same coordinates. Deeper
rings get fewer drops, and each drop holds more. A drop can hold gun parts, ammo, stim ingredients, a Smuggler's
Lining and Smuggled Tech Crates. Some drops hold a Scrap SMG or a Breach Shotgun.

Open a **Smuggled Tech Crate** outside the Undercroft. It gives two rolls from this list:

- 4 to 10 gun parts
- a Bolt Rifle
- a Plasma Lance
- 2,000 to 8,000 Tokens
- a Plasma Cutter, Coolant Loop or Overcharger module

## Scrap parts

Each player you down has a 25% chance to give a [scrap part](rare-drops.md#scrap-parts). Each smuggling run that gets
contraband out has a 60% chance. Military Relays only drop in the Undercroft. The Overcharger and the Singularity Core
need them.

## Bounties

Each kill adds 250 Credits to the killer's bounty, scaled to the killer's grade. When you die, you drop a bounty tag.
At the fence, your tag pays 400 Credits at your grade plus your bounty, and 1 gang point. Each kill you make raises
what your tag pays.

## Skills

Collecting your own cooks trains **Chemistry**. Getting contraband out trains **Smuggling**. Their perks shorten
cooks, add doses, lower the scanner's chance and raise fence prices. See [Skills](skills.md).

## Weapons

Use [guns](guns.md) at range and [melee weapons](melee.md) from the `/armory` up close. You drop both when you die.
