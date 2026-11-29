# Special drills

Your drill has always been one drill that you upgrade. Special drills add a second way to grow it: **find rare drill
parts, build a whole new drill at the Drill Forge, and discover what it can really do by using it.**

A special drill doesn't replace your upgrades. Your **frame, enchants and Module Rig stay yours** whatever drill is
installed. The special drill swaps the drill's look and name and adds its own **traits**, a **signature effect** and
**hidden quirks** on top.

## Commands

| Command | What it does |
| --- | --- |
| `/forge` (`/drillforge`, `/hangar`) | Open the Drill Forge: designs, your drill parts, your hangar |
| Drill bay → **Drill Forge** button | Same thing, from the drill bay |

## Drill parts

Parts are rare finds, about as rare as a pristine scrap part. Each comes from one activity, so building the better
drills takes you all over the station. The forge shows a part as **???** with a hint until you've held one.

| Part | Tier | Where it drops | Chance |
| --- | --- | --- | --- |
| Chewed Gearbox | Rare | Mining in the Scrapyard (deck 1) | 0.012% per hand-broken block on its deck (× your rare drop odds), roughly one every 3 hours of mining |
| Reactor Feed Coil | Rare | Mining in the Reactor Ducts (deck 2) | 0.012% per hand-broken block on its deck (× your rare drop odds), roughly one every 3 hours of mining |
| Cryo Lattice | Epic | Mining in the Cryo Vaults (deck 3) | 0.012% per hand-broken block on its deck (× your rare drop odds), roughly one every 3 hours of mining |
| Void-Ground Lens | Epic | Mining in the Hull Breach (deck 4) | 0.012% per hand-broken block on its deck (× your rare drop odds), roughly one every 3 hours of mining |
| Slag Heart | Legendary | Mining in the Core Foundry (deck 5) | 0.012% per hand-broken block on its deck (× your rare drop odds), roughly one every 3 hours of mining |
| Gyro Spindle | Rare | Maintenance runs | 15% per maintenance run |
| Surge Capacitor | Rare | Mine events | 20% per mine event you take part in |
| Deep-Water Pressure Seal | Rare | Fishing | 0.4% per fish or treasure |
| Abyssal Gland | Epic | Sea creatures | 4% per sea creature |
| Contraband Coil | Epic | Smuggling | 12% per smuggling run |
| Warden Servo | Legendary | Undercroft kills | 6% per fighter downed |
| Requisition Seal | Epic | Contracts | 10% per contract finished |

Parts are normal items: trade them with `/trade` or sell them on the [Black Market](black-market.md). They're kept
through prestige. Salvage Sense and the Scavenger Rig raise the odds of mining parts.

## The designs

Build one at the forge with the parts, some [scrap parts](rare-drops.md#scrap-parts) (working or pristine) and
<span class="cur tokens">Tokens</span>. A new drill is installed straight away.

| Drill | Needs | Parts | Scrap | Tokens | Traits | Signature |
| --- | --- | --- | --- | --- | --- | --- |
| **Scrapjaw** | grade 4 | 2× Chewed Gearbox, 1× Gyro Spindle | 4× Copper Wiring, 2× Servo Motor | 1,500 | +10% break speed, -5% ore per block | **Chew**: Every 60th block: chews a 3-wide tunnel 4 blocks ahead |
| **Magma Bore** | grade 8 | 2× Reactor Feed Coil, 1× Surge Capacitor | 3× Capacitor, 2× Power Cell | 6,000 | +6% sell price, -15% heat limit | **Meltdown**: Overheating erupts: blasts a radius-4 sphere where you're drilling |
| **Cryo Auger** | grade 12 | 2× Cryo Lattice, 1× Deep-Water Pressure Seal, 1× Gyro Spindle | 4× Capacitor, 6× Copper Wiring | 15,000 | -40% heat from hand mining, -8% break speed | **Flash Freeze**: A perfect vent shatters a radius-5 sphere where you're drilling |
| **Tidebreaker** | grade 15 | 2× Deep-Water Pressure Seal, 1× Abyssal Gland, 1× Surge Capacitor | 1× Sonar Array, 3× Servo Motor, 2× Power Cell | 25,000 | +25% scrap part finds, +10% rare drop odds, -5% break speed | **Undertow**: 3% per block: the floor collapses, a column 8 deep |
| **Void Lance** | Industrial frame | 2× Void-Ground Lens, 1× Abyssal Gland, 1× Contraband Coil | 1× Quantum Core, 6× Capacitor, 6× Circuit Board | 60,000 | +50% Cutting Laser length, +25% Cutting Laser chance, -8% Token finds | **Rift**: 0.8% per block: tears a radius-3 void pocket 6 blocks ahead |
| **Warden's Breaker** | Industrial frame, prestige 3 | 1× Slag Heart, 2× Warden Servo, 2× Requisition Seal, 1× Void-Ground Lens | 2× Quantum Core, 3× Military Relay, 2× Data Core | 200,000 | +12% ore per block, +30% Jackhammer chance, -10% heat limit | **Lockdown**: Every 400th block: clears the whole layer |

## Hidden quirks and flaws

Every build rolls **2 hidden quirks** from that design's own pool plus a shared pool, and has a **35% chance of a
flaw** on top. Two drills of the same design can play very differently.

- Hidden quirks show on the drill as **???** with a hint, like *"It purrs when it's running hot."*
- A triggered quirk is revealed the first time it happens: a title pops up and the drill's tooltip fills in.
- A passive quirk (a plain stat change) works from day one but only reveals itself after you've drilled a while
  with it (800 to 2,500 blocks).
- Quirks can depend on heat, your deck, sneaking, being in the air, how deep in the pit you are, how many players
  share the pit, a running [mine event](mining-skill.md), Black Sites, or venting and overheating.
- The forge keeps a **codex** of every quirk you've ever discovered, per design.

Some hints are vague on purpose. Part of the fun is working out what wakes a quirk up.

## The hangar

The hangar holds up to **6** built drills plus your stock drill. In the forge:

| Click | What it does |
| --- | --- |
| Click a drill | Install it (or click the stock drill to go back) |
| Shift + left-click | **Re-tune**: reroll every quirk and flaw. Costs 25% of the design's Tokens and one of its first part |
| Shift + right-click twice | **Dismantle**: get back half of its drill parts (at least 1 of each). Scrap and Tokens are lost |

Built drills stay in your hangar and are kept through prestige. They can't be traded; their parts can.

## Tips

- The **Scrapjaw** is reachable early: Scrapyard mining plus a maintenance run or two.
- Drill skins from prestige milestones still win the look if you've equipped one. Unequip it to show off your build.
- Effects that blast blocks (spheres, tunnels, columns, layers) count like enchant breaks: they fill your cargo hold
  and roll Tokens at the reduced enchant rate.
