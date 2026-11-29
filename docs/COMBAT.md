# Combat (PvE): the Derelict Hulls

Package `combat/`, config `combat.yml`, world `derelict_hulls` (built automatically on first start, spread over ticks;
`combat-world.yml` stores the layout version). Player wiki: `wiki/docs/systems/combat.md`.

## Layout (all computed from combat.yml, nothing stored)

- **Salvage Dock** at the origin (33x33): terminals Hull Map, Bounty Board, Quartermaster, Raid Airlock, Service
  Record, Shuttle; two boards (top Combat Ratings, fastest runs).
- **Zones** along +X every `zone-spacing` blocks: a hall (`size` square, `height` tall, pillars, seeded clutter) with
  a 7-long **airlock** on its west wall (safe) and a round **arena** (radius 18) 120 blocks north, entered through a
  safe **alcove** with the Override Console.
- **Raid slots** from `raid-z` along +Z: start room, 3 wave rooms, boss room, vault, joined by corridors with
  iron-bar doors the run opens and closes.

Safe spots (`CombatModule#safeSpot`): dock, airlocks, alcoves. Monsters don't target players there and are leashed
back to their bounds.

## Rules and hooks

- `api/CombatService` (registered by the module): `pveZone` (the whole hulls world), `isMonster`, `combatLevel`,
  `bountyLevel`. Guns call `pveZone` in `GunManager#canFire`, so guns fire at monsters here; players still can't be
  hit (`canHitPlayers` is Undercroft-only).
- Knockouts: `CombatListener#onLethal` (HIGH) cancels lethal damage in the hulls before core `SafeZones` (HIGHEST)
  and calls `CombatModule#knockout` (raids spend a life).
- Damage in: monster damage comes from config (`Monster#damage`), boss abilities pass an exact amount through
  `CombatModule#abilityHit`; resists = Combat Rating + Bounty Level + Hull Plating (prestige `combat.damage_resist` is
  applied by the prestige module).
- Damage out: the melee module adds its weapons' monster bonus (x swing charge) at LOW, before `CombatListener#onHit`
  (NORMAL) applies `CombatManager#damageMult` (Combat Rating, Bounty Level,
  monster armour points, prestige `combat.boss_damage` on bosses). Gun hits get the multiplier on `GunHitEvent`.
  The prestige module applies `combat.pve_damage` itself. Health above 1000 is virtual: the entity has at most 1000
  real HP and incoming damage is divided by `Monster#hpScale`.
- Loot: `CombatManager#roll` (chance lines) / `rollOne` (weighted vault rolls), kinds item, ammo, parts, gun, module,
  schematic, scrap (raredrops source `combat`), tokens, credits. Chances x `Perks.PVE_LOOT`.
- Drill parts: `CombatModule#drillPart` calls `DrillService.rollDrillPart(p, "boss")` on zone boss kills, raid
  clears and bounty wins, at the `drill-parts` chances in combat.yml.
- Money: kills, bosses, bounties and raids pay `income:combat`; fees use `combat:*` reasons.
- Events: `MonsterKilledEvent` (kind mob/elite/boss/bounty/raid_boss), `RaidCompletedEvent`.
- Objectives: `kill_monster`, `kill_boss`, `bounty_complete`, `raid_clear`. Gang contracts: `monsters_slain`,
  `bosses_slain`, `bounties_done`, `raids_cleared`.
- Core `WorldRules` turns monster spawning off in every world; the module turns `spawn_monsters` back on for its own
  world (natural spawning stays off; every monster is a plugin spawn).

## Data

`PlayerProfile.moduleData("combat")` (`CombatData`): Combat XP/level, bounty XP per family, the open bounty
(progress survives logouts; the target doesn't), kill/boss/raid stats, best raid times, claimed free recipes.
`combat-records.json`: fastest clears per tier and top ratings for the dock boards.

## Admin

`/combatadmin reload | rebuild | clear | spawn <mob> [elite] | boss <zone> | give <player> <id> [n] | xp <player> <n> | tp | endraids`
(permission `spacepunk.admin`). `rebuild` re-places every block of the world (needed after changing zone sizes or
raid slots).

## Skills (docs/SKILLS.md)

Combat Rating is the Combat skill in `/skills`; its perks are Perks stats from skills.yml. Knockout slowness reads `combat.knockout`; bounty wins read `combat.bounty_xp`; `combat.pve_damage`, `boss_damage` and `pve_loot` work as before.

## Melee weapons

Owned by the melee module (`docs/MELEE.md`). Quartermaster recipes with `result: "melee:<id>"` create the weapon
through `MeleeService`; pre-melee `weapon:<id>` items are swapped for Mk I melee weapons on profile load
(`CombatListener#convertLegacyWeapons`). The Quartermaster has an Armory button (slot 51).
