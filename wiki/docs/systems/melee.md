---
title: Melee weapons
art: items/melee/chainblade.png
kicker: Fighting
lede: Eight weapons for the Undercroft rings and the Derelict Hulls, each with a trait, a right-click ability and a hidden quirk.
---

Outside those two places they're props. Each weapon upgrades through five marks.

!!! warning "They drop when you die in the Undercroft"
    Same as guns. Don't take a Mk V into the rings unless you can live without it.

## Commands

| Command | Does |
| --- | --- |
| `/armory` | Craft street weapons, upgrade any weapon (Mk I to Mk V), retune its quirk |
| `/melee` | How melee works |

The **Quartermaster** in the Derelict Hulls crafts the hull weapons from salvage, and has an Armory button too.

## How they fight

Damage and swing speed belong to the weapon, and swing charge works like vanilla: let the bar fill. A **full swing**
(90% charge or more) triggers the weapon's **trait**. **Right-click** fires its **ability**, which only works in the
Undercroft rings and the Derelict Hulls; the action bar shows `⚔ Ability READY` or the seconds left.

Against hull monsters every swing also adds the **monster bonus**, scaled by charge, and then your Combat Rating and
Bounty Level on top. Normal PvP rules apply to every hit, trait and ability, so nothing gets through spawn grace, the
checkpoint, or onto a gangmate.

## The weapons

Damage is for a full swing, in hit points (players have 20). Prices are at grade 1 and go up ×1.21 per grade.

| Weapon | Damage | Swings/s | Monster bonus | Trait | Ability (cooldown) | Where |
| --- | --- | --- | --- | --- | --- | --- |
| <img class="px" src="../../img/items/melee/pipe_wrench.png" alt=""> Pipe Wrench | 5 | 1.2 | +3 | **Daze**: 25% chance to slow for 1.5s | **Bash** (10s): next hit within 3s knocks them flying and dazes | Quartermaster (free once) or Armory 2.5K + 4 Copper Wiring |
| <img class="px" src="../../img/items/melee/rivet_shiv.png" alt=""> Rivet Shiv | 3.5 | 2.2 | +2.5 | **Backstab**: x1.6 from behind | **Slip** (12s): dash forward with Speed II; next hit within 2s is a backstab | Armory 12K, 10 Tokens, 6 Copper Wiring, 3 Circuit Boards |
| <img class="px" src="../../img/items/melee/shock_baton.png" alt=""> Shock Baton | 5.5 | 1.4 | +7 | **Static**: full swings slow and jolt (once per 5s per target) | **Overcharge** (14s): next hit +4 damage and a 1s stun | Quartermaster (Combat Rating 5) or Armory 40K, 25 Tokens, 4 Capacitors, 8 Copper Wiring, Prestige 1 |
| <img class="px" src="../../img/items/melee/chainblade.png" alt=""> Chainblade | 4.5 | 1.6 | +9 | **Bleed**: every hit stacks a bleed (max 3), 0.5/s each for 4s | **Rev** (16s): for 4s every hit adds 2 bleeds | Armory 75K, 40 Tokens, 3 Servo Motors, 2 Power Cells, Prestige 1 |
| <img class="px" src="../../img/items/melee/plasma_machete.png" alt=""> Plasma Machete | 6.5 | 1.5 | +12 | **Searing**: full swings burn 3 over 3s | **Flare** (18s): cone of plasma, 4 damage + burn to everyone in front | Armory 250K, 90 Tokens, 4 Power Cells, 1 Quantum Core, 4 Capacitors, Prestige 3 |
| <img class="px" src="../../img/items/melee/grav_hammer.png" alt=""> Grav Hammer | 10 | 0.7 | +22 | **Slam**: full swings hit everyone within 3 blocks for half (every 6s) | **Anchor** (20s): 3s of no knockback and 25% less damage taken | Armory 320K, 110 Tokens, 3 Gyro Stabilizers, 4 Servo Motors, 1 Military Relay, Prestige 3 |
| <img class="px" src="../../img/items/melee/arc_cleaver.png" alt=""> Arc Cleaver | 7 | 1.1 | +14 | **Arc**: full swings arc 40% of the hit to 2 more targets | **Discharge** (18s): 5 damage and a jolt to everything within 5 blocks | Quartermaster (Combat Rating 15) |
| <img class="px" src="../../img/items/melee/void_edge.png" alt=""> Void Edge | 8 | 1.3 | +26 | **Rift**: 15% chance a full swing hits for x1.5 | **Blink** (12s): teleport up to 6 blocks forward (never through walls) | Quartermaster (Combat Rating 30) |

Where a recipe asks for Working parts, Pristine ones work too. Ability damage, bleed and burn do 4× against hull
monsters, since they have far more health than players.

## Marks (Mk I to Mk V)

Hold the weapon and open `/armory`. Each mark past I adds **+5% damage**, **+35% monster bonus**, **+10% trait
strength** and **−5% ability cooldown**. PvP gains are kept small on purpose: a Mk V is about 20% stronger against
players and 2.4× stronger against monsters.

| To | Credits × cost scale | Tokens | Scrap parts |
| --- | --- | --- | --- |
| Mk II | 25K | 30 | 3 Capacitors, 2 Servo Motors (Working) |
| Mk III | 90K | 80 | 3 Power Cells, 2 Gyro Stabilizers (Working) |
| Mk IV | 300K | 180 | 3 Logic Chips, 2 Military Relays (Working), 2 Servo Motors (Pristine) |
| Mk V | 1M | 400 | 2 Quantum Cores (Working), 1 Data Core, 3 Military Relays (Pristine) |

Credits also scale with grade. Cost scale per weapon: Wrench 0.5, Shiv 0.7, Baton 1.0, Chainblade 1.3, Cleaver 1.8,
Machete 2.0, Hammer 2.2, Void Edge 3.0.

## Hidden quirks

Every weapon has one **quirk** and a 25% chance of a **flaw**. Both show as `???` until it's landed **40 hits** on
players or monsters. Don't like what you got? Retune at the `/armory` (15K × cost scale, 25 Tokens, 1 Logic Chip,
4 Circuit Boards) to reroll both. The new ones start hidden again.

| Quirk | Effect |
| --- | --- |
| Balanced | +6% swing speed |
| Honed | +6% damage |
| Hull Breaker | +20% monster bonus |
| Live Core | +18% trait strength |
| Quick Capacitor | -15% ability cooldown |
| Leech Teeth | Heal 4% of damage dealt |
| Scavenger | An extra scrap part roll on every monster kill |
| Adrenal Grip | Speed I for 4s on a kill |
| Second Wind | Heal 2 hearts on a kill |
| Lucky Rivet | 8% chance a hit deals +40% |
| Warden Steel (rare) | +8% damage, +15% monster bonus, -10% cooldown |

Flaws: **Loose Grip** (-4% swing speed), **Pitted** (-4% damage), **Sticky Relay** (+12% cooldown), **Dull Core**
(-10% trait strength).

## Combat skill perks

Three [Combat skill](skills.md) perks help with melee, none of them damage: **Field Medic** (level 5) gives each hit a
25% chance to count twice toward the quirk reveal, and **Quick Recovery** (30) and **Bounty Veteran** (40) each cut
ability cooldowns by 10%.

## Melee vs guns

Guns win at range and on burst. Melee costs no ammo, most weapons have a gap closer, and the debuffs are things guns
can't do. A melee kill shows the weapon in the Undercroft kill feed (`[chainblade]`) and counts for **Up Close and
Personal**, **Station Brawler** and **Hull Butcher**.
