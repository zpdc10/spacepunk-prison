# Station hub

The station is the main hub and stays compact: a domed central concourse, four short corridors and four wings.
Everything else (mines, fishing, workshop bays, the Undercroft, planetside places) is somewhere else and reached
by **terminals** and **warps**. The hub is drawn in code (`station/HubLayout.java`) so it is reproducible and
versioned; bump `HubLayout.VERSION` when you change it and servers rebuild it on the next start.

![Cutaway](img/station-hub-cutaway.png)

Renders made from the layout code (not in-game screenshots; the resource pack makes it grungier in game).
More: [exterior](img/station-hub-exterior.png), [floor plan](img/station-hub-plan.png).

## Layout (world `station`, players stand at y=64, spawn 0.5 64 9.5 facing north)

| Area | Where | Terminals (key → default action in `station.yml`) |
| --- | --- | --- |
| Concourse | domed ring r≈20 around the reactor core at 0,0 | signs to each wing; leaderboard projectors at (±10, ±10) → `leaderboards` |
| Mine Lifts (north) | x -14..14, z -54..-31 | `lift-scrapyard..lift-foundry` → `/mine <first mine of deck>`, `lift-best` → `/mine`, `mine-directory` → `/mines`, `parkour` → `/parkour` |
| Exchange (east) | x 31..54, z -14..14 | `sell`, `cargo`, `drill`, `rankup`, `grades`, `auction` → `/ah`, `auction-claims` → `/ah claims`, `salvage` → `/salvage`, `cosmetics` (Boutique corner at 52,12; runs `/boutique`); the playtime projector at (44, 0) |
| Crew Deck (west) | x -54..-31, z -14..14 | `quests`, `contracts`, `gang`, `achievements` → `/achievements`, `drones` → `/drone`, `wardrobe` → `/cosmetics`; bar and lounge, room for quest NPCs; the crews projector at (-34, 7) |
| Shuttle Bay (south) | x -18..18, z 31..60 | `shuttle-board` → board of `planetside` + `danger` warps, `fishing` → warp `fishing`, `workshop` → warp `workshop` (falls back to `/workshop`); the Rustbucket stall (x -18..-11, z 38..46) with `merchant` on its counter |
| Guard Checkpoint | x 20..30, z 44..58 (off the bay) | `undercroft` → warp `undercroft` |

Terminal steps: `warp:ID`, `board:CAT,...`, `command:LINE` (skipped while nobody registered that command, so a
terminal can wait for its module), `menu:leaderboards`, `menu:merchant`, `hub`.

Terminals are a lodestone console with a button; right-click either. Text displays label everything and are
tagged `spacepunk_station` so rebuilds replace them.

## Leaderboards (`Leaderboards`)

Six live holograms (text displays, VERTICAL billboard, non-persistent, respawned while their chunk is loaded) float
over the projector pedestals and refresh every 30 s; `/top` (`/lb`, `/leaderboard`) opens the same boards as a menu
with the viewer's own rank.

| Board | Score | Resets |
| --- | --- | --- |
| `earners` Top Earners | Credits from `sell:` / `income:` reasons (`CurrencyChangeEvent`) | weekly |
| `miners` Deepest Diggers | `MineBlocksBrokenEvent.blockCount()`, every cause | weekly |
| `anglers` Top Anglers | `FishingService.totalCatches` | never |
| `prestige` Most Decorated | prestige, then grade (`ProgressionService`) | never |
| `crews` Top Crews | `GangService` weekly points (offline crews read by id) | weekly |
| `playtime` Longest Sentences | vanilla `Statistic.PLAY_ONE_MINUTE` / 1200 (minutes online, all time); footer shows the server-wide total | never |

The station only sees online players through the services, so it keeps a snapshot of everyone it has seen in
`station-leaderboards.yml`. Weeks roll Monday 00:00 in `leaderboards.week-zone`; last week's top three stay on the
weekly boards. `/stationadmin boards [resetweek]`.

Playtime is read from online players on every refresh. The first time the module runs with this board
(`playtime-seeded` in `station-leaderboards.yml`), it reads the statistic from every `Bukkit.getOfflinePlayers()`
entry, so players who already played are on the board before they log in again. The projector is in the middle of
the Exchange at (44, 0); hub layout v5 added it. Players with an hour or more of playtime are never pruned.

## Traveling merchant (`TravelingMerchant`)

"The Rustbucket" docks at the stall on the west side of the Shuttle Bay for `stay-minutes` (180), leaves for
`away-minutes` (60), and comes back with new stock. The schedule is arithmetic on the clock
(`visit = (now - epoch-ms) / (stay + away)`), so restarts never skip or repeat a visit; the visit number seeds which
`offers-per-visit` offers come out of the weighted `merchant.pool`, and one of them is the deal (`deal-discount` off).

- NPC: a wandering trader (no AI, invulnerable, non-persistent, tag `spacepunk_merchant`) that only exists while docked.
  Right-click it or the counter console. A status sign shows docked/away and the countdown. Arrivals and departures are
  announced in chat.
- Prices: `cost.amount`, or `cost.rankup-percent` of the buyer's next grade cost (`min` floor;
  `max-grade-reference` at Grade 25), rounded to two significant figures. Credits spent use reason `merchant:buy`,
  Credits/Tokens/Shards handed out use `merchant:goods` (not income, so they never count toward prestige).
- `give` lines: `tokens:N`, `shards:N`, `credits:N`, `part:PART:STATE:N` (`ScrapService`), `good:spacepunk:ID:N`
  (`WorkshopService`), `console:COMMAND` with `{player}` (salvage caches/fragments, fishing bait and lures).
- `stock` is per player per visit (kept under `merchant.bought.<visit>` in `station-data.yml`, cleared each visit).
- `/merchant` tells anyone where it is and for how long; the shop only opens at the stall.
  `/stationadmin merchant [arrive|leave]` forces a visit (fresh stock) or a departure.

## Hub detail (layout v3)

Projector pedestals, vending machines and coolant tanks around the concourse wall, the Rustbucket stall (tarp canopy,
rug, counter props, stacked stock), the Boutique corner, a busted light in the Mine Lifts, and a deterministic grime
pass (floor stains, rust streaks on copper walls). `HubLayout.emitters` drive ambient particles near players: steam from
grates and tank valves, sparks, and a glow off the reactor (`ambient.enabled`).

## Warps (`api.WarpService`)

Other modules register their own destinations; nothing about them is hard-coded in the hub:

```java
Services.find(WarpService.class).ifPresent(w -> w.register(new WarpService.Warp(
        "fishing-tidepools", "<aqua>Tidepool Flats", WarpService.PLANETSIDE, Material.FISHING_ROD,
        List.of("<gray>Planetside shallows."), player -> spot.clone(), player -> null)));
```

- Categories: `planetside` and `danger` show on the Shuttle Board; `parkour`, `station` show on `/warps`;
  `private` (per-player, e.g. `workshop`) is only reached through its terminal or `/warp id`.
- `PlayerWarpEvent` fires before every trip; cancel it (with a reason) or change the destination.
- `hub()` / `sendToHub(player)` for return trips. Players join and respawn at the hub (respawn at LOW priority).
- Admins can add warps without code: stand somewhere and `/stationadmin setwarp ID [category] [name]`.

Commands: `/hub` (`/spawn`), `/warp ID`, `/warps`, `/top`, `/merchant`,
`/stationadmin build|setspawn|setwarp|delwarp|warps|merchant|boards|reload`.
