# Storage and recovery

## Upgrading a server

1. Stop Paper and take a consistent backup of the world folders, player data, and the entire SpacepunkPrison folder. Keep the old plugin JAR. Copy SQLite sidecar files with the database if present.
2. Start a staging copy using the new JAR. Check for database errors and failed modules before allowing players to join.
3. After a clean stop and second start, compare balances, pending payouts, auction listings, exchange orders, gang banks, trade locks, workshop ownership, and cargo against the backup. Check both sides of a completed trade.
4. For a rollback restore the matching pre-upgrade world, player data, plugin data and JAR together. The older JAR reads obsolete files. Swapping JARs alone can replay old settlements.

## Data layout

Player balances and module JSON remain in data.db in profiles. A new module_versions column maps each player module to its schema version. Legacy v0 and v1 use the same JSON payload. Newer versions and malformed JSON objects fail loading. A module that encounters a type error during decoding can keep the old value under a key ending in _corrupt.

The documents table holds one versioned JSON object per store. On the first successful checkpoint the corresponding file is imported if present. Existing SQLite documents take priority. Original files remain unchanged and are no longer live state.

| Document | Legacy file |
| --- | --- |
| auction | auctions.json |
| trade | trades.json |
| gangs | gangs-data.json |
| exchange | exchange.json |
| votes | votes.json |
| events | events.json |
| plots | workshop/plots.json |
| market | workshop/market.json |
| parkour | parkour-weekly.json |
| fishing | fishing-records.json |

New full trade records live in trade_history, keyed by trade ID. Retain trades.log as the historical archive of pre-upgrade trades. Server configuration stays in YAML.

## Checkpoint behavior

Keep gameplay mutations on the server thread. Mark profiles dirty and register changed global state through Checkpoints.dirty. Capture all related changes in the same event. Profile serializers passed to deferModule run at snapshot time or on a module read. Checkpoints.beforeSave lets cached data such as cargo join the snapshot. Never access live Bukkit objects from the writer.

Auction, exchange and trade changes request a checkpoint at the next scheduler pass. Other changed documents are checked every second. Profile-only changes follow storage.autosave-seconds. Quit and shutdown also trigger checkpoints. One ordered writer coalesces pending snapshots and commits profiles, documents, trade history and a transaction ID together. An immediate retry of a committed transaction sees the existing ID. This is a checkpoint marker, not an event log.

The writer retains failed snapshots in memory and retries with backoff up to 32 seconds. Failed saves appear at SEVERE level in the server log. New logins cannot read past an unresolved write failure. Check disk capacity, database permissions and SQLite locks promptly. Shutdown retries are bounded. A prolonged failure followed by a process exit can lose uncommitted changes.

## Limits and staging tests

Paper saves inventories and world entities outside this SQLite transaction. A process crash before a checkpoint commits can also lose the latest in-memory changes. On a disposable staging copy test a restart during listing, collection, trade cancellation and settlement. Compare both inventories, escrow, claims, balances and trade_history after reconnect. Test a full inventory and /trade claim. Verify that a second reconnect does not pay again.

Workshop catch-up starts after dependent modules load. Normal ticks skip waiting and catching-up bays. The round-robin budget is offline.budget-micros in workshop.yml (default 2000, range 100 to 10000). One simulation step can exceed the budget. Check logout midway through catch-up and compare the resumed output with a continuous run. The headless WorkshopLoadTest exercises 50 three-machine bays with stubbed external hooks. Measure live tick times on staging with the actual machines and player mix.
