---
title: Melee weapons
art: items/melee/chainblade.png
kicker: Fighting
lede: The server has eight melee weapons for the Undercroft rings and the Derelict Hulls. Each one has a trait, a right-click ability and a hidden quirk.
---

Melee weapons do no damage outside those two places. Each weapon has five marks.

!!! warning "You drop your weapons when you die in the Undercroft"
    Guns follow the same rule. If you take a Mk V weapon into the rings, you can lose it.

## Commands

| Command | What it does |
| --- | --- |
| `/armory` | Craft street weapons, upgrade any weapon from Mk I to Mk V, and retune its quirk |
| `/melee` | How melee works |

The **Quartermaster** in the Derelict Hulls crafts the hull weapons from salvage. The Quartermaster's menu also has
an Armory button.

## How melee combat works

Each weapon sets its own damage and swing speed. Swing charge works as in vanilla, so wait for the bar to fill. A
**full swing** is 90% charge or more, and it triggers the weapon's **trait**. **Right-click** uses the weapon's
**ability**. Abilities only work in the Undercroft rings and the Derelict Hulls. The action bar shows
`⚔ Ability READY` or the seconds left on the cooldown.

Against hull monsters, every swing also adds the weapon's **monster bonus**, scaled by charge. Your Combat Rating and
Bounty Level add more on top. Every hit, trait and ability follows the normal PvP rules. None of them can hit a player
with spawn protection, a player at the checkpoint or a member of your gang.

## The weapons

Damage is for a full swing, in hit points. Players have 20 hit points. Prices are for grade 1, and they rise 1.21
times for each grade.

| Weapon | Damage | Swings/s | Monster bonus | Trait | Ability | Where |
| --- | --- | --- | --- | --- | --- | --- |
| <img class="px" src="../../img/items/melee/pipe_wrench.png" alt=""> Pipe Wrench | 5 | 1.2 | +3 | **Daze.** 25% chance to slow for 1.5s | **Bash**, 10s cooldown. The next hit within 3s knocks the target back and dazes it | Quartermaster (free once) or Armory 2.5K + 4 Copper Wiring |
| <img class="px" src="../../img/items/melee/rivet_shiv.png" alt=""> Rivet Shiv | 3.5 | 2.2 | +2.5 | **Backstab.** ×1.6 damage from behind | **Slip**, 12s cooldown. Dash forward with Speed II. The next hit within 2s is a backstab | Armory 12K, 10 Tokens, 6 Copper Wiring, 3 Circuit Boards |
| <img class="px" src="../../img/items/melee/shock_baton.png" alt=""> Shock Baton | 5.5 | 1.4 | +7 | **Static.** Full swings slow and jolt at most once per 5s per target | **Overcharge**, 14s cooldown. The next hit does +4 damage and a 1s stun | Quartermaster (Combat Rating 5) or Armory 40K, 25 Tokens, 4 Capacitors, 8 Copper Wiring, Prestige 1 |
| <img class="px" src="../../img/items/melee/chainblade.png" alt=""> Chainblade | 4.5 | 1.6 | +9 | **Bleed.** Every hit adds a bleed, up to 3. Each bleed does 0.5/s for 4s | **Rev**, 16s cooldown. For 4s, every hit adds 2 bleeds | Armory 75K, 40 Tokens, 3 Servo Motors, 2 Power Cells, Prestige 1 |
| <img class="px" src="../../img/items/melee/plasma_machete.png" alt=""> Plasma Machete | 6.5 | 1.5 | +12 | **Searing.** Full swings burn 3 over 3s | **Flare**, 18s cooldown. A plasma cone does 4 damage and burns everyone in front of you | Armory 250K, 90 Tokens, 4 Power Cells, 1 Quantum Core, 4 Capacitors, Prestige 3 |
| <img class="px" src="../../img/items/melee/grav_hammer.png" alt=""> Grav Hammer | 10 | 0.7 | +22 | **Slam.** Full swings hit everyone within 3 blocks for half damage, at most every 6s | **Anchor**, 20s cooldown. 3s of no knockback and 25% less damage taken | Armory 320K, 110 Tokens, 3 Gyro Stabilizers, 4 Servo Motors, 1 Military Relay, Prestige 3 |
| <img class="px" src="../../img/items/melee/arc_cleaver.png" alt=""> Arc Cleaver | 7 | 1.1 | +14 | **Arc.** Full swings arc 40% of the hit to 2 more targets | **Discharge**, 18s cooldown. 5 damage and a jolt to everything within 5 blocks | Quartermaster (Combat Rating 15) |
| <img class="px" src="../../img/items/melee/void_edge.png" alt=""> Void Edge | 8 | 1.3 | +26 | **Rift.** A full swing has a 15% chance to do ×1.5 damage | **Blink**, 12s cooldown. Teleport up to 6 blocks forward It can't pass through walls | Quartermaster (Combat Rating 30) |

When a recipe asks for Working parts, Pristine parts also work. Ability damage, bleed and burn do 4 times as much to
hull monsters, because monsters have much more health than players.

## Marks

To upgrade a weapon, hold it and open `/armory`. Each mark after Mk I adds **+5% damage**, **+35% monster bonus**,
**+10% trait strength** and **−5% ability cooldown**. The PvP gain is small by design. A Mk V weapon is about 20%
stronger against players and 2.4 times stronger against monsters.

| To | Credits × cost scale | Tokens | Scrap parts |
| --- | --- | --- | --- |
| Mk II | 25K | 30 | 3 Capacitors, 2 Servo Motors (Working) |
| Mk III | 90K | 80 | 3 Power Cells, 2 Gyro Stabilizers (Working) |
| Mk IV | 300K | 180 | 3 Logic Chips, 2 Military Relays (Working), 2 Servo Motors (Pristine) |
| Mk V | 1M | 400 | 2 Quantum Cores (Working), 1 Data Core, 3 Military Relays (Pristine) |

The Credit cost also rises with your grade. Each weapon has its own cost scale:

| Weapon | Cost scale |
| --- | --- |
| Pipe Wrench | 0.5 |
| Rivet Shiv | 0.7 |
| Shock Baton | 1.0 |
| Chainblade | 1.3 |
| Arc Cleaver | 1.8 |
| Plasma Machete | 2.0 |
| Grav Hammer | 2.2 |
| Void Edge | 3.0 |

## Hidden quirks

Every weapon has one **quirk** and a 25% chance of a **flaw**. Both show as `???` until the weapon lands **40 hits** on
players or monsters. To reroll both, retune the weapon in `/armory`. A retune costs 15K × the cost scale, 25 Tokens,
1 Logic Chip and 4 Circuit Boards. The new quirk and flaw are hidden until the next 40 hits.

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

| Flaw | Effect |
| --- | --- |
| Loose Grip | -4% swing speed |
| Pitted | -4% damage |
| Sticky Relay | +12% cooldown |
| Dull Core | -10% trait strength |

## Combat skill perks

Three [Combat skill](skills.md) perks help with melee. None of them add damage.

- **Field Medic**, at level 5, gives each hit a 25% chance to count twice toward the quirk reveal.
- **Quick Recovery**, at level 30, cuts ability cooldowns by 10%.
- **Bounty Veteran**, at level 40, cuts ability cooldowns by another 10%.

## Melee and guns compared

Guns do more damage at range and in short bursts. Melee weapons use no ammo, and most have an ability that moves you
toward a target. Guns can't slow, bleed or burn a target. The Undercroft kill feed shows the weapon for a melee kill,
for example `[chainblade]`. Melee kills count for the **Up Close and Personal**, **Station Brawler** and **Hull
Butcher** achievements.
