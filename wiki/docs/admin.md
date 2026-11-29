---
title: For admins
art: items/ui/enchant.png
kicker: Start here
lede: Config files, admin commands, and setting up a fresh server.
---

Admin commands need `spacepunk.admin` (ops have it). Every system's numbers are in its own config file in
`plugins/SpacepunkPrison/`, and they reload without a restart.

| System | Config file | Admin command |
| --- | --- | --- |
| Map protection | | `/buildmode` (`/build`): toggle editing protected blocks |
| Economy | | `/eco` |
| Mines | `mines.yml` | `/mineadmin` (`/madmin`) `generate [all/ID] / list / info / define / create / setspawn / remove / reset / reload` |
| Mining level and mine events | `mining.yml` | `/miningadmin event [ore_surge/gas_leak/cave_in/patrol_drone/random] [mine] / stop [mine] / setlevel PLAYER N / addxp PLAYER N / reload` |
| Skills and Station Rank | `skills.yml` | `/skillsadmin give PLAYER SKILL XP / set PLAYER SKILL LEVEL / info [PLAYER] / reload` (Mining, Fishing and Combat levels use their own admin commands) |
| Progression | `progression.yml` | `/progression reload` and admin tools |
| Perk tree and milestones | `prestige.yml` | `/perkadmin reload / costs / info <player> / set <player> <perk> <level> / reset <player> / claim <player>` |
| Drill | `drill.yml`, `special-drills.yml` | `/drill admin give/module/frame/level/heat/reset <player> ...`, `/drill admin part <player> <part> [amount]`, `/drill admin special <player> <design>` (gives what it needs and builds it), `/drill admin reload` (both files) |
| Rare drops | `raredrops.yml` | `/salvage give/roll/reset/reload` |
| Black Market | `auction.yml` | in `/ah` |
| Station events | `events.yml` (state in `events.json`) | `/events admin start ID [minutes] / stop / next MINUTES / fund +-N / elect CANDIDATE / endterm / reload` |
| Commodity Exchange | `exchange.yml` (orders in `exchange.json`) | `/exchange admin reload / cancel ID` (returns Credits or goods to the owner) |
| Trading | `trade.yml` | `/trade admin log [player] / cancel <player> / reload`. Every trade is also appended to `trades.log` with the items in full |
| Station hub | `station.yml` | `/stationadmin` (`/sadmin`) `build / setspawn / setwarp ID [category] [name] / delwarp / warps / merchant [arrive or leave] / boards [resetweek] / reload` |
| HUD | `hud.yml` | `/hud reload` |
| Quests | `quests.yml` | `/questadmin` (`/qadmin`) `npc / reset / complete / points / reroll / info / types / reload` |
| Parkour | `parkour.yml` | `/parkouradmin` (`/pkadmin`) `generate [all/short/MINE] / clear all/MINE / week [info/settle/clear] / list / reload` |
| Fishing | `fishing.yml` | `/fishadmin build / reload / resetweek / give <player> fish/lure/bait/scales/xp/rod ...` |
| Workshop | `workshop.yml` | `/wsadmin reload / give / conveyors / goods / tp` |
| Gangs | `gangs.yml` | `/gang admin reload / disband / setbank / addpoints / weeklyreset / territory` |
| Undercroft | `undercroft.yml` | `/undercroft admin generate / regrow / reload / tp / drop [ring] / give / lab` |
| Derelict Hulls (combat) | `combat.yml` | `/combatadmin reload / rebuild / clear / spawn <mob> [elite] / boss <zone> / give <player> <id> [n] / xp <player> <n> / tp / endraids` |
| Guns | `guns.yml` | `/gun admin give/ammo/parts <player> ... / reload` |
| Melee weapons | `melee.yml` | `/melee admin give <player> <weapon> [mark] / mark <player> <n> / reveal <player> / reload` |
| Companion drones | `drones.yml` | `/drone reload`, `/drone xp <amount>` (gives your deployed drone XP) |
| Achievements | `achievements.yml` | `/achievements reload / grant <player> <id> / revoke <player> <id>` |
| Cosmetics | `cosmetics.yml` | `/cosmetics give <player> <id> / take <player> <id> / list / reload` |
| Resource pack | `resourcepack.yml` | `/resourcepack reload` |
| In-game guide | `guide.yml` (ships in the jar; a server copy only overrides keys) | `/guideadmin board add CHAPTER / board remove / board list / reset PLAYER [CHAPTER] / show PLAYER CHAPTER / reload` |

## Fresh server setup

1. Start the server once. The station hub, fishing waters, Undercroft and workshop world build themselves.
2. `/mineadmin generate all` builds all 25 mines and the 6 Black Sites. On a running server, mines added to `mines.yml` later (like the Black Sites) are built automatically on the next start (`layout.auto-place-new`).
3. `/parkouradmin generate all` builds a maintenance run, an expert run and their data cores for each mine. Run it
   again after an update that adds parkour features (it keeps records, but wipes that week's time-trial boards).
4. The quest characters place themselves on the Crew Deck.

## This wiki

Built from the repo's `wiki/` folder with MkDocs Material. Change a system, change its page in the same PR. Item icons
come from the resource pack via `tools/wiki/export_icons.py`; re-run it after changing pack art.
