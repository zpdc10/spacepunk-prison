# Your HUD

The station shows your progress on screen with no mods: a sidebar, the action bar and the tab list. Some zones add a boss bar of their own.

## Sidebar

The scoreboard on the right shows your grade, prestige, Credits, Tokens and Shards, your current mine, your
cargo bar, your **tracked quest** (click a quest in `/quests` to track it), and a footer with the main commands. `/hud`
(`/sidebar`) hides or shows it.

## Action bar

- **Mining feed:** every block you mine adds to a running summary, like `+14 Steel Scrap +3 Tokens`, which stays for
  2.5 seconds after your last gain.
- **Flash notices:** enchant procs, vents, heat warnings and other short messages, for 2 seconds.
- Zones use it too: the parkour clock, gun ammo and reloads, workshop power and jams, and the fishing bite alert.

## XP bar

There is no vanilla XP on the station, so the XP bar is borrowed as a gauge:

- **Drill heat** while you hold your drill: the bar fills as the drill heats up and the level number shows heat in %
  (it counts down the seconds while the drill is stalled). Switch away from the drill and it empties.
- **Line tension** while you reel in a fish (see [Fishing](fishing.md)).

## Cargo bar

Your sidebar shows how full your cargo hold is as a bar. It turns yellow at 60% and red at 90%. When the hold is
full, an alarm repeats every 4 seconds while you keep mining.

## Tab list

Your prestige and grade show in front of your name, like `[P2 G14]`. The footer shows your Credits, Tokens and
Shards, crew online, ping and TPS.

## Mining feedback

You hear a soft click and see sparks for every block that goes into your hold. Valuable ores sparkle brighter and
chime.
