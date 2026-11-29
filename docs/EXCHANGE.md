# Commodity Exchange (developer note)

Package `exchange/`, config `exchange.yml`, state `exchange.json` (`ExchangeStore`). Player guide:
`wiki/docs/systems/exchange.md`.

- **Commodities** (`Commodities`, built one tick after enable and on reload): `ore:<id>` (cargo hold via
  `ProgressionService` cargo methods, list in `commodities.ores`), `fish:<id>` (inventory items via the additive
  `FishingService` fish methods), `good:<id>[#q]` (Bay Locker via `WorkshopService`, exact quality key), `part:<id>:<state>`
  (inventory via `ScrapService#part/create`). `take` is all-or-nothing, `give` returns what fit.
- **Book** (`ExchangeManager`): limit orders rest with escrow (BUY holds `remaining x price` Credits taken with
  `exchange:escrow`; SELL holds the goods). Matching is price then id; fills trade at the resting order's price; own
  orders are skipped. Instant buy/sell walk the book and never rest. Seller pays `tax-percent x Boosts exchange-tax`.
  Reasons: `exchange:escrow`, `exchange:refund`, `exchange:sale` (never `income:`).
- Bought units go to per-player `stock` and are delivered to storage when online; leftovers wait for `/exchange collect`.
  Offline sellers' Credits go to `pending` and are paid on `ProfileLoadedEvent`, with queued notices.
- **Safety:** price cap `max-multiple-of-value x reference` (anti Credit laundering), spend lock from
  `spend-lock-grade` (21, like the Black Market), order limits per prestige, expiry after `expire-days`, and
  `PrestigeAttemptEvent` is denied while a player has open orders or uncollected stock.

## Skills (docs/SKILLS.md)

`maxOrders` adds `commerce.exchange_orders`. `paySeller` applies `commerce.exchange_tax` and reports Commerce XP only when the seller is online.
