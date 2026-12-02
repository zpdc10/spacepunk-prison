# Architecture

One Paper plugin, split into feature modules that each own one package. Modules never import each
other's packages; they talk only through `dev.spacepunk.prison.api` (services + events). That lets
several people (or agents) work in parallel with few merge conflicts.

Design doc (source of truth for gameplay): https://claude.ai/artifact/AJtY7m7ZK2CK9ygxJhHukC

## Platform

- Paper **26.3** (`io.papermc.paper:paper-api:26.3.build.262-stable`), Java **25**.
- Vanilla clients only. Custom visuals come from the required server resource pack, using the
  `minecraft:item_model` data component (and custom model data where useful). No client mods.
- Commands use Paper Brigadier `BasicCommand`, registered via `SpacepunkPrison#addCommand(...)` from a
  module's `enable()`. Do not add commands to `plugin.yml`.
- Text uses MiniMessage via `util.Text`. Item names/lore: `Text.item(...)` (non-italic).
- Persistence: SQLite via `data.ProfileStorage`. Per-player module state goes in
  `PlayerProfile.moduleData("<module id>")` as a JSON string you (de)serialize with Gson.
  Call `ProfileService.markDirty(uuid)` after changes. Read profiles after `ProfileLoadedEvent`, not on join.
- Global (non-player) module state: your own YAML/JSON file in the plugin data folder, or your own
  SQLite table created in your module with its own connection.
- Main thread for all Bukkit/profile access. Heavy work (mine refills, file IO) off-thread.

## Ownership

| Package / path | Owner workstream | Provides |
| --- | --- | --- |
| `api/`, `core/`, `data/`, `economy/`, `util/`, `SpacepunkPrison.java`, `build.gradle.kts` | core (main thread) | Services registry, profiles, 3-currency economy, `/balance`, `/eco`; `core/SafeZones` (no damage/hunger/death drops outside `UndercroftService#pvpAllowed`), `core/WorldRules` (weather off, vanilla mob spawning + stray mobs, daylight, phantoms, raids, fire spread, advancement chat off in every world; vanilla XP fully off: no orbs/gains, XP zeroed on join, no enchanting/anvil/grindstone; the XP bar is only drawn client-side by fishing) |
| `mines/` + `mines.yml` | mines | `MineService`, fires `MineBlocksBrokenEvent`, mine refills, `/mine` |
| `progression/` + `progression.yml` | progression | `ProgressionService`, grades 1-25, prestige, cargo hold, selling, `/rankup` `/prestige` `/sell` |
| `drill/` + `drill.yml` + `special-drills.yml` | drill | The drill item, frames, enchants, modules, heat, drill menu; special drills (rare drill parts from every activity, the Drill Forge `/forge`, hangar, hidden quirks). `DrillService.rollDrillPart(player, source)` lets any module drop drill parts (source `boss` is reserved for bosses) |
| `mining/` + `mining.yml` | mining | `MiningService`: Mining level 1-50 + perks (kept through prestige), ore collections (tier sell bonus via `OreSellEvent`), random mine events (Ore Surge, Gas Leak, Cave-In, Patrol Drone) in occupied mines, sidebar section `mining`, `/mining` `/miningadmin`. See `docs/MINING.md` |
| `hud/` + `hud.yml` | hud | `HudService` (shared action bar), sidebar, tab list, per-break feedback, `/hud` |
| `gangs/` + `gangs.yml` | gangs | `GangService`, crews and ranks, gang bank (prestige lock), crew chat, upgrades, crew boosters, weekly contracts and leaderboard, turf ownership, crew hideouts (world `gang_hideouts`, warp `hideout`, shared stash), scheduled gang wars in the Undercroft, `/gang` `/gc`. See `docs/GANGS.md` |
| `resourcepack/` (Java) + `/resourcepack/` (pack sources) | resource pack | Pack build + hosting + required-pack prompt on join; all textures/models |
| `raredrops/` + `raredrops.yml` | rare drops | Tiered finds while mining, relic collections (sell bonus via `OreSellEvent`), salvage caches, blueprint fragments → drill modules, `/salvage` |
| `auction/` + `auction.yml` | auction house | The Black Market: buy-it-now + escrowed auctions, fees/tax sink, `auctions.json`, `/ah`; blocks prestige while the player leads a bid (`PrestigeAttemptEvent`) |
| `quests/` + `quests.yml` | quests | `QuestService` + `ObjectiveTypes` (generic objective API), story questline, tutorials, daily/weekly contracts, monthly Contract Track, quest NPCs, sidebar tracker, `/quests` `/contracts` `/questadmin`. See `docs/QUESTS.md` |
| `parkour/` + `parkour.yml` | parkour | Daily maintenance run + expert run per mine (generated next to it), reward rolls, best times/records, weekly time-trial boards with prizes (`parkour-weekly.json`), hidden data cores, `parkour-<mine>` warps, `/parkour` `/parkouradmin` |
| `fishing/` + `fishing.yml` | fishing | `FishingService`, fires `FishCaughtEvent` / `SeaCreatureKilledEvent`; the `station_waters` world (hub + one pool per deck), catches, reel-in minigame, soulbound rod (tiers, enchants, lures, bait), sea creatures, collections, weekly leaderboard, `/fish` `/rod` `/waters` `/fishadmin`. See `docs/FISHING.md` |
| `undercroft/` + `undercroft.yml` | undercroft | `UndercroftService` (PvP zones, drug labs for gangs), the Undercroft world: prestige-gated rings, grace + combat tag, death drops, bounty tags, hot ore, labs + stims, supply drops, checkpoint scan/bribe, `/fence`, `/undercroft`. Warp `undercroft`. See `docs/UNDERCROFT.md` |
| `melee/` + `melee.yml` | melee | `MeleeService`, fires `MeleeHitEvent`; eight melee weapons (item attributes for damage/speed, traits on full swings, right-click abilities, bleed/burn over time) that only do anything special in Undercroft PvP rings and on combat monsters, Mk I-V upgrades, hidden quirks/flaws (revealed after N hits, retune to reroll), the Armory `/armory`, `/melee`. Weapon state lives on the item (PDC). The combat Quartermaster crafts the hull line through `MeleeService`. See `docs/MELEE.md` |
| `guns/` + `guns.yml` | guns | `GunService`, fires `GunHitEvent`; guns, ammo, gun parts, reload/recoil/spread/scopes, `/gunsmith`, `/gun` |
| `workshop/` + `workshop.yml` | workshop | `WorkshopService`, private hull bays (own void world, plot grid), machines, power/heat/coolant, conveyors, Bay Locker, daily goods market, Assembly Bench, `/ws` `/wsadmin`, warp `workshop`. See `docs/WORKSHOP.md` |
| `prestige/` + `prestige.yml` | prestige | Shard perk tree (`api/Perks` stat lookups every module reads), milestones every 5 prestiges (titles/skins via `CosmeticsService`, bonus Shards, permanent stats), Head Start, Black Site hazards, `/perks` `/milestones` `/blacksites` `/perkadmin`. See `docs/PRESTIGE.md` |
| `station/` + `station.yml` | station | Hub world + layout, `WarpService` (warps, hub spawn), terminals, leaderboard holograms + `/top`, the traveling merchant + `/merchant`, ambient effects, `/hub` `/warp` `/warps` `/stationadmin`. See `docs/STATION.md` |
| `combat/` + `combat.yml` | combat | `CombatService` (`pveZone`, `isMonster`, `combatLevel`, `bountyLevel`), fires `MonsterKilledEvent` / `RaidCompletedEvent`; the Derelict Hulls world (`derelict_hulls`): Salvage Dock, infested hull sections with airlocks, boss arenas with Override Consoles, raid instance slots; monsters (virtual HP above 1000), knockouts instead of deaths, zone bosses with abilities/phases and contribution loot, Bounties with per-family Bounty Levels, the Derelict Run raid (parties, waves, lives, ranks, vault), Combat Rating, Quartermaster (melee weapons, Hull Plating, chips, Med-Patches), `/combat` `/bounty` `/raid` `/combatadmin`, warps `derelict` + `derelict-<zone>`. Guns fire in the hulls via `pveZone`. See `docs/COMBAT.md` |
| `events/` + `events.yml` | events | Station Broadcasts (timed server-wide boosts, boss bar + sidebar section `events`), the Station Fund (Tokens sink that buys a broadcast), the Station Overseer election (term perks), `events.json`, `/events` `/overseer`. Publishes boosts through `api/Boosts` (sources `event`, `overseer`) and applies the ore-yield and sell boosts itself |
| `exchange/` + `exchange.yml` | exchange | The Commodity Exchange: a pooled order book (buy orders + sell offers, price-time matching, fills at the resting price) for ore (cargo hold), fish and scrap parts (inventory) and workshop goods (Bay Locker); escrow, 2% seller tax, `exchange.json`, `/exchange`. Blocks prestige while a player has open orders or uncollected goods |
| `cosmetics/` + `cosmetics.yml` | cosmetics | `CosmeticsService`: titles, drill skins, particle trails; owning/equipping (`/cosmetics` wardrobe), the Cosmetics Boutique (`/boutique`), the server chat format (`[title] [gang] name » msg`, AsyncChatEvent renderer at NORMAL). Other modules unlock cosmetics with `grant`, and can `define` their own (prestige milestones). The drill reads `drillSkinModel` for its item model. See `docs/COSMETICS.md` |
| `drones/` + `drones.yml` | drones | `DroneService`: companion drones (item display following the player), XP from `ObjectiveProgressEvent`, marks (Shard sink), bonuses: sell (`OreSellEvent`), Token top-ups (`drone:siphon`), extra scrap rolls, Scales, Borer zaps (`breakBlocks` cause MODULE), `/drone`. See `docs/DRONES.md` |
| `achievements/` + `achievements.yml` | achievements | `AchievementService`, fires `AchievementUnlockEvent`; config-driven goals counted from `ObjectiveProgressEvent` or stats, points, point milestones (cosmetics), `/achievements`. See `docs/ACHIEVEMENTS.md` |
| `skills/` + `skills.yml` | skills | One 1-50 skill per activity (Engineering, Agility, Chemistry, Smuggling, Gunnery, Salvage, Commerce owned here; Mining, Fishing, Combat read from their modules) with per-level bonuses and perks, Station Rank (average level) milestones (Tokens, titles, drill skin), `/skills` `/skillsadmin`. Implements `api/Skills` (activities report XP) and is a `Perks` source (`skills`), so skill perks reach other modules as Perks stats. See `docs/SKILLS.md` |
| `votes/` + `votes.yml` | votes | Vote rewards from listing sites through NuVotifier (hooked by reflection, optional): per-vote Credits/Tokens/scrap, offline votes in `votes.json`, daily streaks, streak and total milestones (titles via `CosmeticsService`), the Uplink Surge (`api/Boosts` source `vote`), objective `vote`, `/vote` `/voteadmin`. See `docs/VOTES.md` |
| `discord/` + `discord.yml` | discord | Discord webhook alerts: an embed when a player joins for the first time, sent off the main thread, inmate count in `discord.json`. Webhook URL only in the server copy of `discord.yml` or env `SPACEPUNK_DISCORD_WEBHOOK`, never in the repo. `/discordadmin`. See `docs/DISCORD.md` |
| `guide/` + `guide.yml` (read from the jar; an optional server `guide.yml` overrides keys) | guide | In-game onboarding: `/guide` (`/help`) chapters as books, first-visit briefings, boss bar checklists, info boards (station wings, mine pads, fishing hub, Undercroft checkpoint, each workshop bay), `/guideadmin`. Follows players through `ObjectiveProgressEvent`, warps, worlds, menus and commands; never calls into other packages. See `docs/GUIDE.md` |

Changing anything in `api/` (new method, new event) affects everyone: keep it additive, and mention it
in your PR description. If you need something from another module, add an interface method or event in
`api/` rather than reaching into their package.

Modules are discovered by class name in `SpacepunkPrison.MODULE_CLASSES`
(`dev.spacepunk.prison.<id>.<Name>Module`, implementing `core.FeatureModule` with a no-arg constructor).
Load order: resourcepack, quests, cosmetics, mines, station, progression, drill, mining, gangs, hud, fishing, raredrops, auction, trade, undercroft, guns, melee, workshop, parkour, combat, prestige, drones, achievements, skills, events, exchange, votes, discord, guide. Missing classes are skipped, so each module can
land independently.

## Event flow when a player mines

1. Player breaks a block in a mine. Mines module cancels vanilla drops, removes the block, and fires
   `MineBlocksBrokenEvent(cause=HAND, ores={material: 1})`.
2. Drill (NORMAL priority): applies Yield (multiplies `ores`), adds heat, rolls Tokens, and may proc
   area enchants, which call `MineService.breakBlocks(..., ENCHANT)`. That fires another
   `MineBlocksBrokenEvent` with cause ENCHANT (drill must not proc enchants again on non-HAND causes).
3. Progression (HIGHEST): adds `ores` to the cargo hold, or auto-sells (price × `sellMultiplier`).
4. HUD (HIGH snapshot, MONITOR): measures what actually went into the hold, then shows it on the action bar
   (`⛏ +14 Iron Ore → hold  +3 ✦`), plays a pickup click and sparks for the miner, and raises the cargo-full alarm.

## Quest objectives (any module)

Report what players do with `Objectives.report(player, ObjectiveTypes.X, amount, targets...)` (no-op without
the quests module) and call `Objectives.register(type, "Display name")` once from your `enable()`; quests and
contracts that use a type stay hidden until it is registered. The type list and targets are in `api/ObjectiveTypes`.
Every report also fires `api.event.ObjectiveProgressEvent` (whether or not a quest wanted it), which the guide's
checklists follow; a new system's tutorial steps can be added to `guide.yml` with `on: objective:<type>`.
Quest, contract and parkour Credits pay with reasons `income:quest`, `income:contract`, `income:parkour`.

## Screen ownership (HUD)

The hud module owns the action bar. Never call `sendActionBar` directly when `HudService` is registered:
use `HudService#flash` for a short notice, or `HudService#segment(player, key, text)` for a persistent part
(the drill's heat gauge is segment `heat`, parkour's timer is segment `parkour`). Modules can add a few sidebar lines with
`HudService#sidebarSection(player, key, lines)` (quests shows the tracked quest as section `quests`). Fall back to `sendActionBar` only if the service is missing.
The sidebar uses a per-player scoreboard, so any future nametag/team feature must add its teams to each
player's board (ask the hud module for a hook) instead of the main scoreboard. Boss bars: mines shows the
current mine's fill; the hud uses none (cargo lives on the sidebar).

## Money that never counts toward prestige

Prestige wipes Credits (and pays Shards, never Tokens). Server income (EconomyService reasons starting
`sell:` or `income:`) is tracked per run as "earned this run". Player-to-player money must use any other reason (the Commodity Exchange uses `exchange:escrow`, `exchange:refund`,
`exchange:sale`): the auction house uses `auction:buy`,
`auction:bid`, `auction:sale`, `auction:refund` and `auction:fee`. Anything that holds a player's Credits outside
their balance (escrow, banks) must stop that money surviving a prestige: listen to `PrestigeAttemptEvent` and
`deny(...)` it while the player has money held (the auction house does this for leading bids).

## Gangs hooks

`GangService` (see docs/GANGS.md): `gangOf`/`sameGang` for PvP and bounties (gangmates already can't hurt each
other), `registerContractObjective` + `addContractProgress` to feed weekly gang contracts from any module
(`fish_caught`, `goods_processed`, `pvp_kills`, `contraband_smuggled`, `parkour_runs`, `quests_done`),
`addPoints` for the weekly leaderboard, `setTerritoryOwner` + `depositFromServer` for Undercroft labs. Gang bank
moves use reasons `gang:deposit` / `gang:withdraw`, so they never count as server income for prestige.
`GangMembershipEvent` fires on join/leave/rank/disband/recolor so tags can refresh.

## Skills and permanent bonuses

`api/Perks` is the one place every module reads permanent per-player bonuses. The prestige module is its main
provider (Shard perk tree, milestones); extra sources added with `Perks.source(id, provider)` are summed in (the skills
module is source `skills`). So a module that reads a stat gets both, and a new skill perk can reuse an existing stat.
Activities report skill XP with `Skills.activity(player, skill, action, units, tags...)` (priced in `skills.yml`); see
`docs/SKILLS.md` for the actions and the stats each module reads.

## Server-wide boosts

`api/Boosts` holds server-wide bonuses by source (the events module sets `event` for a Station Broadcast and
`overseer` for the elected Overseer's perks, and the votes module sets `vote` during an Uplink Surge); sources stack. Multiplier stats (1.0 = none): `ore-yield` and `sell`
(applied by the events module through `MineBlocksBrokenEvent` / `OreSellEvent`), `tokens` (inside
`TokenDrops.scale`, so every activity Token find), `rare-drops` (raredrops), `scrap` (`ScrapService#roll`),
`workshop-speed` (workshop processors), `exchange-tax`, `event-frequency`, `event-duration`. Additive fishing stats
`fishing.<effect>` (e.g. `fishing.bite-speed`) are added to the angler's effects. A new system that should feel
"double X" events reads `Boosts.multiplier("<its stat>")` where it computes the reward, and the new stat can then be
used in `events.yml`.

## Map protection (default deny)

Core's `MapProtection` (`api.ProtectionService`) cancels, at LOWEST priority in every world, any block break,
place, bucket, sign edit, block-altering right-click (tools, pots, containers...), item frame/armor stand edit,
and any world change (explosions, fire, liquid flow, pistons, growth, fading). Ops included. Exceptions:
- ore inside a mine pit (`MineService.mineAt`), handled by the mines module;
- rules a module registers: `allowBreak` / `allowPlace` / `allowUse` (player + block) and `allowEnvironment`
  (block), e.g. a workshop bay for its owner, Undercroft veins, supply drops and labs;
- admins with `/buildmode` on (permission `spacepunk.admin`; off by default and reset on rejoin).
New areas are protected automatically; register a rule for anything players should be able to change.

## Places and warps

The station hub is the main hub (world `station`); everything else lives in its own area and is reached by a
warp. Register destinations with `WarpService` (category `planetside`/`danger` show on the hub Shuttle Board,
`private` for per-player places) and listen to `PlayerWarpEvent` to gate trips. Hub terminals and what they run
are listed in `docs/STATION.md`.

## Currencies

`CREDITS` (sell ore → grade rank-ups), `TOKENS` (activity drops: mining, fishing, workshop, parkour, quests → enchants; scale with `api/TokenDrops`), `SHARDS` (prestige → frames,
permanent bonuses). Use `EconomyService`; it fires `CurrencyChangeEvent`.

## Balance targets

- 25 grades over 5 decks (5 grades each). Grade cost grows ~45% per grade (tune in config).
- 50 to 100 hours of active play from grade 1 to first prestige.
- All numbers in YAML config, never hard-coded.

## Asset keys (contract between drill/mines/progression and the resource pack)

Items reference models as `spacepunk:<path>` through the `item_model` component. The resource pack
workstream must provide every key below; other workstreams should use only these keys (add new ones
here in the same PR that needs them, and the pack falls back to a vanilla look until it exists).

| Key | Used for |
| --- | --- |
| `spacepunk:drill/rusted` | Drill, Rusted frame |
| `spacepunk:drill/salvaged` | Drill, Salvaged frame |
| `spacepunk:drill/industrial` | Drill, Industrial frame |
| `spacepunk:drill/military` | Drill, Military frame |
| `spacepunk:drill/prototype` | Drill, Prototype frame |
| `spacepunk:drill/special/scrapjaw`, `spacepunk:drill/special/magma_bore`, `spacepunk:drill/special/cryo_auger`, `spacepunk:drill/special/tidebreaker`, `spacepunk:drill/special/void_lance`, `spacepunk:drill/special/wardens_breaker` | Special drills built at the Drill Forge (`special-drills.yml` designs; art in `tools/resourcepack/special_drills_art.py`). Shown on the drill while installed (a drill skin still wins) |
| `spacepunk:drill_part/chewed_gearbox`, `spacepunk:drill_part/reactor_coil`, `spacepunk:drill_part/cryo_lattice`, `spacepunk:drill_part/void_lens`, `spacepunk:drill_part/slag_heart`, `spacepunk:drill_part/gyro_spindle`, `spacepunk:drill_part/surge_capacitor`, `spacepunk:drill_part/pressure_seal`, `spacepunk:drill_part/abyssal_gland`, `spacepunk:drill_part/contraband_coil`, `spacepunk:drill_part/warden_servo`, `spacepunk:drill_part/contract_seal` | Drill parts (`special-drills.yml` parts), the rare finds special drills are built from |
| `spacepunk:module/<module_id>` | Every drill, rod, weapon and exo module has art at its id (drill.yml `modules:`, e.g. `magnet_coil`, `bent_servo`, `phase_cloak`), plus `unknown` (fallback for modules without art yet) |
| `spacepunk:ui/<name>` | Menu icons and filler panes, see the list below |
| `spacepunk:ui/heat_gauge` | Heat gauge, 9 stages: set `custom_model_data` floats `[heat 0.0-1.0]` |
| `spacepunk:ui/enchant/<enchant_id>` | Drill bay enchant icons (`bore_speed`, `yield`, `token_siphon`, `shaped_charge`, `jackhammer`, `cutting_laser`, `overclock`, `salvage_sense`, `coolant`, plus `locked`) |
| `spacepunk:ui/socket_empty`, `ui/socket_locked`, `ui/modules`, `ui/frame_upgrade`, `ui/close` | Drill bay sockets and buttons |
| `spacepunk:drill_skin/station_legend` | Station Rank 50 drill skin (skills module; art in `tools/resourcepack/cosmetics_art.py`) |
| `spacepunk:drill_skin/prestige_p10` ... `drill_skin/prestige_p100` | Prestige milestone drill skins (every 10 prestiges; art in `tools/resourcepack/prestige_art.py`) |
| `spacepunk:currency/token` | Token item/icon |
| `spacepunk:currency/shard` | Prestige Shard icon |
| `spacepunk:currency/credit` | Credits (scrip) icon |
| `spacepunk:fish/<fish_id>` | Fish from `fishing.yml` (art in `tools/resourcepack/fishing_art.py`, generated for every fish id found there), e.g. `spacepunk:fish/rust_minnow` |
| `spacepunk:rod/<tier>` | Fishing rod tiers (`condition` on `fishing_rod/cast`): `spacepunk:rod/bent_wire`, `scrap_spinner`, `carbon_line`, `mag_rail`, `void_angler` |
| `spacepunk:fishing/junk/<id>`, `fishing/lure/<id>`, `fishing/bait/<id>` | Fishing junk, lures and bait icons, e.g. `spacepunk:fishing/lure/spinner`, `spacepunk:fishing/bait/grub_paste` |
| `spacepunk:fishing/scale`, `spacepunk:fishing/cooler`, `spacepunk:fishing/collection`, `spacepunk:fishing/leaderboard`, `spacepunk:fishing/waters` | Fishing menu icons |
| `spacepunk:ui/rod_enchant/<id>` | Rod bay enchant icons, e.g. `spacepunk:ui/rod_enchant/lure_speed` |
| `spacepunk:gun/rivet_pistol`, `gun/scrap_smg`, `gun/breach_shotgun`, `gun/bolt_rifle`, `gun/plasma_lance` | Guns (32x32, held level like a gun; art in `tools/resourcepack/undercroft_art.py`) |
| `spacepunk:gun/parts` | Gun parts (gunsmith currency) |
| `spacepunk:ammo/pistol`, `ammo/rifle`, `ammo/shell`, `ammo/cell` | Ammo |
| `spacepunk:stim/rust`, `stim/overdrive`, `stim/coldsleep`, `stim/static` | Undercroft stims |
| `spacepunk:contraband/sludge`, `contraband/rust_flakes`, `contraband/cryo_gel`, `contraband/volt_salt` | Stim ingredients |
| `spacepunk:contraband/hot_scrap`, `contraband/hot_crystal`, `contraband/hot_core` | Hot ore |
| `spacepunk:contraband/bounty_tag`, `contraband/lining`, `contraband/tech_crate` | Bounty tag, Smuggler's Lining, Smuggled Tech Crate |
| `spacepunk:workshop/machine/intake`, `spacepunk:workshop/machine/crusher`, `spacepunk:workshop/machine/generator`, `spacepunk:workshop/machine/depot`, `spacepunk:workshop/machine/radiator`, `spacepunk:workshop/machine/washer`, `spacepunk:workshop/machine/pump`, `spacepunk:workshop/machine/furnace`, `spacepunk:workshop/machine/chute`, `spacepunk:workshop/machine/forge`, `spacepunk:workshop/machine/fabricator` | Workshop machines: 3D cube models (front = north) shown by item displays and in hand |
| `spacepunk:workshop/conveyor` | Conveyor item (the pack also restyles the repeater block as an animated belt: `minecraft:blockstates/repeater.json`) |
| `spacepunk:workshop/splitter`, `spacepunk:workshop/merger`, `spacepunk:workshop/filter` | Belt part items. In the world they are repeaters marked by delay (2 splitter, 3 merger, 4 filter; 1 is a plain conveyor), and `repeater.json` draws each delay as the belt with its own hub |
| `spacepunk:workshop/goods/copper_ingot`, `spacepunk:workshop/goods/wiring_harness` (and one per good in `workshop.yml`) | Workshop goods and components, drawn by `tools/resourcepack/workshop_art.py` |
| `spacepunk:workshop/ui/bay`, `spacepunk:workshop/ui/locker`, `spacepunk:workshop/ui/market`, `spacepunk:workshop/ui/shop` (plus assembly, machines, expand, access, input, output, rotate, toggle_on, toggle_off, source, filter, pickup, decor) | Workshop menu icons |
| `spacepunk:raredrop/<drop_id>` | Rare drop items from `raredrops.yml` (art in `tools/resourcepack/raredrops_art.py`): `scrap_cache`, `sealed_crate`, `armored_strongbox`, `vault_core`, `fragment_common`, `fragment_rare`, `fragment_epic`, `fragment_legendary`, relics `inmate_tag` ... `warden_key` |
| `spacepunk:combat/<item_id>` | Combat items from `combat.yml` (art in `tools/resourcepack/combat_art.py`): `scrap_servo`, `optic_lens`, `vermin_hide`, `rot_gland`, `volatile_gel`, `null_crystal`, `foreman_core`, `matriarch_heart`, `sigma_reactor`, `brood_egg`, `hauler_engine`, `derelict_keycard`, `archive_shard`, `bounty_badge_security`, `bounty_badge_vermin`, `bounty_badge_reactor`, `chip_spine`, `chip_coolant`, `chip_reactor`, `chip_hive`, `chip_archive`, `med_patch` |
| `spacepunk:melee/pipe_wrench`, `spacepunk:melee/rivet_shiv`, `spacepunk:melee/shock_baton`, `spacepunk:melee/chainblade`, `spacepunk:melee/plasma_machete`, `spacepunk:melee/grav_hammer`, `spacepunk:melee/arc_cleaver`, `spacepunk:melee/void_edge` | Melee weapons from `melee.yml` (32x32 handheld, art in `tools/resourcepack/melee_art.py`) |
| `spacepunk:drill_skin/hazard_stripe`, `spacepunk:drill_skin/cobalt_runner`, `spacepunk:drill_skin/toxic_spill`, `spacepunk:drill_skin/frostbite`, `spacepunk:drill_skin/brass_baron`, `spacepunk:drill_skin/voidglass`, `spacepunk:drill_skin/bloodrust`, `spacepunk:drill_skin/gilded_warden` | Drill skins from `cosmetics.yml` (32x32 handheld, art in `tools/resourcepack/cosmetics_art.py`); replace the frame model on the drill item |
| `spacepunk:drone/prospector`, `spacepunk:drone/siphon`, `spacepunk:drone/scavenger`, `spacepunk:drone/trawler`, `spacepunk:drone/borer` | Companion drones (item displays and Drone Bay icons; art in `cosmetics_art.py`) |

UI icons available as `spacepunk:ui/<name>`: `panel` (default filler), `panel_rust`, `panel_hazard`, `divider`,
`blank` (invisible), `back`, `previous`, `next`, `close`, `cancel`, `confirm`, `upgrade`, `add`, `info`, `sell`,
`locked`, `socket_empty`, `cargo`, `rank`, `prestige`, `enchant`, `vent`. Put them on any item (paper or a
glass pane is a good base) with `item_model`; set `hide_tooltip` for fillers. A key with no art shows the
missing-model cube, so add new keys here and ask the resource pack workstream (or run
`tools/resourcepack/generate.py` after adding the art there).

Mine blocks are vanilla blocks; the pack retextures them so the mines look grungy for everyone:
stone → slag, cobblestone → slag rubble, deepslate → hull plating, every ore (stone and deepslate variants)
→ scrap/conduit/crystal versions, packed and blue ice → cryo panels, amethyst block → void crystal,
obsidian and crying obsidian → void glass, ancient debris and netherite block → neutronium, andesite/tuff/
calcite/blackstone/basalt/quartz/gem blocks, raw ore blocks, plus every deck shell block in `mines.yml`
(wall, rim and light per deck: cut copper, polished stones, blackstone bricks, froglights, sea lantern,
shroomlight). The matching drop items (coal, raw copper, diamond, ...) are retextured too. Prefer these blocks
when building mines.

The pack is built from `/resourcepack` by Gradle (`resourcePackZip`), embedded in the jar, and served by the
plugin's own HTTP server (`resourcepack.yml`, default port 25580). See `resourcepack/README.md`.

## Branches and PRs

Each workstream works on its own branch and opens a PR into `main`. CI (`.github/workflows/build.yml`)
must be green. Keep PRs inside your package; rebase on `main` before merging.
