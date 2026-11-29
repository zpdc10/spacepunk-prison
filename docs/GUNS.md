# Guns

Package `guns/`, config `guns.yml`. Five guns, four ammo types, gun parts, firing, reloading, spread, recoil and
scopes, the Gunsmith shop. Commands `/gunsmith` (`/guns`) and `/gun` (help + admin). Player guide:
`wiki/docs/systems/guns.md`. Weapon Rigs (module grids on guns) live in the drill module's `ModuleRig` / `/rig`.

## Classes

- `GunManager`: firing, burst fire, reloads, scopes, the ammo readout; implements `GunService`.
- `GunItems`: gun, ammo and parts items. State is in the item's PersistentDataContainer
  (`gun_id`, `gun_loaded`, `ammo_type`, `gun_parts`); models `spacepunk:gun/<id>` and `spacepunk:ammo/<id>`.
- `GunListener`: right-click to fire, Q/F to reload, sneak to aim, cleanup; blocks crafting with gun items.
- `GunsmithMenu`, `GunCommands`, `GunsConfig`.

## Contract with other modules

- `GunService` (api): gun/ammo ids, `createGun`, `createAmmo`, `createParts`, `gunId(item)`, and `lastHitBy(victim)`
  for kill messages and bounties.
- Fires `GunHitEvent(shooter, target, gunId, headshot, damage)` before damage. Damage is mutable (stims, rigs);
  cancel to block (safe zones, grace). The Undercroft listens to it.
- Guns only fire where `UndercroftService` says PvP is allowed, plus `extra-worlds` in `guns.yml`.
  `hit-mobs-anywhere` allows shooting mobs elsewhere (off by default; needed if PvE is ever added).
- Purchases use reasons starting `gunsmith:`. Gun and ammo prices scale with grade through `ProgressionService`.

## Rules

- Guns are hitscan with range falloff and headshot multipliers; all stats in `guns.yml` (`guns:`, `ammo:`).
- Prices are Credits plus gun parts. The Plasma Lance needs Prestige 1.

## Skills (docs/SKILLS.md)

`GunManager#tune` folds `guns.spread`, `guns.recoil` and `guns.magazine` into the Weapon Rig multipliers; `fireOnce` reads `guns.ammo_save` (capped 50%). Gunnery XP comes from `GunHitEvent`. No skill stat touches damage.
