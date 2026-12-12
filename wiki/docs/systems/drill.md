---
title: The drill
art: items/drill/salvaged.png
kicker: Mining
lede: "Shift and right-click your drill to open the drill bay. If you’re just starting out, put your first Tokens into Bore Speed or Yield."
---

Every player gets one **soulbound** drill on their first join. You can't drop it, store it, put it in an item frame or
lose it. Prestige doesn't remove it. You improve the drill in four ways: the frame, enchants, modules and heat
management.

## Controls

| Do | How |
| --- | --- |
| Open the drill bay | <kbd>Shift</kbd> + right-click the drill, or `/drill` |
| Vent heat | <kbd>Q</kbd> with the drill in hand |
| Buy enchant levels | In the bay: left-click +1, right-click +10, shift-click as many as you can afford |
| Open the Module Rig | The **Module Rig** button in the bay, or `/rig` |

The Exchange in the east wing also has a Drill terminal.

## Frames

The frame sets the **level cap of every enchant**, your base speed, your extra heat capacity and the size of your
Module Rig. You keep every frame you buy.

| Frame | | Unlocks at | Cost | Rig | Speed | Extra heat cap |
| --- | --- | --- | --- | --- | --- | --- |
| Rusted | <img class="px" src="../../img/items/drill/rusted.png" alt=""> | Start | Free | 2×1 | 0.5× | +0 |
| Salvaged | <img class="px" src="../../img/items/drill/salvaged.png" alt=""> | Grade 10 | <span class="cur credits">175,000</span> | 2×2 | 0.65× | +25 |
| Industrial | <img class="px" src="../../img/items/drill/industrial.png" alt=""> | Prestige 1 | <span class="cur shards">5</span> | 3×3 | 0.85× | +60 |
| Military | <img class="px" src="../../img/items/drill/military.png" alt=""> | Prestige 5 | <span class="cur shards">30</span> | 4×3, 1 core cell | 1.1× | +110 |
| Prototype | <img class="px" src="../../img/items/drill/prototype.png" alt=""> | Prestige 15 | <span class="cur shards">120</span> | 5×4, 2 core cells | 1.5× | +180 |

Speed is a break-speed multiplier. 1.0 is the speed of a netherite pickaxe with no enchants. Bore Speed adds to it.

!!! tip "Salvaged frame at grade 10"
    The Salvaged frame costs 175K Credits, which is a lot at grade 10. It doubles most enchant caps and unlocks
    Cutting Laser and Salvage Sense. Buy it before you rank up to the Cryo Vaults at grade 11.

## Enchants

Level N costs **base × growth^(N−1)** <span class="cur tokens">Tokens</span>. The caps column lists the cap for each
frame in this order: Rusted, Salvaged, Industrial, Military and Prototype.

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

This table shows the Tokens to take each enchant from level 0 to its cap:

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

Mining pays about 100 Tokens an hour at grade 1 and about 975 at grade 25. A first run earns about 40,000. That
maxes every enchant on the Rusted frame early in the run, and most of the Salvaged frame. See
[Tokens](../currencies.md#tokens).

**What to buy first.** On the Rusted frame, buy Bore Speed and Yield. They are cheap, and they make mining faster
at once. Buy Coolant System when heat starts to stall your drill. Buy Token Siphon early in a run, because it pays
back over every hour you mine.

## Modules and the Module Rig

Modules are shaped pieces that you place in a grid called the **Module Rig**. Every module has an upside and a
downside. Two players at the same level can have different drills.

You start with a 2×1 rig and a free **Bent Servo**. The five scrap-grade starter modules cost a few hundred Credits at
the [Assembly Bench](workshop.md#the-assembly-bench). You can place and fuse modules in your first hour.

### Fitting

- A module is a single dot, a bar of 2 or 3, an L, a T, a zig-zag or a 2×2 square. You can rotate it.
- Your frame sets the rig size. Two **rig expansions** each add a column. The first costs 15 Shards and needs the
  Industrial frame or better. The second costs 75 Shards and needs the Military frame or better. You keep them.
- The Military and Prototype frames have **core cells**. A core cell only takes a Legendary module, and every
  Legendary module must sit on a core cell.
- A rig holds at most one of each module.
- Some modules have a **placement rule**. The rule says the module must touch the rig's edge, must touch a family, or
  must not touch a family. If you break the rule, the module stays in the rig and goes **offline** until you fix it.

### Families

Two or more *online* modules from the same family give a set bonus.

| Family | 2 online | 3 online | Limit |
| --- | --- | --- | --- |
| Thermal | Heat capacity +15% | Cooling ×1.3, hand-mining heat −15% | |
| Kinetic | Shaped Charge, Jackhammer and Cutting Laser chance +10% | Break speed +8%, enchant heat −15% | |
| Salvage | Rare drop odds +15% | Scrap parts +25%, Tokens +10% | |
| Arc | Vent bursts ×1.25, Overclock chance +15% | | 2 per rig |
| Void | | | 1 per rig, drains its neighbours |

The Module Rig also has four **hidden combos**. A combo is a pair of modules that gives an extra effect when both are
online and next to each other. The game doesn't list the pairs. The rig lists the combos you've found.

### The modules

This table shows Mk I values.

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

Fuse two copies of the same module at the same mark to get the next mark, up to **Mk V**. Each mark raises the upside
and lowers the downside.

| Mark | Upside | Downside | Also costs |
| --- | --- | --- | --- |
| Mk I | ×1.0 | ×1.0 | |
| Mk II | ×1.2 | ×0.85 | |
| Mk III | ×1.4 | ×0.7 | 2 working copies of the module's core part |
| Mk IV | ×1.6 | ×0.55 | 1 pristine core part |
| Mk V | ×1.8 | ×0.4 | 3 pristine core parts |

The multiplier applies to the module's effect, not to your base stat. A Mk V Servo Actuator gives about +15% break
speed and about +8% heat.

### Where modules come from

- **Schematics.** Decode [blueprint fragments](rare-drops.md#module-schematics) in `/salvage` to learn a schematic.
  You keep it forever. Build the module at the [Assembly Bench](workshop.md#the-assembly-bench) from bay goods,
  [scrap parts](rare-drops.md#scrap-parts) and Credits. Every player starts with the Servo Actuator and Ore Sifter
  schematics.
- **Mining finds.** Each block you break by hand has a 0.002% chance to give a random module. Rare drop bonuses raise
  the chance. Chat announces each find to the server.
- **Other drops.** Parkour rare rolls, fishing's Sealed Module Cases and Undercroft Smuggled Tech Crates give modules.
  The Contract Track gives a Coolant Loop at 600 points and a Magnet Coil at 1,200.

Your rod, each gun and your body have their own rigs, which work the same way. They are the
[Rod Rig](fishing.md#the-rod-rig), the [Weapon Rigs](guns.md#weapon-rigs) and the [Exo-Rig](exo-rig.md).

Prestige doesn't remove modules, schematics or scrap parts. You can trade modules and scrap parts with `/trade` or on
the [Black Market](black-market.md).

## Heat

Heat limits how long you can mine without a break.

- Each block you break by hand adds 0.35 heat. Shaped Charge, Jackhammer, Cutting Laser and Overclock add heat each
  time they fire.
- Deeper decks multiply heat. The multiplier is ×0.35 on the Scrapyard, ×0.6 on the Reactor Ducts, ×0.85 on the Cryo
  Vaults, ×1.0 on the Hull Breach and ×1.2 on the Core Foundry.
- Heat capacity is **100**, plus your frame bonus, +4 per Coolant System level and any module bonuses.
- At full heat, the drill **stalls for 3 seconds**. Then heat drops to 40%.
- After you stop mining for 1.5 seconds, the drill cools 12 per second. While you mine, it cools 0.6 per second.

**The heat gauge.** While you hold the drill, the **XP bar shows heat**, and the level number is the heat in percent.
During a stall the bar is full, and the number counts down the seconds. Your real XP doesn't change.

**Venting.** Press <kbd>Q</kbd> above 30% heat to clear all heat and get a speed burst. The burst gives up to **+40%
break speed**, by how hot the drill was, for 2 to 6 seconds. A vent between **75% and 95%** heat is a **perfect
vent**, which doubles the bonus to about +76%. The action bar shows **VENT [Q]** while you're in that range. Venting
has a 6-second cooldown and doesn't work during a stall.

!!! tip "Vent at 75% every time"
    Mine until the action bar shows VENT, press <kbd>Q</kbd>, and keep mining during the burst. If you vent each
    time the prompt shows, the drill never stalls, and each vent is a perfect vent.

## Special drills

Rare **drill parts** drop from most activities. The **Drill Forge** (`/forge`) builds special drills from them. A
special drill has its own traits and hidden quirks, and it keeps your frame, enchants and rig. See
[Drill Forge](special-drills.md).

[Stims](undercroft.md) such as Overdrive add more mining speed.
