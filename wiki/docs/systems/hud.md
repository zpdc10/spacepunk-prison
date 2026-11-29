---
title: Your HUD
art: items/ui/panel.png
kicker: Station life
lede: No mods, so everything lives in the sidebar, the action bar, the XP bar and the tab list. Here's what each bit means.
---

## Sidebar

The scoreboard on the right: grade, prestige, Credits, Tokens, Shards, the mine you're in, your cargo bar, your
**tracked quest** (click one in `/quests` to track it) and a few commands at the bottom. `/hud` hides or shows it.

## Action bar

- **Mining feed:** a running total of what you just mined, like `+14 Steel Scrap +3 Tokens`. It clears 2.5 seconds
  after your last block.
- **Flash notices:** enchant procs, vents, heat warnings and the like, for 2 seconds.
- Other zones borrow it for the parkour clock, gun ammo, workshop power and jams, and the fishing bite alert.

## XP bar

There's no vanilla XP here, so the XP bar is used as a gauge:

- **Drill heat** while you hold the drill. The level number is heat in %, and during a stall it counts down the
  seconds. Put the drill away and it empties.
- **Line tension** while you reel in a fish (see [Fishing](fishing.md)).

## Cargo bar

Yellow at 60%, red at 90%. Once the hold is full an alarm repeats every 4 seconds until you sell.

## Tab list

Prestige and grade go in front of your name, like `[P2 G14]`. The footer has your balances, crew online, ping and
TPS.

## Mining feedback

Every block that lands in your hold gives a soft click and a few sparks. Valuable ore sparkles brighter and chimes,
so you'll learn to hear a good seam before you look at it.
