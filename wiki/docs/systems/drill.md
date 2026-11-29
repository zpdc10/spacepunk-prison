---
title: The drill
art: items/drill/salvaged.png
kicker: Mining
lede: Your pickaxe, and the thing you'll sink most of your Tokens into. Frame, enchants, modules and heat.
---

Everyone gets one **soulbound** drill on first join. You can't drop it, stash it, frame it or lose it, and it comes
with you through prestige. There are four things to build on it: the frame, enchants, modules, and how well you handle
heat.

## Controls

| Do | How |
| --- | --- |
| Open the drill bay | <kbd>Shift</kbd> + right-click the drill, or `/drill` |
| Vent heat | <kbd>Q</kbd> with the drill in hand |
| Buy enchant levels | In the bay: left-click +1, right-click +10, shift-click as many as you can afford |
| Open the Module Rig | The **Module Rig** button in the bay, or `/rig` |

There's also a Drill terminal in the Exchange (east wing).

## Frames

The frame sets the **level cap of every enchant**, your base speed, extra heat capacity and how big your Module Rig is.
You keep every frame you buy.

| Frame | | Unlocks at | Cost | Rig | Speed | Extra heat cap |
| --- | --- | --- | --- | --- | --- | --- |
| Rusted | <img class="px" src="../../img/items/drill/rusted.png" alt=""> | Start | Free | 2×1 | 0.5× | +0 |
| Salvaged | <img class="px" src="../../img/items/drill/salvaged.png" alt=""> | Grade 10 | <span class="cur credits">175,000</span> | 2×2 | 0.65× | +25 |
| Industrial | <img class="px" src="../../img/items/drill/industrial.png" alt=""> | Prestige 1 | <span class="cur shards">5</span> | 3×3 | 0.85× | +60 |
| Military | <img class="px" src="../../img/items/drill/military.png" alt=""> | Prestige 5 | <span class="cur shards">30</span> | 4×3, 1 core cell | 1.1× | +110 |
| Prototype | <img class="px" src="../../img/items/drill/prototype.png" alt=""> | Prestige 15 | <span class="cur shards">120</span> | 5×4, 2 core cells | 1.5× | +180 |

Speed is a break-speed multiplier where 1.0 is a plain netherite pickaxe. Bore Speed stacks on top.

!!! tip "Salvaged frame at grade 10"
    175K Credits hurts at grade 10, but it doubles most of your enchant caps and opens Cutting Laser and Salvage
    Sense. Buy it before you push into the Cryo Vaults.

## Enchants

Level N costs **base × growth^(N−1)** <span class="cur tokens">Tokens</span>. Caps are listed per frame:
Rusted / Salvaged / Industrial / Military / Prototype.

| Enchant | Does | Caps | Lv 1 | Growth |
| --- | --- | --- | --- | --- |
| Bore Speed | +0.08 break speed per level | 15 / 30 / 50 / 75 / 100 | 15 | ×1.10 |
| Yield | +2.5% ore per block per level (area enchants too) | 10 / 25 / 50 / 80 / 120 | 20 | ×1.10 |
| Token Siphon | +0.015% Token find chance per level. Level 10 ≈ +25% Tokens. Caps at +250% | 10 / 25 / 50 / 80 / 120 | 25 | ×1.10 |
| Shaped Charge | +0.08% chance per level (max 8%) to blow out a sphere. Radius 2, +1 every 12 levels, up to 6 | 5 / 15 / 30 / 50 / 75 | 60 | ×1.11 |
| Jackhammer | +0.03% chance per level (max 2%) to clear a whole layer of the mine, up to 4,000 blocks | none / none / 10 / 25 / 40 | 4,000 | ×1.13 |
| Cutting Laser | +0.08% chance per level (max 6%) to burn a line through the blocks ahead. 6 long, +0.4 per level, up to 40 | none / 10 / 25 / 40 / 60 | 1,200 | ×1.12 |
| Overclock | +0.04% chance per level (max 3%) of +75% speed for 3 s (+0.05 s per level). Heat ×1.5 while it runs | 5 / 15 / 30 / 50 / 75 | 80 | ×1.11 |
| Salvage Sense | +4% [rare drop](rare-drops.md) and module odds per level, plus a small chance of Token caches | none / 10 / 25 / 40 / 60 | 1,500 | ×1.12 |
| Coolant System | +4 heat capacity and +0.15 cooling per second per level | 5 / 15 / 30 / 50 / 75 | 30 | ×1.11 |

Tokens to max each enchant from level 0:

| Enchant | Rusted | Salvaged | Industrial | Military | Prototype |
| --- | --- | --- | --- | --- | --- |
| Bore Speed | 476 | 2.5K | 17.5K | 191K | 2.07M |
| Yield | 318 | 2K | 23.3K | 409K | 18.5M |
| Token Siphon | 399 | 2.5K | 29.1K | 512K | 23.2M |
| Shaped Charge | 374 | 2.1K | 11.9K | 100K | 1.37M |
| Jackhammer | | | 73.7K | 622K | 4.05M |
| Cutting Laser | | 21.1K | 160K | 921K | 8.97M |
| Overclock | 498 | 2.8K | 15.9K | 134K | 1.82M |
| Salvage Sense | | 26.3K | 200K | 1.15M | 11.2M |
| Coolant System | 187 | 1K | 6K | 50K | 684K |

To put that in hours: mining pays about 100 Tokens an hour at grade 1 and about 975 at grade 25. A first run brings in
around 40,000, which maxes everything on Rusted early and most of Salvaged. More on [Tokens](../currencies.md#tokens).

**What to buy first:** Bore Speed and Yield on Rusted, since they're cheap and you feel them right away. Then Coolant
System once heat starts stalling you, and Token Siphon when you plan to stay a while.

## Modules and the Module Rig

Modules are shaped pieces you slot into a grid, the **Module Rig**. Every module has an upside and a downside, so two
players at the same level can end up with very different drills.

You start with a 2×1 rig and a free **Bent Servo**. The five scrap-grade starter modules cost a few hundred Credits at
the [Assembly Bench](workshop.md#the-assembly-bench), so you can try fitting and fusing in your first hour.

### Fitting

- Shapes: a single dot, bars of 2 or 3, an L, a T, a zig-zag and a 2×2 square. You can rotate them.
- The rig size comes from your frame. Two Shard **rig expansions** add a column each: 15 Shards (Industrial or
  better) and 75 Shards (Military or better). You keep them.
- **Core cells** (Military and Prototype) only take Legendary modules, and every Legendary has to sit on one.
- One of each module per rig.
- Some modules have a **placement rule**: they need the rig's edge, need to touch a family, or must not touch one.
  Break the rule and the module stays in but goes **offline** until you move things around.

### Families

Two or more *online* modules from the same family give a set bonus.

| Family | 2 online | 3 online | Limit |
| --- | --- | --- | --- |
| Thermal | Heat capacity +15% | Cooling ×1.3, hand-mining heat −15% | |
| Kinetic | Shaped Charge, Jackhammer and Cutting Laser chance +10% | Break speed +8%, enchant heat −15% | |
| Salvage | Rare drop odds +15% | Scrap parts +25%, Tokens +10% | |
| Arc | Vent bursts ×1.25, Overclock chance +15% | | 2 per rig |
| Void | | | 1 per rig, drains its neighbours |

There are also four **hidden combos**: specific pairs that do something extra when they sit side by side and both
work. Nobody's going to tell you which. The rig keeps a list of the ones you've found.

### The modules

Mk I values.

| Module | Rarity | Family | Shape | Upside | Downside | Rule |
| --- | --- | --- | --- | --- | --- | --- |
| Servo Actuator | <span class="r-common">Common</span> | Kinetic | Dot | Break speed +8% | Hand-mining heat +20% | |
| Ore Sifter | <span class="r-common">Common</span> | Salvage | Bar 2 | Yield +6% | Tokens −15% | |
| Cryo Coolant Loop | <span class="r-common">Common</span> | Thermal | L | Heat capacity +40% | Overclock chance halved | |
| Heat Sink Fins | <span class="r-common">Common</span> | Thermal | Bar 2 | Cooling +60% | Break speed −5% | Needs the edge |
| Magnet Coil | <span class="r-rare">Rare</span> | Salvage | L | Auto-sells what you mine, +3% sell | Tokens −70% | |
| Scavenger Rig | <span class="r-rare">Rare</span> | Salvage | Bar 3 | Rare drops +60%, scrap parts +30% | Sell price −15% | |
| Arc Capacitor | <span class="r-rare">Rare</span> | Arc | Dot | Overclock chance +60% | Enchant heat +25% | Must not touch Thermal |
| Thermal Recycler | <span class="r-rare">Rare</span> | Thermal | T | Vent bursts +50% | Heat capacity −15% | |
| Plasma Cutter | <span class="r-epic">Epic</span> | Kinetic | Bar 3 | Shaped Charge radius +50% | Shaped Charge heat ×2 | Must touch Thermal |
| Seismic Dampener | <span class="r-epic">Epic</span> | Kinetic | L | Jackhammer chance +60% | Cutting Laser chance −60% | |
| Graviton Lens | <span class="r-epic">Epic</span> | Kinetic | Bar 3 | Laser length +50%, laser chance +20% | Shaped Charge chance halved | Needs the edge |
| Token Condenser | <span class="r-epic">Epic</span> | Salvage | T | Tokens +30% | Hand-mining heat ×2 | Must not touch Arc |
| Overcharger | <span class="r-legendary">Legendary</span> | Arc | T | Vent bursts +70%, Overclock chance +20% | Overheat stalls ×2 | Core cell |
| Quantum Sorter | <span class="r-legendary">Legendary</span> | Void | Square | Rare drops +50%, Yield +12%, scrap +25% | Break speed −15%, drains neighbours | Core cell |
| Singularity Core | <span class="r-legendary">Legendary</span> | Void | Square | All area-enchant chances +30% | Heat capacity −30%, drains neighbours | Core cell |

### Marks

Fuse two copies of the same module at the same mark to get the next mark, up to **Mk V**. Higher marks push the upside
up and the downside down.

| Mark | Upside | Downside | Also costs |
| --- | --- | --- | --- |
| Mk I | ×1.0 | ×1.0 | |
| Mk II | ×1.2 | ×0.85 | |
| Mk III | ×1.4 | ×0.7 | 2 working copies of the module's core part |
| Mk IV | ×1.6 | ×0.55 | 1 pristine core part |
| Mk V | ×1.8 | ×0.4 | 3 pristine core parts |

The multiplier applies to the change, not the base. A Mk V Servo Actuator gives about +15% break speed for about +8%
heat.

### Where modules come from

- **Schematics.** Decode [blueprint fragments](rare-drops.md#module-schematics) in `/salvage` to learn a schematic
  for good, then build the module at the [Assembly Bench](workshop.md#the-assembly-bench) from bay goods,
  [scrap parts](rare-drops.md#scrap-parts) and Credits. Everyone starts knowing Servo Actuator and Ore Sifter.
- **Lucky finds while mining:** each block you break by hand has a 0.002% chance (more with rare-drop bonuses) to
  turn up a random module. The whole server hears about it.
- Parkour rare rolls, fishing's Sealed Module Cases, Undercroft Smuggled Tech Crates, and the Contract Track
  (Coolant Loop at 600 points, Magnet Coil at 1,200).

Your rod, each gun and your body have their own rigs that work the same way: the [Rod Rig](fishing.md#the-rod-rig),
[Weapon Rigs](guns.md#weapon-rigs) and the [Exo-Rig](exo-rig.md).

Modules, schematics and scrap parts survive prestige and can be traded with `/trade` or on the
[Black Market](black-market.md).

## Heat

Heat is what stops you from holding left-click forever.

- Each block you break by hand adds 0.35 heat. Shaped Charge, Jackhammer, Cutting Laser and Overclock add heat
  when they fire.
- Deeper decks run hotter: ×0.35 on the Scrapyard, ×0.6 Reactor Ducts, ×0.85 Cryo Vaults, ×1.0 Hull Breach,
  ×1.2 Core Foundry.
- Capacity is **100**, plus your frame bonus, +4 per Coolant System level, and module bonuses.
- At full heat the drill **stalls for 3 seconds** and then drops to 40%.
- It cools 12 per second once you've stopped for 1.5 seconds, and 0.6 per second while you keep mining.

**Reading it:** while you hold the drill, your **XP bar is the heat gauge** and the level number is heat in percent.
During a stall the bar is full and the number counts down. Your real XP isn't touched.

**Venting:** press <kbd>Q</kbd> above 30% heat to dump all of it at once and get a speed burst, up to **+40% break
speed** depending on how hot you were, lasting 2 to 6 seconds. Vent between **75% and 95%** and it's a **perfect
vent**: the bonus doubles, to about +76%. The action bar shows **VENT [Q]** when you're in that window. Vents have a
6-second cooldown and don't work while stalled.

!!! tip "The rhythm"
    Mine until the action bar says VENT, tap <kbd>Q</kbd>, mine through the burst, repeat. Done right you never
    stall, and every vent gives you a few seconds of the doubled burst.

## Special drills

Rare **drill parts** drop from almost every activity. The **Drill Forge** (`/forge`) turns them into whole new drills
with their own traits and hidden quirks, while keeping your frame, enchants and rig. See [Drill Forge](special-drills.md).

[Stims](undercroft.md) like Overdrive add mining speed on top of all this.
