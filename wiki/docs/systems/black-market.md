---
title: Black Market
art: items/ui/sell.png
kicker: Money and crews
lede: "List an item for a fixed price if you want a quick sale. If you’d rather let buyers compete, set a timer and take bids."
---

You can sell any item you can carry for <span class="cur credits">Credits</span>. That includes modules, relics,
workshop goods, fish, lures and gun parts. To swap with one player, [trade](trading.md) with them. To sell ore and
goods in bulk, use the [Commodity Exchange](exchange.md).

## Commands

| Command | What it does |
| --- | --- |
| `/ah` (`/auction`, `/blackmarket`, `/bm`) | Browse listings |
| `/ah sell <price> [hours]` | List the item in your hand at a fixed buy-it-now price |
| `/ah auction <start bid> [hours]` | Start a timed auction for the item in your hand |
| `/ah bid ...` | Bid on an auction (you can also bid from the menu) |
| `/ah mine` (`stalls`, `listings`) | Your active listings |
| `/ah claims` (`claim`, `collect`) | Collect items you bought, unsold items and sale proceeds |

The Exchange wing has a Black Market terminal and an Auction Claims terminal.

## Listing

A listing runs for **6, 12, 24 or 48 hours**. Buy-it-now listings run for 24 hours unless you choose another length.
Auctions run for 12.

You pay a **listing fee** when you list. You don't get it back if the item doesn't sell. The fee is 1% of the price,
times a multiplier for the length:

| Length | Multiplier |
| --- | --- |
| 6 hours | 0.75 |
| 12 hours | 1.0 |
| 24 hours | 1.5 |
| 48 hours | 2.5 |

The smallest fee is 25 Credits. When the item sells, the game takes **5%** of the price as tax. A module listed at
200,000 for 24 hours costs 3,000 to list. If it sells, you get 190,000.

- The lowest price is 10 Credits.
- You have 3 **stalls**, which is how many listings you can have at once. Each prestige adds 1, up to 14.
- If 45 or more items wait in your claims, you can't list anything. Collect them first.
- You can't list your drill, your rod or admin blocks.

## Bidding

Each bid must be **5%** higher than the current bid, and at least 10 Credits higher. A bid in the last 60 seconds
moves the end time to 60 seconds after that bid. When another player outbids you, the game returns your Credits.

## Prestige lock

From **grade 21** until you prestige, you can't buy or bid. You can still sell. Without this lock, a player could
spend all their Credits on a friend's cheap listing before prestige and get them back after. The gang bank and
[trading](trading.md) lock at the same grade. You also can't prestige while you're the top bidder on an auction.

Chat announces every sale of **1,000,000 Credits** or more.

## Fees, skills and income

- Auction money comes from players, so it doesn't count for gang points or "earn Credits" quests.
- Fees and tax remove Credits from the server, which slows price inflation.
- Listing fees train the **Commerce** [skill](skills.md). Its perks lower fees and add stalls.
- Your first sale completes the "The Exchange" tutorial.
