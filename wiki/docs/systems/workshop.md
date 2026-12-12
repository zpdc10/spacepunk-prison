---
title: Workshop
art: items/workshop/goods/cobalt_ingot.png
kicker: Side work
lede: "Open /ws to claim a bay. A working production line can turn ore into goods worth up to three times its usual sale price."
---

Every player gets a private bay. You choose between selling ore now and processing it to sell for more later.
Prestige doesn't remove your bay, your machines or anything in your locker.

## Commands

| Command | What it does |
| --- | --- |
| `/workshop` (`/ws`, `/bay`, `/hullbay`) | Go to your bay (claims and builds it the first time) |
| `/ws menu` | Open the workshop menu (or right-click the lodestone terminal in the north wall) |
| `/ws open` / `/ws close` | Let visitors in, or make it private again |
| `/ws crew add <player>` / `remove` | Let someone build and use machines in your bay |

The Shuttle Bay also has a **Workshop** airlock.

## How a line works

Ore moves from machine to machine, and each step multiplies its value.

1. The **Cargo Intake** pulls ore from your cargo hold or your Bay Locker and pushes it out of its front.
2. The **Jaw Crusher** turns ore into grit, ×1.15. It has a 30% chance to make Slag Dust, which goes to your locker.
3. The **Sludge Washer** turns grit into concentrate, ×1.17. It needs coolant. It has a 15% chance to make Toxic
   Sludge.
4. The **Arc Furnace** smelts concentrate into refined goods such as ingots, lenses and wafers, ×1.33. It makes a lot
   of heat.
5. The **Alloy Forge** combines two refined goods into an alloy, ×1.25. It needs coolant.
6. The **Fabricator** builds components, ×1.3.
7. The **Depot Hatch** stores what reaches it in your **Bay Locker**. A **Trade Chute** sells what reaches it at 90%
   of today's market price.

Machines push items **out of their front**. The front faces the way you faced when you placed the machine. You can
rotate a machine in its menu. The front can touch the next machine, or it can feed a **conveyor** line of up to 48
blocks that ends at the next machine.
Conveyors are instant and have no speed limit: a machine hands everything it has made to the next machine as fast as
that machine can take it. A line always runs at the speed of its slowest machine, so belts are never the bottleneck.
If a machine's output fills up anyway, its status says why: **Bay Locker full** (a Depot Hatch has nowhere to put
things, so sell from the locker or upgrade the bay), the next machine is switched off, or the next machine is full.

!!! tip "Your first line"
    Place a Cargo Intake, then a Jaw Crusher in front of it, then a Depot Hatch in front of the Crusher. Place a Slag
    Burner anywhere in the bay for power. The burner takes fuel from your locker, and the Crusher puts its Slag Dust
    there. These machines cost 8,000 Credits at grade 1. The starter modules at the Assembly Bench also use Slag Dust.

## Splitters, mergers and filters

Three belt parts let one machine feed several, several machines feed one, and items sort themselves. Place them in a
conveyor line like a conveyor. Their front points the way you face. They don't count toward the machine limit and
they have no speed limit, so they never slow a line down.

| Part | Does | Cost each | Grade |
| --- | --- | --- | --- |
| Belt Splitter | Sends items out of its front, left and right sides | 1,000 Credits + 8 Slag Dust | 1 |
| Belt Merger | Joins lines that come in from its back and sides into one line out of its front | 1,000 Credits + 8 Slag Dust | 1 |
| Sorting Filter | Sends items that match its rules out of its front and everything else out of its sides | 3,000 Credits + 8 Crushed Copper | 2 |

Buy them in the Machine Shop. The goods come from your Bay Locker. Shift-click to buy 8.

Right-click a placed part to set it up. The menu shows each side, what feeds in and which machines each output
reaches. Sneak and right-click a part to pick it up.

- **Splitter modes.** In **Even** mode each output gets items in turn. If one output is full, its share goes to the
  others. In **Overflow** mode the front takes everything it can, and the left and right sides only get what the
  front has no room for. Use Overflow to send extra ore to a Depot Hatch when your Crusher is busy.
- **Merger priority.** With no priority, the lines take turns. Set the back, left or right side as the priority, and
  that line goes first whenever the line ahead can't take everything.
- **Filter rules.** A filter holds up to 9 rules. A rule can be one item, a whole stage such as "any refined good" or
  "any raw ore", or a quality: Refined or better, or Pristine. Add a rule from the list in the menu, or click a goods
  item in your inventory. **Invert** sends matching items out of the sides and everything else out of the front.
  An item with no output on its side stays in the machine that made it, and that machine's status says so.

A side of a splitter or filter only counts as an output if a machine or a conveyor is there and it doesn't point back
into the part.

!!! tip "Two examples"
    Sort mixed ore: Cargo Intake, Jaw Crusher, then a Sorting Filter with the rule Crushed Copper. Put a Sludge
    Washer in front of the filter and a Depot Hatch on its side. Copper grit goes on to be washed and the rest goes
    to your locker.

    Sell only the best: put a Sorting Filter after an Arc Furnace with the rule Pristine. Pristine goods go to a Depot
    Hatch and everything else goes to a Trade Chute.

## Machines

The first of each machine costs the price in the table. Each extra copy of the same machine costs 1.35 times the one before.

| Machine | Job | Cost | Grade | Power/s | Heat/s |
| --- | --- | --- | --- | --- | --- |
| Cargo Intake | Pulls 2 ore/s from cargo or locker | 1,500 | 1 | 1 | 0 |
| Jaw Crusher | Ore to grit, 1 craft/s | 3,000 | 1 | 3 | 2 |
| Slag Burner | Makes 12 power/s from fuel | 2,500 | 1 | | 3 |
| Depot Hatch | Into the Bay Locker | 1,000 | 1 | | |
| Heat Sink | Sheds 4 heat/s from every touching machine | 2,000 | 2 | | |
| Sludge Washer | Grit to concentrate, uses 4 coolant/s | 12,000 | 4 | 3 | 1 |
| Coolant Pump | Makes 10 coolant/s for the whole bay | 8,000 | 4 | 2 | 0.5 |
| Arc Furnace | Concentrate to refined goods | 40,000 | 6 | 8 | 6 |
| Trade Chute | Sells what it receives at 90% | 25,000 | 6 | 1 | |
| Alloy Forge | Two refined goods to an alloy, uses 3 coolant/s | 400,000 | 11 | 10 | 5 |
| Fabricator | Alloys and parts to components | 3,000,000 | 16 | 12 | 4 |

The Machine Shop sells 16 conveyors for 800 Credits, and the belt parts above. The Decor Locker on the shop's second page sells building blocks
for decorating your bay.

## Power, coolant and heat

**Power.** Slag Burners burn fuel from their input or from your locker. They only burn as much as the bay needs.

| Fuel | Burns for |
| --- | --- |
| Stone or cobblestone | 2 s |
| Slag Dust | 4 s |
| Carbon Slag | 20 s |
| Crushed Carbon | 30 s |
| Fuel Cell | 240 s |

When the bay doesn't have enough power, every machine slows down.

**Coolant.** Pumps supply every washer and forge in the bay. When the bay doesn't have enough coolant, those machines
slow down.

**Heat.** Running machines heat up. Each running machine that touches another makes it heat **35% faster**. Each
machine loses 3 heat a second, and a Heat Sink that touches it removes 4 more. At **100 heat a machine jams** until
it cools to 25. An Arc Furnace makes 6 heat a second, so it jams without help. Place a Heat Sink next to it.

While you're in the bay, the action bar shows power, coolant and any jams.

## Marks and quality

Upgrade a machine in its menu:

| Mark | Speed | Power | Heat | Refined chance | Pristine chance | Cost |
| --- | --- | --- | --- | --- | --- | --- |
| Mk I | ×1.0 | ×1.0 | ×1.0 | | | (what you bought) |
| Mk II | ×1.6 | ×1.2 | ×0.9 | 15% | | 6× base cost |
| Mk III | ×2.5 | ×1.4 | ×0.8 | 30% | 6% | 30× base cost + 4 Wiring Harness + 2 Armor Plate |

Smelting, alloying and fabricating roll a **quality**. **Refined** goods sell for 1.35 times the price, and
**Pristine** goods sell for 1.9 times. Higher-quality inputs give better rolls.

## What you can make

Every ore belongs to a family. Crushing, washing and smelting an ore makes its family's refined good:

| Family | Refined good | | Family | Refined good |
| --- | --- | --- | --- | --- |
| Carbon | Graphite Rod | | Cobalt | <img class="px" src="../../img/items/workshop/goods/cobalt_ingot.png" alt=""> Cobalt Ingot |
| Copper | Copper Ingot | | Cryo | Cryo Lens |
| Steel | Steel Ingot | | Quartz | <img class="px" src="../../img/items/workshop/goods/silicon_wafer.png" alt=""> Silicon Wafer |
| Conduit | Conduit Filament | | Verdant | Verdant Crystal |
| Brass | Brass Ingot | | Void | Void Essence |
| Slag | Slag Dust only | | Neutronium | Neutronium Ingot |

Each ore crushes into enough grit that crushing never lowers its value.

### Alloy Forge

| Alloy | Inputs |
| --- | --- |
| Conductive Alloy | 2 Copper Ingot + 1 Steel Ingot |
| Hardened Steel | 2 Steel Ingot + 1 Graphite Rod |
| Circuit Alloy | 1 Brass Ingot + 2 Conduit Filament |
| Cobalt Steel | 1 Cobalt Ingot + 2 Steel Ingot |
| Cryo Alloy | 1 Cryo Lens + 1 Cobalt Ingot |
| Verdant Matrix | 1 Verdant Crystal + 1 Silicon Wafer |
| Void Lattice | 2 Void Essence + 1 Silicon Wafer |
| Neutronium Composite | 1 Neutronium Ingot + 1 Hardened Steel |

### Fabricator

| Component | Inputs |
| --- | --- |
| Wiring Harness (×2) | 1 Conductive Alloy |
| Armor Plate | 2 Hardened Steel |
| Fuel Cell | 2 Graphite Rod + 1 Toxic Sludge |
| Circuit Board | 1 Circuit Alloy + 1 Silicon Wafer |
| Induction Coil | 1 Cobalt Steel + 1 Wiring Harness |
| Firing Mechanism | 1 Circuit Board + 2 Wiring Harness |
| Weapon Receiver | 1 Armor Plate + 1 Induction Coil |
| Cryo Coil | 1 Cryo Alloy + 1 Induction Coil |
| Focusing Array | 1 Verdant Matrix + 1 Circuit Board |
| Void Capacitor | 1 Void Lattice + 1 Circuit Board |
| Reactor Core | 1 Neutronium Composite + 1 Void Capacitor + 1 Cryo Coil |

Copper Scrap sells for 6 as ore and for about 10.7 as a Copper Ingot. If you process copper and steel all the way to
Wiring Harness, you get about **2.9 times the ore's value**.

## The market

Sell goods at the **Trade Terminal**. Every player sees the same prices. Prices change every day at midnight UTC.

- Each good gets a daily demand multiplier between 0.7 and 1.4.
- Three goods each day are **priority orders**, which pay 1.5 times more.
- The more of one good the server sells in a day, the less it pays. The price is multiplied by
  1 / (1 + Credits sold today / 3,000,000), and it never drops below 40%. If a good's price is low, make a different
  good.
- Your normal grade and prestige multiplier also applies.

Goods sales count as income, the same as ore. A full production line over one run earns about 30% to 60% more than
ore alone.

## The Assembly Bench

The Assembly Bench builds [drill](drill.md#modules-and-the-module-rig), [rod](fishing.md#the-rod-rig),
[weapon](guns.md#weapon-rigs) and [exo](exo-rig.md) modules from **schematics you know**. You learn schematics by
decoding blueprint fragments in `/salvage`. Each build uses goods from your **Bay Locker**, working or pristine
[scrap parts](rare-drops.md#scrap-parts) from your inventory, and Credits.

Every player starts with the Servo Actuator, Ore Sifter, Reel Servo, Extended Mag and Servo Greaves schematics. You
also know five **scrap-grade starters**. These are weak one-cell modules. Each costs **300 Credits, 32 Slag Dust**
and **one common part**. Build two of the same starter and fuse them into a Mk II to learn how fitting and fusing
work.

| Module | Rig | Effect | Downside | Scrap part |
| --- | --- | --- | --- | --- |
| Bent Servo | Drill | +4% break speed | +10% hand heat | 1 Copper Wiring |
| Scrap Sieve | Drill | +3% ore per block | -5% Token finds | 1 Circuit Board |
| Tin Bobber | Rod | +4% bite speed | -1% fish value | 1 Copper Wiring |
| Taped Grip | Weapon | -10% recoil | -2% fire rate | 1 Copper Wiring |
| Padded Vest | Exo | +8% armor | -2% speed | 1 Circuit Board |

Every new drill comes with a free Bent Servo.

### Drill modules

| Module | Grade | Credits | Bay goods | Scrap parts |
| --- | --- | --- | --- | --- |
| Servo Actuator | 1 | 2K | 24 Crushed Steel | 1 Servo Motor, 1 Copper Wiring |
| Ore Sifter | 1 | 2K | 24 Crushed Copper | 1 Circuit Board, 1 Copper Wiring |
| Cryo Coolant Loop | 4 | 40K | 48 Copper Concentrate | 2 Capacitor, 2 Copper Wiring |
| Heat Sink Fins | 4 | 40K | 48 Steel Concentrate | 3 Copper Wiring |
| Magnet Coil | 8 | 250K | 32 Copper Ingot, 16 Steel Ingot | 4 Copper Wiring, 2 Capacitor, 1 Power Cell |
| Scavenger Rig | 10 | 600K | 32 Steel Ingot, 16 Graphite Rod | 3 Servo Motor, 2 Circuit Board, 1 Sonar Array |
| Arc Capacitor | 10 | 600K | 24 Conduit Filament | 4 Capacitor, 1 Power Cell |
| Thermal Recycler | 12 | 1.5M | 12 Conductive Alloy | 2 Power Cell, 2 Capacitor, 1 Gyro Stabilizer |
| Plasma Cutter | 15 | 8M | 16 Hardened Steel, 8 Circuit Alloy | 4 Power Cell, 1 Seismic Sensor, 1 Logic Chip |
| Seismic Dampener | 16 | 12M | 8 Wiring Harness, 4 Armor Plate | 2 Seismic Sensor, 4 Servo Motor |
| Graviton Lens | 17 | 16M | 2 Focusing Array, 4 Induction Coil | 2 Gyro Stabilizer, 1 Sonar Array |
| Token Condenser | 20 | 30M | 2 Void Capacitor, 8 Wiring Harness | 3 Logic Chip, 1 Encrypted Data Core |
| Overcharger | 22 | 120M | 1 Reactor Core, 8 Induction Coil | 3 Military Relay, 6 Power Cell, 1 Quantum Core |
| Quantum Sorter | 23 | 200M | 1 Reactor Core, 4 Void Capacitor | 1 Quantum Core, 2 Encrypted Data Core, 4 Logic Chip |
| Singularity Core | 24 | 300M | 2 Reactor Core, 4 Cryo Coil | 1 Quantum Core, 2 Military Relay, 3 Seismic Sensor |

### Rod modules

| Module | Grade | Credits | Bay goods | Scrap parts |
| --- | --- | --- | --- | --- |
| Reel Servo | 1 | 2K | 24 Crushed Steel | 1 Servo Motor |
| Sonar Pinger | 3 | 25K | 64 Crushed Copper | 1 Sonar Array, 2 Copper Wiring |
| Kevlar Spool | 7 | 200K | 24 Steel Ingot | 4 Copper Wiring, 1 Servo Motor |
| Salvage Magnet | 8 | 250K | 32 Copper Ingot | 3 Capacitor, 2 Copper Wiring |
| Chum Injector | 9 | 400K | 16 Graphite Rod, 16 Copper Ingot | 2 Power Cell, 1 Sonar Array |
| Fillet Laser | 15 | 8M | 8 Circuit Alloy, 12 Hardened Steel | 2 Logic Chip, 2 Power Cell |
| Twin Reel | 16 | 12M | 6 Wiring Harness, 4 Armor Plate | 4 Servo Motor, 1 Gyro Stabilizer |
| Leviathan Sonar | 23 | 200M | 1 Reactor Core, 2 Focusing Array | 1 Quantum Core, 3 Sonar Array, 1 Encrypted Data Core |

### Weapon modules

| Module | Grade | Credits | Bay goods | Scrap parts |
| --- | --- | --- | --- | --- |
| Extended Mag | 1 | 2K | 24 Crushed Steel | 2 Copper Wiring |
| Recoil Damper | 3 | 25K | 32 Steel Concentrate | 2 Servo Motor |
| Laser Sight | 7 | 200K | 24 Copper Ingot | 3 Circuit Board, 1 Capacitor |
| Hair Trigger | 8 | 250K | 24 Steel Ingot | 3 Capacitor, 1 Military Relay |
| Speed Loader | 9 | 400K | 24 Steel Ingot, 8 Graphite Rod | 3 Servo Motor, 2 Copper Wiring |
| Long Barrel | 15 | 8M | 16 Hardened Steel | 2 Military Relay, 1 Gyro Stabilizer |
| Hollow-Point Press | 16 | 12M | 6 Armor Plate, 8 Conductive Alloy | 2 Military Relay, 3 Servo Motor |
| Smart Targeter | 23 | 200M | 1 Reactor Core, 6 Induction Coil | 1 Quantum Core, 2 Encrypted Data Core, 2 Logic Chip |

### Exo modules

| Module | Grade | Credits | Bay goods | Scrap parts |
| --- | --- | --- | --- | --- |
| Servo Greaves | 2 | 4K | 32 Crushed Steel | 1 Servo Motor |
| Ceramic Plate | 3 | 8K | 48 Crushed Steel | 2 Copper Wiring |
| Shock Absorbers | 8 | 250K | 24 Steel Ingot | 1 Gyro Stabilizer, 2 Servo Motor |
| Bio-Monitor | 9 | 400K | 24 Copper Ingot, 8 Graphite Rod | 1 Encrypted Data Core, 2 Circuit Board |
| Grapple Launcher | 9 | 400K | 32 Steel Ingot | 3 Servo Motor, 1 Power Cell |
| Trader Uplink | 10 | 600K | 16 Conduit Filament | 1 Logic Chip, 3 Circuit Board |
| Scanner Pulse | 12 | 1.5M | 12 Conductive Alloy | 2 Sonar Array, 2 Circuit Board |
| Reactive Mesh | 16 | 12M | 8 Armor Plate, 4 Wiring Harness | 2 Military Relay, 4 Capacitor |
| Stim Injector | 17 | 16M | 4 Induction Coil, 8 Circuit Alloy | 4 Power Cell, 1 Encrypted Data Core |
| Phase Cloak | 24 | 300M | 2 Reactor Core, 4 Void Capacitor | 1 Quantum Core, 3 Military Relay, 3 Logic Chip |

Some parts only come from one activity, so the stronger modules need parts from several activities:

- A Scavenger Rig needs a Sonar Array, which only drops from fishing.
- A Thermal Recycler needs a Gyro Stabilizer, which only drops from parkour.
- A Token Condenser needs Logic Chips, which only drop in your bay.

## The Refurbisher

The Refurbisher repairs **fried** scrap parts for Credits and locker goods. Some repairs come out **Pristine**.
Upgrade the Refurbisher in the workshop menu to raise the Pristine chance.

| Part tier | Repair cost |
| --- | --- |
| Common | 150 Credits + 8 Slag Dust |
| Uncommon | 1,500 Credits + 12 Crushed Copper |
| Rare | 30,000 Credits + 12 Copper Concentrate |
| Epic | 200,000 Credits + 12 Steel Ingot |
| Legendary | 2,000,000 Credits + 8 Conductive Alloy |

| Refurbisher | Pristine chance | Upgrade cost | Grade |
| --- | --- | --- | --- |
| Mk I | 5% | | 1 |
| Mk II | 10% | 150K Credits + 32 Copper Ingot | 6 |
| Mk III | 18% | 4M Credits + 24 Conductive Alloy + 16 Hardened Steel | 14 |

## Bay levels

Expand your bay in the workshop menu. The bay grows outward from its center, and nothing you've built moves.

| Level | Size | Height | Machines | Locker | Cost | Grade |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | 11×11 | 6 | 6 | 2,000 | Free | 1 |
| 1 | 15×15 | 7 | 10 | 5,000 | 30K Credits | 3 |
| 2 | 21×21 | 8 | 16 | 12,000 | 400K Credits | 8 |
| 3 | 27×27 | 9 | 24 | 30,000 | 5M Credits + <span class="cur shards">10 Shards</span> | 12 |
| 4 | 35×35 | 10 | 34 | 75,000 | 60M Credits + <span class="cur shards">40 Shards</span> | 18 |
| 5 | 45×45 | 12 | 48 | 200,000 | 400M Credits + <span class="cur shards">120 Shards</span> | 22 |

Conveyors, splitters, mergers and filters don't count toward the machine limit.

## Online and offline

The bay runs **while you're online**. When you join again, it **catches up on up to 4 hours** of the time you were
away, at half speed.

While you're online and the bay is working, each minute has a 5% chance to give a **scrap part**. The bay is the only
source of Logic Chips. Each minute also has a 6% chance of a **Token find** of 4 to 7 Tokens, scaled. That is about 20
Tokens an hour at grade 1. Catch-up time doesn't pay Tokens.

## Selling goods, contracts and skills

- You can sell goods on the [Black Market](black-market.md) and the [Commodity Exchange](exchange.md).
- Processing counts for [contracts](quests.md) and [gang contracts](gangs.md).
- Every finished item trains the **Engineering** [skill](skills.md). Catch-up items train it half as much. Half your
  Mining sell bonus also applies to goods.
