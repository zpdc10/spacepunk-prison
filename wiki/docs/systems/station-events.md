---
title: Broadcasts and the Overseer
art: items/raredrop/reactor_log.png
kicker: Station life
lede: Broadcasts are server-wide boosts that start every 100 to 160 minutes. Players can also buy one with Tokens, and every 5 days they elect an Overseer.
---

- **Station Broadcasts** are timed boosts for every player, for example double ore for 20 minutes.
- **The Station Fund** is a shared pot. Players put <span class="cur tokens">Tokens</span> in it to buy a broadcast.
- **The Overseer** is elected every 5 days. The winner's perks apply to every player until the next election.

`/events` shows what's running. `/overseer` opens the ballot.

## Station Broadcasts

A broadcast starts **100 to 160 minutes** after the last one ends. Chat warns you **5 minutes** before it starts. When
it starts, a title shows on your screen and a yellow boss bar counts down the time left.

| Broadcast | Does | Length |
| --- | --- | --- |
| **Motherlode Shift** | Double ore from mining (every break, drill enchants included) | 20 min |
| **Market Frenzy** | Ore and workshop goods sell for 50% more | 20 min |
| **Token Rush** | Double Token finds everywhere (mining, fishing, workshop) | 20 min |
| **Salvage Storm** | Double rare drop odds and double scrap part finds | 20 min |
| **Feeding Frenzy** | Fishing: +30% bite speed, +15% double catch, +20% rare luck | 20 min |
| **Grid Surge** | Workshop machines process twice as fast | 30 min |

Motherlode Shift, Market Frenzy and Token Rush start more often than the others. Only one broadcast runs at a time.

!!! tip "Hold your ore for Market Frenzy"
    When the 5-minute warning names Market Frenzy, stop selling and fill your hold. Broadcasts stack with every other
    bonus. If Broker Vale is Overseer during a Frenzy, you get +50% and +10% on top of your usual sell bonuses.

## The Station Fund

Any player can put Tokens in the Station Fund. Click the hopper in `/events`. Left-click adds 100, right-click adds
1,000 and shift-click adds 5,000. You can also type `/events fund <amount>`.

When the fund reaches **10,000 Tokens**, it starts a random broadcast for every player. If a broadcast is already
running, the new one waits until it ends. Chat names the three players who put in the most. You don't get your Tokens
back.

## The Station Overseer

An election runs every **5 days**. `/overseer` or `/vote` shows **4 candidates**, and each one has two perks. Click a
candidate to vote. Your first vote in each election pays **25 Tokens**.

- You need grade 2 or a prestige to vote. You get one vote, and you can change it until the election ends.
- The candidate with the most votes wins. If there's a tie or no votes, the game picks a winner at random.
- The winner's perks apply to **every player** for the next 5 days.
- The current Overseer can't stand in the next election, so the perks change each term.

On a new server, the first election lasts 2 days. Nobody is Overseer until it ends.

| Candidate | Perks |
| --- | --- |
| **Foreman Rusk** (Deck Foreman) | +20% ore from mining, +5% sell prices |
| **Broker Vale** (Exchange Broker) | Commodity Exchange tax halved, +10% sell prices |
| **Dockmaster Ilse** (Flooded Decks Dockmaster) | +15% bite speed, +8% double catch, +10% rare luck |
| **Engineer Kade** (Hull Bay Chief Engineer) | +25% workshop processing speed, +25% scrap part finds |
| **Warden Moth** (Salvage Warden) | +30% rare drop odds, +5% Token finds |
| **Quartermaster Juno** (Station Quartermaster) | +15% Token finds, +10% rare drop odds |
| **Agitator Sable** (Pirate Radio Host) | Station Broadcasts start 50% more often and last 30% longer |

The menu also lists past Overseers and their vote counts.

## Commands

| Command | Does |
| --- | --- |
| `/events` (`/event`, `/broadcasts`, `/boosts`) | What's live, every broadcast type, active boosts, the Station Fund |
| `/events fund <amount>` | Put Tokens in the Station Fund |
| `/overseer` (`/vote`, `/election`) | The current Overseer and the ballot |
| `/overseer vote <candidate>` | Vote from chat |

[Mine events](mining-skill.md#mine-events) such as Ore Surge and Gas Leak are different from broadcasts. A mine event
affects one mine. A mine event and a broadcast can run at the same time, and their effects stack.
