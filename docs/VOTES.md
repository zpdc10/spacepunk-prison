# Votes (developer note)

Package `votes/`, config `votes.yml`, global state `votes.json`. Player wiki: `wiki/docs/systems/voting.md`.
No service of its own. It pays through `EconomyService`, `TokenDrops`, `ScrapService` and `CosmeticsService`, and sets
the `api/Boosts` source `vote`.

- **NuVotifier** (plugin name `Votifier`, a `softdepend`) receives votes from listing sites on TCP port 8192. The
  module listens to `com.vexsoftware.votifier.model.VotifierEvent` by reflection (`VotifierHook`), so the build has
  no NuVotifier dependency and the module loads without it. `/voteadmin status` shows whether the hook is live.
- **A vote** for an online, loaded player pays at once. A vote for an offline player who has joined before
  (`getOfflinePlayerIfCached` + `hasPlayedBefore`) is queued in `votes.json` (max 64 per player) and paid 2 s after
  their profile loads. Queued votes expire after `pending-days`. Votes for unknown names are logged and dropped.
- **Checks:** a second vote from the same `service` within `min-hours-between-same-site` is ignored. After
  `max-rewarded-per-day` rewarded votes in one day (time zone `timezone`), more votes pay nothing.
- **Pay per vote:** Credits = `credits-percent` of `ProgressionService#nextGradeCost` (min `credits-min`,
  `max-grade-credits` at grade 25), reason `income:vote` (counts as server income for the run). Tokens =
  `TokenDrops.roll(tokens-min, tokens-max)` x the streak multiplier. `scrap-rolls` rolls of `ScrapService#roll` with
  `scrap-source`.
- **Streak:** a day with at least one rewarded vote. The next day continues it, a missed day resets it to 1. Token
  bonus `token-bonus-per-day` per day after the first, capped at `token-bonus-cap`. Streak milestones pay each time a
  streak reaches that day. Total-vote milestones pay once (`totalPaid`). A milestone `title` is defined from
  `titles:` with `CosmeticsService#define` and granted once.
- **Uplink Surge:** every `uplink.votes` rewarded votes from anyone sets `Boosts.set("vote", uplink.boosts)` for
  `uplink.minutes` (stacks with Station Broadcasts), with a blue boss bar. The end time is saved, so a surge survives
  a restart. A surge started during another extends it. `/voteadmin test` votes don't charge it.
- Objective `vote` (targets `site:<service>`) is reported per rewarded vote, so quests and achievements can use it.
- Player state: profile module data `votes` = `{total, streak, bestStreak, lastDay (epoch day), today, lastBySite
  {service: millis}, totalPaid[]}`.
- Commands: `/vote` (`/votes`) and `/voteadmin test <player> [service] | uplink | status | reload`.

## Server setup

NuVotifier runs on the server as its own plugin (`plugins/Votifier/config.yml`, key pair in `plugins/Votifier/rsa/`).
The Docker container publishes host port 8192/TCP, and the router forwards public TCP 8192 to the server. Listing
sites need the public address, port 8192 and the contents of `rsa/public.key`. Add each site's vote link and its
service name to `votes.yml` `sites:`.
