# Station Broadcasts and the Overseer

Every so often the whole station gets a boost at once. There are three parts:

- **Station Broadcasts:** timed, server-wide events like *Motherlode Shift* (double ore for 20 minutes).
- **The Station Fund:** everyone chips in <span class="cur tokens">✦ Tokens</span>; when the pot is full, a broadcast
  starts for everyone.
- **The Station Overseer:** an election every 5 days. The winner's perks apply to every player for their whole term.

Open it all with `/events`. Vote with `/overseer`.

## Station Broadcasts

A broadcast starts on its own every **100 to 160 minutes** (counted from the end of the last one). You get a chat
warning **5 minutes** before, then a title, a chat message and a yellow boss bar counting down. The sidebar shows it
too.

| Broadcast | What it does | Length |
| --- | --- | --- |
| **Motherlode Shift** | Double ore from mining (every break, drill enchants included) | 20 min |
| **Market Frenzy** | Ore and workshop goods sell for 50% more | 20 min |
| **Token Rush** | Double Token finds everywhere (mining, fishing, workshop) | 20 min |
| **Salvage Storm** | Double rare drop odds and double scrap part finds | 20 min |
| **Feeding Frenzy** | Fishing: +30% bite speed, +15% double catch, +20% rare luck | 20 min |
| **Grid Surge** | Workshop machines process twice as fast | 30 min |

Motherlode Shift, Market Frenzy and Token Rush come up a bit more often than the others. Only one broadcast runs at a time.

!!! tip "Plan around them"
    Save a full cargo hold for a Market Frenzy, or hop into a mine when a Motherlode Shift is announced. Boosts stack with
    everything else (your drill, prestige, the Overseer), so a Market Frenzy under Broker Vale is a big payday.

## The Station Fund

Click the hopper in `/events` to put Tokens in the pot: **left-click 100**, **right-click 1,000**, **shift-click
5,000**, or type `/events fund <amount>`. When the fund reaches **10,000 Tokens**, it buys a random broadcast for
the whole station. If one is already running, the new one starts as soon as it ends. The top three backers are
named in chat.

Tokens put in the fund are spent: you don't get them back.

## The Station Overseer

Every **5 days** the station elects an Overseer. Open `/overseer` (or `/vote`) to see the ballot: **4 candidates**,
each with two perks. Click one to vote.

- One vote per player. You need **Grade 2** (or any prestige) to vote.
- You can change your vote until the election ends.
- Your first vote in each election pays **25 Tokens**.
- The candidate with the most votes wins. Ties (and an election with no votes) are drawn by lot.
- The winner's perks apply to **everyone** for the next 5 days, while the next election runs.
- The sitting Overseer can't run again straight away, so the perks rotate.

On a brand new server the first election is shorter (2 days), and nobody holds the office until it ends.

| Candidate | Perks |
| --- | --- |
| **Foreman Rusk** (Deck Foreman) | +20% ore from mining · +5% sell prices |
| **Broker Vale** (Exchange Broker) | Commodity Exchange tax halved · +10% sell prices |
| **Dockmaster Ilse** (Flooded Decks Dockmaster) | +15% bite speed · +8% double catch and +10% rare luck |
| **Engineer Kade** (Hull Bay Chief Engineer) | +25% workshop processing speed · +25% scrap part finds |
| **Warden Moth** (Salvage Warden) | +30% rare drop odds · +5% Token finds |
| **Quartermaster Juno** (Station Quartermaster) | +15% Token finds · +10% rare drop odds |
| **Agitator Sable** (Pirate Radio Host) | Station Broadcasts come 50% more often · and last 30% longer |

The election menu also lists past Overseers and how many votes they won with.

## Commands

| Command | What it does |
| --- | --- |
| `/events` (`/event`, `/broadcasts`, `/boosts`) | What's live, every broadcast type, active boosts, the Station Fund |
| `/events fund <amount>` | Put Tokens in the Station Fund |
| `/overseer` (`/vote`, `/election`) | The current Overseer and the ballot |
| `/overseer vote <candidate>` | Vote from chat |

!!! note "Not the same as mine events"
    Station Broadcasts are station-wide. Mines also have their own short events (a mine's *Ore Surge*, gas leaks,
    cave-ins...) that only affect one mine; see [Mines and grades](mines.md). Both can stack.
