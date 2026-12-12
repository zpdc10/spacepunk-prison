---
title: Fishing
art: items/fish/nebula_koi.png
kicker: Side work
lede: "Take the Shuttle Bay airlock to the fishing pools. There are 40 species across five pools, and this is the only place to earn Scales."
---

You can sell a fish for <span class="cur credits">Credits</span> or gut it for <span class="cur scales">Scales</span>.
Scales buy rod upgrades. Fish don't go into your cargo hold, and fishing trains its own skill.

## Commands

| Command | What it does |
| --- | --- |
| `/waters [pool]` (`/pools`) | Travel to the fishing world or a specific pool |
| `/fish` (`/fishing`) | Fish Market, bait shop, collections and leaderboards |
| `/rod` | Get your rod back, or open the rod bay |

The **Fishing** airlock in the Shuttle Bay also goes to the waters. The hub's warp is `fishing`, and each pool's warp
is `fishing-<pool>`.

## Where to fish

Fishing has its own world, the **station waters**. You arrive at the **Bilge Hub**, which has the Fish Market, the
weekly biggest-catch board and the top anglers board. The five pools are separate rooms, and you can't walk between
them. Travel with the **Dock Terminal**, `/waters <pool>` or the Shuttle Board. The hub and every pool's landing pad
have a Dock Terminal. Each pool has a small Fish Market kiosk.

| Pool | Deck | Opens at | Fish value |
| --- | --- | --- | --- |
| Scrapyard Runoff | Scrapyard | Grade 1 | ×1.0 |
| Sludge Tanks | Reactor Ducts | Grade 6 | ×1.1 |
| Frozen Pools | Cryo Vaults | Grade 11 | ×1.2 |
| Breach Flood | Hull Breach | Grade 16 | ×1.3 |
| Quench Tanks | Core Foundry | Grade 21 | ×1.4 |

Nobody can die in the waters. PvP is off, hunger is off, and the only mobs are the sea creatures you hook.

## Catching a fish

After you cast, a fish bites in 5 to 15 seconds. Lure Speed, bait and lures cut that time by up to 75%. When the
**action bar flashes**, right-click to hook the bite.

A bite has a 3.5% chance to be a **sea creature**. Otherwise it's a **fish** 85% of the time, **junk** 12% and
**treasure** 3%. A fish rolls a rarity first. Then it rolls a species of that rarity from the pool you're in.

| Rarity | Chance (of fish) | Fishing XP | Scales when gutted |
| --- | --- | --- | --- |
| Common | 64% | 3 | 1 |
| Uncommon | 24% | 8 | 3 |
| Rare | 9% | 20 | 8 |
| Epic | 2.6% | 60 | 25 |
| Legendary | 0.4% | 250 | 100 |

Common fish and junk come in at once. Rarer fish **fight**, as the next section explains.

Every catch also has a **3% chance of a Token find** of 4 to 7 Tokens, scaled by grade and prestige. That is about 25
Tokens an hour at grade 1.

## Reeling in

During a fight, the **XP bar shows line tension**. The **level number shows your progress** toward landing the fish.

**Hold sneak** to raise the tension, and release it to lower the tension. The fish also moves the tension. Keep the
tension in the **middle band, 30% to 70%**, and your progress rises toward 100. Outside the band, progress drops
toward 0. At 0 the fish escapes. The boss bar shows REELING, TOO TIGHT or TOO SLACK.

Rarer fish pull harder and change direction more often, and their band is narrower. The band is 30% wide for uncommon fish and
18% wide for legendary fish. **Steady Hands** makes the band wider. **Line Strength** slows the progress drop when
the tension leaves the band.

Your real XP returns when the fight ends.

## What you catch

Fish go to your inventory. If your inventory is full, they go to your **cooler**. Every fish rolls a **weight**, and
heavy fish are rare. A **legendary** fish is a single trophy item that shows its weight. Chat announces legendary
catches to the server.

**Treasure** is one of these:

- a Scale Cache with 8 to 30 Scales
- Waterlogged Scrip worth 60 to 200 Credits
- a Token Pouch with 20 to 50 Tokens at grade 1, scaled
- a bait crate or a lost lure
- at a very low chance, a **Sealed Module Case** with a Magnet Coil or Scavenger Rig inside

**Junk** is bolts, cable, rations, visors and dead cells. It sells for 1 to 3 Credits and gives no Scales.

Each catch also has a 5% chance to give a [scrap part](rare-drops.md#scrap-parts), and each sea creature kill has a
30% chance. Sonar Arrays only drop from fishing.

## Selling or gutting

At the Fish Market, you either **sell** a fish for Credits or **gut** it for Scales. Rods and rod enchants cost
Scales. Early on, gut your common fish and sell the rest.

The sale price is the base value × 1.2584^(grade − 1) × the pool's multiplier × your fishing bonuses × your normal
sell multiplier. Fishing bonuses come from your level, Fillet, lures and collections. The grade part stops at the
pool's highest grade. At grade 20, fish from the Scrapyard Runoff pay the same as at grade 5. Credits from fish count
as income, the same as ore.

## Sea creatures

Each pool has three sea creatures: a common one, an uncommon one and a rare **boss**. A creature only attacks the
player who hooked it, and only that player can damage it. A kill pays Scales, Credits and fishing XP, and sometimes a
lure or bait. If you don't kill it within 90 seconds, or you leave, it goes back under the water.

**Harpoon** adds rod damage against sea creatures. **Chum Sense** and the Siren Lure raise the sea creature chance,
up to 30% of bites. Chat announces boss kills.

## Fish and creatures by pool

### Scrapyard Runoff (grade 1+, value ×1.0)

*Oily runoff from the scrap presses.*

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

*Old reactor coolant, thick and green.*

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

*Thawed stasis fluid from the cryo pods.*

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

*Seawater that leaks in through a hole in the hull.*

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

*The foundry's cooling tanks for fresh castings. The water boils.*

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

You get a **soulbound rod** on your first visit. <kbd>Shift</kbd> + left-click the rod, or type `/rod`, to open the
**rod bay**. If your rod isn't in your inventory, `/rod` gives it back.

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

The rod has its own module grid that works like the drill's [Module Rig](drill.md#modules-and-the-module-rig), with
the same shapes, families, placement rules, hidden combos and marks. Open it with `/rig rod` or the **Rod Rig** button
in the rod bay. Each rod tier has a bigger grid:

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

The Rod Rig has two hidden combos.

Rod modules drop from **0.15% of fish**, **1% of treasure** and **2% of sea creature kills**. You can also build one
at the [Assembly Bench](workshop.md#the-assembly-bench) after you learn its schematic. Every player starts with the
Reel Servo schematic. Rod modules fuse and trade like drill modules, and prestige doesn't remove them.

### Lures

Lures drop from treasure and sea creatures. Put a lure in the rod to use it. You can trade lures that aren't in a rod.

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

Buy bait at the bait shop for Credits. The price depends on your grade. A pack holds 16, and each catch uses one.

| Bait | Price at grade 1 | Effect |
| --- | --- | --- |
| Grub Paste | 30 | Bites 20% faster |
| Coolant Gel | 45 | Wider zone, slower drain |
| Chum Canister | 70 | Many more sea creatures |
| Magnet Bits | 70 | Much more treasure |
| Glow Worms | 90 | Rarer fish more often (+25%) |

## Fishing level and collections

**Fishing level** goes from 1 to 50. Level N costs 60 × 1.13^(N−1) XP. Level 50 takes about 208,000 XP in total.
Each level adds **+1% fish value** and unlocks rod tiers. Fishing is one of the ten [skills](skills.md), and it gives
a perk every 5 levels.

**Collections.** Each species has tiers at 1, 25, 100, 500 and 2,000 catches. Legendary species have tiers at 1, 3,
10, 25 and 60. Each tier adds +5% value for that species. The tiers pay 5, 25, 100, 400 and 1,500 Scales.

The game saves your personal best and a station record for every species. Every Monday at 00:00 UTC, the **weekly
biggest catch** board pays the three heaviest catches 600, 300 and 150 Scales.

## Contracts

Fish caught and sea creatures killed count for daily and weekly [contracts](quests.md) and for
[gang contracts](gangs.md).
