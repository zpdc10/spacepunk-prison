---
title: Commodity Exchange
art: items/workshop/goods/silicon_wafer.png
kicker: Money and crews
lede: "Buying ore by the stack? Set a price and a quantity here. The exchange also handles fish, workshop goods and scrap parts."
---

A buy order says how many you want and the most you'll pay each, for example 500 Copper Scrap at 12 each. A sell
offer says how many you're selling and the price, for example 500 at 14. The exchange matches orders and offers, even
when one player is offline. Open it with `/exchange` or `/cx`.

The server has three ways to trade with players:

| | Commodity Exchange | [Black Market](black-market.md) | [Direct trading](trading.md) |
| --- | --- | --- | --- |
| What | Bulk ore, fish, workshop goods and scrap parts | Any single item stack | Anything, with one player |
| Price | Set by all players' orders | Set by the seller, or by bids | Agreed between two players |
| Needs the other player online | No | No | Yes |

## What you can trade

| Tab | Commodities | Comes from / goes to |
| --- | --- | --- |
| **Ore** | Every valuable ore and block from the mines (not plain slag or stone) | Your cargo hold |
| **Fish** | Every ordinary fish (legendary trophies stay on the Black Market) | Your inventory |
| **Workshop goods** | Every workshop good and component (standard quality) | Your Bay Locker |
| **Scrap parts** | Every scrap part, as Fried, Working and Pristine | Your inventory |

Ore you buy goes into your cargo hold, and your workshop's Cargo Intake can pull it from there. Goods you sell come out
of your Bay Locker. You don't carry any of it.

## The board

Pick a tab. Each commodity shows these numbers:

- **Buy now from** is the cheapest sell offer.
- **Sell now for** is the highest buy order.
- the last trade price and the amount traded in the last 24 hours
- how many you own

Click a commodity to open its page.

## Buying and selling now

The green buttons **buy 1, 64 or 1,000** from the cheapest offers. The red buttons **sell 1, 64 or all** to the highest
buy orders. Each button shows the total price before you click. If the orders can't fill the whole amount, you get as
many as there are.

## Placing orders

Click **Place a buy order** or **Place a sell offer**. Type the amount and the price in chat, for example `500 12`.
Type `all 12` to sell everything you have. The part that matches existing orders fills at once. The rest **waits on
the book** until someone matches it.

A trade uses the **price of the order that was already waiting**. If you bid 15 and someone is selling at 12, you pay
12 and get the difference back.

- A buy order holds your Credits, and a sell offer holds your goods, until the order fills or you cancel it.
- The best price fills first. At the same price, the oldest order fills first. Your own orders don't match each other.
- Chat tells you when an order fills. If you're offline, you get a summary the next time you join.
- If your storage is full, goods you buy wait for you. Make room, then click **Collect** or type `/exchange collect`.

## Limits and fees

- Sellers pay **2%** tax. When Broker Vale is Overseer, the tax is 1%.
- You can have 6 open orders. Each prestige adds 1, up to 21.
- An order expires after **7 days** and returns what it was holding.
- A price can't be more than 25 times the commodity's base value. This stops players from moving Credits to a friend
  by selling one ore for a large price.
- From **grade 21** until you prestige, you can sell but you can't buy. The Black Market has the same rule.
- You can't prestige while you have open orders or goods waiting to collect. Cancel the orders and collect the goods
  first.

## Commands

| Command | What it does |
| --- | --- |
| `/exchange` (`/cx`) | Open the board. `/exchange ore`, `fish`, `goods`, `parts` open a tab |
| `/exchange <commodity>` | Open one commodity's page, for example `/exchange ore:copper_ore` |
| `/exchange hand` | Open the page for the fish or part you're holding |
| `/exchange buy <commodity> <amount> <price>` | Place a buy order |
| `/exchange sell <commodity> <amount or all> <price>` | Place a sell offer |
| `/exchange instabuy <commodity> <amount>` | Buy now at the cheapest offers |
| `/exchange instasell <commodity> <amount or all>` | Sell now into the best buy orders |
| `/exchange price <commodity>` | The top five price levels on each side, in chat |
| `/exchange orders` | Your open orders (shift-right-click one to cancel) |
| `/exchange cancel <id>` | Cancel an order |
| `/exchange collect` | Move waiting goods into your storage |

Press Tab to complete commodity names. Names look like `ore:copper_ore`, `fish:rust_minnow`, `good:wiring_harness` and
`part:circuit_board:working`.

Tax you pay on sales while you're online trains the **Commerce** [skill](skills.md). Its perks lower the tax and add
order slots.
