---
title: Fishing
art: items/fish/nebula_koi.png
kicker: Side work
lede: Five pools, 40 fish, sea creatures and a rod you level up. A real second income, and the only way to get Scales.
---

Fish sell for <span class="cur credits">Credits</span> or gut for <span class="cur scales">Scales</span>, which pay
for better rods. It never touches your cargo hold, it trains its own skill, and it's the only place Scales come from.

## Commands

| Command | Does |
| --- | --- |
| `/waters [pool]` (`/pools`) | Travel to the fishing world or a specific pool |
| `/fish` (`/fishing`) | Fish Market, bait shop, collections and leaderboards |
| `/rod` | Get your rod back, or open the rod bay |

The **Fishing** airlock in the Shuttle Bay goes there too, and every pool is a warp (`fishing`, `fishing-<pool>`).

## Where to fish

Fishing has its own world, the **station waters**. You land at the **Bilge Hub**: Fish Market, the weekly
biggest-catch board and the top anglers board. The five pools are separate sealed modules, so you can't walk between
them. Use the **Dock Terminal** (at the hub and on every pool's pad), `/waters <pool>` or the Shuttle Board. Each pool
has its own little Fish Market kiosk.

| Pool | Deck | Opens at | Fish value |
| --- | --- | --- | --- |
| Scrapyard Runoff | Scrapyard | Grade 1 | ×1.0 |
| Sludge Tanks | Reactor Ducts | Grade 6 | ×1.1 |
| Frozen Pools | Cryo Vaults | Grade 11 | ×1.2 |
| Breach Flood | Hull Breach | Grade 16 | ×1.3 |
| Quench Tanks | Core Foundry | Grade 21 | ×1.4 |

The waters are safe. No PvP, no hunger, no mobs except the ones you hook.

## Catching a fish

Cast, and a bite comes in 5 to 15 seconds (Lure Speed, bait and lures cut that by up to 75%). When the **action bar
flashes**, right-click to hook it.

There's a 3.5% chance it's a **sea creature**. Otherwise it's a **fish** (85%), **junk** (12%) or **treasure** (3%).
Fish roll a rarity, then a species of that rarity from the pool you're in.

| Rarity | Chance (of fish) | Fishing XP | Scales when gutted |
| --- | --- | --- | --- |
| Common | 64% | 3 | 1 |
| Uncommon | 24% | 8 | 3 |
| Rare | 9% | 20 | 8 |
| Epic | 2.6% | 60 | 25 |
| Legendary | 0.4% | 250 | 100 |

Commons and junk come straight in. Anything better **fights** (see below).

Every catch also has a **3% chance of a Token find**, 4 to 7 scaled by grade and prestige. That's about 25 an hour at
grade 1.

## Reeling in

During a fight your **XP bar is the line tension** and the **level number is how close you are** to landing it.

**Hold sneak** to pull the tension up and let go to ease off, while the fish yanks it around. Keep it in the **middle
band, 30% to 70%**, and the catch climbs toward 100. Outside the band it slips back toward 0, and at 0 the fish is
gone. The boss bar says REELING, TOO TIGHT or TOO SLACK so you don't have to stare at the numbers.

Rarer fish pull harder and less predictably, and the band shrinks: 30% wide for uncommon down to 18% for legendary.
**Steady Hands** widens it. **Line Strength** slows the slide when you lose it.

Your real XP comes back when the fight ends.

## What you catch

Fish go to your inventory, and anything that doesn't fit goes to your **cooler**. Every fish rolls a **weight**, and
heavy ones are rare. **Legendaries** come as one-off trophies with their weight on them, and the server hears about
it.

**Treasure:** a Scale Cache (8 to 30 Scales), Waterlogged Scrip (60 to 200 Credits), a Token Pouch (20 to 50 Tokens at
grade 1, scaled), bait crates, lost lures, or once in a long while a **Sealed Module Case** with a Magnet Coil or
Scavenger Rig inside.

**Junk** (bolts, cable, rations, visors, dead cells) sells for 1 to 3 Credits and guts for nothing.

Each catch also has a 5% chance of a [scrap part](rare-drops.md#scrap-parts), and each sea creature kill 30%. Sonar
Arrays only come from fishing.

## Selling or gutting

At the Fish Market, every fish is either **sold** for Credits or **gutted** for Scales. You need Scales for rods and
rod enchants, so early on gut your commons and sell the rest.

Sale price = base value × 1.2584^(grade − 1) × the pool's multiplier × your fishing bonuses (level, Fillet, lures,
collections) × your normal sell multiplier. The grade part stops at the pool's top grade, so fishing the Scrapyard
Runoff at grade 20 pays like grade 5. Fish money counts as income, same as ore.

## Sea creatures

Each pool has three: a common, an uncommon and a rare **boss**. A creature only goes after the angler who hooked it,
and only that angler can hurt it. Kills pay Scales, Credits, fishing XP and sometimes a lure or bait. If you don't kill
it within 90 seconds, or you leave, it sinks back down.

**Harpoon** adds rod damage against them. **Chum Sense** and the Siren Lure make them show up more, up to 30% of bites.
Boss kills get announced.

## Fish and creatures by pool

### Scrapyard Runoff (grade 1+, value ×1.0)

*Oily runoff from the scrap presses. Things live in it anyway.*

| Fish | Rarity | Base value | Weight |
| --- | --- | --- | --- |
| <img class="px" src="../../img/items/fish/rust_minnow.png" alt=""> Rust Minnow | Common | 6 | 0.1 to 0.6 kg |
| <img class="px" src="../../img/items/fish/oilgill.png" alt=""> Oilgill | Common | 7 | 0.3 to 1.4 kg |
| <img class="px" src="../../img/items/fish/bolt_carp.png" alt=""> Bolt Carp | Common | 8 | 0.8 to 3 kg |
| <img class="px" src="../../img/items/fish/scrap_pike.png" alt=""> Scrap Pike | Uncommon | 20 | 1.5 to 6 kg |
| <img class="px" src="../../img/items/fish/rivet_eel.png" alt=""> Rivet Eel | Uncommon | 22 | 1 to 4.5 kg |
| <img class="px" src="../../img/items/fish/tinplate_bass.png" alt=""> Tinplate Bass | Rare | 60 | 2.5 to 9 kg |
| <img class="px" src="../../img/items/fish/gearback_gar.png" alt=""> Gearback Gar | Epic | 200 | 6 to 22 kg |
| <img class="px" src="../../img/items/fish/bilge_king.png" alt=""> The Bilge King | Legendary | 1200 | 30 to 95 kg |

| Sea creature | Level | Health | Scales | Credits |
| --- | --- | --- | --- | --- |
| Bilge Rat | 2 | 18 | 3 to 8 | 10 to 30 |
| Drowned Scrapper | 5 | 40 | 6 to 15 | 25 to 60 |
| Rust Leviathan (boss, announced) | 10 | 120 | 30 to 60 | 120 to 250 |

### Sludge Tanks (grade 6+, value ×1.1)

*Reactor coolant gone thick and green. Don't drink it.*

| Fish | Rarity | Base value | Weight |
| --- | --- | --- | --- |
| <img class="px" src="../../img/items/fish/glowfry.png" alt=""> Glowfry | Common | 6 | 0.1 to 0.5 kg |
| <img class="px" src="../../img/items/fish/sludge_puffer.png" alt=""> Sludge Puffer | Common | 7 | 0.4 to 1.8 kg |
| <img class="px" src="../../img/items/fish/duct_perch.png" alt=""> Duct Perch | Common | 8 | 0.7 to 2.6 kg |
| <img class="px" src="../../img/items/fish/isotope_trout.png" alt=""> Isotope Trout | Uncommon | 20 | 1.2 to 5 kg |
| <img class="px" src="../../img/items/fish/coolant_catfish.png" alt=""> Coolant Catfish | Uncommon | 22 | 2 to 8 kg |
| <img class="px" src="../../img/items/fish/fission_ray.png" alt=""> Fission Ray | Rare | 60 | 3 to 12 kg |
| <img class="px" src="../../img/items/fish/meltdown_mackerel.png" alt=""> Meltdown Mackerel | Epic | 200 | 5 to 20 kg |
| <img class="px" src="../../img/items/fish/halflife_sturgeon.png" alt=""> The Half-Life Sturgeon | Legendary | 1200 | 40 to 130 kg |

| Sea creature | Level | Health | Scales | Credits |
| --- | --- | --- | --- | --- |
| Sludge Blob | 12 | 70 | 8 to 18 | 30 to 70 |
| Duct Eel | 15 | 90 | 10 to 24 | 40 to 90 |
| Reactor Wyrm (boss, announced) | 20 | 260 | 50 to 100 | 200 to 400 |

### Frozen Pools (grade 11+, value ×1.2)

*Thawed stasis fluid. Some of the fish were frozen on purpose.*

| Fish | Rarity | Base value | Weight |
| --- | --- | --- | --- |
| <img class="px" src="../../img/items/fish/frostfin.png" alt=""> Frostfin | Common | 6 | 0.2 to 0.8 kg |
| <img class="px" src="../../img/items/fish/cryo_shrimp.png" alt=""> Cryo Shrimp | Common | 7 | 0.1 to 0.4 kg |
| <img class="px" src="../../img/items/fish/icebreaker_cod.png" alt=""> Icebreaker Cod | Common | 8 | 1 to 3.5 kg |
| <img class="px" src="../../img/items/fish/glacial_char.png" alt=""> Glacial Char | Uncommon | 20 | 1.5 to 6 kg |
| <img class="px" src="../../img/items/fish/stasis_eel.png" alt=""> Stasis Eel | Uncommon | 22 | 1 to 5 kg |
| <img class="px" src="../../img/items/fish/hoarfrost_salmon.png" alt=""> Hoarfrost Salmon | Rare | 60 | 3 to 11 kg |
| <img class="px" src="../../img/items/fish/zero_pike.png" alt=""> Absolute Zero Pike | Epic | 200 | 6 to 24 kg |
| <img class="px" src="../../img/items/fish/the_sleeper.png" alt=""> The Sleeper | Legendary | 1200 | 50 to 160 kg |

| Sea creature | Level | Health | Scales | Credits |
| --- | --- | --- | --- | --- |
| Frostbitten Diver | 22 | 110 | 14 to 30 | 50 to 110 |
| Cryo Warden | 26 | 160 | 18 to 40 | 70 to 150 |
| Stasis Horror (boss, announced) | 32 | 420 | 80 to 160 | 300 to 600 |

### Breach Flood (grade 16+, value ×1.3)

*Seawater from somewhere that isn't here, leaking through the hull.*

| Fish | Rarity | Base value | Weight |
| --- | --- | --- | --- |
| <img class="px" src="../../img/items/fish/vacuum_sprat.png" alt=""> Vacuum Sprat | Common | 6 | 0.1 to 0.5 kg |
| <img class="px" src="../../img/items/fish/hullsucker.png" alt=""> Hullsucker | Common | 7 | 0.5 to 2 kg |
| <img class="px" src="../../img/items/fish/static_goby.png" alt=""> Static Goby | Common | 8 | 0.6 to 2.4 kg |
| <img class="px" src="../../img/items/fish/starlight_tetra.png" alt=""> Starlight Tetra | Uncommon | 20 | 0.4 to 2 kg |
| <img class="px" src="../../img/items/fish/void_carp.png" alt=""> Void Carp | Uncommon | 22 | 2 to 8 kg |
| <img class="px" src="../../img/items/fish/horizon_angler.png" alt=""> Event Horizon Angler | Rare | 60 | 4 to 14 kg |
| <img class="px" src="../../img/items/fish/nebula_koi.png" alt=""> Nebula Koi | Epic | 200 | 5 to 18 kg |
| <img class="px" src="../../img/items/fish/thing_outside.png" alt=""> The Thing Outside | Legendary | 1200 | 60 to 200 kg |

| Sea creature | Level | Health | Scales | Credits |
| --- | --- | --- | --- | --- |
| Void Lurker | 34 | 140 | 20 to 44 | 80 to 160 |
| Hull Breacher | 38 | 220 | 26 to 56 | 100 to 220 |
| The Thing Below (boss, announced) | 44 | 640 | 120 to 240 | 450 to 900 |

### Quench Tanks (grade 21+, value ×1.4)

*Where the foundry cools its castings. The water never stops boiling.*

| Fish | Rarity | Base value | Weight |
| --- | --- | --- | --- |
| <img class="px" src="../../img/items/fish/slagfish.png" alt=""> Slagfish | Common | 6 | 0.3 to 1.2 kg |
| <img class="px" src="../../img/items/fish/ember_tetra.png" alt=""> Ember Tetra | Common | 7 | 0.1 to 0.5 kg |
| <img class="px" src="../../img/items/fish/quench_loach.png" alt=""> Quench Loach | Common | 8 | 0.8 to 3 kg |
| <img class="px" src="../../img/items/fish/forgeback_snapper.png" alt=""> Forgeback Snapper | Uncommon | 20 | 2 to 7 kg |
| <img class="px" src="../../img/items/fish/molten_arowana.png" alt=""> Molten Arowana | Uncommon | 22 | 2.5 to 9 kg |
| <img class="px" src="../../img/items/fish/neutronium_barracuda.png" alt=""> Neutronium Barracuda | Rare | 60 | 8 to 30 kg |
| <img class="px" src="../../img/items/fish/sunforged_marlin.png" alt=""> Sunforged Marlin | Epic | 200 | 10 to 40 kg |
| <img class="px" src="../../img/items/fish/foundry_heart.png" alt=""> The Foundry Heart | Legendary | 1200 | 80 to 260 kg |

| Sea creature | Level | Health | Scales | Credits |
| --- | --- | --- | --- | --- |
| Slag Ooze | 46 | 260 | 30 to 64 | 120 to 260 |
| Cinder Knight | 50 | 340 | 40 to 80 | 160 to 320 |
| Foundry Titan (boss, announced) | 60 | 900 | 180 to 360 | 700 to 1400 |

## Your rod

You get a **soulbound rod** on your first visit. <kbd>Shift</kbd> + left-click it, or type `/rod`, to open the
**rod bay**. `/rod` also gives it back if you've lost track of it.

### Rod tiers

| Tier | Fishing level | Cost | Enchant cap | Lure slots |
| --- | --- | --- | --- | --- |
| <img class="px" src="../../img/items/rod/bent_wire.png" alt=""> Bent Wire Rod | 1 | Free | 10 | 1 |
| <img class="px" src="../../img/items/rod/scrap_spinner.png" alt=""> Scrap Spinner | 8 | 800 Scales | 20 | 1 |
| <img class="px" src="../../img/items/rod/carbon_line.png" alt=""> Carbon Line | 18 | 6,000 Scales | 35 | 2 |
| <img class="px" src="../../img/items/rod/mag_rail.png" alt=""> Mag-Rail Rod | 30 | 30,000 Scales | 50 | 2 |
| <img class="px" src="../../img/items/rod/void_angler.png" alt=""> Void Angler | 42 | 140,000 Scales | 75 | 3 |

### Rod enchants (Scales)

Level N costs base × 1.09^(N−1) Scales.

| Enchant | Per level | Level 1 cost |
| --- | --- | --- |
| Lure Speed | Bites 1% sooner | 8 |
| Double Catch | +0.4% chance to land two fish | 15 |
| Angler's Eye | Rarer fish bite more often (+1.2%) | 14 |
| Treasure Luck | More treasure, less junk (+3%) | 12 |
| Chum Sense | Sea creatures surface more often (+2%) | 10 |
| Steady Hands | Wider reel-in zone | 9 |
| Line Strength | Progress drains slower (+0.8%) | 9 |
| Harpoon | +0.5 damage to sea creatures | 10 |
| Fillet | Fish sell for +1% more | 12 |

### The Rod Rig

The rod has its own module grid that works like the drill's [Module Rig](drill.md#modules-and-the-module-rig):
shapes, families, placement rules, hidden combos, Mk I to Mk V. Open it with `/rig rod` or the **Rod Rig** button in
the rod bay. It grows with the rod:

| Rod tier | Rod Rig |
| --- | --- |
| Bent Wire Rod | 2×1 |
| Scrap Spinner | 2×2 |
| Carbon Line | 3×2 |
| Mag-Rail Rod | 3×3, 1 core cell |
| Void Angler | 4×3, 1 core cell |

Rod modules add to your fishing stats the same way lures do.

| Module | Rarity | Family | Shape | Upside | Downside | Rule |
| --- | --- | --- | --- | --- | --- | --- |
| Reel Servo | Common | Tackle | Dot | Bites 8% faster | Catch zone −1% | |
| Sonar Pinger | Common | Sonar | Bar 2 | Rarer fish +10% | Bites 5% slower | |
| Kevlar Spool | Rare | Tackle | L | Line strength +20%, zone +2% | Treasure −15% | |
| Salvage Magnet | Rare | | Bar 2 | Treasure +50%, scrap parts +30% | Rarer fish −10% | Needs the edge |
| Chum Injector | Rare | Sonar | T | Sea creatures +50% | Fish value −5% | |
| Fillet Laser | Epic | Tackle | Zig-zag | Fish value +10% | Bites 10% slower | Must touch Tackle |
| Twin Reel | Epic | Tackle | Square | Double catch +6% | Line strength −15%, zone −1% | |
| Leviathan Sonar | Legendary | Sonar | Bar 3 | Rarer fish +30%, sea creatures +40% | Bites 15% slower | Core cell |

| Family | 2 online | 3 online |
| --- | --- | --- |
| Sonar | Rarer fish +5% | Sea creatures +20%, treasure +20% |
| Tackle | Line strength +10% | Bites 6% faster, double catch +2% |

There are two hidden combos on the Rod Rig.

Rod modules turn up on **0.15% of fish**, **1% of treasure** and **2% of sea creature kills**, or you can build them at
the [Assembly Bench](workshop.md#the-assembly-bench) once you know the schematic. Everyone starts with Reel Servo.
They fuse, trade and survive prestige like drill modules.

### Lures

Lures come from treasure and sea creatures. Slot them into the rod; unslotted, you can trade them.

| Lure | Rarity | Effect |
| --- | --- | --- |
| Rattle Spinner | Uncommon | Bites 12% faster |
| Salvage Hook | Uncommon | Much more treasure |
| Kevlar Leader | Uncommon | Progress drains 25% slower |
| Deep Hook | Rare | Rarer fish more often (+18%) |
| Siren Lure | Rare | Many more sea creatures |
| Gyro Bobber | Rare | Wider catch zone |
| Twin Hook | Epic | +8% double catch |
| Golden Rivet | Legendary | +15% value, rarer fish, more treasure |

### Bait

Bought at the bait shop for Credits, priced by your grade. A pack is 16 and each catch uses one.

| Bait | Price at grade 1 | Effect |
| --- | --- | --- |
| Grub Paste | 30 | Bites 20% faster |
| Coolant Gel | 45 | Wider zone, slower drain |
| Chum Canister | 70 | Many more sea creatures |
| Magnet Bits | 70 | Much more treasure |
| Glow Worms | 90 | Rarer fish more often (+25%) |

## Fishing level and collections

**Fishing level** runs 1 to 50. Level N costs 60 × 1.13^(N−1) XP, about 208,000 in total to reach 50. Each level adds
**+1% fish value** and unlocks rod tiers. It's one of the ten [skills](skills.md), with its own perks every 5 levels.

**Collections:** each species has tiers at 1, 25, 100, 500 and 2,000 catches (legendaries: 1, 3, 10, 25 and 60). Each
tier adds +5% value for that species and pays 5, 25, 100, 400 and 1,500 Scales.

The game keeps your personal best and a station record for every species. The **weekly biggest catch** board pays
the top 3 by weight 600, 300 and 150 Scales every Monday at 00:00 UTC.

## Also counts for

Daily and weekly [contracts](quests.md) and [gang contracts](gangs.md) (fish caught, sea creatures killed), and
Token finds, Token Pouches and Sealed Module Cases all feed the rest of your progression.
