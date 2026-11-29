---
title: Gangs
art: items/raredrop/warden_badge.png
kicker: Money and crews
lede: A gang is a crew with a shared bank, upgrades, a private hideout, weekly contracts, Undercroft labs and wars. Gangs unlock at Prestige 1.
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

Open the gang menu with `/gang` or the Gang terminal on the Crew Deck. It shows your level, weekly rank, upkeep, labs,
bank and bank log, contracts and roster. Its buttons open upgrades, the hideout, boosters and wars.

## Founding and joining

You need **Prestige 1** to found or join a gang. Founding costs **25,000 Credits**. A name is 3 to 16 characters,
and a tag is 2 to 5. A new gang has **6 member slots**. An invite expires after 5 minutes.

## Ranks

| Rank | Can |
| --- | --- |
| Leader | Everything: make officers, transfer leadership, recolor, disband |
| Officer | Invite, kick lower ranks, withdraw from the bank, buy upgrades, start boosters, declare/accept wars, set the message of the day, promote recruits |
| Member | Deposit, chat, contribute, use the Stash Locker |
| Recruit | Deposit, chat, contribute |

Members of the same gang can't hurt each other with any weapon.

## Gang points and levels

Members earn gang points from most activities:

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

**Lifetime points** set your gang level, and the level unlocks upgrade levels. Levels 2 to 10 need 2.5K, 10K, 30K,
75K, 160K, 300K, 520K, 850K and 1.3M points.

**Weekly points** set the leaderboard. At the reset on Monday at 00:00, the top three gangs get **2M, 1M and 500K**
in their banks. Every gang gets new contracts.

## The bank and the prestige lock

The bank pays for upgrades and upkeep. It holds up to 5M at the start. Prestige wipes Credits, so the bank has rules
that stop you from keeping your Credits in it through a prestige:

- Credits you deposit are **parked** under your name for the rest of your run.
- From **grade 21**, you can't deposit, and other members can't withdraw your parked Credits. You can always withdraw
  your own.
- When you **prestige**, the bank removes the Credits you still have parked.
- Spending uses unparked Credits first. After that, it takes the same share from each member's parked Credits. Your
  prestige never removes another member's Credits. Payouts from contracts, the weekly board and labs are never
  parked.
- If you leave the gang, your parked Credits stay locked for 14 days. After that they belong to the gang.

The smallest deposit is 100. Deposits and withdrawals count as player money, not income.

## Upgrades

Officers buy upgrades with bank Credits. Level L costs base × growth^(L−1).

| Upgrade | Effect per level | Levels | Level 1 cost | Growth | Gang level needed |
| --- | --- | --- | --- | --- | --- |
| Bunks | +2 member slots | 5 | 400K | ×2.2 | 1, 2, 3, 5, 7 |
| Strongbox | +100% bank capacity | 5 | 250K | ×2.5 | 1, 2, 4, 6, 8 |
| Fence Network | +2% ore sell price for every member | 5 | 750K | ×2.4 | 2, 3, 5, 7, 9 |
| Dispatch Board | +1 weekly contract | 2 | 600K | ×3.0 | 3, 6 |
| Crew Hideout | Builds the hideout. Each level makes it bigger | 3 | 500K | ×4.0 | 2, 4, 7 |
| Stash Locker | +1 row (9 slots) of shared storage in the hideout | 6 | 300K | ×1.9 | 2, 3, 4, 5, 7, 9 |
| Scrap Sniffers | +4% Token finds (mining, fishing, workshop) for every member | 5 | 900K | ×2.3 | 3, 4, 6, 8, 10 |
| Hull Plating | −4% damage taken from players in the Undercroft | 3 | 1.2M | ×2.6 | 3, 5, 8 |
| Contract Broker | +15% points and Credits from weekly contracts | 3 | 800K | ×2.5 | 3, 5, 7 |
| Booster Rig | Unlocks one crew booster per level | 3 | 700K | ×2.5 | 2, 4, 6 |
| War Room | Declare wars. Each level raises the stake and wars per window | 3 | 1M | ×3.0 | 3, 5, 8 |

The Stash Locker, Booster Rig and War Room need the Crew Hideout.

The bank pays **upkeep** every 24 hours. Upkeep is **2,500 per member plus 5,000 per upgrade level**. A gang with 10
members and 15 upgrade levels pays 100,000 a day. If the bank can't pay, these perks turn off until it can: the sell
bonus, Token finds, plating, the broker and boosters.

## The crew hideout

The **Crew Hideout** upgrade unlocks at gang level 2. It gives your crew a private room in the station's abandoned
decks. Only members can enter it. Go there with `/gang hideout`, the button in the gang menu or the Crew Hideout warp.
The room is 15 blocks wide. Upgrades make it 21 and then 27 blocks wide.

These stations stand along the back wall:

| Station | Block | Needs | Does |
| --- | --- | --- | --- |
| Crew Terminal | Lectern | the hideout | Opens `/gang` |
| Stash Locker | Barrel | Stash Locker | Shared storage, 9 to 54 slots. Members and up |
| Booster Rig | Brewing stand | Booster Rig | Start crew boosters |
| War Table | Cartography table | War Room | Declare, accept and follow wars |
| Shuttle Pad | Lodestone (by the door) | the hideout | Back to the hub |

The east wall is the **trophy wall**. It has a banner for every war your gang has won. Items in the stash belong to
the gang. If the gang disbands, the stash is deleted.

## Crew boosters

Officers start boosters at the Booster Rig or with `/gang boost <id>`. The bank pays for them. A booster lasts one
hour and applies to every member. Its cooldown starts when the booster starts.

| Booster | Effect | Cost | Cooldown | Rig level |
| --- | --- | --- | --- | --- |
| Overclock Shift | +10% ore sell price | 1.5M | 8h | 1 |
| Scrap Sweep | +25% Token finds | 2M | 8h | 2 |
| Crew Rally | +50% gang points from activity | 2.5M | 12h | 3 |

## Gang wars

Wars take place in the [Undercroft](undercroft.md) during war windows. A window starts **Wednesday and Saturday at
20:00** server time and lasts **45 minutes**.

An officer with a **War Room** declares war on another gang and puts up a **stake** from the bank. The stake is at
least 250K. The most is 2M, 6M or 15M, by War Room level. The war takes place in the first window that starts at
least an hour later. The defenders can **accept** by matching the stake. The war takes place even if they don't
accept.

During the window, gangs score points:

- **10 × the ring number** for each enemy member killed
- **40** for seizing a lab
- **2 a minute** for each lab held

Your sidebar shows the score. The gang with the higher score wins.

| Result | Accepted war | Unanswered war |
| --- | --- | --- |
| Attackers win | Attackers take both stakes, minus 10% | Attackers get their stake back |
| Defenders win | Defenders take both stakes, minus 10% | Defenders take the attackers' stake, minus 10% |
| Draw | Both stakes refunded | Stake refunded |

A surrender counts as a loss. A win adds a trophy to your wall and pays 4,000 gang points, if the war ran and your
gang scored. A War Room can run 1, 2 or 3 wars per window, by level. A gang can be the target of at most 2 wars in one
window.

## Weekly gang contracts

Your gang gets three contracts a week. The Dispatch Board upgrade adds more. Targets grow with the number of members.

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

Finished quests, contracts and maintenance runs can also count toward gang contracts.

## Undercroft turf

Each ring of the [Undercroft](undercroft.md) has a drug lab that your gang can seize. Ring 1 has the **Bilge Still**,
ring 2 has **Rustworks** and ring 3 has the **Sump Kitchen**.

To seize a lab, keep members of your gang within 6 blocks of it for **60 seconds**, with no other gang nearby. If
another gang arrives, progress pauses. If you leave, progress goes back down. The gang that holds the lab gets a
warning.

A lab pays your bank **40K, 90K or 180K an hour**, by ring. It also takes **25% of the doses** from every batch that a
player outside your gang cooks there. The bank gets 12,000 Credits for each of those doses. Your own members keep
their whole batch.

## What a gang pays

The Fence Network adds to your sell price early in a run, when few other bonuses are available. Lab income and the
weekly top-3 prizes add large amounts to the bank. Most contract goals are activities you do while you progress.
