# Spacepunk Prison

A Minecraft Java prison server with Hypixel Skyblock-level depth, set on a grungy derelict penal space station.
One Paper plugin (this repo) plus a required server resource pack. Vanilla clients only: no client mods.

## Read first

1. `docs/ARCHITECTURE.md`: package ownership, the `api/` contracts (services + events), module discovery and load
   order, the mining event flow, HUD rules, money rules, map protection, asset keys. Required before any change.
2. The developer note for the system you're touching, `docs/<SYSTEM>.md`: `MINES`, `PROGRESSION`, `DRILL`
   (also modules, Module Rig, rod/weapon/exo rigs), `RAREDROPS` (salvage + scrap parts), `AUCTION`, `TRADE`,
   `GANGS`, `FISHING`, `WORKSHOP`, `QUESTS`, `PARKOUR`, `STATION`, `UNDERCROFT`, `GUNS`, `HUD`, `GUIDE`, `PRESTIGE`,
   `COMBAT` (PvE: Derelict Hulls, bosses, bounties, raids), `SKILLS` (every skill, Station Rank, Perks sources),
   `MELEE` (melee weapons, Armory).
3. `docs/progression-balance.md`: the pacing model (grade costs, Token rates, ~71 hours to first prestige).
4. The player wiki `wiki/docs/` (one page per system, real numbers). It's the clearest description of how each
   system plays today.
5. The design doc (gameplay source of truth, decisions, "not built yet"):
   https://claude.ai/artifact/AJtY7m7ZK2CK9ygxJhHukC

## Stack and building

- Paper 26.3 (`paper-api 26.3.build.262-stable`), Java 25, Gradle wrapper. `./gradlew build` makes
  `build/libs/SpacepunkPrison.jar`.
- **Cloud containers can't reach repo.papermc.io, so they can't compile.** GitHub Actions (`.github/workflows/build.yml`)
  is the compiler: push the branch, open a PR, read the Build check. CI also validates the resource pack
  (`tools/resourcepack/validate.py`) and builds the wiki with `mkdocs build --strict` (broken links fail).
- Resource pack sources are in `/resourcepack`; art generators in `tools/resourcepack/`. Every `spacepunk:*` model
  key used in code must be listed in the asset-key table in `docs/ARCHITECTURE.md`.

## Rules for changes

- Stay inside your module's package. Modules never import each other; they talk only through `dev.spacepunk.prison.api`.
  Keep `api/` changes additive and call them out in the PR.
- Every tuning number goes in that module's YAML in `src/main/resources/`, never hard-coded.
- Commands are registered with `SpacepunkPrison#addCommand(...)` from the module's `enable()`, not `plugin.yml`.
- Per-player state: JSON in `PlayerProfile.moduleData("<module>")`, then `ProfileService.markDirty`. Main thread for
  all Bukkit and profile access.
- Money: server income uses reasons starting `sell:` or `income:`; player-to-player money must not. Anything that
  holds a player's Credits outside their wallet must deny `PrestigeAttemptEvent`, because prestige wipes Credits.
- Use `HudService` for the action bar and sidebar; never `sendActionBar` directly.
- Map protection is deny-by-default in every world; register allow rules through `ProtectionService`.
- Nobody dies outside Undercroft PvP rings (the Derelict Hulls knock players out instead), and vanilla XP, mobs,
  weather and raids are off everywhere (`core/`); the only monsters are the combat module's own spawns.

## When a system changes

Update in the same PR: the system's `docs/<SYSTEM>.md`, its wiki page under `wiki/docs/systems/` (and
`currencies.md` / `commands.md` if affected), and add any new asset keys to `docs/ARCHITECTURE.md`. Also update the
design doc artifact.

## PRs

- Work on a branch, one PR into `main`, CI green, rebase on `main` before merging.
- The owner doesn't manage code: Claude merges its own PRs once CI is green and never asks the owner to review.
