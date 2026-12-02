---
title: Currencies
art: items/currency/credit.png
kicker: Start here
lede: The server has four currencies. Prestige resets Credits to zero and leaves the other three alone.
---

<div class="sp-stats">
<div><b><span class="cur credits">Credits</span></b><span>Wiped on prestige</span></div>
<div><b><span class="cur tokens">Tokens</span></b><span>Kept</span></div>
<div><b><span class="cur shards">Shards</span></b><span>Kept</span></div>
<div><b><span class="cur scales">Scales</span></b><span>Kept</span></div>
</div>

Your balances are on the sidebar and at the bottom of the tab list. `/bal` prints them in chat.

## Credits

Credits pay for grades and most gear. These pay Credits:

- selling ore with `/sell`, a sell terminal or the Auto-Seller
- the Fish Market, and sea creature kills
- workshop goods sold at the Trade Terminal or Trade Chute
- quests, contracts and the Contract Track
- salvage caches you dig up
- daily parkour rolls
- the Undercroft fence, which buys hot ore, stims and bounty tags
- other players: Black Market sales, `/trade`, and gang bank withdrawals

You spend Credits on grades with `/rankup`, cargo upgrades, the Auto-Seller, the Salvaged drill frame, workshop machines,
bay expansions, bait, guns, ammo, Undercroft bribes and anything other players sell.

!!! warning "Prestige wipes Credits"
    Spend your Credits before you prestige. A gang bank won't keep them. Banks refuse your deposits from grade 21,
    and prestige removes everything you deposited during that run.

Credits that the server pays you count as income. Credits from other players don't count. Gang points and "earn X
Credits" quests only count income, so moving Credits between your own accounts doesn't progress them.

## Tokens

Tokens buy drill enchants. They drop while you mine, fish and run your workshop. Two hours of mining pays for about
two enchant levels. Each time Tokens drop, the action bar shows "✦ Token find +N" and a chime plays.

| Source | Chance | Amount | Per hour at grade 1 |
| --- | --- | --- | --- |
| Mining (blocks you break yourself) | 0.6% per block | 4 to 7 | about 100, one find every 3 minutes or so |
| Fishing | 3% per catch | 4 to 7 | about 25 |
| Workshop (only while you're online) | 6% each minute | 4 to 7 | about 20 |

The game multiplies every Token find by **1.10^grade−1** and by **1.15^prestige**. For mining, the grade is the
grade of the mine you're in. The table shows mining Tokens per hour by mine grade:

| Mine grade | Mining Tokens per hour, Prestige 0 |
| --- | --- |
| 1 | about 100 |
| 10 | about 235 |
| 15 | about 375 |
| 20 | about 605 |
| 25 | about 975 |

A first run of about 71 hours earns about **40,000 Tokens**. That maxes every enchant on the Rusted frame and most of
the Salvaged frame. Later runs earn about 62K at Prestige 1, 185K at P5, 480K at P10, 1.1M at P15 and 2.4M at P20.

These also give Tokens:

- The **Token Siphon** enchant adds 0.015% find chance per level. Level 10 gives about 25% more Tokens. The cap is
  +250%.
- The **Token Condenser** module adds 30%. The Magnet Coil module cuts mining Tokens by 70%.
- **Salvage Sense** finds Token caches while you mine, with the same scaling.
- Fishing's Token Pouch treasure holds 20 to 50 Tokens, scaled.
- Quests, contracts and Contract Track tiers.
- [Maintenance runs](systems/parkour.md) pay Tokens from daily rolls, weekly time trials and hidden data cores.
- Big salvage caches and finished relic sets pay 1,500 to 100,000.
- Smuggled Tech Crates in the Undercroft pay 2,000 to 8,000.
- Achievements pay 50 to 15,000.
- [Votes](systems/voting.md) pay 8 to 14 each, scaled, plus streak and vote count bonuses.
- A **Siphon drone** adds up to +40% to mining, fishing and workshop finds.
- A **Token Rush** [broadcast](systems/station-events.md) doubles every find on the server for 20 minutes. Some
  Overseers add a few percent.

You spend Tokens on [drill enchants](systems/drill.md), [drones](systems/drones.md), and titles, skins and trails in
the [Cosmetics Boutique](systems/cosmetics.md). Tokens you put in the Station Fund don't come back.

Prestige doesn't pay Tokens. Each prestige makes every later find 15% bigger, and the bonus compounds. At P5 finds are
about twice as big, and at P10 about four times.

## Prestige Shards

Shards buy drill frames, bay levels and perks. These pay Shards:

| Source | Shards |
| --- | --- |
| Prestige | 10 + 2 × your new prestige level. 12 at P1, 20 at P5, 30 at P10, 40 at P15 |
| Story | 1 and 2 from late chapter steps, 10 for finishing "The Warden's Ledger" |
| Contract Track, every month | 2 at 400 points, 3 at 800, 5 at 1,200 |
| Rare parkour rolls | 3 on Hull Breach, 5 on Core Foundry |
| Rare expert parkour rolls | 2 on Cryo Vaults, 5 on Hull Breach, 8 on Core Foundry |
| Parkour time trials | 2 for 1st place, 1 for 2nd |
| Data core milestones | 1 to 8 |
| Prestige milestones, every 5 prestiges | 3 × the prestige level. 15 at P5, 150 at P50 |
| Prestige, mining and playtime achievements | 2 to 10 |

You spend Shards here:

| What | Shards | Also needs |
| --- | --- | --- |
| Industrial drill frame | 5 | Prestige 1 |
| Military drill frame | 30 | Prestige 5 |
| Prototype drill frame | 120 | Prestige 15 |
| Workshop bay level 3 | 10 | 5M Credits, grade 12 |
| Workshop bay level 4 | 40 | 60M Credits, grade 18 |
| Workshop bay level 5 | 120 | 400M Credits, grade 22 |
| [Perk tree](systems/perks.md) levels | 6 to 759 each, about 17,000 for all of it | Prestige 1 to 25 depending on the perk |
| Drone marks (Mk II, III, IV) | 25, 60, 120 | The drone at its level cap, plus Tokens |
| Borer drone | 10 | 4,000 Tokens, grade 10 |
| Prestige cosmetics | 40 to 200 | Prestige 1 to 3 |

## Scales

Scales buy rod tiers and rod enchants. The top rod, the Void Angler, costs 140,000.

Gutting a fish at the Fish Market gives 1 Scale for a common and up to 100 for a legendary. Sea creature kills, Scale
Cache treasure and fishing collection tiers also pay Scales. Every Monday the three heaviest catches of the week win
600, 300 and 150. See [Fishing](systems/fishing.md).
