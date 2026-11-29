---
title: Workshop
art: items/workshop/goods/cobalt_ingot.png
kicker: Side work
lede: Your own hull bay. Chain machines together to turn ore into goods worth up to 3× what raw ore sells for.
---

Every player gets a private bay. The question it asks is always the same: sell ore now, or process it and sell it for
more later? Bays, machines and everything in the locker survive prestige, so whatever you build is yours for good.

## Commands

| Command | Does |
| --- | --- |
| `/workshop` (`/ws`, `/bay`, `/hullbay`) | Go to your bay (claims and builds it the first time) |
| `/ws menu` | Open the workshop menu (or right-click the lodestone terminal in the north wall) |
| `/ws open` / `/ws close` | Let visitors in, or make it private again |
| `/ws crew add <player>` / `remove` | Let someone build and use machines in your bay |

There's also a **Workshop** airlock in the Shuttle Bay.

## How a line works

Ore moves from machine to machine, and each step multiplies its value.

1. **Cargo Intake** pulls ore from your cargo hold (or your Bay Locker) and pushes it out the front.
2. **Jaw Crusher** turns ore into grit (×1.15). 30% chance of Slag Dust, which goes to your locker.
3. **Sludge Washer** turns grit into concentrate (×1.17). Needs coolant. 15% chance of Toxic Sludge.
4. **Arc Furnace** smelts concentrate into refined goods: ingots, lenses, wafers (×1.33). Runs very hot.
5. **Alloy Forge** fuses two refined goods into an alloy (×1.25). Needs coolant.
6. **Fabricator** builds components (×1.3).
7. **Depot Hatch** stores whatever reaches it in your **Bay Locker**, or a **Trade Chute** sells it automatically at
   90% of today's market price.

Machines push **out of their front**, which is the way you were facing when you placed them (you can rotate them in
their menu). The front can touch the next machine directly, or feed a **conveyor** line (up to 48 blocks) that ends
at one.

!!! tip "Your first line"
    Cargo Intake → Jaw Crusher → Depot Hatch, plus a Slag Burner anywhere in the bay for power. It burns fuel
    straight from your locker, and the Crusher's Slag Dust lands there. That's 8,000 Credits of machines at
    grade 1, and the same Slag Dust is what the starter modules at the Assembly Bench are made of.

## Machines

The first of each costs the price below. Each extra copy of the same machine costs 1.35× the last.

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

Conveyors are 800 Credits for 16 at the Machine Shop. The Decor Locker on its second page sells building blocks, and
you can decorate the bay however you like.

## Power, coolant and heat

**Power.** Slag Burners burn fuel from their input or straight from your locker, and only as much as the bay needs.
Slag Dust lasts 4 s, stone or cobble 2 s, Carbon Slag 20 s, Crushed Carbon 30 s, a Fuel Cell 240 s. If you're short on
power, every machine slows down.

**Coolant.** Pumps feed every washer and forge in the bay. Short on coolant, those slow down.

**Heat.** Running machines heat up, **35% faster for each running machine touching them**. Each sheds 3 heat a second
on its own, and a touching Heat Sink takes 4 more. At **100 heat a machine jams** until it cools to 25. An Arc Furnace
makes 6 a second, so it will jam on its own: give it a Heat Sink.

While you're in the bay the action bar shows power, coolant and any jams.

## Marks and quality

Upgrade a machine from its menu:

| Mark | Speed | Power | Heat | Refined chance | Pristine chance | Cost |
| --- | --- | --- | --- | --- | --- | --- |
| Mk I | ×1.0 | ×1.0 | ×1.0 | | | (what you bought) |
| Mk II | ×1.6 | ×1.2 | ×0.9 | 15% | | 6× base cost |
| Mk III | ×2.5 | ×1.4 | ×0.8 | 30% | 6% | 30× base cost + 4 Wiring Harness + 2 Armor Plate |

Smelting, alloying and fabricating roll **quality**. **Refined** sells for 1.35×, **Pristine** for 1.9×, and better
inputs make better rolls.

## What you can make

Every ore belongs to a family, and crush → wash → smelt turns it into that family's refined good:

| Family | Refined good | | Family | Refined good |
| --- | --- | --- | --- | --- |
| Carbon | Graphite Rod | | Cobalt | <img class="px" src="../../img/items/workshop/goods/cobalt_ingot.png" alt=""> Cobalt Ingot |
| Copper | Copper Ingot | | Cryo | Cryo Lens |
| Steel | Steel Ingot | | Quartz | <img class="px" src="../../img/items/workshop/goods/silicon_wafer.png" alt=""> Silicon Wafer |
| Conduit | Conduit Filament | | Verdant | Verdant Crystal |
| Brass | Brass Ingot | | Void | Void Essence |
| Slag | Slag Dust only | | Neutronium | Neutronium Ingot |

Ore crushes into enough units that crushing never loses value.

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

**What it's worth:** Copper Scrap sells for 6 as ore and about 10.7 as a Copper Ingot. Take copper and steel all the
way to Wiring Harness and you get about **2.9× the raw ore value**.

## The market

Goods sell at the **Trade Terminal**. Prices are shared by everyone and reroll every day at midnight UTC:

- Each good gets a daily demand multiplier between 0.7× and 1.4×.
- Three goods a day are **priority orders** and pay 1.5× on top.
- The more the server sells of one good today, the less it pays: 1 / (1 + Credits sold today / 3,000,000), never
  below 40%. If everyone's dumping Wiring Harnesses, make something else.
- Your usual grade and prestige multiplier applies too.

It counts as income, same as ore. A full chain running through a run adds roughly 30% to 60% to what you'd make
from ore alone.

## The Assembly Bench

Builds [drill](drill.md#modules-and-the-module-rig), [rod](fishing.md#the-rod-rig), [weapon](guns.md#weapon-rigs)
and [exo](exo-rig.md) modules from **schematics you know**. You learn schematics by decoding blueprint fragments in
`/salvage`. Each build takes goods from your **Bay Locker**, working or pristine [scrap parts](rare-drops.md#scrap-parts)
from your inventory, and Credits.

Everyone starts knowing Servo Actuator, Ore Sifter, Reel Servo, Extended Mag and Servo Greaves, plus five
**scrap-grade starters**: weak one-cell modules that cost **300 Credits, 32 Slag Dust** and **one common part** each.
Build a couple, fit them, fuse two into a Mk II, and you've learned the whole module system for pocket change.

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

Some parts only come from one activity, which is why the good modules send you around the station: a Scavenger Rig
needs a Sonar Array from fishing, a Thermal Recycler a Gyro Stabilizer from parkour, a Token Condenser Logic Chips
from your own bay.

## The Refurbisher

Fixes **fried** scrap parts for Credits and locker goods. Some repairs come out **Pristine**, and upgrading the
Refurbisher in the workshop menu improves the odds.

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

Expand from the workshop menu. The bay grows out from its centre and nothing you've built moves.

| Level | Size | Height | Machines | Locker | Cost | Grade |
| --- | --- | --- | --- | --- | --- | --- |
| 0 | 11×11 | 6 | 6 | 2,000 | Free | 1 |
| 1 | 15×15 | 7 | 10 | 5,000 | 30K Credits | 3 |
| 2 | 21×21 | 8 | 16 | 12,000 | 400K Credits | 8 |
| 3 | 27×27 | 9 | 24 | 30,000 | 5M Credits + <span class="cur shards">10 Shards</span> | 12 |
| 4 | 35×35 | 10 | 34 | 75,000 | 60M Credits + <span class="cur shards">40 Shards</span> | 18 |
| 5 | 45×45 | 12 | 48 | 200,000 | 400M Credits + <span class="cur shards">120 Shards</span> | 22 |

Conveyors don't count toward the machine limit.

## Online and offline

The bay runs **while you're online**. When you log back in it **catches up on up to 4 hours** you were away, at half
speed.

While you're online and it's working, each minute has a 5% chance of a **scrap part** (the only source of Logic Chips)
and a 6% chance of a **Token find** (4 to 7, scaled; about 20 an hour at grade 1). Catch-up time doesn't pay Tokens.

## Also

- Processed goods trade well on the [Black Market](black-market.md) and the [Commodity Exchange](exchange.md).
- Processing counts for [contracts](quests.md) and [gang contracts](gangs.md).
- Every finished item trains **Engineering** ([skills](skills.md)), half as much during catch-up. Half your Mining sell
  bonus applies to goods too.
