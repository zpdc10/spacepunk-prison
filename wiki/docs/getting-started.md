---
title: Your first hour
art: items/drill/rusted.png
kicker: Start here
lede: Join, take the resource pack, and get from grade 1 to grade 2 without reading anything else.
---

## Joining

Add the server and join with a normal Java Edition client. You don't need mods.

The server sends a **resource pack** when you join. Accept it: the station's drills, ores, guns, fish and menus all
come from it, and declining gets you kicked with instructions. If the prompt never shows up, go to your server list,
select the server, click **Edit**, and set **Server Resource Packs** to **Enabled**. `/rp` re-sends the pack if it
breaks mid-session.

You spawn on the station concourse. That's also where you respawn.

## Grade 1 to grade 2

1. **You already have a drill.** Everyone gets one soulbound drill on first join. You can't drop it, stash it or
   lose it, and it survives prestige.
2. **Go to the mine.** Type `/mine`, or walk to the Mine Lifts in the north wing. At grade 1 that's the
   **Slag Heap** on the Scrapyard deck.
3. **Mine.** Ore goes into your [cargo hold](systems/selling.md), not your inventory. The bar on your sidebar shows
   how full it is. The starting hold carries 500 blocks.
4. **Sell.** `/sell` empties the hold for <span class="cur credits">Credits</span>. A full hold at grade 1 is worth
   about 1,000.
5. **Rank up.** Grade 2 costs 4,000 Credits, so that's four full holds. `/rankup` buys it and `/mine` now takes you
   to the Rust Pit.
6. **Upgrade the drill.** You'll find <span class="cur tokens">Tokens</span> while mining (the action bar flashes
   when you do). Shift + right-click the drill to open the drill bay and put them into **Bore Speed** or **Yield**.

The first rank-up takes about half an hour. A checklist at the top of your screen walks you through the same steps.

!!! tip "Buy a cargo upgrade early"
    The first hold upgrade costs 1,500 Credits and takes you from 500 to 750 blocks. Fewer trips to `/sell` means
    more time mining. Open `/cargo` and click the upgrade button.

## The in-game guide

You don't have to tab out to learn anything:

- `/guide` (or `/help`) opens the Station Guide, a book per system with clickable commands.
- `/wiki` puts a link to this site in chat. `/wiki fishing` links the fishing page, and so on for every chapter.
- The first time you reach a new place (the mines, your workshop bay, the fishing waters, the Undercroft
  checkpoint) you get a short briefing with a **[Read the guide]** button.
- Info boards with a ⓘ float in each wing and above every mine's landing pad. Right-click one to open its chapter.

If the popups get in the way: `/guide tips` turns briefings off, `/guide bar` hides the checklist bar, and
`/guide skip` drops the current checklist. `/guide restart <chapter>` runs one again.

## What to do once you have grade 2

None of this is required, but each one pays from day one.

| Try | Why bother | How |
| --- | --- | --- |
| [Maintenance run](systems/parkour.md) | A free reward roll in every mine, once a day | `/parkour` or the door in each mine's north wall |
| [Daily contracts](systems/quests.md) | Credits, Tokens and Contract Track points | `/contracts` |
| [Fishing](systems/fishing.md) | Steady income, and the only source of Scales | Shuttle Bay or `/waters` |
| [Workshop](systems/workshop.md) | Turn ore into goods that sell for more than raw ore | `/ws` |
| [Salvage](systems/rare-drops.md) | Caches and relics drop while you mine | `/salvage` to see your finds |

## How long a run takes

Grade 1 to grade 25 is tuned for about **70 hours** of play. Early grades go fast and each one after takes roughly 12%
longer than the last, so the final rank-up is around 9 hours on its own. Fishing, the workshop and contracts all cut
that down.

Next: [what each currency is for](currencies.md), then [the mines](systems/mines.md).
