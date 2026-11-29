---
title: Gangs
art: items/raredrop/warden_badge.png
kicker: Money and crews
lede: Crews with a shared bank, upgrades, a private hideout, weekly contracts, Undercroft turf and wars. Unlocks at Prestige 1.
---

## Commands

| Command | Does |
| --- | --- |
| `/gang` (`/crew`, `/gangs`) | Open the crew terminal |
| `/gc <message>` (`/crewchat`) | Send a message to your crew |
| `/gang chat` | Toggle sending all your chat to the crew |
| `/gang color <name>` | Leader: recolor the gang tag (rust, oil, hazard, toxic, coolant, plasma, blood, chrome) |
| `/gang hideout` (`/gang home`) | Travel to your crew hideout |
| `/gang stash` | Open the Stash Locker (in the hideout) |
| `/gang boost [id]` | Open the Booster Rig, or start a booster (`overclock`, `sweep`, `rally`) |
| `/gang war declare <crew> [stake]` | Officer: declare war on a crew (needs a War Room) |
| `/gang war accept [crew]` | Officer: accept a war declared on you (matches the stake) |
| `/gang war surrender [crew]` | Officer: give up a war (counts as a loss) |
| `/gang war list` | Your crew's wars |

The crew terminal (`/gang`, or the Gang terminal on the Crew Deck) has everything on one screen: level, weekly rank,
upkeep, turf, the bank and its log, contracts, the roster, and buttons for upgrades, the hideout, boosters and wars.

## Founding and joining

You need **Prestige 1** to found or join. Founding costs **25,000 Credits**; names are 3 to 16 characters and tags 2
to 5. A new gang has **6 member slots**, and invites expire after 5 minutes.

## Ranks

| Rank | Can |
| --- | --- |
| Leader | Everything: make officers, transfer leadership, recolor, disband |
| Officer | Invite, kick lower ranks, withdraw from the bank, buy upgrades, start boosters, declare/accept wars, set the message of the day, promote recruits |
| Member | Deposit, chat, contribute, use the Stash Locker |
| Recruit | Deposit, chat, contribute |

Gangmates can't hurt each other, with fists or guns.

## Gang points and levels

Points come from pretty much everything your members do:

| Source | Points |
| --- | --- |
| Mining | 0.05 per block |
| Server income | 1 per 20,000 Credits a member earns from the server |
| Rank-up | 25 |
| Prestige | 2,500 |
| Weekly contracts | 1,500 to 3,000 each |
| Capturing an Undercroft lab | 500 |
| Undercroft kills that drop a bounty tag | 15 × the ring number |
| Winning a gang war | 4,000 (800 for the loser, if they scored) |

**Lifetime points** set your gang level, which unlocks upgrade levels. Levels 2 to 10 need 2.5K, 10K, 30K, 75K, 160K,
300K, 520K, 850K and 1.3M.

**Weekly points** decide the leaderboard. At the Monday 00:00 reset, the top three gangs get **2M, 1M and 500K** in
the bank, and everyone gets new contracts.

## The bank and the prestige lock

The bank pays for upgrades and upkeep and holds 5M to start. Since prestige wipes Credits, it's set up so nobody can
use it to hide them:

- What you deposit is **parked** under your name for the rest of your run.
- From **grade 21**, you can't deposit and nobody else can withdraw your parked Credits. You can always take your own
  back out.
- When you **prestige**, whatever you still have parked is removed from the bank.
- Spending uses unparked money first, then everyone's parked Credits evenly, so your prestige never costs another
  member anything. Contract, weekly and lab payouts are never parked.
- Leave the gang and your parked Credits stay locked for 14 days, then become gang money.

Minimum deposit is 100. Bank moves count as player money, not income.

## Upgrades

Officers buy these with bank Credits. Level L costs base × growth^(L−1).

| Upgrade | Effect per level | Levels | Level 1 cost | Growth | Gang level needed |
| --- | --- | --- | --- | --- | --- |
| Bunks | +2 member slots | 5 | 400K | ×2.2 | 1, 2, 3, 5, 7 |
| Strongbox | +100% bank capacity | 5 | 250K | ×2.5 | 1, 2, 4, 6, 8 |
| Fence Network | +2% ore sell price for every member | 5 | 750K | ×2.4 | 2, 3, 5, 7, 9 |
| Dispatch Board | +1 weekly contract | 2 | 600K | ×3.0 | 3, 6 |
| Crew Hideout | Builds the hideout; each level makes it bigger | 3 | 500K | ×4.0 | 2, 4, 7 |
| Stash Locker | +1 row (9 slots) of shared storage in the hideout | 6 | 300K | ×1.9 | 2, 3, 4, 5, 7, 9 |
| Scrap Sniffers | +4% Token finds (mining, fishing, workshop) for every member | 5 | 900K | ×2.3 | 3, 4, 6, 8, 10 |
| Hull Plating | −4% damage taken from players in the Undercroft | 3 | 1.2M | ×2.6 | 3, 5, 8 |
| Contract Broker | +15% points and Credits from weekly contracts | 3 | 800K | ×2.5 | 3, 5, 7 |
| Booster Rig | Unlocks one crew booster per level | 3 | 700K | ×2.5 | 2, 4, 6 |
| War Room | Declare wars; more stake and wars per window | 3 | 1M | ×3.0 | 3, 5, 8 |

Stash Locker, Booster Rig and War Room need the Crew Hideout first.

**Upkeep** comes out every 24 hours: **2,500 per member plus 5,000 per upgrade level**. If the bank can't cover it,
the perks (sell bonus, Token finds, plating, broker, boosters) switch off until it can. A 10-member gang with 15
upgrade levels pays 100,000 a day.

## The crew hideout

The **Crew Hideout** upgrade (gang level 2) gives your crew a private room in the station's dead decks. Only members
can be in it. Get there with `/gang hideout`, the terminal button, or the Crew Hideout warp. It's 15 blocks across, then
21, then 27 as you upgrade.

The stations along the back wall:

| Station | Block | Needs | Does |
| --- | --- | --- | --- |
| Crew Terminal | Lectern | the hideout | Opens `/gang` |
| Stash Locker | Barrel | Stash Locker | Shared storage, 9 to 54 slots. Members and up |
| Booster Rig | Brewing stand | Booster Rig | Start crew boosters |
| War Table | Cartography table | War Room | Declare, accept and follow wars |
| Shuttle Pad | Lodestone (by the door) | the hideout | Back to the hub |

The east wall is the **trophy wall**, with a banner for every war you've won. Stash items belong to the crew, and if
the gang disbands they're gone.

## Crew boosters

Officers start these at the Booster Rig or with `/gang boost <id>`. They're paid from the bank and last an hour for
every member. The cooldown starts when the booster does.

| Booster | Effect | Cost | Cooldown | Rig level |
| --- | --- | --- | --- | --- |
| Overclock Shift | +10% ore sell price | 1.5M | 8h | 1 |
| Scrap Sweep | +25% Token finds | 2M | 8h | 2 |
| Crew Rally | +50% gang points from activity | 2.5M | 12h | 3 |

## Gang wars

Wars happen in the [Undercroft](undercroft.md) during fixed windows: **Wednesday and Saturday at 20:00** server time,
**45 minutes** each.

An officer with a **War Room** declares on another crew and puts up a **stake** from the bank: 250K up to 2M, 6M or
15M depending on War Room level. The war goes into the first window at least an hour away. The defenders can
**accept** by matching the stake, but the war happens whether they do or not.

During the window, crews score **10 × the ring number** per enemy member killed, **40** for seizing a lab and **2 a
minute** for each lab held. Your sidebar shows the score. Highest score wins.

| Result | Accepted war | Unanswered war |
| --- | --- | --- |
| Attackers win | Attackers take both stakes, minus 10% | Attackers get their stake back |
| Defenders win | Defenders take both stakes, minus 10% | Defenders take the attackers' stake, minus 10% |
| Draw | Both stakes refunded | Stake refunded |

Surrendering counts as a loss. A win puts a trophy on your wall and pays 4,000 gang points, as long as the war
actually ran and you scored. A War Room handles 1, 2 or 3 wars per window by level, and no crew can be the target of
more than 2 in one window.

## Weekly gang contracts

Three a week, more with Dispatch Board. Targets scale with member count.

| Contract | Goal | Target | Points | Bank Credits |
| --- | --- | --- | --- | --- |
| Strip the Seams | Blocks mined | 50K + 25K per member | 2,000 | 300K |
| Full Holds | Ore sold | 150K + 60K per member | 1,500 | 250K |
| Payday | Credits earned from the server | 5M + 2.5M per member | 2,000 | 400K |
| Clearance Drive | Rank-ups | 6 + 3 per member | 1,500 | 200K |
| Sludge Harvest | Fish caught | 300 + 120 per member | 1,500 | 250K |
| Factory Floor | Workshop goods processed | 2,000 + 800 per member | 2,000 | 350K |
| Blood in the Hull | Undercroft kills | 15 + 5 per member | 3,000 | 500K |
| Through the Checkpoint | Contraband smuggled out | 40 + 15 per member | 3,000 | 500K |
| Bad Blood | Undercroft kills of other crews' members | 10 + 3 per member | 3,000 | 450K |

Finished quests, contracts and maintenance runs can count toward these too.

## Undercroft turf

Each ring of the [Undercroft](undercroft.md) has a drug lab your gang can seize: the **Bilge Still** (ring 1),
**Rustworks** (ring 2) and the **Sump Kitchen** (ring 3).

To take one, keep your crew within 6 blocks of the lab with no other gang around for **60 seconds**. If another gang
shows up the progress pauses, and if you leave it drains. The current owner gets a warning.

A lab pays **40K, 90K or 180K an hour** to your bank depending on the ring, plus **a cut of every batch** someone
outside your crew cooks there: 25% of the doses, paid as 12,000 bank Credits each. Your own members keep their full
batch.

## Why bother

The Fence Network is one of the few sell bonuses you can stack early in a run. Lab income and the weekly top-3 prizes
are big bank payouts. And the contracts mostly pay you for things you were doing anyway.
