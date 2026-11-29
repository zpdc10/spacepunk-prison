# Skills and Station Rank

Everything you do on the station trains a **skill**. There are ten of them, one for every activity, and they all work
the same way: levels 1 to 50, a small bonus every level, and a **perk every 5 levels**. Skills are **never reset**:
prestige wipes Credits and grades, not what you've learned.

Open them all with `/skills` (`/skill`, `/sk`). Click a skill to see your level, XP, what your levels add up to right
now, and every perk.

## Commands

| Command | What it does |
| --- | --- |
| `/skills` | Every skill and your Station Rank |
| `/skills <skill>` | One skill's page (e.g. `/skills chemistry`) |
| `/skills rank` | Station Rank rewards |

## The ten skills

| Skill | You earn XP by | Every level gives |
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

Mining, Fishing and Combat keep the levels and XP they always had (see their pages); they now also have their place
in `/skills`, count toward Station Rank, and Fishing and Combat gained perks. Mining keeps its own nine perks in
`/mining`. Because every workshop good is made from mined ore, **half of your Mining sell bonus also applies to
workshop goods**.

### How fast skills level

XP to go from level L to L+1 is `base × 1.13^(L-1)`. The base differs per skill to match how fast that activity pays.

| Skill | Base | Level 10 | Level 20 | Level 30 | Level 50 (total XP) |
| --- | --- | --- | --- | --- | --- |
| Engineering | 100 | 1,540 | 7,070 | 25,860 | 306,000 |
| Agility | 30 | 460 | 2,120 | 7,760 | 92,000 |
| Chemistry | 60 | 920 | 4,240 | 15,520 | 184,000 |
| Smuggling | 50 | 770 | 3,540 | 12,930 | 153,000 |
| Gunnery | 80 | 1,230 | 5,660 | 20,690 | 245,000 |
| Salvage | 50 | 770 | 3,540 | 12,930 | 153,000 |
| Commerce | 40 | 620 | 2,830 | 10,340 | 122,000 |

Every 10th level of any skill is announced to the whole station.

## Where the XP comes from

### Engineering

Every item a machine in your bay finishes pays XP by how far along the chain it is. Refined results pay ×1.5 and
Pristine ×3. Goods made while you were offline (the catch-up when you log in) pay half.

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

**4 XP per dose** you collect from **your own** still, +50% for every ring deeper than the outer bilge. Doses you
steal from someone else's still don't count.

### Smuggling

**5 XP per contraband item** that makes it out through the checkpoint, +50% when you walked through the scanner
instead of bribing. Items the guards take still give 1 XP each.

### Gunnery

**2 XP per hit** on a monster or sea creature, **3** on a player in the rings, **+2 for a headshot**. A shotgun's
pellets on one target count once.

### Salvage

| Rarity | Rare drop | Scrap part |
| --- | --- | --- |
| Common | 20 | 8 |
| Uncommon | 50 | 20 |
| Rare | 150 | 60 |
| Epic | 500 | 200 |
| Legendary | 2,000 | 800 |
| Mythic | 8,000 | 3,000 |

Plus **15 XP per salvage cache** you crack.

### Commerce

Commerce XP comes from the **fees and tax you pay**, so passing items back and forth between friends can't farm it for
free. Paying a fee or tax equal to your next rank-up cost would give 500 XP (it scales down for smaller fees, up to
300 XP per payment), plus 4 XP for each Black Market listing and each exchange sale. The exchange tax discount and XP
apply to sales that happen while you're online.

## Perks

Perks unlock at their level and stay unlocked. Perks with the same effect stack.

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
| 5 | Field Medic | Knockouts slow you 30% shorter; melee hits have a 25% chance to count twice toward revealing a weapon's hidden quirk |
| 10 | Scavenger | +5% monster loot |
| 15 | Bounty Hunter | +15% Bounty XP |
| 20 | Heavy Hitter | +4% damage to monsters and sea creatures |
| 25 | Giant Killer | +6% damage to bosses |
| 30 | Quick Recovery | Knockouts slow you another 30% shorter; melee abilities recharge 10% faster |
| 35 | Picker | +8% monster loot |
| 40 | Bounty Veteran | +25% Bounty XP; melee abilities recharge another 10% faster |
| 45 | Exterminator | +6% damage to monsters and sea creatures |
| 50 | Hull Legend | +10% boss damage and +5% monster loot |

Combat perks only work against monsters (and sea creatures for the damage ones). Nothing here affects PvP.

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

Hub speed works anywhere in the station hub world.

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

A cook's speed and its protection against thieves are fixed when you start it.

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

Gunnery perks are handling only. No skill ever adds gun damage, so a high Gunnery level doesn't make you hit harder in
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

Your **Station Rank** is the average level of all ten skills (rounded down). It's on the top of `/skills`. Since
every skill counts, the fastest way up is to try everything. Rewards pay once, the moment you reach the rank:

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

\* Tokens are scaled like every other Token find (your grade and prestige).

Titles and the drill skin go to your wardrobe (`/cosmetics`).

## How it ties into progression

- Skills never reset, so they're the long game next to prestige: every run you play feeds them.
- Skill perks stack with the Shard perk tree (`/perks`), Rig modules, the Overseer and Station Broadcasts.
- Skill levels and Station Rank can show up in quests, contracts and achievements.
