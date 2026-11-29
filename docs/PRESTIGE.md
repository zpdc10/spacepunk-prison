# Prestige rewards

Package `prestige/`, config `prestige.yml`. The Shard perk tree, prestige milestones every 5 prestiges, Head Start and
the hazards inside prestige-only Black Site mines. Commands: `/perks` (`/shards`, `/perktree`), `/milestones`
(`/prestigerewards`), `/blacksites`, `/perkadmin`. Player guide: `wiki/docs/systems/perks.md`.

## Classes

- `PrestigeModule`: wiring, commands, `Perks.provider(...)`, hazard ticker, periodic save.
- `PerkManager`: per-player data (`moduleData("prestige")`, `PerkData`), stat totals per player (perk levels +
  claimed milestone stats, capped by `caps:`), buying, respec, milestone claims (+ cosmetics grants), Head Start,
  the Reinforced Frame max-health attribute.
- `PerkListener`: applies the stats no other module owns: `OreSellEvent` (sell), `MineBlocksBrokenEvent` at LOW
  (yield, Black Site yield, Motherlode), `GunHitEvent` (gun damage, headshot), `EntityDamageByEntityEvent` (PvE damage,
  lifesteal), `EntityDamageEvent` at HIGHEST (damage resist). Loads data on `ProfileLoadedEvent`, claims milestones on
  load and on `GradeChangeEvent`, pays Head Start on prestige.
- `BlackSites`: every `black-sites.check-seconds`, players standing in a pit whose `MineInfo.hazardLevel() > 0` get
  Mining Fatigue/slowness (short, refreshed) and periodic darkness, by hazard level minus `mining.hazard_resist`.
- `PerkMenu`: main menu, one page per branch (perk slots from config), milestones, Black Sites list, respec confirm.
- `PrestigeConfig`, `PerkData`, `PrestigeCommands`.

## Contract with other modules

- `api/Perks`: `Perks.value(uuid, stat)` / `Perks.multiplier(uuid, stat)`; 0 / 1.0 without this module. Stat keys and
  who reads them are documented as constants there. Read by: drill (`tokens.find`, `mining.heat`), progression
  (`mining.cargo`), raredrops (`mining.rare_find`), fishing (`fishing.<effect>`, `fishing.value`, `fishing.scales`),
  workshop (`workshop.*`), guns (`combat.reload`), `TokenDrops.scale(UUID)` (`tokens.find`). For the monsters module:
  `combat.boss_damage` and `combat.pve_loot` (`combat.pve_damage` is applied here on every hit to a non-player).
- `MineService.MineInfo.requiredPrestige()/hazardLevel()/heatMultiplier()`: Black Sites are ordinary mines in
  `mines.yml` (`deck: blacksite`, `prestige:`, `hazard:`, `heat:`). The mines module gates access by prestige and skips
  them in `/mine` with no argument; the drill multiplies heat by `heatMultiplier()`.
- Milestone titles (`prestige_title_p<N>`) and drill skins (`prestige_skin_p<N>`, model `drill_skin/prestige_p<N>`) are
  defined in code through `CosmeticsService.define` and granted with `grant`; the cosmetics module owns equipping,
  chat and the drill model swap.

## Rules

- Perk level L costs `round(cost × growth^(L-1))` Shards (reason `prestige:perk`). Respec refunds `respec.refund` of
  Shards spent, once per `respec.cooldown-hours`.
- Milestones are idempotent: claimed prestige levels are stored, so admin prestige changes and logins never pay twice.
  Bonus Shards use reason `prestige:milestone`.
- Head Start pays `head_start × nextGradeCost` Credits right after a prestige, reason `perk:head-start` (not server
  income), once per prestige level.
