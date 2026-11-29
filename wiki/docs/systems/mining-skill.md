# Mining level, ore collections and mine events

Mining is more than breaking blocks for Credits. Every block you mine also builds your **Mining level**, fills an
**ore collection**, and keeps you in the room when a **mine event** kicks off.

Open it all with `/mining` (`/mininglevel`, `/ores`). While you're in a mine room, your sidebar shows your level
and any event that is running.

## Mining level (1 to 50)

You earn Mining XP for every block you break in a mine:

| Source | XP |
| --- | --- |
| Block broken by hand | 1 |
| Block broken by an enchant or module (Shaped Charge, Jackhammer...) | 0.2 |
| Deeper mines | ×1.04 per mine grade above 1 (grade 25 pays about 2.5× grade 1) |
| Ore Surge running in that mine | ×2 |
| Taking part in any mine event | +100 when it ends |
| Event rewards (valves, crates, drones) and collection tiers | see below |

XP to go from level L to L+1 is `200 × 1.13^(L-1)`. Rough pace for steady mining:

| Level | Total XP | About |
| --- | --- | --- |
| 10 | 3,083 | 45 minutes |
| 20 | 14,150 | 3 hours |
| 30 | 51,717 | 10 hours |
| 40 | 179,238 | 35 hours |
| 50 | 612,123 | 100+ hours |

**Your Mining level is never reset.** Prestige wipes Credits and grades, not skill.

Mining is one of the ten skills in `/skills`, and counts toward your Station Rank. Half of your Mining sell bonus also applies to workshop goods. See [Skills and Station Rank](skills.md).

Every level makes mined ore sell for **+0.4% more** (+19.6% at level 50). This stacks with your grade, prestige and
everything else.

### Perks

| Level | Perk | What it does |
| --- | --- | --- |
| 5 | Prospector | Hand-mined blocks have a 2% chance to give double ore, +0.1% per level after 5 (6.5% at 50) |
| 10 | Respirator | Gas leaks don't heat your drill, and sealing a valve pays 50% more |
| 15 | Token Nose | 0.2% per hand-mined block to sniff out 2-4 extra Tokens (scaled like other Token finds) |
| 20 | Seismic Sense | Cave-ins can't daze you, and buried crates pay 50% more |
| 25 | Drone Hunter | Your hits on patrol drones count double, and scrapped drones pay 50% more |
| 30 | Surge Rider | Ore Surges give you +100% ore instead of +50% |
| 35 | Vein Instinct | Prospector gives triple ore instead of double |
| 40 | Geologist | Ore collections fill 25% faster |
| 50 | Foreman | Mined ore sells for another +5%, and the whole station hears about it |

## Ore collections

Every block type found in any mine has its own collection. Blocks count as you break them (before Yield or other
multipliers), whether by hand or by enchant. Open them with `/mining collections`.

| Tier | Blocks mined | Mining XP | Tokens* |
| --- | --- | --- | --- |
| 1 | 250 | 150 | 5 |
| 2 | 2,500 | 750 | 15 |
| 3 | 10,000 | 3,000 | 40 |
| 4 | 50,000 | 12,000 | 100 |
| 5 | 200,000 | 40,000 | 250 |
| 6 | 1,000,000 | 120,000 | 600 |

\* Tokens are multiplied by the usual Token scale for your grade and prestige.

Each tier also makes **that ore** sell for **+2% more**, for good (+12% at tier 6). Collections are never reset.

## Mine events

Mines with players in them roll for an event every minute (15% chance). After an event ends, that mine stays quiet
for 5 minutes. In a busy mine that's roughly one event every 7 minutes. Mines are still PvP-off and **nothing in an
event can hurt you**: hazards cost drill heat and time.

When an event starts, everyone in the mine room gets a title and a chat line, and the sidebar shows a countdown.

### Ore Surge

Seams of the mine's **richest ore** light up across the pit: about 1.2% of the pit (up to 600 blocks) turns into that
ore. For **90 seconds**, everything mined in that mine gives **+50% ore** and **double Mining XP**. The surged blocks
stay until the next reset.

### Gas Leak

Three **ruptured valves** (green-glowing rods with a label) appear on the walkway. While the gas is out, every
hand-mined block adds 0.4% heat to your drill on top of normal heat.

- **Right-click a valve** to turn it. Four turns seal it, and anyone can help.
- Everyone who helped seal a valve gets **3-6 Tokens** (scaled) and **150 Mining XP**.
- Seal all three within **2 minutes** for **clean air**: +25% ore in that mine for 60 seconds.
- If nobody seals them in time, the gas vents out on its own and nobody gets paid.

### Cave-In

The ceiling groans and dust falls over the most dug-out part of the pit. **5 seconds later** rubble fills a column
(radius 5) of the pit with fresh blocks from the mine's mix.

- Anyone standing under it is lifted to the top and **dazed** (slowed) for 3 seconds. No damage.
- A **buried supply crate** sits on the rubble for 90 seconds. **Everyone can right-click it once** for 4-8 Tokens
  (scaled), 200 Mining XP and two scrap part rolls.

### Patrol Drone

A red station security drone flies over the pit for up to **2.5 minutes**. Every 6 seconds it **jams** a random
player's drill: +15% heat.

- **Hit it** (left- or right-click) to damage it. It has 30 hull points, +15 per extra player in the mine.
- When it's scrapped, everyone with **3+ hits** gets 6-12 Tokens (scaled), 400 Mining XP and three scrap part rolls
  at triple chance. The player with the most hits gets double Tokens.
- If nobody scraps it in time, it flies off.

## Commands

| Command | What it does |
| --- | --- |
| `/mining` | Your level, XP, perks and stats |
| `/mining collections` | Your ore collections |
| `/mining events` | What each event does and which mines have one running |
