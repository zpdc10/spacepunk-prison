---
title: Salvage
art: items/raredrop/armored_strongbox.png
kicker: Side work
lede: While you mine you'll dig up caches, relics and blueprint fragments. Every activity also turns up scrap parts for building modules.
---

`/salvage` (or the Salvage terminal in the Exchange) opens your relic collections and the blueprint decoder.

## How often

Each block you break **by hand** has a **0.2%** chance. Blocks from area enchants (Shaped Charge, Jackhammer, Cutting
Laser) roll at 15% of that, with at most 3 finds per blast. **Salvage Sense** adds 4% to the odds per level and the
**Scavenger Rig** module doubles them.

A find picks a tier first, then something from that tier that drops on your deck. It goes to your inventory, or on the
floor if you're full.

| Tier | Share | At base odds, ~3,000 blocks an hour | Who hears |
| --- | --- | --- | --- |
| <span class="r-common">Common</span> | 55% | Several an hour | Just you |
| <span class="r-uncommon">Uncommon</span> | 28% | A couple an hour | Just you |
| <span class="r-rare">Rare</span> | 12% | About every 1.5 hours | You get a title on screen |
| <span class="r-epic">Epic</span> | 4% | About every 4 hours | The server |
| <span class="r-legendary">Legendary</span> | 0.9% | About every 18 hours | The server, with a sound |
| <span class="r-mythic">Mythic</span> | 0.1% | About every 170 hours | The server, with a sound |

## Salvage caches

Right-click to open. The Credits inside scale with **whoever opens it**: ×1.26 per grade and +50% per prestige. That
keeps a cache worth roughly the same few minutes of mining at any point, so there's no reason to hoard them. Just open
them.

| Cache | Tier | Credits at grade 1 | Tokens |
| --- | --- | --- | --- |
| Scrap Cache | Common | 250 to 500 | none |
| Sealed Supply Crate | Uncommon | 1,000 to 1,800 | 5 to 15 |
| Armored Strongbox | Rare | 3,500 to 5,500 | 25 to 60 |
| Warden's Vault Core | Epic | 15,000 to 22,000 | 150 to 300 |

## Module schematics

Blueprint fragments drop on every deck. Get enough of one rarity and **decode** them in `/salvage` to learn a random
[module](drill.md#modules-and-the-module-rig) schematic of that rarity you don't have yet. It could be a drill,
[rod](fishing.md#the-rod-rig), [weapon](guns.md#weapon-rigs) or [exo](exo-rig.md) module. Schematics are permanent:
build the module as many times as you like at the [Assembly Bench](workshop.md#the-assembly-bench).

Once you know every schematic of a rarity, its fragments build a random module of that rarity instead.

| Fragment | Drops as | Needed |
| --- | --- | --- |
| Common Module Blueprint | Uncommon | 5 |
| Rare Module Blueprint | Rare | 5 |
| Epic Module Blueprint | Epic | 5 |
| Legendary Module Blueprint | Legendary | 4 |

Everyone starts with Servo Actuator, Ore Sifter, Reel Servo, Extended Mag and Servo Greaves.

## Scrap parts

Old electronics and machine bits. They come from **every activity**, and you need them to build modules at the
Assembly Bench and to fuse Mk III to Mk V.

Parts turn up **Fried** (80%), **Working** (14%) or **Pristine** (6%). Fried ones need fixing at the
[Refurbisher](workshop.md#the-refurbisher) first. Pristine counts as working, and Mk IV and Mk V fusing needs it.

On your first run, below grade 6, you find scrap **2.5× as often** and only about 40% of it is fried. Use that window
to build your first few modules.

| Part | Tier | Found in |
| --- | --- | --- |
| Copper Wiring | Common | Every activity |
| Circuit Board | Common | Every activity |
| Capacitor | Uncommon | Every activity |
| Servo Motor | Uncommon | Every activity |
| Power Cell | Uncommon | Every activity |
| Quantum Core | Legendary | Every activity, very rarely |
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
| Daily parkour reward | Always: 2 parts per rewarded run |
| Workshop | 5% each minute your bay is processing while you're online |
| Undercroft kill | 25% per player downed |
| Smuggling | 60% per run that gets contraband out |
| Daily or weekly contract | 60% |
| Story quest step | Always |

The Scavenger Rig, Quantum Sorter and Salvage family bonus raise all of these. Parts survive prestige and can be
traded.

## Relic collections

Each deck has four relics that only drop there. **Catalog** one of each in `/salvage` to finish the set, which pays
Tokens once and adds a sell bonus for good.

| Set | Relics (uncommon, rare, epic, legendary) | Sell bonus | Tokens |
| --- | --- | --- | --- |
| Scrapyard Relics | Inmate Tag #0451, Rusted Warden Badge, Cracked Holo-Locket, Founder's Rivet | +2% | 1,500 |
| Reactor Duct Relics | Melted Valve Wheel, Coolant Engineer's Wrench, Reactor Log Chip, Glowing Fuel Pellet | +3% | 3,000 |
| Cryo Vault Relics | Frozen Dog Tag, Cryo-Pod Nameplate, Sleeper's Music Box, Perfect Ice Core | +4% | 6,000 |
| Hull Breach Relics | Void-Bleached Bolt, Spacesuit Visor Shard, Black Box Recorder, Star Chart Fragment | +5% | 12,000 |
| Core Foundry Relics | Slagged Gold Tooth, Foundry Crown Gear, Warden's Ledger Page, Neutronium Heart | +6% | 25,000 |
| Anomalies | The Warden's Master Key (mythic, any deck) | +10% | 100,000 |

All six sets add up to +30% sell price, which makes relics one of the biggest permanent bonuses in the game. Spares
sell well on the [Black Market](black-market.md).

## Related

- Rare **drill parts** are separate from salvage. They build [special drills](special-drills.md).
- Every rare drop, scrap part and cache trains the **Salvage** [skill](skills.md), whose perks raise these odds further.
