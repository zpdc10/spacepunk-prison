---
title: Black Market
art: items/ui/sell.png
kicker: Money and crews
lede: The player auction house. Buy-it-now listings or timed auctions, for anything you can carry.
---

Modules, relics, workshop goods, fish, lures, gun parts: if you can hold it, you can sell it here for
<span class="cur credits">Credits</span>. For a swap with one person, [trade directly](trading.md) instead. For bulk
ore and goods, the [Commodity Exchange](exchange.md) is usually better.

## Commands

| Command | Does |
| --- | --- |
| `/ah` (`/auction`, `/blackmarket`, `/bm`) | Browse listings |
| `/ah sell <price> [hours]` | List the item in your hand at a fixed buy-it-now price |
| `/ah auction <start bid> [hours]` | Start a timed auction for the item in your hand |
| `/ah bid ...` | Bid on an auction (you can also bid from the menu) |
| `/ah mine` (`stalls`, `listings`) | Your active listings |
| `/ah claims` (`claim`, `collect`) | Collect items you bought, unsold items and sale proceeds |

The Exchange wing has Black Market and Auction Claims terminals.

## Listing

Listings run **6, 12, 24 or 48 hours**. Buy-it-now defaults to 24, auctions to 12.

You pay a **listing fee** up front, and you don't get it back if the item doesn't sell: 1% of the price, times 0.75
(6h), 1.0 (12h), 1.5 (24h) or 2.5 (48h), minimum 25 Credits. When it sells, **5%** comes off as tax.

**Example:** a module listed at 200,000 for 24 hours costs 3,000 to list. If it sells you get 190,000.

- Minimum price is 10 Credits.
- You get 3 **stalls** (listings at once), plus 1 per prestige, up to 14.
- With 45 or more things waiting in your claims, you can't list anything new. Collect first.
- Your drill, your rod and a few admin blocks can't be listed.

## Bidding

Each bid has to beat the current one by **5%** (at least 10 Credits). A bid in the last 60 seconds pushes the end
back to 60 seconds from now, so sniping doesn't work. If someone outbids you, your Credits come straight back.

## Prestige lock

From **grade 21** you can't buy or bid until you prestige, though you can still sell. Otherwise people would dump
their Credits into a friend's junk listing right before prestiging and get them back later. The gang bank and
[trading](trading.md) lock at the same grade. You also can't prestige while you're top bidder on something.

Sales of **1,000,000 Credits** or more get announced to the server.

## Good to know

- Auction money comes from players, so it doesn't count toward gang points or "earn Credits" quests.
- Fees and tax pull Credits out of the economy, which keeps prices from running away.
- Listing fees train the **Commerce** [skill](skills.md), which lowers fees and adds stalls.
- Your first sale finishes the "The Exchange" tutorial.
