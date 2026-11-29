# Black Market (auction house)

Package `auction/`, config `auction.yml`. Buy-it-now listings and timed auctions between players.
Command `/ah` (`/auction`, `/auctionhouse`, `/blackmarket`, `/bm`) with `sell`, `auction`, `bid`, `mine`, `claims`.
Player guide: `wiki/docs/systems/black-market.md`.

## Classes

- `AuctionManager`: all rules, escrow and payouts. Main thread.
- `AuctionStore`: global state in `plugins/SpacepunkPrison/auctions.json` (listings, bids, claim bins, Credits owed
  to offline players). Written off the main thread.
- `AuctionMenu` (browse, your stalls, claims), `AuctionCommand`, `AuctionListener`, `Listing`, `AuctionConfig`.

## Money flow

Reasons: `auction:buy`, `auction:bid` (escrowed from the bidder), `auction:sale`, `auction:refund`, `auction:fee`.
None start with `sell:` or `income:`, so auction money is never server income (gang points, quests, prestige stats).
Credits owed to an offline seller wait in the store and are paid when their profile loads.

## Rules

- Listing fee up front (1% × duration factor, min 25), 5% sales tax, 5% minimum bid step, anti-snipe extension in
  the last 60 seconds. Sales of 1M+ are announced. All in `auction.yml`.
- Stalls: 3 + 1 per prestige, up to 14. No new listings while 45+ items wait in claims.
- Prestige lock: from grade 21 a player can't buy or bid. A player who is top bidder anywhere can't prestige
  (listens to `PrestigeAttemptEvent`).
- Can't list soulbound items (drill, rod, or a container holding one; checked through `DrillService`) or materials
  in `blocked-materials`.

## Skills (docs/SKILLS.md)

`AuctionManager#listingFee` applies `commerce.auction_fee`; `maxListings` adds `commerce.auction_listings`. Listing reports Commerce XP (`"fee"` with the fee paid, plus `"sale"`).
