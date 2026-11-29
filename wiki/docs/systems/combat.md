---
title: Derelict Hulls
art: items/combat/foreman_core.png
kicker: Fighting
lede: The Derelict Hulls are the server's PvE zone. Abandoned sections hold rogue bots and vermin, and the zone has five bosses, bounties and a raid for up to four players.
---

**You can't die in the hulls.** A hit that would kill you **knocks you out** instead. You wake up at the section's
airlock, or at the raid room's entrance, with Slowness for a short time. PvP is off in the hulls, and you never lose
items.

## Getting there

| Command | Does |
| --- | --- |
| `/combat` (`/hulls`) | Go to the **Salvage Dock** (or open the Hull Map if you're already there) |
| `/combat map` | Hull Map: travel to any section you've unlocked |
| `/combat stats` | Your Service Record (Combat Rating, kills, Bounty Levels, best raid times) |
| `/bounty` | Bounty Board / your open bounty |
| `/raid` | Raid Airlock and party commands |

The Shuttle Board lists the dock and every section under *Danger*. The dock's warp is `derelict`.

The **Salvage Dock** is the safe hub. It has the Hull Map, the Bounty Board, the Quartermaster, the Raid Airlock, the
Service Record and a shuttle to the station. Boards there show the top Combat Ratings and the fastest raids.

## Weapons

Any weapon works on monsters. Two kinds are made for the hulls:

- **[Guns](guns.md)** do full damage to monsters. Buy guns and ammo at `/gunsmith`. Monsters drop ammo and gun parts.
- **[Melee weapons](melee.md)** add a **monster bonus** to every swing. They also have traits and a right-click
  ability. The Quartermaster crafts the hull weapons from salvage, and your first Pipe Wrench is free. The other
  weapons come from the `/armory`, where every weapon upgrades to Mk V.

| Weapon | Monster bonus (Mk I) | Quartermaster recipe |
| --- | --- | --- |
| Pipe Wrench | +3 | Free (once) |
| Shock Baton | +7 | 8K Credits, 40 Scrap Servos, 20 Vermin Hide · Combat Rating 5 |
| Arc Cleaver | +14 | 60K, 12 Optic Lenses, 60 Volatile Gel, 1 Foreman's Control Core · Rating 15 |
| Void Edge | +26 | 900K, 24 Null Crystals, 1 SIGMA Reactor Core, 1 Brood Egg · Rating 30 |

The bonus scales with your swing charge. Wait for the charge bar to fill before each swing.

## Hull sections

Each section has three parts:

- an **airlock**, which monsters can't enter
- a **hall**, where monsters spawn
- a **boss arena**, which you reach through the airlock's Hatch Terminal

More players in a hall spawn more monsters. About 1 spawn in 25 is a glowing **Elite**. An Elite has 3 times the
health, does 1.5 times the damage and pays 4 times the rewards.

| Section | Needs | Pays like grade | Threats | Boss |
| --- | --- | --- | --- | --- |
| Cargo Spine | Grade 1 | 1-7 | Hull Rats, Duct Crawlers, Security Drones | Foreman Unit KR-7 |
| Coolant Works | Grade 6 | 6-12 | Coolant Ooze, Sentry Units, Security Drones | The Sludge Matriarch |
| Reactor Gallery | Grade 12 | 12-18 | Overloaded Drones, Riot Enforcers, Sentry Units, Rust Mites | Core Warden SIGMA |
| Hive Decks | Grade 18 | 18-25 | Brood Crawlers, Rust Mites, Scrap Golems | The Brood Mother |
| Black Archive | Prestige 1 | 25 | Archive Wardens, Spark Wisps, Null Ooze, Scrap Golems | Juggernaut Hauler |

After your first prestige, every section with a grade requirement stays open.

**Overloaded Drones** flash and explode when they reach you. Move away when you hear the fuse. **Sentry Units** shoot
from range.

### What kills pay

A kill pays Credits, scaled to the section's grade the same way ore is. It also pays **Combat XP**, a 4% chance of
Tokens, and salvage. Monsters can drop the section's **Override Chip**, which summons its boss. Chips drop rarely,
and Elites drop them 10 times as often.

| Salvage | From | Sells for (grade 1) |
| --- | --- | --- |
| Scrap Servo | Security bots | 12 |
| Vermin Hide | Vermin | 10 |
| Volatile Gel | Reactor spawn | 14 |
| Optic Lens | Sentries, Riot Enforcers, Golems | 90 |
| Rot Gland | Duct Crawlers, Rust Mites, Brood Crawlers | 80 |
| Null Crystal | Black Archive monsters | 600 |

Sell salvage to the Quartermaster, or keep it for crafting. Boss drops such as cores, hearts and eggs sell for
thousands of Credits. Most gear recipes need them.

## Combat Rating

Combat Rating is your Combat level, from 1 to 50. Each level gives **+2% damage** to monsters and **−0.5% damage
taken** from them, up to −25%. Each level also pays Credits. The next level costs 60 × 1.15^(level − 1) XP. Combat
is a [skill](skills.md), so it gives a perk every 5 levels.

## Hull Plating

Hull Plating is armor from the Quartermaster. It reduces damage **from monsters only**, and it does nothing in PvP.
Each piece gives its set's number. Wearing all four pieces adds the number once more.

| Set | Per piece | Full set | Recipe (per piece) |
| --- | --- | --- | --- |
| Scrap Plating | 3% | 15% | 4K, 24 Scrap Servos, 24 Vermin Hide · Rating 3 |
| Riot Plating | 5% | 25% | 30K, 60 Scrap Servos, 6 Optic Lenses, 1 Matriarch's Heart · Rating 12 |
| Warden Plating | 7% | 35% | 220K, 20 Optic Lenses, 12 Rot Glands, 1 SIGMA Reactor Core · Rating 22 |
| Null Plating | 9% | 45% | 1.5M, 30 Null Crystals, 1 Hauler Drive Engine, 4 Derelict Keycards · Rating 35 |

**Med-Patches** heal you over a few seconds. Three cost 600 Credits, 4 Vermin Hide and 2 Volatile Gel. They have a
12-second cooldown and only work in the hulls.

## Bosses

Go to a section's arena through the Hatch Terminal, or shift-click the section on the Hull Map. Use the **Override
Console**. Insert the section's **Override Chip**, or pay Credits instead. The boss appears a few seconds later.
**Every player in the arena can fight it.** Each player after the first adds 60 to 70% to its health.

Each boss attack shows a warning before it hits:

| Move | Does | Dodge it by |
| --- | --- | --- |
| Slam | Shockwave around the boss | Jump (or get out of the ring) |
| Charge | Leaps at a fighter | Sidestep when it roars |
| Laser | Red aiming line, then a beam | Step off the line |
| EMP | Charges up, then pulses the arena | Break line of sight behind a pillar |
| Barrage | Volley of fire bolts | Keep moving |
| Summon | Calls in adds | Kill them |
| Shield | Immune until its glowing guards die | Kill the guards |
| Web | Roots everyone nearby | Spread out |
| Heal | Repairs a slice of health | Burst it down |

Bosses add attacks as they lose health, and they **enrage** near the end. You have 5 to 7 minutes to win.

**Loot.** Each player who did at least 4% of the damage gets the full Credits, Tokens and XP, and rolls the loot
table. Your loot odds scale with your share of the damage, from 0.5 times to 2 times. The **top damage dealer rolls
twice**. Drops include the boss's core, the next section's Override Chip, scrap parts, gun parts, schematics and
modules. The later bosses also drop guns.

Bosses drop more **rare drill parts** for the [Drill Forge](special-drills.md) than any other source. Each player who
helped has up to a 35% chance, and the top damage dealer has 1.5 times that. Raid clears and bounty targets can also
drop drill parts. Bounty targets have a 4% chance at tier I and 20% at tier V.

| Boss | Health | Force-summon (at the section's grade) |
| --- | --- | --- |
| Foreman Unit KR-7 | 900 | 6K |
| The Sludge Matriarch | 2,200 | 30K |
| Core Warden SIGMA | 4,800 | 120K |
| The Brood Mother | 9,000 | 400K |
| Juggernaut Hauler | 18,000 | 1.5M |

The Quartermaster can also craft Override Chips.

## Bounties

The Bounty Board posts contracts for three monster families: **Rogue Security**, **Vermin** and **Reactor Spawn**.
Pay the fee, then kill monsters of that family anywhere in the hulls to fill the bar. When the bar is full, the
**target spawns next to you**. You must be in a hall. The target only attacks you, and only you can damage it. Kill
it before the timer ends. If it escapes, the contract stays open at half progress.

| Tier | Needs | Fee | Progress | Reward | Bounty XP |
| --- | --- | --- | --- | --- | --- |
| I | - | 1.5K | 40 | 1.2-1.8K, 10-20 Tokens | 5 |
| II | Bounty Lv 2, Grade 6 | 9K | 120 | 6-9K, 30-50 Tokens | 25 |
| III | Bounty Lv 4, Grade 12 | 45K | 300 | 30-42K, 70-110 Tokens | 100 |
| IV | Bounty Lv 6, Grade 18 | 200K | 700 | 140-190K, 150-240 Tokens | 500 |
| V | Bounty Lv 8, Prestige 1 | 900K | 1,500 | 650-850K, 320-500 Tokens | 1,500 |

Each family has its own **Bounty Level**, from 1 to 9. The levels need 20, 60, 150, 400, 1K, 2.5K, 6K, 15K and 40K
bounty XP. Each level gives **+4% damage** to that family and **−2% damage** from it. Targets drop that family's
salvage and schematics. From tier III, targets also drop Bounty Badges, which sell for 4K.

## The Derelict Run raid

The Derelict Run is a private raid for **1 to 4 players**. Invite players with `/raid invite <player>`, and they
accept with `/raid accept`. The leader then picks a tier at the **Raid Airlock**. Each player pays their own entry.

The party fights waves in **three rooms**. The doors lock behind you. After the third room, you fight the
**Overseer** boss and loot the **Salvage Vault**. The party shares **2 lives plus 1 per player**. Each knockout uses
one life and puts that player back at the room entrance. When the party has no lives left, the raid ends.

Each run rolls one **modifier**, or none:

| Modifier | Effect |
| --- | --- |
| Swarm | +50% monsters |
| Armored | +50% monster health |
| Overclocked | Monsters move faster and hit harder |
| Blackout | No lights |

A modifier adds vault rolls.

Your clear time sets your **rank**. S is under 7:00, A is under 10:00, B is under 14:00, and every other time is C.
Each knockout lowers the rank by one step. S adds 3 vault rolls, A adds 2 and B adds 1. Right-click the vault for your
own loot. You have 90 seconds, and the game puts any loot you don't take into your inventory.

| Tier | Needs | Entry | Time limit | Clear pay | Vault rolls |
| --- | --- | --- | --- | --- | --- |
| Standard | Grade 8 | 15K | 20 min | 6-9K, 40-70 Tokens | 3 |
| Hardened | Grade 18 | 180K | 22 min | 50-75K, 120-200 Tokens | 4 |
| Nightmare | Prestige 1 | 1.2M | 25 min | 400-600K, 300-480 Tokens | 5 |

Vaults hold Derelict Keycards, salvage, Med-Patches, ammo, gun parts, scrap parts, schematics, modules and guns.
Keycards sell for 2.5K, and Null Plating needs them. Nightmare vaults can also hold Archive Shards, which sell for
60K, and Legendary schematics.

| Command | Does |
| --- | --- |
| `/raid invite <player>` / `/raid accept` | Make a party |
| `/raid leave` / `/raid kick <player>` | Leave or remove someone |
| `/raid start <tier>` | Start (leader): standard, hardened or nightmare |
| `/raid vault` | Open your vault loot |

## Quests and perks

Kills, boss kills, bounties and raid clears count for quests, contracts and gang contracts. The Enforcer branch of the
[perk tree](perks.md) adds monster damage, boss damage and monster loot in the hulls.
