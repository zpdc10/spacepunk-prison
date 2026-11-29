---
title: Broadcasts and the Overseer
art: items/raredrop/reactor_log.png
kicker: Station life
lede: Server-wide boosts that turn up every couple of hours, a Token pot to buy more, and an election every 5 days.
---

- **Station Broadcasts** are timed boosts for everyone, like double ore for 20 minutes.
- **The Station Fund** lets players pool <span class="cur tokens">Tokens</span> to buy one.
- **The Overseer** is elected every 5 days, and the winner's perks apply to every player for the term.

`/events` shows what's running. `/overseer` is the ballot.

## Station Broadcasts

One starts every **100 to 160 minutes**, counted from the end of the last. Chat warns you **5 minutes** ahead, then you
get a title and a yellow boss bar counting down.

| Broadcast | Does | Length |
| --- | --- | --- |
| **Motherlode Shift** | Double ore from mining (every break, drill enchants included) | 20 min |
| **Market Frenzy** | Ore and workshop goods sell for 50% more | 20 min |
| **Token Rush** | Double Token finds everywhere (mining, fishing, workshop) | 20 min |
| **Salvage Storm** | Double rare drop odds and double scrap part finds | 20 min |
| **Feeding Frenzy** | Fishing: +30% bite speed, +15% double catch, +20% rare luck | 20 min |
| **Grid Surge** | Workshop machines process twice as fast | 30 min |

Motherlode Shift, Market Frenzy and Token Rush come up a bit more often. Only one runs at a time.

!!! tip "Sit on a full hold"
    When the 5-minute warning says Market Frenzy, stop selling and fill up. Broadcasts stack with everything
    else, so a Frenzy while Broker Vale is Overseer stacks +50% and +10% on top of your usual bonuses.

## The Station Fund

Anyone can chip Tokens into a shared pot. Click the hopper in `/events`: left-click 100, right-click 1,000,
shift-click 5,000, or type `/events fund <amount>`. At **10,000 Tokens** it buys a random broadcast for everyone (or
queues it, if one's already running). The top three backers get named in chat.

Tokens you put in are gone.

## The Station Overseer

Every **5 days** there's an election. `/overseer` (or `/vote`) shows **4 candidates**, each with two perks. Click one to
vote. Your first vote each election pays **25 Tokens**, so vote even if you don't care who wins.

- You need grade 2 or any prestige. One vote each, and you can change it until the end.
- Most votes wins. Ties, or no votes at all, get drawn by lot.
- The winner's perks apply to **everyone** for the next 5 days.
- The sitting Overseer can't run again straight away, so the perks rotate.

On a fresh server the first election only lasts 2 days, and nobody's in office until it ends.

| Candidate | Perks |
| --- | --- |
| **Foreman Rusk** (Deck Foreman) | +20% ore from mining · +5% sell prices |
| **Broker Vale** (Exchange Broker) | Commodity Exchange tax halved · +10% sell prices |
| **Dockmaster Ilse** (Flooded Decks Dockmaster) | +15% bite speed · +8% double catch and +10% rare luck |
| **Engineer Kade** (Hull Bay Chief Engineer) | +25% workshop processing speed · +25% scrap part finds |
| **Warden Moth** (Salvage Warden) | +30% rare drop odds · +5% Token finds |
| **Quartermaster Juno** (Station Quartermaster) | +15% Token finds · +10% rare drop odds |
| **Agitator Sable** (Pirate Radio Host) | Station Broadcasts come 50% more often · and last 30% longer |

The menu also lists past Overseers and their vote counts.

## Commands

| Command | Does |
| --- | --- |
| `/events` (`/event`, `/broadcasts`, `/boosts`) | What's live, every broadcast type, active boosts, the Station Fund |
| `/events fund <amount>` | Put Tokens in the Station Fund |
| `/overseer` (`/vote`, `/election`) | The current Overseer and the ballot |
| `/overseer vote <candidate>` | Vote from chat |

Don't confuse broadcasts with [mine events](mining-skill.md#mine-events) (Ore Surge, Gas Leak and so on), which
only hit one mine. The two stack.
