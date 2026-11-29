# Workshop (hull bays)

Every player gets a private **hull bay**: a salvaged section of hull where you place machines that turn mined ore into
goods worth more than raw ore. The choice is always between selling ore now for quick Credits, or processing it for a
bigger payout. You can also decorate your bay freely.

## Commands

| Command | What it does |
| --- | --- |
| `/workshop` (`/ws`, `/bay`, `/hullbay`) | Go to your bay (claims and builds it the first time) |
| `/ws menu` | Open the workshop menu (or right-click the lodestone terminal in the north wall) |
| `/ws open` / `/ws close` | Let visitors in, or make it private again |
| `/ws crew add <player>` / `remove` | Let someone build and use machines in your bay |

The station's Shuttle Bay has a **Workshop** airlock (warp `workshop`).

## The processing loop

Ore flows from machine to machine. Each step multiplies the value.

1. **Cargo Intake** pulls ore from your cargo hold (or your Bay Locker) and pushes it out the front.
2. **Jaw Crusher** turns ore into grit (×1.15). 30% chance of Slag Dust, which goes to your locker.
3. **Sludge Washer** turns grit into concentrate (×1.17). Needs coolant. 15% chance of Toxic Sludge.
4. **Arc Furnace** smelts concentrate into refined goods: ingots, lenses, wafers (×1.33). Runs very hot.
5. **Alloy Forge** fuses two refined goods into an alloy (×1.25). Needs coolant.
6. **Fabricator** builds components (×1.3).
7. **Depot Hatch** stores whatever reaches it in your **Bay Locker**, or a **Trade Chute** sells it automatically at
   90% of today's market price.

Machines push **out of their front**, the way you faced when you placed them (rotate them in the machine's menu).
The block in front can be another machine, or a **conveyor** line (restyled repeaters, up to 48 blocks) that ends at a
machine.

## Machines

The first of each kind costs the price below; every extra one of the same kind costs ×1.35 more.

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

Conveyors come in bundles of 16 for 800 Credits at the Machine Shop. The Decor Locker (second page) sells building
blocks for decorating.

## Power, coolant and heat

- **Power:** Slag Burners burn fuel from their input or straight from your locker, only as much as the bay needs.
  Fuel burn times: Slag Dust 4 s, stone or cobblestone 2 s, Carbon Slag 20 s, Crushed Carbon 30 s, Fuel Cell 240 s.
  **Short on power, every machine runs slower** (brownout).
- **Coolant:** pumps share coolant with every washer and forge in the bay. Short on coolant, they slow down.
- **Heat:** running machines heat up, **+35% for every running machine touching them**. Every machine sheds 3 heat
  per second, and a touching Heat Sink sheds 4 more. At **100 heat a machine jams** until it cools to 25. An Arc
  Furnace (6/s) overheats on its own without a sink.

Your bay's power, coolant and jams show on the action bar while you're inside.

## Marks and quality

Upgrade any machine in its menu:

| Mark | Speed | Power | Heat | Refined chance | Pristine chance | Cost |
| --- | --- | --- | --- | --- | --- | --- |
| Mk I | ×1.0 | ×1.0 | ×1.0 | | | (what you bought) |
| Mk II | ×1.6 | ×1.2 | ×0.9 | 15% | | 6× base cost |
| Mk III | ×2.5 | ×1.4 | ×0.8 | 30% | 6% | 30× base cost + 4 Wiring Harness + 2 Armor Plate |

Smelt, alloy and fabricate steps roll **quality**: **Refined** goods sell for ×1.35 and **Pristine** for ×1.9. Better
inputs raise the roll.

## What you can make

**Ore families** (crush, wash, smelt): Slag (slag dust only), Carbon (Graphite Rod), Copper (Copper Ingot), Steel
(Steel Ingot), Conduit (Conduit Filament), Brass (Brass Ingot), Cobalt (Cobalt Ingot), Cryo (Cryo Lens), Quartz
(Silicon Wafer), Verdant (Verdant Crystal), Void (Void Essence) and Neutronium (Neutronium Ingot). Each ore crushes
into enough units that crushing never loses value.

**Alloy Forge recipes**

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

**Fabricator recipes**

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

**Example:** Copper Scrap sells for 6 as ore. As a Copper Ingot it's worth about 10.7. A full copper and steel to
Wiring Harness chain is worth about **2.9× the raw ore**.

## The market

The **Trade Terminal** market is shared by the whole server and changes every day (midnight UTC):

- **Daily demand:** each good's price is multiplied by ×0.7 to ×1.4, the same for everyone.
- **Priority orders:** three goods a day pay **×1.5** extra.
- **Saturation:** the more the whole server sells of a good today, the less it pays:
  1 / (1 + Credits sold today / 3,000,000), never below 40%.
- Your normal grade and prestige sell multiplier applies on top.

Workshop payouts are server income, like selling ore. A running full chain adds roughly 30% to 60% to a run's income.

## The Assembly Bench

Build [drill](drill.md#3-modules-and-the-module-rig), [rod](fishing.md#the-rod-rig), [weapon](guns.md#weapon-rigs) and
[exo](exo-rig.md) modules from **schematics you know** (decode blueprint fragments in `/salvage`; everyone starts with
the five scrap-grade starters below, plus Servo Actuator, Ore Sifter, Reel Servo, Extended Mag and Servo Greaves). Each build takes goods from your **Bay Locker**,
working or pristine [scrap parts](rare-drops.md#scrap-parts) from your inventory, and Credits.

**Scrap-grade starters.** Five weak, one-cell modules made for your first hour: every player knows their schematics,
and each costs **300 Credits, 32 Slag Dust** (your first Jaw Crusher makes it) and **one common part**. Build them,
fit them, fuse two into a Mk II, and you've learned the whole system for a few hundred Credits.

| Module | Rig | Effect | Downside | Scrap part |
| --- | --- | --- | --- | --- |
| Bent Servo | Drill | +4% break speed | +10% hand heat | 1 Copper Wiring |
| Scrap Sieve | Drill | +3% ore per block | -5% Token finds | 1 Circuit Board |
| Tin Bobber | Rod | +4% bite speed | -1% fish value | 1 Copper Wiring |
| Taped Grip | Weapon | -10% recoil | -2% fire rate | 1 Copper Wiring |
| Padded Vest | Exo | +8% armor | -2% speed | 1 Circuit Board |

Every new drill comes with a free Bent Servo.

**Drill modules**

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

**Rod modules**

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

**Weapon modules**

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

**Exo modules**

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

Signature parts tie modules to activities: a Scavenger Rig needs a Sonar Array from fishing, a Thermal Recycler a Gyro
Stabilizer from parkour, a Token Condenser a Logic Chip from your own workshop.

## The Refurbisher

Repairs **fried** scrap parts into working ones, for Credits and Bay Locker goods depending on the part's tier. Each
repair has a chance to come out **Pristine** instead. Upgrade the Refurbisher in the workshop menu for better odds.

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

Expand your bay in the workshop menu. It grows around its centre, and your machines and builds stay put.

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

- Your bay runs every second **while you're online**.
- When you log back in, it **catches up on up to 4 hours** you were away, at **50% speed**.
- While you're online and the bay is processing, it has a 5% chance each minute of a **scrap part** (Logic Chips
  only come from here) and a 6% chance of a **Token find** (4 to 7, scaled
  by grade and prestige, about 20 an hour at grade 1). Offline catch-up never pays Tokens.

## How it ties into progression

- Bays, machines and everything in your locker **survive prestige**, so a bay you build is yours for good.
- The workshop builds every drill, rod, weapon and exo module (Assembly Bench) and repairs the scrap parts they need (Refurbisher).
- Processed goods are worth trading on the [Black Market](black-market.md).
- Processing counts for [contracts](quests.md) and [gang contracts](gangs.md) (goods processed).
- **Engineering skill:** every item your machines finish trains Engineering (half during offline catch-up), and so do the Assembly Bench and Refurbisher. Its perks cool your machines, raise Refined chances, grow the locker and more. See [Skills](skills.md). Half of your Mining sell bonus also applies to workshop goods.
