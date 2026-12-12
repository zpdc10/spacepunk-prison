---
title: Trading
art: items/ui/confirm.png
kicker: Money and crews
lede: Trade items and Credits with one other player in a trade window. Trades have no fee.
---

Use a trade to pay a crewmate or to swap modules and parts with someone you know. To sell to any player, list the item
on the [Black Market](black-market.md).

## Commands

| Command | Does |
| --- | --- |
| `/trade <player>` (`/tr`) | Ask a player to trade. If they already asked you, the window opens at once |
| `/trade accept <player>` | Accept a request (or click **[ACCEPT]** in chat) |
| `/trade deny <player>` | Turn a request down (or click **[DENY]**) |
| `/trade claim` | Collect waiting items after making room in your inventory |
| `/trade history` | Your last 10 trades |
| `/trade locks` | Your prestige trade locks, if any |
| `/trade toggle` | Stop or allow trade requests |

A request expires after **60 seconds**. The other player can be in any world.

## The trade window

Your side of the window is on the **left**, and the other player's side is on the **right**.

- **Add items.** Click an item in your inventory. Left-click adds the stack, and right-click adds one item. You can
  add up to **16 stacks**. Click an item on your side to take it back.
- **Add Credits.** Click the gold nugget, then type an amount in chat. You can type `500`, `12.5k`, `3M` or `all`.
  Type `0` to remove the Credits.
- **Accept.** When both players accept, a **5-second countdown** starts. If either side changes during the countdown,
  both accepts reset. The other player can't swap an item after you accept.

When the countdown ends, both sides swap at the same moment. The trade fails if a player no longer has the Credits
they offered, or doesn't have room for the items.

The trade is cancelled if a player closes the window, logs off or clicks **Cancel**. Everything goes back to its owner.
If the server restarts during a trade, you get your items back the next time you join.

## What you can't trade

- your **drill** and your **fishing rod**, which are soulbound, or a shulker box or bundle that holds one of them
- admin blocks such as bedrock, barriers and command blocks

## Prestige locks

Prestige wipes Credits. These locks stop you from handing your Credits to a friend before you prestige and taking them
back after:

- From **grade 21** until you prestige, you can't add Credits to a trade. You can still trade items.
- The game tracks the Credits you send to each player during a run. After you prestige, those players **can't send
  Credits back to you for 30 days**, or until they prestige. Payments in both directions during the same run cancel
  each other out.
- You can't prestige while a trade window is open.

`/trade locks` shows your locks. When a lock applies, the Credits button turns grey and its tooltip says why.

## Fees and logs

- Trades have no fee and no tax.
- Credits from a trade aren't income. They don't count for gang points or "earn Credits" quests.
- The server logs every trade, so staff can check scams and mistakes.
