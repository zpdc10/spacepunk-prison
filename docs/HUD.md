# HUD

Package `hud/`, config `hud.yml`. Everything on screen that isn't a menu: the action bar, a per-player sidebar,
the tab list and mining feedback. Command `/hud` (`/sidebar`). Player guide: `wiki/docs/systems/hud.md`.

## Classes

- `HudManager`: implements `HudService`. Builds the action bar (module segments first, then the mining feed, then
  flashes), the per-player sidebar, the tab header/footer and the cargo-full alarm. Saves per-player preferences
  (sidebar on/off) in `moduleData("hud")`. Main thread.
- `HudModule`, `HudConfig`.

## Contract with other modules

- Never call `sendActionBar` while `HudService` is registered. Use `HudService#flash(player, text)` for a 2-second
  notice or `HudService#segment(player, key, text)` for a persistent part (drill `heat`, parkour `parkour`, guns,
  workshop, fishing). Pass null to remove a segment.
- The vanilla XP bar is not a HUD service: vanilla XP is always 0 (core), and two modules borrow it with display-only
  `sendExperienceChange` packets, each restoring real values when done: drill heat (drill in hand) and the fishing
  reel game (rod in hand, during a fight). Don't add a third user that can show while either item is held.
- `HudService#sidebarSection(player, key, lines)` adds a few sidebar lines (quests uses `quests`).
- The sidebar is a per-player scoreboard. Any nametag or team feature must add its teams to each player's board
  through a HUD hook, not the main scoreboard.
- Listens to `MineBlocksBrokenEvent` (HIGH snapshot, MONITOR result) to show what actually reached the hold, and to
  `CurrencyChangeEvent` for balances. Reads grade, prestige and cargo from `ProgressionService`.

## Rules

- Mining feed lingers 2.5 seconds after the last gain; flashes last 2 seconds; cargo bar turns yellow at 60% and red
  at 90%; alarm every 4 seconds while full. All timings and lines in `hud.yml`.
- The HUD module uses no boss bars (mines owns the mine fill bar).
