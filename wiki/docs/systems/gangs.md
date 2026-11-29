# Gangs (crews)

Gangs are crews of players with a shared bank, upgrades, weekly contracts, crew chat and turf in the Undercroft. They
unlock at **Prestige 1**.

## Commands

| Command | What it does |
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

The crew terminal shows your gang's level, weekly rank, upkeep and turf, the bank, weekly contracts with progress
bars, the roster and the bank log, plus buttons for **Upgrades**, the **Hideout**, **Boosters** and **Gang Wars**. The Crew Deck has a **Gang** terminal.

## Founding and joining

- You need **Prestige 1** to found or join a gang.
- Founding costs **25,000 Credits**. Names are 3 to 16 characters, tags 2 to 5.
- Invites last 5 minutes.
- A gang starts with **6 member slots**.

## Ranks

| Rank | Can |
| --- | --- |
| Leader | Everything: make officers, transfer leadership, recolor, disband |
| Officer | Invite, kick lower ranks, withdraw from the bank, buy upgrades, start boosters, declare/accept wars, set the message of the day, promote recruits |
| Member | Deposit, chat, contribute, use the Stash Locker |
| Recruit | Deposit, chat, contribute |

Gangmates **can't hurt each other**, with fists or guns.

## Gang points and levels

Points come from everything the crew does:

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

**Lifetime points** raise the gang level (levels 2 to 10 need 2.5K, 10K, 30K, 75K, 160K, 300K, 520K, 850K and 1.3M),
which unlocks upgrade levels. **Weekly points** rank gangs on the leaderboard. At the weekly reset (Monday 00:00) the
top 3 gangs get **2M, 1M and 500K** bank Credits, and every gang gets new contracts.

## The bank and the prestige lock

The gang bank holds Credits for upgrades and upkeep (5M to start). Because prestige wipes Credits, the bank can't be
a place to hide them:

1. Credits you deposit are **parked** under your name for the rest of your run.
2. From **grade 21** you can't deposit, and nobody else can withdraw what you parked. You can always take your own
   parked Credits back.
3. When you **prestige**, whatever you still have parked is wiped from the bank.
4. Spending (upgrades, upkeep) uses unparked money first, then everyone's parked Credits in proportion, so your prestige
   never wipes another member's money. Contract, weekly and lab payouts are never parked.
5. If you leave the gang, your parked Credits stay locked for 14 days, then become gang money.

Minimum deposit is 100 Credits. Bank moves are player money, not server income.

## Upgrades

Bought with bank Credits by officers. Cost of level L = base × growth^(L−1).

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

**Upkeep:** every 24 hours the bank pays **2,500 per member + 5,000 per upgrade level**. If it can't pay, gang perks
(sell bonus, Token finds, plating, broker and boosters) switch off until it can.

## The crew hideout

Buy **Crew Hideout** (gang level 2) and your crew gets its own private den in the station's dead decks. Only members
can be inside; anyone else is sent back to the station. Get there with `/gang hideout`, the Hideout button on the
terminal, or the **Crew Hideout** warp. Each level makes the room bigger (15, 21 and 27 blocks across).

Right-click the stations along the back wall:

| Station | Block | Needs | What it does |
| --- | --- | --- | --- |
| Crew Terminal | Lectern | the hideout | Opens `/gang` |
| Stash Locker | Barrel | Stash Locker | Shared storage, 9 to 54 slots. Members and up |
| Booster Rig | Brewing stand | Booster Rig | Start crew boosters |
| War Table | Cartography table | War Room | Declare, accept and follow wars |
| Shuttle Pad | Lodestone (by the door) | the hideout | Back to the hub |

The east wall is the **trophy wall**: one banner for each war the crew has won. Items in the stash belong to the crew;
if the gang is disbanded they are lost.

## Crew boosters

Started at the Booster Rig (or `/gang boost <id>`) by officers, paid from the bank, and active for every member for
an hour. One of each at a time; the cooldown counts from the start.

| Booster | Effect | Cost | Cooldown | Rig level |
| --- | --- | --- | --- | --- |
| Overclock Shift | +10% ore sell price | 1.5M | 8h | 1 |
| Scrap Sweep | +25% Token finds | 2M | 8h | 2 |
| Crew Rally | +50% gang points from activity | 2.5M | 12h | 3 |

## Gang wars

Wars are fought in the [Undercroft](undercroft.md), the only place players can hurt each other, during fixed **war
windows**: **Wednesday and Saturday 20:00** (server time), **45 minutes** each.

1. An officer of a crew with a **War Room** declares war on another crew with a **stake** from the bank
   (250K to 2M, 6M or 15M by War Room level). The war is booked into the first window at least an hour away.
2. The defenders can **accept** before the window opens by matching the stake. They don't have to: the war happens
   either way.
3. While the window is open, both crews score:
    - **10 × ring** for each enemy crew member killed in the Undercroft,
    - **40** for seizing a lab,
    - **2 per minute** for each lab held.
4. Highest score wins. The scoreboard shows on your sidebar during the war.

| Result | Accepted war | Unanswered war |
| --- | --- | --- |
| Attackers win | Attackers take both stakes, minus 10% | Attackers get their stake back |
| Defenders win | Defenders take both stakes, minus 10% | Defenders take the attackers' stake, minus 10% |
| Draw | Both stakes refunded | Stake refunded |

Surrendering (before or during) counts as a loss. Winning adds a trophy to your hideout and 4,000 gang points (if the
war actually ran and you scored). A War Room runs 1, 2 or 3 wars per window by level, and a crew can be targeted by at
most 2 wars per window.

## Weekly gang contracts

Three contracts a week (more with Dispatch Board). Targets grow with the number of members.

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

Finished quests, contracts and maintenance runs can also count.

## Undercroft turf

Each ring of the [Undercroft](undercroft.md) has a drug lab your gang can seize: the **Bilge Still** (ring 1),
**Rustworks** (ring 2) and the **Sump Kitchen** (ring 3).

- **Capture:** hold the area within 6 blocks of the lab with no other gang there for **60 seconds**. Another gang
  nearby makes it contested and the progress holds; leaving lets it decay. The current holder is warned.
- **Hourly income** to your bank: **40K, 90K or 180K** by ring.
- **A cut of every batch** someone else cooks there: 25% of the doses, paid as 12,000 bank Credits per dose. Your own
  members keep their full batch.

## How it ties into progression

The Fence Network is one of the few sell bonuses you can stack early in a run, lab income and weekly rewards are
big bank payouts, and gang contracts reward a crew for doing what it already does.
