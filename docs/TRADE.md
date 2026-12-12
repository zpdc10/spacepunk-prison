# Direct trading

Package `trade/`, config `trade.yml`. Two-player trade window for items and Credits. Command `/trade` (`/tr`) with
`accept`, `deny`, `history`, `locks`, `toggle`. Player guide: `wiki/docs/systems/trading.md`.

## Classes

- `TradeManager`: requests, sessions, the accept + countdown handshake, completion, prestige locks. Main thread.
- `TradeStore`: `data.db` (items on the table, pending item returns, prestige locks,
  recent history) and the permanent append-only `trade_history` (one SQLite row per completed trade, items in full).
  Written off the main thread.
- `TradeMenu`, `TradeSession`, `TradeRecord`, `TradeCommand`, `TradeListener`, `TradeConfig`.

## Money flow

Reasons `trade:send`, `trade:receive`, `trade:refund`. Never server income. Credits move only when a trade completes.
Items on the table are mirrored to `data.db`, so a crash or restart hands them back on the owner's next join.

## Rules

- Both players accept, then a 5-second countdown; any change resets both accepts. Closing, logging out or dying
  cancels and returns everything.
- Prestige locks: from grade 21 no Credits into a trade. Credits sent to a partner this run are tracked; after you
  prestige, that partner can't send Credits back for 30 days (or until they prestige). No prestige with a window
  open (`PrestigeAttemptEvent`).
- Soulbound items (checked through `DrillService`) and `blocked-materials` / `blocked-item-keys` can't be traded.
