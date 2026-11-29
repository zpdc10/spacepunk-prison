# Achievements (developer note)

Package `achievements/`, config `achievements.yml`, service `api/AchievementService`, event
`api/event/AchievementUnlockEvent`. Player wiki: `wiki/docs/systems/achievements.md`.

- Every achievement is config. Triggers:
  - `objective: <type>` (+ optional `target`, `absolute`): counted from `ObjectiveProgressEvent`, so any system that
    reports objectives feeds achievements with no code. Counters are stored once per counter key
    (`type|target|max`), so several tiers of the same goal share one number.
  - `stat: grade|prestige|fishing_level|fish_total|drone_level|points|unlocked`: read from services on join (2 s later),
    every minute and on `GradeChangeEvent`. Grade counts as 25 once prestiged.
- Rewards: tokens, shards (reason `achievement`), scales, drone-xp, cosmetic (granted through `CosmeticsService`).
- Points: sum of unlocked achievements' points; `point-rewards` grants cosmetics at thresholds (stored as `milestone`).
- Unlocks report objective `achievement_unlock` (targets `achievement:<id>`, `category:<id>`), so quests can use them.
- For goals no objective covers, call `AchievementService#unlock(player, id)` with an id from the config.
- Player state: profile module data `achievements` = `{unlocked{id:time}, counters{key:n}, milestone}`.
- Station terminal `achievements` (Records Office, Crew Deck) → `/achievements`.
