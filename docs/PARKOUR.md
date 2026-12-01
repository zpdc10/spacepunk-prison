# Daily parkour (maintenance runs)

Package `parkour/`, config `parkour.yml`. One generated parkour course per mine plus a harder expert course above it,
a reward roll once a day per course, weekly time-trial boards with prizes, hidden data-core collectibles, personal
bests and course records. Commands `/parkour` (`/pk`, `/runs`; `go`, `expert`, `top`, `cp`, `leave`) and
`/parkouradmin` (`/pkadmin`; `generate`, `clear`, `list`, `week info|settle|clear`, `reload`). Warps `parkour-<mine id>`. Player guide: `wiki/docs/systems/parkour.md`.

## Classes

- `ParkourManager`: built courses, active runs, checkpoints, daily rolls, bests and records. Main thread.
- `CourseGenerator`: plans a course in the void north of a mine's spawn rim as pure data. The path snakes east-west
  in rows that step north and climb (about 45 × 45 blocks for 40 jumps). Every jump stays inside vanilla limits
  (3-block gap flat or down, 2 up one), with no head-hitters or shortcuts. The manager places the blocks.
- `WeeklyBoard`: this week's best time per player per course, prizes owed to offline winners, last week's winners.
- `Course`, `ParkourMenu`, `ParkourCommands`, `ParkourListener` (pressure plates, falls, teleports), `ParkourConfig`.

## Storage

- `parkour-data.yml`: built courses and course records (written by `/parkouradmin`; edit `parkour.yml` and
  regenerate instead of editing this file).
- `parkour-weekly.json`: weekly boards, owed prizes, last week's winners (written async).
- Per player: last reward day, best time, completions and found data-core indices per course id in
  `moduleData("parkour")` (JSON).
- Course ids: the mine id for the normal run, `<mine>-expert` for the expert run. Records, boards and stats are keyed
  by course id; `Course#mineId` is the mine.

## Contract with other modules

- Uses `MineService` to find each mine's spawn and grade, `WarpService` to register warps, `HudService` segment
  `parkour` for the clock, `EconomyService` for rewards.
- Reports quest objectives (`parkour_complete`, with target `expert` on expert runs; `parkour_core` per data core)
  and gang contract progress (`parkour_runs`). Rewarded runs roll scrap parts
  (`ScrapDrops`) and exo modules.

## Rules

- Jump count grows from 14 (grade 1) to 38 (grade 25); difficulty tiers and themes per deck in `parkour.yml`
  (`tiers:`, `themes:`).
- One reward roll per course per day (server midnight). Credits are a share of the next rank-up cost, paid as
  `income:parkour`. Rare rolls are announced.

## Expert runs

- `/parkouradmin generate` builds both runs per mine. The expert run's start pad floats `expert.lift` (50) blocks above
  the normal pad, same footprint, no catwalk; the normal run climbs at most `layout.max-rise` (40), so they never
  overlap. Own `expert.jumps`, `expert.tiers`, `expert.rewards`. Not a warp.
- Unlocked once the player has one completion of that mine's normal run (`spacepunk.mines.bypass` skips it).

## Weekly time trials

- Every finish is submitted to the course's board. Weeks are ISO weeks in `settings.timezone`; the manager checks every
  60 s and once at startup. Settling pays `weekly.prizes` by place (and `others` down to `board-size`) to boards with
  at least `min-entrants` players: Tokens x `deck-multiplier` x `expert-multiplier`, Shards flat, reason
  `parkour:weekly`. Prizes go to the owed list and pay on the player's next profile load (online players at once).
- Rebuilding a course drops its board. `/parkouradmin week settle` settles now, `week clear` wipes without paying.

## Data cores

- `CourseGenerator#placeCores`, after the main path: for random non-checkpoint platforms (spaced 3+ jumps apart), a
  2-block ledge one 2-3 gap jump to the side (dy -1..+1, gap 2 when changing height), never on the next jump's heading,
  with 2 blocks of clearance from everything else; `collectibles.block` (heavy core) on its far end. Counts
  `per-course` / `per-expert-course`. Layout attempts prefer full length, then all cores placed.
- Recovered by walking within 1.7 blocks (1 s tick) or clicking within 2.6. Each core once per player, forever.
  Unfound cores spark for players within 14 blocks (`hints`). Pays `tokens` x deck multiplier (x
  `expert-multiplier` on expert runs), a scrap roll, `course-bonus` for all cores on a run and `milestones` on
  total count (reason `parkour:core` / `parkour:cores`).

## Skills (docs/SKILLS.md)

Reports Agility XP on every finish (`Skills.activity(p, AGILITY, "run", 1, deck/daily/expert/pb/record tags)`). Reads `parkour.reward` (daily roll Credits/Tokens), `parkour.double_roll` (second roll), `parkour.core_sense` (hint radius +N, grab radius +N/8). Falling gives no movement buff: a fall only zeroes velocity and fall distance and teleports to the last checkpoint.
