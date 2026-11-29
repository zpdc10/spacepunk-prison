# Melee weapons

Melee weapons fight in the **[Undercroft](undercroft.md) PvP rings** and against **[Derelict Hull](combat.md)
monsters**. Everywhere else they're just props. There are eight, each with a **trait** that fires on full swings, a
**right-click ability**, five **marks** of upgrades and a **hidden quirk** you find out by using it.

Like guns, melee weapons **drop when you die in the Undercroft**, so don't bring a Mk V you can't afford to lose.

## Commands

| Command | What it does |
| --- | --- |
| `/armory` | Craft street weapons, upgrade any weapon (Mk I to Mk V), retune its quirk |
| `/melee` | How melee works |

The **Quartermaster** in the Derelict Hulls crafts the hull weapons from salvage and has an Armory button.

## How a fight works

- **Damage and swing speed** are the weapon's own. Swing charge matters like vanilla: wait for the bar to fill.
- **Full swings** (charge 90%+) trigger the weapon's **trait**.
- **Right-click** fires the **ability**. It only works inside a fight zone (Undercroft rings, Derelict Hulls). The
  action bar shows `⚔ Ability READY` or the seconds left while you hold the weapon there.
- **Hull monsters** also take the weapon's **monster bonus** on every swing (scaled by charge), then your Combat
  Rating and Bounty Level multipliers on top.
- Nothing here works through grace periods, the checkpoint or gangmates: the normal PvP rules apply to every hit,
  trait and ability.

## The weapons

Damage is hit points of a full swing (a player has 20). Prices are at grade 1 and grow ×1.21 per grade.

| Weapon | Damage | Swings/s | Monster bonus | Trait | Ability (cooldown) | Where |
| --- | --- | --- | --- | --- | --- | --- |
| Pipe Wrench | 5 | 1.2 | +3 | **Daze**: 25% chance to slow for 1.5s | **Bash** (10s): next hit within 3s knocks them flying and dazes | Quartermaster (free once) or Armory 2.5K + 4 Copper Wiring |
| Rivet Shiv | 3.5 | 2.2 | +2.5 | **Backstab**: x1.6 from behind | **Slip** (12s): dash forward with Speed II; next hit within 2s is a backstab | Armory 12K, 10 Tokens, 6 Copper Wiring, 3 Circuit Boards |
| Shock Baton | 5.5 | 1.4 | +7 | **Static**: full swings slow and jolt (once per 5s per target) | **Overcharge** (14s): next hit +4 damage and a 1s stun | Quartermaster (Combat Rating 5) or Armory 40K, 25 Tokens, 4 Capacitors, 8 Copper Wiring, Prestige 1 |
| Chainblade | 4.5 | 1.6 | +9 | **Bleed**: every hit stacks a bleed (max 3), 0.5/s each for 4s | **Rev** (16s): for 4s every hit adds 2 bleeds | Armory 75K, 40 Tokens, 3 Servo Motors, 2 Power Cells, Prestige 1 |
| Plasma Machete | 6.5 | 1.5 | +12 | **Searing**: full swings burn 3 over 3s | **Flare** (18s): cone of plasma, 4 damage + burn to everyone in front | Armory 250K, 90 Tokens, 4 Power Cells, 1 Quantum Core, 4 Capacitors, Prestige 3 |
| Grav Hammer | 10 | 0.7 | +22 | **Slam**: full swings hit everyone within 3 blocks for half (every 6s) | **Anchor** (20s): 3s of no knockback and 25% less damage taken | Armory 320K, 110 Tokens, 3 Gyro Stabilizers, 4 Servo Motors, 1 Military Relay, Prestige 3 |
| Arc Cleaver | 7 | 1.1 | +14 | **Arc**: full swings arc 40% of the hit to 2 more targets | **Discharge** (18s): 5 damage and a jolt to everything within 5 blocks | Quartermaster (Combat Rating 15) |
| Void Edge | 8 | 1.3 | +26 | **Rift**: 15% chance a full swing hits for x1.5 | **Blink** (12s): teleport up to 6 blocks forward (never through walls) | Quartermaster (Combat Rating 30) |

Scrap part costs take that state **or better** (Working parts need Working or Pristine). Ability damage and
bleed/burn hit hull monsters 4x harder, since they have far more health than players.

## Marks (Mk I to Mk V)

Upgrade the weapon in your **main hand** at the `/armory`. Each mark above I adds **+5% damage**, **+35% monster
bonus**, **+10% trait strength** and **-5% ability cooldown** (Mk V = four times that). PvP gains are kept small on
purpose: a Mk V is about 20% stronger against players and 2.4x stronger against monsters.

| To | Credits (x weapon cost scale, grade-scaled) | Tokens | Scrap parts |
| --- | --- | --- | --- |
| Mk II | 25K | 30 | 3 Capacitors, 2 Servo Motors (Working) |
| Mk III | 90K | 80 | 3 Power Cells, 2 Gyro Stabilizers (Working) |
| Mk IV | 300K | 180 | 3 Logic Chips, 2 Military Relays (Working), 2 Servo Motors (Pristine) |
| Mk V | 1M | 400 | 2 Quantum Cores (Working), 1 Data Core, 3 Military Relays (Pristine) |

Cost scale: Wrench 0.5, Shiv 0.7, Baton 1.0, Chainblade 1.3, Cleaver 1.8, Machete 2.0, Hammer 2.2, Void Edge 3.0.

## Hidden quirks

Every weapon is built with one **quirk**, and a 25% chance of a **flaw** too. Both show as `???` until the weapon has
landed **40 hits** on players or monsters. Retune at the `/armory` (15K x cost scale, 25 Tokens, 1 Logic Chip,
4 Circuit Boards) to reroll them; the new ones hide again.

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

Melee kills on hull monsters give Combat XP like any other kill. Three [Combat skill](skills.md) perks help melee
handling (never damage, so PvP stays fair): **Field Medic** (level 5) gives every hit a 25% chance to count twice
toward the quirk reveal, and **Quick Recovery** (30) and **Bounty Veteran** (40) each make abilities recharge 10%
faster.

## Melee vs guns

Guns win at range and burst; melee costs no ammo, has a gap closer on most weapons and debuffs that guns don't.
In the Undercroft kill feed, a melee kill names the weapon (`[chainblade]`). Melee kills count for the achievements
**Up Close and Personal**, **Station Brawler** and **Hull Butcher**.
