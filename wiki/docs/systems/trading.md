---
title: Trading
art: items/ui/confirm.png
kicker: Money and crews
lede: Swap items, Credits or both with one other player in a single window. No fees.
---

Good for paying a crewmate, swapping modules, or handing over parts. To sell to whoever's buying, use the
[Black Market](black-market.md).

## Commands

| Command | Does |
| --- | --- |
| `/trade <player>` (`/tr`) | Ask a player to trade. If they already asked you, the window opens straight away |
| `/trade accept <player>` | Accept a request (or click **[ACCEPT]** in chat) |
| `/trade deny <player>` | Turn a request down (or click **[DENY]**) |
| `/trade history` | Your last 10 trades |
| `/trade locks` | Your prestige trade locks, if any |
| `/trade toggle` | Stop or allow trade requests |

Requests last **60 seconds**. The other player can be anywhere on the server.

## The trade window

Your side is on the **left**, theirs on the **right**.

- **Add items** by clicking them in your inventory: left-click for the stack, right-click for one. Up to **16 stacks**.
  Click them again on your side to take them back.
- **Add Credits** by clicking the gold nugget and typing an amount in chat: `500`, `12.5k`, `3M`, `all`, or `0` to
  clear it.
- **Accept** when you're happy. Once both of you have, a **5-second countdown** starts. If anything changes during it,
  both accepts reset, so nobody can pull a switch at the last second.

When the countdown hits zero everything swaps at once. It fails if someone no longer has the Credits they offered or
hasn't got room for what's coming.

Closing the window, logging off or hitting **Cancel** calls it off and everything goes back. If the server restarts
mid-trade, you get your items back next time you join.

## What you can't trade

- Your **drill** and your **fishing rod** (soulbound), or a shulker box or bundle holding either.
- A few admin blocks (bedrock, barriers, command blocks).

## Prestige locks

Prestige wipes Credits, so the game stops you from parking them with a friend:

- From **grade 21** you can't put Credits in a trade until you prestige. Items are fine.
- Credits you send someone are tracked for the run. After you prestige, they **can't send Credits back to you for 30
  days**, or until they prestige themselves. Paying each other back within the same run cancels out.
- You can't prestige with a trade window open.

`/trade locks` shows yours. When a lock applies, the Credits button goes grey and tells you why.

## Good to know

- No fee, no tax.
- Traded Credits aren't income, so they never count for gang points or "earn Credits" quests.
- Every trade is logged, so staff can sort out scams and mistakes.
