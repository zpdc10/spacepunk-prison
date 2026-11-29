---
title: Derelict Hulls
art: items/combat/foreman_core.png
kicker: Fighting
lede: The server's PvE. Abandoned sections full of rogue bots and vermin, five bosses, bounties, and a raid for up to four.
---

**You can't die here.** A hit that would kill you **knocks you out** instead: you wake up at the section's airlock
(or the raid room's entrance) a bit slowed. PvP is off in the hulls and your items are always safe.

## Getting there

| Command | Does |
| --- | --- |
| `/combat` (`/hulls`) | Go to the **Salvage Dock** (or open the Hull Map if you're already there) |
| `/combat map` | Hull Map: travel to any section you've unlocked |
| `/combat stats` | Your Service Record (Combat Rating, kills, Bounty Levels, best raid times) |
| `/bounty` | Bounty Board / your open bounty |
| `/raid` | Raid Airlock and party commands |

The Shuttle Board lists the dock (warp `derelict`) and every section under *Danger*.

The **Salvage Dock** is the safe hub: Hull Map, Bounty Board, Quartermaster, Raid Airlock, Service Record and a shuttle
home, plus boards for the top Combat Ratings and fastest raids.

## Weapons

Anything works, but two kinds of weapon are built for this:

- **[Guns](guns.md)** do full damage to monsters. Buy them and ammo at `/gunsmith`, and monsters drop ammo and gun
  parts back.
- **[Melee weapons](melee.md)** add a **monster bonus** to every swing, plus traits and a right-click ability. The
  Quartermaster crafts the hull line from salvage, and your first Pipe Wrench is free. The rest come from the
  `/armory`, where everything upgrades to Mk V.

| Weapon | Monster bonus (Mk I) | Quartermaster recipe |
| --- | --- | --- |
| Pipe Wrench | +3 | Free (once) |
| Shock Baton | +7 | 8K Credits, 40 Scrap Servos, 20 Vermin Hide · Combat Rating 5 |
| Arc Cleaver | +14 | 60K, 12 Optic Lenses, 60 Volatile Gel, 1 Foreman's Control Core · Rating 15 |
| Void Edge | +26 | 900K, 24 Null Crystals, 1 SIGMA Reactor Core, 1 Brood Egg · Rating 30 |

The bonus scales with your swing charge, so let the cooldown fill instead of spam-clicking.

## Hull sections

Each section has a safe **airlock** that monsters won't enter, the **hall** where they spawn, and a **boss arena**
through the airlock's Hatch Terminal. More players in a hall means more monsters. About 1 spawn in 25 is a glowing
**Elite**: 3× health, 1.5× damage, 4× rewards.

| Section | Needs | Pays like grade | Threats | Boss |
| --- | --- | --- | --- | --- |
| Cargo Spine | Grade 1 | 1-7 | Hull Rats, Duct Crawlers, Security Drones | Foreman Unit KR-7 |
| Coolant Works | Grade 6 | 6-12 | Coolant Ooze, Sentry Units, Security Drones | The Sludge Matriarch |
| Reactor Gallery | Grade 12 | 12-18 | Overloaded Drones, Riot Enforcers, Sentry Units, Rust Mites | Core Warden SIGMA |
| Hive Decks | Grade 18 | 18-25 | Brood Crawlers, Rust Mites, Scrap Golems | The Brood Mother |
| Black Archive | Prestige 1 | 25 | Archive Wardens, Spark Wisps, Null Ooze, Scrap Golems | Juggernaut Hauler |

After a prestige, every grade-gated section stays open.

Two to watch for: **Overloaded Drones** flash and explode when they reach you, so back off when you hear the fuse.
**Sentry Units** shoot from range.

### What kills pay

Credits (scaled to the section's grade, like ore), **Combat XP**, a 4% chance at Tokens, and salvage. Monsters can also
drop that section's **Override Chip**, which summons its boss. It's rare, but Elites are 10× more likely to drop one.

| Salvage | From | Sells for (grade 1) |
| --- | --- | --- |
| Scrap Servo | Security bots | 12 |
| Vermin Hide | Vermin | 10 |
| Volatile Gel | Reactor spawn | 14 |
| Optic Lens | Sentries, Riot Enforcers, Golems | 90 |
| Rot Gland | Duct Crawlers, Rust Mites, Brood Crawlers | 80 |
| Null Crystal | Black Archive monsters | 600 |

Sell salvage to the Quartermaster or keep it for crafting. Boss drops (cores, hearts, eggs) sell for thousands, but
you'll want them for gear.

## Combat Rating

Your Combat level, 1 to 50. Each level gives **+2% damage** to monsters, **−0.5% damage taken** from them (up to
−25%), and a Credits payout. Next level costs 60 × 1.15^(level − 1) XP. It's the Combat [skill](skills.md), so it has
perks every 5 levels too.

## Hull Plating

Quartermaster armour that cuts damage **from monsters only**. It does nothing in PvP. Each piece gives its set's
number, and wearing all four adds it once more.

| Set | Per piece | Full set | Recipe (per piece) |
| --- | --- | --- | --- |
| Scrap Plating | 3% | 15% | 4K, 24 Scrap Servos, 24 Vermin Hide · Rating 3 |
| Riot Plating | 5% | 25% | 30K, 60 Scrap Servos, 6 Optic Lenses, 1 Matriarch's Heart · Rating 12 |
| Warden Plating | 7% | 35% | 220K, 20 Optic Lenses, 12 Rot Glands, 1 SIGMA Reactor Core · Rating 22 |
| Null Plating | 9% | 45% | 1.5M, 30 Null Crystals, 1 Hauler Drive Engine, 4 Derelict Keycards · Rating 35 |

**Med-Patches** heal you over a few seconds: 600 Credits, 4 Vermin Hide and 2 Volatile Gel for three. 12-second
cooldown, hulls only.

## Bosses

Go to a section's arena (Hatch Terminal, or shift-click it on the Hull Map) and use the **Override Console**. Insert
the section's **Override Chip**, or pay Credits to force it. The boss shows up a few seconds later and **anyone in the
arena can join in**. Each extra fighter adds 60 to 70% to its health.

Every move is telegraphed:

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

Bosses pick up new moves as they lose health and **enrage** near the end. You get 5 to 7 minutes.

**Loot:** anyone who did at least 4% of the damage gets the full Credits, Tokens and XP and rolls the loot table. Your
odds scale with your share, from 0.5× to 2×, and the **top damage dealer rolls twice**. Drops include the boss's core,
the next section's Override Chip, scrap parts, gun parts, schematics, modules and, from the later bosses, guns.

Bosses are also the best source of **rare drill parts** for the [Drill Forge](special-drills.md): up to 35% per
contributor, 1.5× for the top damage dealer. Raid clears and bounty targets (4% at tier I up to 20% at tier V) can
drop them too.

| Boss | Health | Force-summon (at the section's grade) |
| --- | --- | --- |
| Foreman Unit KR-7 | 900 | 6K |
| The Sludge Matriarch | 2,200 | 30K |
| Core Warden SIGMA | 4,800 | 120K |
| The Brood Mother | 9,000 | 400K |
| Juggernaut Hauler | 18,000 | 1.5M |

The Quartermaster can also craft Override Chips.

## Bounties

The Bounty Board posts contracts on three families of monster: **Rogue Security**, **Vermin** and **Reactor Spawn**.
Pay the fee, then kill that family anywhere in the hulls to fill the bar. When it's full, the **target spawns next to
you** (be in a hall). It only hunts you and only you can hurt it. Kill it before the timer ends; if it gets away, the
contract stays open at half progress.

| Tier | Needs | Fee | Progress | Reward | Bounty XP |
| --- | --- | --- | --- | --- | --- |
| I | - | 1.5K | 40 | 1.2-1.8K, 10-20 Tokens | 5 |
| II | Bounty Lv 2, Grade 6 | 9K | 120 | 6-9K, 30-50 Tokens | 25 |
| III | Bounty Lv 4, Grade 12 | 45K | 300 | 30-42K, 70-110 Tokens | 100 |
| IV | Bounty Lv 6, Grade 18 | 200K | 700 | 140-190K, 150-240 Tokens | 500 |
| V | Bounty Lv 8, Prestige 1 | 900K | 1,500 | 650-850K, 320-500 Tokens | 1,500 |

Each family has its own **Bounty Level**, 1 to 9, reached at 20, 60, 150, 400, 1K, 2.5K, 6K, 15K and 40K bounty XP.
Each level is **+4% damage** to that family and **−2% damage** from it. Targets drop that family's salvage, schematics,
and from tier III up, Bounty Badges that sell for 4K.

## The Derelict Run (raid)

A private raid for **1 to 4 players**. Invite with `/raid invite <player>` (they type `/raid accept`), then the leader
picks a tier at the **Raid Airlock**. Everyone pays their own entry.

You go through **three rooms** of waves, with the doors sealing behind you, then fight the **Overseer** boss and loot
the **Salvage Vault**. The party shares **2 lives plus 1 per player**. Each knockout spends one and puts you back at
the room entrance. Run out and it's over.

Every run rolls a **modifier**: Swarm (+50% monsters), Armored (+50% health), Overclocked (faster and harder hitting),
Blackout (no lights), or nothing. Modifiers add vault rolls.

Your clear time sets your **rank**: S under 7:00, A under 10:00, B under 14:00, C otherwise, minus one step per
knockout. S adds 3 vault rolls, A 2, B 1. In the vault, right-click it for your own loot. You have 90 seconds, and
anything you don't grab goes to your inventory anyway.

| Tier | Needs | Entry | Time limit | Clear pay | Vault rolls |
| --- | --- | --- | --- | --- | --- |
| Standard | Grade 8 | 15K | 20 min | 6-9K, 40-70 Tokens | 3 |
| Hardened | Grade 18 | 180K | 22 min | 50-75K, 120-200 Tokens | 4 |
| Nightmare | Prestige 1 | 1.2M | 25 min | 400-600K, 300-480 Tokens | 5 |

Vaults hold Derelict Keycards (2.5K, needed for Null Plating), salvage, Med-Patches, ammo, gun parts, scrap parts,
schematics, modules and guns. Nightmare vaults can have Archive Shards (60K) and Legendary schematics.

| Command | Does |
| --- | --- |
| `/raid invite <player>` / `/raid accept` | Make a party |
| `/raid leave` / `/raid kick <player>` | Leave or remove someone |
| `/raid start <tier>` | Start (leader): standard, hardened or nightmare |
| `/raid vault` | Open your vault loot |

## Also counts for

Kills, boss kills, bounties and raid clears count for quests, contracts and gang contracts. The Enforcer branch of the
[perk tree](perks.md) (monster damage, boss damage, monster loot) applies here.
