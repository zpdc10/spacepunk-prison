---
title: Salvage
art: items/raredrop/armored_strongbox.png
kicker: Side work
lede: Mining finds salvage caches, relics and blueprint fragments. Every activity also finds scrap parts, which you use to build modules.
---

`/salvage` or the Salvage terminal in the Exchange opens your relic collections and the blueprint decoder.

## Drop chance

Each block you break **by hand** has a **0.2%** chance to find salvage. Blocks broken by Shaped Charge, Jackhammer and
Cutting Laser have 15% of that chance, and one blast finds at most 3 items. Each level of **Salvage Sense** adds 4% to
the chance. The **Scavenger Rig** module doubles it.

The game picks a tier first. Then it picks an item of that tier from your deck's list. The item goes into your
inventory. If your inventory is full, it drops at your feet, glows, and only you can pick it up.

| Tier | Share | At base odds, ~3,000 blocks an hour | Who hears |
| --- | --- | --- | --- |
| <span class="r-common">Common</span> | 55% | Several an hour | Only you |
| <span class="r-uncommon">Uncommon</span> | 28% | Two or three an hour | Only you |
| <span class="r-rare">Rare</span> | 12% | About every 1.5 hours | You get a title on screen |
| <span class="r-epic">Epic</span> | 4% | About every 4 hours | The server |
| <span class="r-legendary">Legendary</span> | 0.9% | About every 18 hours | The server, with a sound |
| <span class="r-mythic">Mythic</span> | 0.1% | About every 170 hours | The server, with a sound |

## Salvage caches

Right-click a cache to open it. The Credits inside depend on the grade and prestige of **the player who opens it**.
They rise 1.26 times per grade and 50% per prestige. A cache pays about the same as a few minutes of mining at any
grade, so keeping caches to open later gains nothing.

| Cache | Tier | Credits at grade 1 | Tokens |
| --- | --- | --- | --- |
| Scrap Cache | Common | 250 to 500 | none |
| Sealed Supply Crate | Uncommon | 1,000 to 1,800 | 5 to 15 |
| Armored Strongbox | Rare | 3,500 to 5,500 | 25 to 60 |
| Warden's Vault Core | Epic | 15,000 to 22,000 | 150 to 300 |

## Module schematics

Blueprint fragments drop on every deck. When you have enough fragments of one rarity, **decode** them in `/salvage`.
You learn a random [module](drill.md#modules-and-the-module-rig) schematic of that rarity that you don't know yet.
It can be a drill, [rod](fishing.md#the-rod-rig), [weapon](guns.md#weapon-rigs) or [exo](exo-rig.md) module. You keep
a schematic forever. Build its module as many times as you want at the
[Assembly Bench](workshop.md#the-assembly-bench).

After you know every schematic of a rarity, decoding its fragments gives you a random module of that rarity.

| Fragment | Drops as | Needed |
| --- | --- | --- |
| Common Module Blueprint | Uncommon | 5 |
| Rare Module Blueprint | Rare | 5 |
| Epic Module Blueprint | Epic | 5 |
| Legendary Module Blueprint | Legendary | 4 |

Every player starts with the Servo Actuator, Ore Sifter, Reel Servo, Extended Mag and Servo Greaves schematics.

## Scrap parts

Scrap parts are old electronics and machine parts. **Every activity** finds them. You need them to build modules at
the Assembly Bench and to fuse modules to Mk III, Mk IV and Mk V.

A part is **Fried** 80% of the time, **Working** 14% and **Pristine** 6%. Repair fried parts at the
[Refurbisher](workshop.md#the-refurbisher) before you use them. A pristine part also counts as working. Fusing to Mk IV
or Mk V needs pristine parts.

On your first run, below grade 6, you find scrap parts **2.5 times as often**, and only about 40% are fried. This is
the cheapest time to build your first modules.

| Part | Tier | Found in |
| --- | --- | --- |
| Copper Wiring | Common | Every activity |
| Circuit Board | Common | Every activity |
| Capacitor | Uncommon | Every activity |
| Servo Motor | Uncommon | Every activity |
| Power Cell | Uncommon | Every activity |
| Quantum Core | Legendary | Every activity, at a very low chance |
| Seismic Sensor | Rare | Mining only |
| Sonar Array | Rare | Fishing and sea creatures only |
| Gyro Stabilizer | Rare | Daily parkour only |
| Logic Chip | Rare | Workshop only |
| Military Relay | Epic | Undercroft kills and smuggling only |
| Encrypted Data Core | Epic | Contracts and story quests only |

| Activity | Chance |
| --- | --- |
| Mining | 0.1% per hand-broken block (about 3 to 4 an hour) |
| Fishing | 5% per catch |
| Sea creature kill | 30% |
| Daily parkour reward | 2 parts on every rewarded run |
| Workshop | 5% each minute your bay is processing while you're online |
| Undercroft kill | 25% per player downed |
| Smuggling | 60% per run that gets contraband out |
| Daily or weekly contract | 60% |
| Story quest step | Always |

The Scavenger Rig, the Quantum Sorter and the Salvage family bonus raise all of these chances. You can trade scrap
parts, and prestige doesn't remove them.

## Relic collections

Each deck has four relics that only drop on that deck. **Catalog** one of each in `/salvage` to finish the set. A
finished set pays Tokens once and adds a permanent sell bonus.

| Set | Relics (uncommon, rare, epic, legendary) | Sell bonus | Tokens |
| --- | --- | --- | --- |
| Scrapyard Relics | Inmate Tag #0451, Rusted Warden Badge, Cracked Holo-Locket, Founder's Rivet | +2% | 1,500 |
| Reactor Duct Relics | Melted Valve Wheel, Coolant Engineer's Wrench, Reactor Log Chip, Glowing Fuel Pellet | +3% | 3,000 |
| Cryo Vault Relics | Frozen Dog Tag, Cryo-Pod Nameplate, Sleeper's Music Box, Perfect Ice Core | +4% | 6,000 |
| Hull Breach Relics | Void-Bleached Bolt, Spacesuit Visor Shard, Black Box Recorder, Star Chart Fragment | +5% | 12,000 |
| Core Foundry Relics | Slagged Gold Tooth, Foundry Crown Gear, Warden's Ledger Page, Neutronium Heart | +6% | 25,000 |
| Anomalies | The Warden's Master Key (mythic, any deck) | +10% | 100,000 |

All six sets add +30% to your sell price. That is one of the largest permanent bonuses in the game. You can sell
spare relics on the [Black Market](black-market.md).

## Drill parts and the Salvage skill

- Rare **drill parts** are a different drop. They build [special drills](special-drills.md).
- Every rare drop, scrap part and cache trains the **Salvage** [skill](skills.md). Its perks raise these chances.
