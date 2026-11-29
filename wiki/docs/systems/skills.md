---
title: Skills and Station Rank
art: items/ui/upgrade.png
kicker: Mining
lede: Each activity has a skill that levels from 1 to 50. Every 5 levels gives a perk, and prestige doesn't reset skills.
---

Every activity trains one of the ten skills. Each skill gives a small bonus per level and a perk every 5 levels. Your
**Station Rank** is the average of all ten. `/skills` shows every skill. Click a skill to see its XP, its current
bonuses and its perks.

## Commands

| Command | Does |
| --- | --- |
| `/skills` | Every skill and your Station Rank |
| `/skills <skill>` | One skill's page, for example `/skills chemistry` |
| `/skills rank` | Station Rank rewards |

## The ten skills

| Skill | XP from | Each level gives |
| --- | --- | --- |
| **Mining** | Mining in the mine rooms and mine events ([details](mining-skill.md)) | +0.4% ore value, and +0.2% workshop goods value |
| **Fishing** | Catching fish and fighting sea creatures ([details](fishing.md)) | +1% fish value, unlocks rod tiers |
| **Combat** | Killing monsters, bosses and bounties in the Derelict Hulls ([details](combat.md)) | +2% damage to monsters, -0.5% damage from them |
| **Engineering** | Your hull bay finishing goods, the Assembly Bench and the Refurbisher | +0.4% workshop goods value |
| **Agility** | Maintenance runs (parkour) and data cores | +1% daily parkour rewards |
| **Chemistry** | Cooking stims in the Undercroft labs | Stills cook 0.5% faster |
| **Smuggling** | Getting contraband out through the checkpoint | The fence pays 0.5% more |
| **Gunnery** | Hitting things with guns (monsters, sea creatures, players in the rings) | Reloads 0.4% faster |
| **Salvage** | Rare drops, scrap parts and salvage caches from any activity | +0.5% scrap part odds |
| **Commerce** | Paying fees and tax on the Black Market and the Commodity Exchange | Listing fees and exchange tax 0.3% lower |

Mining, Fishing and Combat level as their own pages describe. Mining's nine perks are in `/mining`. Workshop goods are
made from ore, so **half your Mining sell bonus also applies to them**.

### How fast skills level

Level L to L+1 costs `base × 1.13^(L−1)` XP. Each skill has its own base, so skills for slow activities level at about
the same pace as the others.

| Skill | Base | Level 10 | Level 20 | Level 30 | Level 50 (total XP) |
| --- | --- | --- | --- | --- | --- |
| Engineering | 100 | 1,540 | 7,070 | 25,860 | 306,000 |
| Agility | 30 | 460 | 2,120 | 7,760 | 92,000 |
| Chemistry | 60 | 920 | 4,240 | 15,520 | 184,000 |
| Smuggling | 50 | 770 | 3,540 | 12,930 | 153,000 |
| Gunnery | 80 | 1,230 | 5,660 | 20,690 | 245,000 |
| Salvage | 50 | 770 | 3,540 | 12,930 | 153,000 |
| Commerce | 40 | 620 | 2,830 | 10,340 | 122,000 |

Chat announces every 10th level in any skill to the server.

## Where the XP comes from

### Engineering

Each item your bay finishes pays XP by its step in the production chain. Refined items pay 1.5 times as much, and
Pristine items pay 3 times as much. Goods made while you're offline pay half.

| Step | XP per item |
| --- | --- |
| Crushed (grit) | 0.1 |
| Washed (concentrate) | 0.15 |
| Refined (ingots, lenses, wafers) | 0.3 |
| Alloy | 0.8 |
| Component | 2 |
| Drill module assembled at the Assembly Bench | 60 |
| Scrap part repaired at the Refurbisher | 8 |

### Agility

| Run | XP |
| --- | --- |
| A finish that gets the daily reward roll | 150 |
| Any other finish (practice) | 15 |
| Deeper decks | +25% per deck above deck 1 |
| Expert runs | ×2 |
| Personal best / new course record | +25 / +100 |
| Data core recovered | 250 |

### Chemistry

You get **4 XP per dose** you collect from **your own** cook. Each ring past the Outer Bilge adds 50%. Stolen doses
don't pay XP.

### Smuggling

You get **5 XP per contraband item** you carry out through the checkpoint. If you went through the scanner instead
of bribing the guard, you get 50% more. Items the guards take still give 1 XP each.

### Gunnery

You get **2 XP per hit** on a monster or sea creature and **3 XP** per hit on a player in the rings. A headshot adds
**2 XP**. All the pellets from one shotgun blast on a target count as one hit.

### Salvage

| Rarity | Rare drop | Scrap part |
| --- | --- | --- |
| Common | 20 | 8 |
| Uncommon | 50 | 20 |
| Rare | 150 | 60 |
| Epic | 500 | 200 |
| Legendary | 2,000 | 800 |
| Mythic | 8,000 | 3,000 |

Each salvage cache you open also pays **15 XP**.

### Commerce

Commerce XP comes from the **fees and tax you pay**. Selling items back and forth with a friend costs fees each time,
so it doesn't give free XP. A fee equal to your next rank-up cost pays 500 XP. Smaller fees pay less in proportion,
up to 300 XP per payment. Each Black Market listing and each exchange sale also pays 4 XP. The tax discount and the
XP only apply to sales that happen while you're online.

## Perks

A perk unlocks at its level, and you keep it. Perks with the same effect stack.

### Fishing

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Quick Bite | +8% bite speed |
| 10 | Strong Line | +10% line strength in the reel-in |
| 15 | Treasure Nose | +25% treasure odds |
| 20 | Steady Reel | +3% catch zone in the reel-in |
| 25 | Twin Catch | +4% double catch chance |
| 30 | Deep Reader | +10% rare fish odds |
| 35 | Gutter | +15% Scales from gutting fish |
| 40 | Monster Bait | +30% sea creature odds |
| 45 | Harpooner | +2 damage to sea creatures |
| 50 | Old Salt | +10% fish value and +5% rare fish odds |

### Combat

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Field Medic | Knockout Slowness lasts 30% less. Melee hits have a 25% chance to count twice toward revealing a weapon's hidden quirk |
| 10 | Scavenger | +5% monster loot |
| 15 | Bounty Hunter | +15% Bounty XP |
| 20 | Heavy Hitter | +4% damage to monsters and sea creatures |
| 25 | Giant Killer | +6% damage to bosses |
| 30 | Quick Recovery | Knockout Slowness lasts another 30% less. Melee abilities recharge 10% faster |
| 35 | Picker | +8% monster loot |
| 40 | Bounty Veteran | +25% Bounty XP. Melee abilities recharge another 10% faster |
| 45 | Exterminator | +6% damage to monsters and sea creatures |
| 50 | Hull Legend | +10% boss damage and +5% monster loot |

Combat perks only apply to monsters. The damage perks also apply to sea creatures. No Combat perk affects PvP.

### Engineering

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Heat Discipline | Machines build 10% less heat |
| 10 | Quality Control | +3% Refined chance (+1% Pristine) |
| 15 | Locker Organizer | +15% Bay Locker space |
| 20 | Night Foreman | +5 points of offline catch-up efficiency |
| 25 | Overclocker | The whole bay runs 5% faster |
| 30 | Cool Running | Machines build another 10% less heat |
| 35 | Master Inspector | +4% Refined chance (+1.3% Pristine) |
| 40 | Long Shift | +1 hour of offline catch-up |
| 45 | Bulk Buyer | Machines cost 8% less |
| 50 | Chief Engineer | 3% chance a craft makes a second batch, +5% goods value |

### Agility

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Light Feet | Walk 5% faster on the station hub |
| 10 | Core Sense | Data core sparks show from 10 blocks further |
| 15 | Second Wind | 3 seconds of Speed II after a fall |
| 20 | Lucky Break | 10% chance the daily reward rolls twice |
| 25 | Fleet Foot | Walk another 5% faster on the hub |
| 30 | Long Reach | Core sense +6 blocks, and grab cores from further |
| 35 | Payday Runner | Daily rewards +15% bigger |
| 40 | Lucky Break II | Another 10% chance to roll twice |
| 45 | Second Wind II | 2 more seconds of Speed after a fall |
| 50 | Freerunner | Another 10% to roll twice, and 10% more hub speed |

The hub speed perk works anywhere in the station hub world.

### Chemistry

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Clean Glassware | +10% doses when you collect your own cook |
| 10 | Steady Hands | Stim highs last 15% longer |
| 15 | Tolerance | Comedowns are 20% shorter |
| 20 | Booby Trap | Thieves need 30% longer to crack your still |
| 25 | Pressure Cooker | Stills cook 10% faster |
| 30 | Pure Batch | Another +10% doses |
| 35 | Long High | Highs last another 15% longer |
| 40 | Iron Stomach | Comedowns another 20% shorter |
| 45 | Tripwire | Thieves need another 30% longer |
| 50 | Master Cook | +15% doses and 10% faster cooks |

The game sets a cook's speed and its protection against thieves when the cook starts.

### Smuggling

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Poker Face | Scanner finds stacks 10% less often |
| 10 | Greased Palms | Bribes cost 15% less |
| 15 | False Bottom | 1 contraband stack is always hidden |
| 20 | Light Fingers | Crack other people's stills 20% faster |
| 25 | Cold Nerve | Scanner finds stacks another 10% less |
| 30 | Fence's Friend | The fence pays 10% more |
| 35 | Double Lining | 1 more stack always hidden |
| 40 | Old Friends | Bribes cost another 15% less |
| 45 | Ghost | Scanner finds stacks another 15% less |
| 50 | Kingpin | 1 more hidden stack, fence +15%, crack stills 20% faster |

### Gunnery

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Steady Aim | 10% less spread |
| 10 | Extended Mags | +10% magazine size |
| 15 | Recoil Control | 15% less recoil |
| 20 | Conservation | 5% chance a shot uses no ammo |
| 25 | Speed Loader | Reloads 8% faster |
| 30 | Marksman's Eye | Another 10% less spread |
| 35 | Drum Mags | Another +15% magazine size |
| 40 | Scrounger | Another 5% chance to save ammo |
| 45 | Rock Steady | Another 15% less recoil |
| 50 | Gunslinger | 10% less spread, +10% ammo saving, +15% magazine |

Gunnery perks only improve handling. No skill adds gun damage, so a high Gunnery level doesn't raise your damage in
PvP.

### Salvage

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Keen Eye | +5% rare drop odds while mining |
| 10 | Cache Cracker | +10% Credits and Tokens in caches |
| 15 | Scrap Magnet | +10% scrap part odds |
| 20 | Relic Hunter | 5% chance a relic comes as two |
| 25 | Sharp Eye | Another +5% rare drop odds |
| 30 | Safecracker | Another +15% in caches |
| 35 | Junk Whisperer | Another +10% scrap part odds |
| 40 | Relic Hunter II | Another 5% chance for a double relic |
| 45 | Eagle Eye | Another +10% rare drop odds |
| 50 | Master Salvager | +25% in caches and +15% scrap part odds |

### Commerce

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Market Stall | +1 Black Market listing slot |
| 10 | Haggler | Listing fees 5% lower |
| 15 | Order Book | +2 open exchange orders |
| 20 | Tax Lawyer | Exchange tax 5% lower |
| 25 | Second Stall | +1 more listing slot |
| 30 | Haggler II | Listing fees another 5% lower |
| 35 | Big Book | +3 more open exchange orders |
| 40 | Tax Shelter | Exchange tax another 10% lower |
| 45 | Third Stall | +2 more listing slots |
| 50 | Tycoon | Fees 10% lower, tax 10% lower, +3 orders |

## Station Rank

Your **Station Rank** is the average of all ten skill levels, rounded down. It shows at the top of `/skills`. Low
levels cost less XP than high levels, so training your lowest skill raises Station Rank fastest. Each reward pays
once:

| Rank | Reward |
| --- | --- |
| 5 | 100 Tokens* |
| 10 | 250 Tokens*, title **[Deckhand]** |
| 15 | 400 Tokens* |
| 20 | 600 Tokens*, title **[Station Regular]** |
| 25 | 900 Tokens* |
| 30 | 1,300 Tokens*, title **[Old Hand]** |
| 35 | 1,800 Tokens* |
| 40 | 2,500 Tokens*, title **[Lifer]** |
| 45 | 3,500 Tokens* |
| 50 | 5,000 Tokens*, title **[Station Legend]**, drill skin **Station Legend** |

\* Scaled by grade and prestige like every Token find. Titles and the skin go to your wardrobe in `/cosmetics`.

## Skills across runs

- Prestige doesn't reset skills, so they keep growing over every run.
- Skill perks stack with the Shard [perk tree](perks.md), rig modules, the Overseer and Station Broadcasts.
- Some quests, contracts and achievements ask for a skill level or a Station Rank.
