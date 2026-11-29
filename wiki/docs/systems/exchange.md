# Commodity Exchange

The station's bulk market. Players post **buy orders** ("I'll pay 12 each for 500 Copper Ore") and **sell offers**
("I'll sell 500 at 14"), and the exchange matches them automatically. Open it with `/exchange` (`/cx`).

It's different from the other ways to trade:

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

So ore you buy lands straight in your cargo hold, ready for your workshop's intake, and goods you sell are taken from
your Bay Locker without carrying anything around.

## The board

Pick a tab at the top. Each commodity shows:

- **Buy now from:** the cheapest sell offer and how much is on offer.
- **Sell now for:** the highest buy order and how much is wanted.
- The last trade price, 24 hour volume, and how many you have.

Click one to open its trade page.

## Buying and selling now

On a commodity's page, the green buttons **buy 1, 64 or 1,000 now** from the cheapest offers, and the red ones **sell
1, 64 or all now** into the highest buy orders. Each button shows the exact cost or payout before you click. If there
isn't enough on offer, you get what there is.

## Placing orders

Click **Place a buy order** or **Place a sell offer**, then type the amount and price each in chat, for example
`500 12`. (`all 12` sells everything you have.) Or use the commands below.

- Anything that matches straight away fills right away. The rest **waits on the book** until someone takes it.
- A trade always happens at the **waiting order's price**. If you offer to buy at 15 and someone is selling at 12, you
  pay 12 and get the difference back.
- A **buy order holds your Credits**, and a **sell offer holds your goods**, until they fill or you cancel.
- Orders are matched best price first, then oldest first. Your own orders never trade with each other.
- When one of your orders fills you get a chat message (or a summary next time you join, with any Credits you're owed).
- Bought goods go straight to your storage. If it's full, they wait for you: click **Collect** or type
  `/exchange collect` once you've made room.

## Limits and fees

- **Tax:** sellers pay **2%** of each sale. (Broker Vale, if elected Overseer, halves it.)
- **Open orders:** 6, plus 1 per prestige, up to 21.
- Orders **expire after 7 days**; held Credits or goods come back to you.
- **Price cap:** at most 25 times a commodity's base value (the ore's station price, a fish's value, a good's value),
  so nobody can "sell" one lump of ore for a fortune to move Credits around.
- From **Grade 21** you can't buy on the exchange (same as the Black Market), because prestige wipes Credits. You
  can still sell.
- **You can't prestige** while you have open orders or uncollected goods: cancel them and collect first.

## Commands

| Command | What it does |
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

## Skill

**Commerce skill:** tax you pay on sales (while online) trains Commerce, which lowers that tax and adds order slots. See [Skills](skills.md).
