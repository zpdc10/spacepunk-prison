# Daily parkour (maintenance runs)

Package `parkour/`, config `parkour.yml`. One generated parkour course per mine, a reward roll once a day per course,
personal bests and course records. Commands `/parkour` (`/pk`, `/runs`; `go`, `cp`, `leave`) and `/parkouradmin`
(`/pkadmin`). Warps `parkour-<mine id>`. Player guide: `wiki/docs/systems/parkour.md`.

## Classes

- `ParkourManager`: built courses, active runs, checkpoints, daily rolls, bests and records. Main thread.
- `CourseGenerator`: plans a course in the void north of a mine's spawn rim as pure data. The path snakes east-west
  in rows that step north and climb (about 45 × 45 blocks for 40 jumps). Every jump stays inside vanilla limits
  (3-block gap flat or down, 2 up one), with no head-hitters or shortcuts. The manager places the blocks.
- `Course`, `ParkourMenu`, `ParkourCommands`, `ParkourListener` (pressure plates, falls, teleports), `ParkourConfig`.

## Storage

- `parkour-data.yml`: built courses and course records (written by `/parkouradmin`; edit `parkour.yml` and
  regenerate instead of editing this file).
- Per player: last reward day and best time per course in `moduleData("parkour")` (JSON).

## Contract with other modules

- Uses `MineService` to find each mine's spawn and grade, `WarpService` to register warps, `HudService` segment
  `parkour` for the clock, `EconomyService` for rewards.
- Reports quest objectives and gang contract progress (`parkour_runs`). Rewarded runs roll scrap parts
  (`ScrapDrops`) and exo modules.

## Rules

- Jump count grows from 14 (grade 1) to 38 (grade 25); difficulty tiers and themes per deck in `parkour.yml`
  (`tiers:`, `themes:`).
- One reward roll per course per day (server midnight). Credits are a share of the next rank-up cost, paid as
  `income:parkour`. Rare rolls are announced.
