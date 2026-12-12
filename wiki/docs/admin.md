---
title: For admins
art: items/ui/enchant.png
kicker: Start here
lede: "Find the config file and admin commands for each system, or jump to the setup instructions for a fresh server."
---

Admin commands need the `spacepunk.admin` permission. Ops have it. Each system keeps its numbers in its own config
file in `plugins/SpacepunkPrison/`. You can reload a config without restarting the server.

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
| Station events | `events.yml` (state in `data.db`) | `/events admin start ID [minutes] / stop / next MINUTES / fund +-N / elect CANDIDATE / endterm / reload` |
| Commodity Exchange | `exchange.yml` (orders in `data.db`) | `/exchange admin reload / cancel ID` (returns Credits or goods to the owner) |
| Trading | `trade.yml` | `/trade admin log [player] / cancel <player> / reload`. Every trade is also appended to `trade_history` with the items in full |
| Station hub | `station.yml` | `/stationadmin` (`/sadmin`) `build / setspawn / setwarp ID [category] [name] / delwarp / warps / merchant [arrive or leave] / boards [resetweek] / reload` |
| HUD | `hud.yml` | `/hud reload` |
| Quests | `quests.yml` | `/questadmin` (`/qadmin`) `npc / reset / complete / points / reroll / info / types / reload` |
| Parkour | `parkour.yml` | `/parkouradmin` (`/pkadmin`) `generate [all/short/MINE] / clear all/MINE / week [info/settle/clear] / list / reload` |
| Fishing | `fishing.yml` | `/fishadmin build / reload / resetweek / give <player> fish/lure/bait/scales/xp/rod ...` |
| Workshop | `workshop.yml` | `/wsadmin reload / give / conveyors [amount] [conveyor/splitter/merger/filter] / goods / tp` |
| Gangs | `gangs.yml` | `/gang admin reload / disband / setbank / addpoints / weeklyreset / territory` |
| Undercroft | `undercroft.yml` | `/undercroft admin generate / regrow / reload / tp / drop [ring] / give / lab` |
| Derelict Hulls (combat) | `combat.yml` | `/combatadmin reload / rebuild / clear / spawn <mob> [elite] / boss <zone> / give <player> <id> [n] / xp <player> <n> / tp / endraids` |
| Guns | `guns.yml` | `/gun admin give/ammo/parts <player> ... / reload` |
| Melee weapons | `melee.yml` | `/melee admin give <player> <weapon> [mark] / mark <player> <n> / reveal <player> / reload` |
| Companion drones | `drones.yml` | `/drone reload`, `/drone xp <amount>` (gives your deployed drone XP) |
| Achievements | `achievements.yml` | `/achievements reload / grant <player> <id> / revoke <player> <id>` |
| Cosmetics | `cosmetics.yml` | `/cosmetics give <player> <id> / take <player> <id> / list / reload` |
| Resource pack | `resourcepack.yml` | `/resourcepack reload` |
| Voting | `votes.yml` (offline votes and the Uplink Surge in `data.db`) | `/voteadmin test PLAYER [SERVICE] / uplink / status / reload` |
| Discord alerts | `discord.yml` (inmate count in `discord.json`) | `/discordadmin status / test / reload` |
| In-game guide | `guide.yml`. The jar has the full file, and a server copy only overrides the keys it sets | `/guideadmin board add CHAPTER / board remove / board list / reset PLAYER [CHAPTER] / show PLAYER CHAPTER / reload` |

## Fresh server setup

1. Start the server once. The plugin builds the station hub, the fishing waters, the Undercroft and the workshop
   world on the first start.
2. Run `/mineadmin generate all` to build the 25 mines and the 6 Black Sites. If you add a mine to `mines.yml` later,
   the plugin builds it on the next start. The `layout.auto-place-new` setting controls this.
3. Run `/parkouradmin generate all` to build each mine's maintenance run, expert run and data cores. Run it again
   after an update that adds parkour features. It keeps records and clears that week's time-trial boards.
4. The quest characters place themselves on the Crew Deck.

## Discord alerts

The server posts to a Discord channel when a player joins for the first time. The post shows the player's name and
head, their inmate number and the number of players online.

1. In Discord, open the channel settings, then Integrations, then Webhooks, and create a webhook. Copy its URL.
2. Put the URL in `webhook-url` in `plugins/SpacepunkPrison/discord.yml`, or set the environment variable
   `SPACEPUNK_DISCORD_WEBHOOK` on the server container. The URL is a password: keep it out of the repo and out of
   screenshots.
3. Run `/discordadmin reload`, then `/discordadmin test` to send a test post.

## Vote sites

Votes come in through the NuVotifier plugin on TCP port **8192**. The router must forward public TCP 8192 to the
server. To list the server on a vote site:

1. Enter the server's public address and Votifier port 8192.
2. Paste the public key from `plugins/Votifier/rsa/public.key`.
3. Add the site's vote link and its service name to `sites:` in `votes.yml`, then run `/voteadmin reload`.
4. Use the site's "test vote" button. `/voteadmin status` and the server log show whether it arrived.

## This wiki

MkDocs Material builds this wiki from the repo's `wiki/` folder. When you change a system, change its page in the
same PR. `tools/wiki/export_icons.py` copies the item icons from the resource pack. Run it again after you change pack
art.
