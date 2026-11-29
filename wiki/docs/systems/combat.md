# The Derelict Hulls (monsters, bosses and raids)

The Derelict Hulls are the station's abandoned sections, overrun by **rogue security bots**, **vermin** and things
that crawled out of the reactor. It's the server's PvE: fight monsters for Credits, Tokens and salvage, summon bosses
with your friends, run Slayer-style **Bounties**, and take a party into the instanced **Derelict Run** raid.

**You can't die in the hulls.** A hit that would kill you **knocks you out** instead: you wake up at the section's
airlock (or your raid room's entrance) with a few seconds of slowness. PvP is off everywhere in the hulls, so other
players can never hurt you here. Your items are always safe.

## Getting there

| Command | What it does |
| --- | --- |
| `/combat` (`/hulls`) | Go to the **Salvage Dock** (or open the Hull Map if you're already there) |
| `/combat map` | Hull Map: travel to any section you've unlocked |
| `/combat stats` | Your Service Record (Combat Rating, kills, Bounty Levels, best raid times) |
| `/bounty` | Bounty Board / your open bounty |
| `/raid` | Raid Airlock and party commands |

The **Shuttle Board** at the station hub lists the dock (warp `derelict`) and every section under *Danger*.

The **Salvage Dock** has six terminals: the **Hull Map**, the **Bounty Board**, the **Quartermaster**, the **Raid
Airlock**, your **Service Record** and the **Shuttle** home. Two boards show the top Combat Ratings and the fastest
Derelict Runs.

## Weapons

Any weapon works, but these do the most:

- **Guns** fire in the hulls (and the Undercroft). Monsters take full gun damage; buy guns and ammo at `/gunsmith`.
  Monsters drop ammo and gun parts back.
- **[Melee weapons](melee.md)** add a **monster bonus** on every swing on top of their normal damage, plus traits
  and a right-click ability. The Quartermaster crafts the hull line from salvage (your first Pipe Wrench is free);
  the Chainblade, Rivet Shiv, Plasma Machete and Grav Hammer come from the `/armory`, where every weapon is upgraded
  to Mk V.

| Weapon | Monster bonus (Mk I) | Quartermaster recipe |
| --- | --- | --- |
| Pipe Wrench | +3 | Free (once) |
| Shock Baton | +7 | 8K Credits, 40 Scrap Servos, 20 Vermin Hide · Combat Rating 5 |
| Arc Cleaver | +14 | 60K, 12 Optic Lenses, 60 Volatile Gel, 1 Foreman's Control Core · Rating 15 |
| Void Edge | +26 | 900K, 24 Null Crystals, 1 SIGMA Reactor Core, 1 Brood Egg · Rating 30 |

The bonus scales with your swing charge, so time your hits. Old Quartermaster weapons turn into the new versions
(Mk I) the next time you log in.

## Hull sections

Each section has a safe **airlock** (monsters won't follow you in), the infested **hall**, and a **boss arena**
reached from the airlock's Hatch Terminal. More players in a hall means more monsters. About 1 in 25 spawns is an
**Elite** (glowing, x3 health, x1.5 damage, x4 rewards).

| Section | Needs | Pays like grade | Threats | Boss |
| --- | --- | --- | --- | --- |
| Cargo Spine | Grade 1 | 1-7 | Hull Rats, Duct Crawlers, Security Drones | Foreman Unit KR-7 |
| Coolant Works | Grade 6 | 6-12 | Coolant Ooze, Sentry Units, Security Drones | The Sludge Matriarch |
| Reactor Gallery | Grade 12 | 12-18 | Overloaded Drones, Riot Enforcers, Sentry Units, Rust Mites | Core Warden SIGMA |
| Hive Decks | Grade 18 | 18-25 | Brood Crawlers, Rust Mites, Scrap Golems | The Brood Mother |
| Black Archive | Prestige 1 | 25 | Archive Wardens, Spark Wisps, Null Ooze, Scrap Golems | Juggernaut Hauler |

Once you've prestiged, every grade-gated section stays open to you.

**Overloaded Drones** flash and blow up when they reach you: back off when you hear the fuse. **Sentry Units** shoot.

### What kills pay

Every kill pays Credits (grade-scaled to the section, like ore), **Combat XP**, a 4% chance at Tokens, and salvage
drops. Each section's monsters can also drop that section's **Override Chip** (rare; Elites x10).

| Salvage | From | Sells for (grade 1) |
| --- | --- | --- |
| Scrap Servo | Security bots | 12 |
| Vermin Hide | Vermin | 10 |
| Volatile Gel | Reactor spawn | 14 |
| Optic Lens | Sentries, Riot Enforcers, Golems | 90 |
| Rot Gland | Duct Crawlers, Rust Mites, Brood Crawlers | 80 |
| Null Crystal | Black Archive monsters | 600 |

Sell salvage at the Quartermaster (prices grow with your grade) or keep it for crafting. Boss drops (cores, hearts,
eggs) sell for thousands but you'll want them for gear.

## Combat Rating

Every kill gives Combat XP. Each level gives **+2% damage** to monsters and **-0.5% damage taken** from them (up to
-25%), plus a Credits payout. The cap is level 50. XP to the next level is 60 x 1.15^(level-1).

## Hull Plating

Armour from the Quartermaster that cuts damage **from monsters only** (it does nothing against players). Each piece
gives its set's number; wearing all four gives it once more.

| Set | Per piece | Full set | Recipe (per piece) |
| --- | --- | --- | --- |
| Scrap Plating | 3% | 15% | 4K, 24 Scrap Servos, 24 Vermin Hide · Rating 3 |
| Riot Plating | 5% | 25% | 30K, 60 Scrap Servos, 6 Optic Lenses, 1 Matriarch's Heart · Rating 12 |
| Warden Plating | 7% | 35% | 220K, 20 Optic Lenses, 12 Rot Glands, 1 SIGMA Reactor Core · Rating 22 |
| Null Plating | 9% | 45% | 1.5M, 30 Null Crystals, 1 Hauler Drive Engine, 4 Derelict Keycards · Rating 35 |

**Med-Patches** (600 Credits + 4 Vermin Hide + 2 Volatile Gel for 3) heal you over a few seconds; 12s cooldown, hulls only.

## Bosses

Walk into a section's arena (Hatch Terminal, or shift-click it on the Hull Map) and use the **Override Console**:
insert that section's **Override Chip**, or force it with Credits. The boss appears a few seconds later and
**anyone in the arena can fight**. Health grows 60-70% per extra fighter.

Bosses telegraph their moves, so you can dodge them:

| Ability | What it does | How to dodge |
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

Bosses get new moves at health thresholds and **enrage** near the end. Each has a time limit (5-7 minutes).

**Rewards:** everyone who dealt at least 4% of the damage gets the full Credits, Tokens and XP, and rolls the boss's
loot. Loot chances scale with your share (from x0.5 up to x2 for carrying the fight), and the **top damage dealer
rolls twice**. Loot includes the boss's core, the next section's Override Chip, scrap parts, gun parts, drill
module schematics, drill modules and (from the later bosses) guns.

Zone bosses are also the best source of **rare drill parts** for special drills: every contributor has up to a 35% chance at one (the top damage dealer x1.5). Raid clears (50%+) and Bounty targets (4% at Tier I up to 20% at Tier V) can drop them too.

| Boss | Health | Force-summon (at the section's grade) |
| --- | --- | --- |
| Foreman Unit KR-7 | 900 | 6K |
| The Sludge Matriarch | 2,200 | 30K |
| Core Warden SIGMA | 4,800 | 120K |
| The Brood Mother | 9,000 | 400K |
| Juggernaut Hauler | 18,000 | 1.5M |

You can also craft Override Chips at the Quartermaster.

## Bounties

The Bounty Board posts contracts on three threat families: **Rogue Security**, **Vermin** and **Reactor Spawn**.

1. Pay the fee and take a contract.
2. Kill that family anywhere in the hulls to fill the progress bar.
3. When it's full, the **target spawns next to you** (stand in a hall). Only you can hurt it, and it only hunts you.
4. Kill it before its timer runs out. If it escapes, the contract stays open at half progress.

| Tier | Needs | Fee | Progress | Reward | Bounty XP |
| --- | --- | --- | --- | --- | --- |
| I | - | 1.5K | 40 | 1.2-1.8K, 10-20 Tokens | 5 |
| II | Bounty Lv 2, Grade 6 | 9K | 120 | 6-9K, 30-50 Tokens | 25 |
| III | Bounty Lv 4, Grade 12 | 45K | 300 | 30-42K, 70-110 Tokens | 100 |
| IV | Bounty Lv 6, Grade 18 | 200K | 700 | 140-190K, 150-240 Tokens | 500 |
| V | Bounty Lv 8, Prestige 1 | 900K | 1,500 | 650-850K, 320-500 Tokens | 1,500 |

Each family has its own **Bounty Level** (1-9, at 20 / 60 / 150 / 400 / 1K / 2.5K / 6K / 15K / 40K bounty XP). Every
level gives **+4% damage** to that family and **-2% damage** from it. Targets also drop that family's salvage, Bounty
Badges (tier III+, sell for 4K) and schematics.

## The Derelict Run (raid)

An instanced raid for **1-4 players**. Make a party with `/raid invite <player>` (they type `/raid accept`), then the
leader picks a tier at the **Raid Airlock**. Everyone pays their own entry.

- The party enters a sealed airlock. Doors open into **three infested rooms**, each fought in waves; doors seal
  behind you. Then the **Overseer** boss, then the **Salvage Vault**.
- A shared pool of **lives** (2 + 1 per player). Every knockout spends one and sends you back to the room's entrance.
  Run out and the run fails.
- Each run rolls a **modifier**: Swarm (+50% monsters), Armored (+50% health), Overclocked (faster, harder hitting),
  Blackout (lights out) or none. Modifiers add vault rolls.
- Clearing a room pays everyone salvage Credits. Clearing the run pays a big Credits + Tokens + XP bonus.
- **Rank** from your clear time (S under 7:00, A under 10:00, B under 14:00, else C), dropping one step per knockout.
  S adds 3 vault rolls, A 2, B 1.
- In the vault, right-click the **Salvage Vault** for your personal loot (nobody can take yours). You have 90 seconds
  before the run closes; anything unclaimed goes straight to your inventory.

| Tier | Needs | Entry | Time limit | Clear pay | Vault rolls |
| --- | --- | --- | --- | --- | --- |
| Standard | Grade 8 | 15K | 20 min | 6-9K, 40-70 Tokens | 3 |
| Hardened | Grade 18 | 180K | 22 min | 50-75K, 120-200 Tokens | 4 |
| Nightmare | Prestige 1 | 1.2M | 25 min | 400-600K, 300-480 Tokens | 5 |

Vault loot: Derelict Keycards (sell for 2.5K, used for Null Plating), salvage, Med-Patches, ammo, gun parts, scrap
parts, schematics, drill modules and guns. Nightmare vaults can hold Archive Shards (60K) and Legendary schematics.

| Command | What it does |
| --- | --- |
| `/raid invite <player>` / `/raid accept` | Make a party |
| `/raid leave` / `/raid kick <player>` | Leave or remove someone |
| `/raid start <tier>` | Start (leader): standard, hardened or nightmare |
| `/raid vault` | Open your vault loot |

## Other systems

- Kills, boss kills, bounties and raid clears count for quests and contracts, and for gang contracts.
- Prestige perks in the Combat branch (monster damage, boss damage, monster loot) apply here.

## Skill

**Skills:** Combat Rating is the Combat skill in `/skills`, with 10 perks (shorter knockouts, more loot, more Bounty XP, more monster and boss damage). See [Skills](skills.md).
