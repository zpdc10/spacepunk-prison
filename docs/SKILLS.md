# Skills module (`skills/`, `skills.yml`)

One 1-50 skill for every activity, a perk every 5 levels, one `/skills` menu, and Station Rank (the average skill
level) with milestone rewards. Player wiki: `wiki/docs/systems/skills.md`.

## Who owns what

| Skill | Level and XP owned by | XP source in code |
| --- | --- | --- |
| Mining | `mining/` (MiningService) | unchanged |
| Fishing | `fishing/` (FishingService) | unchanged |
| Combat | `combat/` (CombatService, Combat Rating) | unchanged |
| Engineering | `skills/` | `Skills.activity(.., ENGINEERING, "craft", n, stage, "quality:q"[, "offline"])` in `WorkshopManager#crafted`; `"assembly"`, `"refurbish"` |
| Agility | `skills/` | `Skills.activity(.., AGILITY, "run", 1, "deck:n", "daily"?, "expert"?, "pb"?, "record"?)` in `ParkourManager#finish`; data cores from `ObjectiveProgressEvent` `parkour_core` |
| Chemistry | `skills/` | `Skills.activity(.., CHEMISTRY, "dose", doses, "ring:n")` in `LabManager#collect` (own still only) |
| Smuggling | `skills/` | `ContrabandSmuggledEvent` |
| Gunnery | `skills/` | `GunHitEvent` (MONITOR, not cancelled), per shooter/target cooldown |
| Salvage | `skills/` | `ObjectiveProgressEvent` `rare_drop` / `scrap_find` (by `rarity:` target); `Skills.activity(.., SALVAGE, "cache", n)` in `RareDropsManager#openCaches` |
| Commerce | `skills/` | `Skills.activity(.., COMMERCE, "fee", credits)` + `"sale"` in `AuctionManager#list` and `ExchangeManager#paySeller` (online sellers) |

Skills data is JSON in `moduleData("skills")` (`SkillsData`: tracks, claimed rank milestones, best rank). Never reset
by prestige. Mining/Fishing/Combat levels are read from their services every 5 s (`refreshAll`), which also announces
Fishing/Combat skill perks unlocked by those modules' level-ups and pays Station Rank milestones.

## API (additive)

- `api/Skills`: static, like `Objectives`. `Skills.activity(player, skill, action, units, tags...)` reports what a
  player did; `skills.yml` prices it. `Skills.xp(player, skill, xp, source)` adds raw XP. `Skills.level(uuid, skill)`,
  `Skills.stationRank(uuid)`. All no-ops without the module. The javadoc lists every action and tag.
- `api/Perks`: now has extra sources, `Perks.source(id, provider)`. `Perks.value` adds the prestige module's value and
  every source's. The skills module is source `skills`, so **every existing Perks stat a module reads also takes skill
  perks** (fishing effects, workshop speed/value/offline/discount/double craft, combat damage/loot, reload, rare find...).
- New Perks stats (read by the module named): `workshop.heat`, `workshop.quality`, `workshop.locker` (workshop);
  `parkour.reward`, `parkour.double_roll`, `parkour.core_sense`, `parkour.recovery` (parkour); `agility.hub_speed`
  (skills applies it as a MOVEMENT_SPEED modifier in `hub-worlds`); `chemistry.cook_speed`, `chemistry.doses`,
  `chemistry.high`, `chemistry.comedown`, `chemistry.guard`, `smuggling.detect`, `smuggling.bribe`, `smuggling.hide`,
  `smuggling.fence`, `smuggling.crack` (undercroft); `guns.spread`, `guns.recoil`, `guns.magazine`, `guns.ammo_save`
  (guns, through `GunDef#tuned`); `salvage.scrap`, `salvage.cache`, `salvage.relic_double` (raredrops);
  `commerce.auction_fee`, `commerce.auction_listings` (auction), `commerce.exchange_tax`, `commerce.exchange_orders`
  (exchange); `combat.knockout`, `combat.bounty_xp` (combat); `melee.ability_cooldown`, `melee.quirk_sense` (melee, handling only:
  Combat perks at 5, 30 and 40). Melee kills on hull monsters already give Combat XP through the combat module's
  normal kill reward, so `MeleeHitEvent` isn't priced separately.
- `ObjectiveTypes.SKILL_LEVEL` (`skill:<id>`, `level:<n>`) and `STATION_RANK` (`rank:<n>`), registered by skills.

## skills.yml

Each skill: `owner` (mining/fishing/combat, or absent when skills owns it), `name`, `color`, `icon`, `summary`,
`level-text`, `xp-base` (XP for L→L+1 = base × `xp-growth`^(L-1)), `xp` (activity prices; nested maps are rarity
tables), `per-level` (stats × (level-1)) and `perks` (`level`, `name`, `description`, `stats`). Stat names contain
dots, which Bukkit reads as nested sections; `SkillsConfig.numbers` flattens them back.

Rules for numbers:
- Gunnery perks must stay handling-only (no damage stat), and Combat perks PvE-only (`combat.pve_damage`,
  `boss_damage`, `pve_loot`; never `damage_resist`, `lifesteal` or `max_health`, which also work in PvP).
- Commerce XP is priced from fees/tax as a share of the player's next rank-up cost so it can't be farmed with alts.

Station Rank: `floor(average level)` over every skill whose owner module is installed. `station-rank.milestones`
pay Tokens (× `TokenDrops.scale`), titles (cosmetic ids `skills_rank_<n>`) and a drill skin (`skills_skin_rank_50`,
model `drill_skin/station_legend`, art in `tools/resourcepack/cosmetics_art.py`).

## Commands

`/skills [skill|rank]` (`/skill`, `/sk`, `/stationrank`); `/skillsadmin give|set|info|reload`.

## Follow-ups

- The exchange's "You get" preview shows tax before the Commerce discount.
