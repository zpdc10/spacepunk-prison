# Progression

Package `progression/`, config `progression.yml`. Grades 1 to 25, prestige, the cargo hold, selling and the
Auto-Seller. Commands: `/rankup` (`/ru`, `/rankup max`), `/prestige` (+ `confirm`), `/sell`, `/cargo`, `/autosell`,
`/grades`, `/progression` (admin). Player guides: `wiki/docs/systems/mines.md`, `prestige.md`, `selling.md`.
Numbers and pacing model: `docs/progression-balance.md`.

## Classes

- `ProgressionManager`: rules for grades, prestige and selling; implements `ProgressionService`. Main thread.
- `CargoStore` / `CargoHold`: per-player hold cached in memory, saved as JSON in `moduleData("progression")`.
  Keys are item ids (`minecraft:copper_ore`, `spacepunk:<good>` for workshop goods). Writes are batched: flushed
  every second, on quit and on disable.
- `CargoMenu`, `ProgressionCommands`, `ProgressionListener`, `ProgressionConfig`.

## Contract with other modules

- `ProgressionService` (api): grade/prestige, `nextGradeCost`, `sellMultiplier`, `sellPrice`, `sell(...)` and
  `sellItems(...)` (with an extra multiplier and a reason), and cargo read/deposit/withdraw.
- Fires `GradeChangeEvent(player, oldGrade, newGrade, oldPrestige, newPrestige)` on rank-up, prestige and admin set.
- Fires `OreSellEvent` before paying, so other modules can add sell bonuses (relic sets, gang Fence Network, exo).
- Fires `PrestigeAttemptEvent` before a prestige. Any module holding a player's Credits outside their balance
  (auction bids, open trade, gang bank) must `deny(...)` it.
- Consumes `MineBlocksBrokenEvent` at HIGHEST, after the drill and modules have changed `ores`.

## Rules

- Rank-up cost: `4000 × 1.45^(g−1) × (1 + 0.5 × prestige)`. Sell multiplier: +2% per grade, +10% per prestige.
- Prestige (grade 25 only, max level 100): grade back to 1, Credits and cargo contents wiped, Shards paid
  (`10 + 2 × P`). Drill, Tokens, Shards, Scales, cargo upgrades and everything owned by other modules are kept.
  Prestige never pays Tokens; Token finds scale with prestige through `api/TokenDrops` instead.
- "Earned this run" counts only server income: Credits whose reason starts with `sell:` or `income:`
  (`prestige.rewards.income-reasons`). Player-to-player money must use another reason.
- Cargo capacity is multiplied by the `mining.cargo` perk (`ProgressionManager#capacity(uuid, level)`); Shards from
  prestige are spent in the prestige module's perk tree (`docs/PRESTIGE.md`), which also pays Head Start Credits on
  `GradeChangeEvent`.
