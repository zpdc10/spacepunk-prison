---
title: Voting
art: items/ui/info.png
kicker: Station life
lede: Vote for the server on listing sites once a day per site. Each vote pays Credits, Tokens and a scrap roll, and daily streaks pay more.
---

`/vote` lists the vote sites with a link to each one. A site shows **ready** when you can vote on it again. The same
screen shows your streak, your total votes and the next bonus.

## What a vote pays

Each vote pays you right away if you are online. If you are offline, the vote waits up to **14 days** and pays when you
next join.

| Reward | Amount |
| --- | --- |
| <span class="cur credits">Credits</span> | 4% of the cost of your next grade, at least 150. That is 160 at grade 1 and about 4,500 at grade 10 |
| <span class="cur tokens">Tokens</span> | 8 to 14, scaled like every other Token find (grade, prestige, Token perks and boosts) |
| Scrap | 1 scrap part roll with a 60% chance to find a part |

Only **8 votes a day** pay. The day starts at midnight US Eastern time. A site that sends a second vote within 6 hours
is ignored.

## Streaks

A streak day is any day with at least one vote. Vote again the next day to keep it. If you miss a whole day, your next
vote starts a new streak at day 1.

Each streak day after the first adds **5%** to the Tokens from every vote, up to **+50%** at day 11.

| Streak day | Bonus |
| --- | --- |
| 3 | 30 to 45 Tokens, 2 scrap rolls |
| 7 | 70 to 100 Tokens, 3 scrap rolls, title **[Relay Tech]** |
| 14 | 140 to 200 Tokens, 4 scrap rolls |
| 30 | 300 to 420 Tokens, 6 scrap rolls, title **[Beacon]** |

Streak bonuses pay every time a streak reaches that day. A title is given once.

## Vote count bonuses

These pay once, when your total number of votes reaches the amount.

| Total votes | Bonus |
| --- | --- |
| 10 | 40 to 60 Tokens |
| 50 | 150 to 220 Tokens, 3 scrap rolls, title **[Signal Keeper]** |
| 150 | 400 to 550 Tokens, 5 scrap rolls |
| 365 | 900 to 1,200 Tokens, 8 scrap rolls, title **[Loudmouth]** |

Tokens in these bonuses are scaled like the per-vote Tokens. Titles go to your wardrobe in `/cosmetics`.

## Uplink Surge

Every **40 votes** from all players together start an Uplink Surge for everyone online. For **20 minutes**, Token finds
are 25% bigger and mined ore is 15% more. A blue boss bar counts down the time left. `/vote` shows how many votes are
left until the next surge. Chat also announces it at 10, 5 and 1 votes left.

An Uplink Surge stacks with [Station Broadcasts](station-events.md). If a second surge starts while one is running,
the time adds on.

## Commands

| Command | Does |
| --- | --- |
| `/vote` (`/votes`) | Vote sites, your streak, your total and the Uplink charge |
