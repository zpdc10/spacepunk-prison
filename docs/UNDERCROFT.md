# The Undercroft and guns

The Undercroft is the lawless lower hull and the only place PvP is on. It's optional: the core loop never needs
it. Everything is tunable in `undercroft.yml` and `guns.yml`.

## Getting in and out

- Go down with the hub's **Undercroft Gate** terminal (warp `undercroft`) or `/undercroft`. You arrive at the
  **Guard Checkpoint**, which is safe.
- Walk east through the scanner arch into the sewers of **Ring 1, the Outer Bilge** (PvP on). The rings are a maze
  of tunnels, ducts and chambers; the wide main sewer with the sludge channel always leads to the next blast door. Deeper rings need prestige:
  **Smuggler's Run** (Prestige 1), **The Sump** (Prestige 3). Ring gates are enforced three ways: walking through a
  door (`onMove`), any teleport whose destination is a locked ring (`onTeleportIntoRing`), and a once-a-second sweep
  (`enforceRings`, from the module tick) that sends anyone standing in a locked ring back to the checkpoint.
- Leaving the checkpoint gives you a few seconds of **grace** (longer for new players): you can't hurt or be hurt.
- Hitting or being hit **combat tags** you for 15s: commands are locked, the checkpoint won't let you in, and
  logging out kills you.
- The only way out is the checkpoint: the **gate terminal** (lodestone), `/undercroft leave`, or any warp/teleport
  you try from the checkpoint. Teleports from inside the rings are blocked.
- When you die there, everything except your drill drops, and you wake up back at the station hub.

## Contraband

| Item | Where from | What for |
| --- | --- | --- |
| Hot ore (scrap, crystal, core slag) | Glowing veins in each ring, regrow after a minute | Sell at the `/fence` for far more than normal ore |
| Stim ingredients (sludge, rust flakes, cryo gel, volt salt) | Chance from hot ore veins, supply drops | Cook stims at a lab |
| Stims (Rust, Overdrive, Coldsleep, Static) | Cooked at drug labs | Strong timed boost, then a comedown; sell at the fence |
| Bounty tags | Dropped by players you kill (not twice in 30 min) | Credits (more if they had a bounty) + gang points at the fence |
| Smuggled Tech Crate | Supply drops | Open outside: gun parts, rare guns, Tokens, drill modules |

At the checkpoint the scanner checks each contraband stack: 40% chance it's confiscated. A **Smuggler's Lining**
(fence, supply drops) hides 3 stacks. Or **bribe the guard** (Credits, scales with grade and what you carry).
The fence only deals **outside** the Undercroft, so goods must be smuggled out. Fence payouts are server income
(`income:undercroft`).

## Labs and stims

Each ring has a drug lab (brewing stand). Right-click it, pick a **batch size** on the selector row (1x, 2x, 4x,
8x or Max; `labs.batch-sizes`), then click a recipe. Up to `labs.max-batches` batches per cook (4 / 6 / 8 by ring).
Each batch after the first adds only `labs.extra-batch-time` (50%) of the recipe's time, so 8 Rust batches take
20 + 7x10 = 90s. Ingredients and doses scale 1:1, so big batches save time, not materials. Click cooks the selected
size (or as many as your ingredients cover); **shift-click** cooks everything you can afford.

**The still cooks on its own.** The cook can leave (even log out); finished batches are bottled into the still and
wait there. One cook per player at a time, and a lab can't start a new cook until its still is empty. A floating
`TextDisplay` above each lab (non-persistent, respawned by `LabManager#tick` while the chunk is loaded) shows
everyone the drug, batch N/M, seconds left, doses ready for pickup, the cook and any steal underway. No boss bar.

- **Collect:** the cook right-clicks the still and takes every finished batch instantly, even mid-cook (the rest
  keeps cooking).
- **Steal:** anyone else, except the cook's gangmates (`GangService#sameGang`), can click Steal: stay within
  `labs.steal-radius` (4) for `labs.steal-seconds` (8s). Any damage, walking off or dying stops it, and one thief per
  still at a time. The cook gets a warning (with a bell) when the steal starts, and the zone is told. The cook
  collecting first cancels the steal. A finished steal takes every bottled dose; the cook is told who did it.
- **Unclaimed:** `labs.open-after-minutes` (10) after the last batch finishes, anyone can take it at once.
- Stills are saved in `undercroft-data.yml` (`stills.<lab>`: owner, recipe, batches, elapsed, taken, done-at), every
  30s and on every change, and resume after a restart. The cook is reminded on join if a batch is waiting.
- Every hand-over (collect, steal, take) fires one `StimCookedEvent` with the receiver as `cook()`, so the
  controller's cut is taken from what changes hands. Everyone in the zone is told when someone starts cooking.

| Stim | High | Comedown |
| --- | --- | --- |
| Rust | Sell price x1.3 (4 min) | Sell x0.85, hunger (2 min) |
| Overdrive | +60% mining speed, Speed (4 min) | Mining Fatigue, Slowness (2 min) |
| Coldsleep | Resistance, Regeneration (90s) | Weakness, Slowness (60s) |
| Static | Gun damage x1.2, Strength (90s) | Weakness, Glowing (60s) |

One stim at a time. Taking another during a comedown stacks the comedowns.

**Gangs:** `UndercroftService#setLabController(lab, gangId, gangName, announce)` makes a gang the lab's controller;
it gets 25% of every batch through `StimCookedEvent#controllerCut()`. Kills fire `UndercroftKillEvent`, fence
turn-ins fire `BountyTurnInEvent` (gang points), smuggling fires `ContrabandSmuggledEvent`. Gang contracts
`pvp_kills` and `contraband_smuggled` are registered and progressed here.

## Supply drops

Every 12 minutes (if anyone is in the zone) a drop is announced server-wide with coordinates, lands 30s later as
a chest, and despawns after 4 minutes. Deeper rings get rarer drops with more loot.

## Guns

Buy at the `/gunsmith` (Credits, plus gun parts for the better ones; prices grow with grade), or find them in
drops. Guns only fire in PvP zones and drop on death like any other gear.

- **Right-click** fires (hold for the SMG's bursts). **Q** or **F** reloads using ammo from your inventory.
- **Sneak** tightens spread; the Bolt Rifle and Plasma Lance zoom while sneaking. Jumping widens spread.
- Recoil kicks your view up a little each shot. Headshots do extra damage; damage drops off with range.
- The action bar shows loaded/spare ammo and a reload bar. The item's durability bar is the magazine.

| Gun | Ammo | Role |
| --- | --- | --- |
| Rivet Pistol | Rivet Rounds | Cheap sidearm |
| Scrap SMG | Rivet Rounds | 3-round bursts, close range |
| Breach Shotgun | Breach Shells | 8 pellets, brutal up close |
| Bolt Rifle | Bolt Slugs | Scoped, slow, pierces one target |
| Plasma Lance | Plasma Cells | Prestige 1, accurate, pierces two |

## Admin

`/undercroft admin generate | regrow | reload | tp | drop [ring] | give <player> <item> [n] | lab <lab> <id|none> [name]`,
`/gun admin give|ammo|parts <player> ... | reload`. Permissions: `spacepunk.undercroft.build` (edit the zone),
`spacepunk.undercroft.bypass` (skip rings, tags and the checkpoint). Bypass is declared `default: false` in
`plugin.yml`: an undeclared permission defaults to op in Bukkit, which silently let opped players past every ring.
Grant it with a permissions plugin for staff testing (same for `spacepunk.mines.bypass`).
The layout is built automatically the first time the module starts, and rebuilt automatically when a plugin
update bumps `SewerLayout.VERSION` (the store records the version it was built with). Players found inside rock on
join are moved to the checkpoint.

## Layout (SewerLayout)

`SewerLayout` is pure Java (no Bukkit) and plans the whole zone as block-data strings; `UndercroftWorld#generate`
writes them into the world. Each ring is an X band (ring lookup stays "by X") cut into 10x10 cells:

- A randomised depth-first maze over the cells, then about a third of the dead ends pruned back to rock, then ~16%
  extra links for loops. The tree path from the entry door to the exit door is the **main sewer** (7 wide, 6 high,
  vaulted, 3-wide sludge channel, grate bridges every 11 blocks). Other links are **side tunnels** (5 wide, some with a
  1-wide channel) or **ducts** (3 wide, 3-4 high, copper plating).
- Chambers: one lab chamber (2x2 cells) around each `labs.sites` entry, cistern halls on the main sewer (catwalk,
  ladders, central pool), the Sump's **Core** at the deepest cell of the last ring, and pump rooms, stashes, collapsed
  rooms, sludge basins and junction rooms on dead ends and crossings. Every room keeps a 3-wide cross clear through
  each cell centre so tunnels stay connected.
- Rings only meet at a 5-wide, 4-high blast door (the checkpoint door is 3 wide). Signs at each door name the ring
  ahead; hanging signs at junctions point to the checkpoint and deeper.
- Hot ore veins are clusters set into walls next to open space (weighted toward chambers and ducts).
- Biome per ring (`rings[].biome`) tints the sludge and adds ambience. `world.layout-seed` changes the maze.
- Old `undercroft.yml` files (no `layout-version: 2`) get their ring bands, lab positions and biomes moved to the
  new defaults on load; everything else is kept.

## Skills (docs/SKILLS.md)

Chemistry: a still stores the cook's `chemistry.cook_speed` and `chemistry.guard` when it starts (`speed`, `guard`, `carry` in the store); collecting your own still adds `chemistry.doses` and reports `Skills.activity(p, CHEMISTRY, "dose", doses, "ring:<n>")`. Stims read `chemistry.high` and `chemistry.comedown`. Smuggling: the checkpoint reads `smuggling.detect`, `smuggling.bribe` and `smuggling.hide`; the fence reads `smuggling.fence`; cracking a still takes `steal-seconds x guard x (1 + smuggling.crack)`. Smuggling XP comes from `ContrabandSmuggledEvent`.
