---
title: Commodity Exchange
art: items/workshop/goods/silicon_wafer.png
kicker: Money and crews
lede: A bulk market with buy and sell orders, like a stock exchange for ore, fish, goods and scrap parts.
---

Post a buy order ("I'll pay 12 each for 500 Copper Scrap") or a sell offer ("500 at 14") and the exchange matches them
for you, even when the other person is offline. Open it with `/exchange` or `/cx`.

How it compares:

| | Commodity Exchange | [Black Market](black-market.md) | [Direct trading](trading.md) |
| --- | --- | --- | --- |
| What | Bulk goods: ore, fish, workshop goods, scrap parts | Any single item stack | Anything, face to face |
| Price | Set by everyone's orders | Set by the seller (or bids) | Agreed between two players |
| Needs the other player online | No | No | Yes |

## What you can trade

| Tab | Commodities | Comes from / goes to |
| --- | --- | --- |
| **Ore** | Every valuable ore and block from the mines (not plain slag or stone) | Your cargo hold |
| **Fish** | Every ordinary fish (legendary trophies stay on the Black Market) | Your inventory |
| **Workshop goods** | Every workshop good and component (standard quality) | Your Bay Locker |
| **Scrap parts** | Every scrap part, as Fried, Working and Pristine | Your inventory |

Bought ore lands straight in your cargo hold, where your workshop's intake can pull it. Goods you sell come straight out
of your Bay Locker. You never carry anything.

## The board

Pick a tab. Each commodity shows the cheapest sell offer (**buy now from**), the best buy order (**sell now for**),
the last price, 24-hour volume, and how many you own. Click one for its page.

## Buying and selling now

Green buttons **buy 1, 64 or 1,000** from the cheapest offers. Red ones **sell 1, 64 or all** into the best buy
orders. Each shows the exact total before you click. If there isn't enough on the book you get what's there.

## Placing orders

Click **Place a buy order** or **Place a sell offer** and type amount and price in chat, like `500 12` (`all 12` sells
everything). Whatever matches fills right away; the rest **waits on the book**.

Trades happen at the **price of the order that was waiting**. Bid 15 when someone's selling at 12 and you pay 12, with
the difference refunded.

- A buy order holds your Credits and a sell offer holds your goods until it fills or you cancel.
- Best price fills first, then oldest. Your own orders never match each other.
- You get a chat message when an order fills, or a summary next time you log in.
- If your storage is full, bought goods wait for you. Make room, then click **Collect** or type `/exchange collect`.

## Limits and fees

- Sellers pay **2%** tax. Broker Vale halves it while Overseer.
- 6 open orders, plus 1 per prestige, up to 21.
- Orders expire after **7 days** and return whatever they were holding.
- Prices are capped at 25× the commodity's base value, so nobody can move Credits by "selling" one lump of ore for a
  fortune.
- From **grade 21** you can sell but not buy, same as the Black Market.
- You can't prestige with open orders or uncollected goods. Cancel and collect first.

## Commands

| Command | Does |
| --- | --- |
| `/exchange` (`/cx`) | Open the board. `/exchange ore`, `fish`, `goods`, `parts` open a tab |
| `/exchange <commodity>` | Open one commodity's page, e.g. `/exchange ore:copper_ore` |
| `/exchange hand` | Open the page for the fish or part you're holding |
| `/exchange buy <commodity> <amount> <price>` | Place a buy order |
| `/exchange sell <commodity> <amount or all> <price>` | Place a sell offer |
| `/exchange instabuy <commodity> <amount>` | Buy now at the cheapest offers |
| `/exchange instasell <commodity> <amount or all>` | Sell now into the best buy orders |
| `/exchange price <commodity>` | The top five price levels on each side, in chat |
| `/exchange orders` | Your open orders (shift-right-click one to cancel) |
| `/exchange cancel <id>` | Cancel an order |
| `/exchange collect` | Move waiting goods into your storage |

Commodity names tab-complete: `ore:copper_ore`, `fish:rust_minnow`, `good:wiring_harness`, `part:circuit_board:working`.

Tax you pay on sales while online trains the **Commerce** [skill](skills.md), which lowers the tax and adds order
slots.
