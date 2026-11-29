---
title: Currencies
art: items/currency/credit.png
kicker: Start here
lede: Four kinds of money, each earned and spent in a different place. Only one of them dies when you prestige.
---

<div class="sp-stats">
<div><b><span class="cur credits">Credits</span></b><span>Wiped on prestige</span></div>
<div><b><span class="cur tokens">Tokens</span></b><span>Kept</span></div>
<div><b><span class="cur shards">Shards</span></b><span>Kept</span></div>
<div><b><span class="cur scales">Scales</span></b><span>Kept</span></div>
</div>

Your balances are on the sidebar and at the bottom of the tab list. `/bal` prints them in chat.

## Credits

The everyday money. Selling ore is the main source, but nearly everything on the station pays Credits:

- selling ore (`/sell`, the sell terminals, or the Auto-Seller)
- the Fish Market, and sea creature kills
- workshop goods sold at the Trade Terminal or Trade Chute
- quests, contracts and the Contract Track
- salvage caches you dig up
- daily parkour rolls
- the Undercroft fence (hot ore, stims, bounty tags)
- other players: Black Market sales, `/trade`, and gang bank withdrawals

You spend them on grades (`/rankup`), cargo upgrades, the Auto-Seller, the Salvaged drill frame, workshop machines
and bay expansions, bait, guns and ammo, Undercroft bribes, and pretty much anything other players sell you.

!!! warning "Prestige wipes Credits"
    Spend them first. Parking them in a gang bank doesn't help either: banks refuse deposits from grade 21 on, and
    anything you put in that run is clawed back.

Credits the **server** pays you (selling, fishing, the workshop, quests, caches, the fence, parkour) count as
income. Credits that come **from other players** don't. Only income counts toward gang points and "earn X Credits"
quest goals, so shuffling money between alts gets you nowhere.

## Tokens

Tokens buy drill enchants. They drop while you do things, and they're uncommon rather than rare: a couple of hours in
a mine buys a couple of upgrades. When one drops the action bar flashes "✦ Token find +N" with a chime.

| Source | Chance | Amount | Per hour at grade 1 |
| --- | --- | --- | --- |
| Mining (blocks you break yourself) | 0.6% per block | 4 to 7 | about 100, one find every 3 minutes or so |
| Fishing | 3% per catch | 4 to 7 | about 25 |
| Workshop (only while you're online) | 6% each minute | 4 to 7 | about 20 |

Every find is multiplied by **1.10^(grade − 1)** and by **1.15^prestige**. For mining, "grade" means the mine you're
standing in, so going deeper pays a lot more:

| Mine grade | Mining Tokens per hour, Prestige 0 |
| --- | --- |
| 1 | about 100 |
| 10 | about 235 |
| 15 | about 375 |
| 20 | about 605 |
| 25 | about 975 |

Over a whole first run that adds up to roughly **40,000 Tokens**, enough to max the Rusted frame and get most of the
way through the Salvaged one. Later runs pay much more: about 62K at Prestige 1, 185K at P5, 480K at P10, 1.1M at P15
and 2.4M at P20.

Other ways to get Tokens:

- **Token Siphon** enchant: +0.015% find chance per level. Level 10 is about +25%, and it caps at +250%.
- **Token Condenser** module: +30%. (The Magnet Coil module does the opposite: −70% mining Tokens.)
- **Salvage Sense** Token caches while mining, scaled the same way.
- Fishing's Token Pouch treasure (20 to 50, scaled).
- Quests, contracts and Contract Track tiers.
- Parkour daily rolls, weekly time-trial prizes and hidden data cores ([maintenance runs](systems/parkour.md)).
- Big salvage caches and finished relic sets (1,500 to 100,000).
- Smuggled Tech Crates in the Undercroft (2,000 to 8,000).
- Achievements (50 to 15,000).
- A **Siphon drone** adds up to +40% to mining, fishing and workshop finds.
- A **Token Rush** broadcast doubles every find server-wide for a while, and some Overseers add a few percent. See
  [Broadcasts](systems/station-events.md).

You spend Tokens on [drill enchants](systems/drill.md), [drones](systems/drones.md), and titles, skins and trails in
the [Cosmetics Boutique](systems/cosmetics.md). Tokens you donate to the Station Fund are gone.

Prestige doesn't pay Tokens. It makes every future find 15% bigger instead, compounding: ×2 at P5, ×4 at P10.

## Prestige Shards

Shards pay for the big permanent stuff. You get them from:

- **Prestiging:** 10 + 2 × your new prestige level. 12 at P1, 20 at P5, 30 at P10, 40 at P15.
- **The story:** 1 and 2 from late chapter steps, and 10 for finishing "The Warden's Ledger".
- **Contract Track milestones:** 2 at 400 points, 3 at 800 and 5 at 1,200, every month.
- **Rare parkour rolls:** 3 on Hull Breach runs, 5 on Core Foundry. Expert runs: 2 (Cryo Vaults), 5 (Hull Breach),
  8 (Core Foundry).
- **Parkour time trials** (1st place 2, 2nd place 1) and data core milestones (1 to 8).
- **Prestige milestones:** every 5 prestiges, 3 × the prestige level. 15 at P5, 150 at P50.
- **Achievements:** the prestige, mining and playtime ones pay 2 to 10.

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

Fishing's own currency. You get Scales by **gutting** fish instead of selling them (1 for a common, up to 100 for a
legendary), from sea creature kills, Scale Cache treasure, fishing collection tiers, and the weekly biggest-catch
board (600, 300 and 150 for the top three).

They buy rod tiers (the Void Angler costs 140,000) and rod enchants. See [Fishing](systems/fishing.md).
