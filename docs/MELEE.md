# Melee weapons

Package `melee/`, config `melee.yml`. Eight melee weapons for the Undercroft PvP rings and the Derelict Hulls, with
traits, right-click abilities, Mk I-V upgrades and hidden quirks. Commands `/armory` and `/melee` (help + admin).
Player guide: `wiki/docs/systems/melee.md`.

## Classes

- `MeleeConfig`: melee.yml (weapons, trait/ability `type` + numbers, marks and their costs, quirks/flaws, retune).
  `stamp` (hash of the file) is stored on items so held weapons rebuild their look after a config change.
- `MeleeItems`: the item. State is in the PDC (`melee_id`, `melee_mark`, `melee_quirk`, `melee_flaw`,
  `melee_revealed`, `melee_hits`, `melee_uid`, `melee_cfg`); `stats(state)` = def x mark x quirk x flaw. Damage and
  swing speed are `ATTACK_DAMAGE` / `ATTACK_SPEED` main-hand attribute modifiers (player base 1 and 4). Model
  `spacepunk:melee/<id>`. Lore text for traits/abilities is generated from the numbers.
- `MeleeManager`: implements `MeleeService`; hit modifiers, traits, abilities, damage over time, HUD segment `melee`.
- `MeleeListener`: event wiring. `ArmoryMenu`: craft/upgrade/retune. `MeleeCommands`, `MeleeModule`.

## Hit flow

1. `PrePlayerAttackEntityEvent` (LOWEST) records the swing charge (vanilla resets it before the damage event).
2. `EntityDamageByEntityEvent` LOW, cause `ENTITY_ATTACK`, damager holding a weapon, target a combat monster or a
   player where `UndercroftService#pvpAllowed` holds for both (and not a gangmate): crit quirk, backstab, rift,
   armed Overcharge, and `pve-bonus x charge` on monsters. Stored as `pending` (`HitCtx`) for step 3. Sweep damage
   from weapons is cancelled unless `allow-sweep`.
3. combat (NORMAL) scales monster hits; Undercroft (HIGH) cancels blocked PvP; gangs/prestige adjust.
4. MONITOR (only if not cancelled): traits, armed ability effects, lifesteal, kill-feed memory, reveal counter (item
   rewritten every 10 hits / on reveal), then `MeleeHitEvent`.

Ability, trait splash and bleed/burn damage go through `MeleeManager#hurt` = `target.damage(amount, player)` with
`applying` set: our LOW handler skips it, every other module's rules (PvP, grace, gang friendly fire, combat
scaling, kill credit) still apply, and our MONITOR sets `appliedOk` so side effects only follow damage that landed.
Against monsters these are multiplied by `ability-pve-mult` and the mark's PvE scaling.

Abilities (right-click, `PlayerInteractEvent` / at a valid entity) only work in a fight zone (`pvpAllowed` or
`CombatService#pveZone`). Blink raytraces blocks, needs a floor and two free blocks, stays in a fight zone and never
changes Undercroft ring (ring gates are prestige-locked).

## Contract with other modules

- `api/MeleeService`: `weaponIds`, `weaponName`, `createWeapon`, `weaponId(item)`, `lastHitBy(victim)` (cleared by a
  later `GunHitEvent`, so the Undercroft kill feed picks whichever hit came last).
- `api/event/MeleeHitEvent` (informational, after a direct hit lands). For skills/achievements.
- Objective `melee_kill` (targets `weapon:<id>`, `kind:player|monster`); achievements `up_close`, `brawler_50`,
  `hull_butcher`.
- Combat: Quartermaster recipes `melee:<id>`; legacy `weapon:<id>` items convert on profile load.
- Money: purchases use `armory:*` reasons (a Tokens failure refunds Credits with `armory:refund`). Nothing holds
  Credits, so prestige isn't blocked. Scrap parts via `ScrapService` (state = at least).
- Skills: reads `Perks.MELEE_COOLDOWN` (ability cooldown, floored at x0.5) and `Perks.MELEE_QUIRK_SENSE` (chance a
  hit counts twice toward the reveal). Combat XP comes from the combat module's normal kill reward.
- Weapons are normal items: tradeable, drop on Undercroft death, crafting/smithing with them is blocked.

## Admin

`/melee admin give <player> <weapon> [mark] | mark <player> <n> | reveal <player> | reload` (`spacepunk.admin`).
