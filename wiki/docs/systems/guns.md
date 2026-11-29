---
title: Guns
art: items/gun/bolt_rifle.png
kicker: Fighting
lede: Five server-side guns with recoil, spread, headshots and falloff. They fire in the Undercroft rings and the Derelict Hulls.
---

Anywhere else, they don't fire. Guns drop when you die in the Undercroft, same as the rest of your gear. For close
range, see [melee weapons](melee.md).

## Commands

| Command | Does |
| --- | --- |
| `/gunsmith` (`/guns`) | Buy guns and ammo |
| `/gun` | How guns work |
| `/rig gun <gun>` | Open that gun's Weapon Rig |

## Controls

| Do | How |
| --- | --- |
| Fire | **Right-click** (hold for the SMG's bursts) |
| Reload | <kbd>Q</kbd> or <kbd>F</kbd>, from ammo in your inventory |
| Aim | <kbd>Sneak</kbd> tightens spread. The Bolt Rifle and Plasma Lance zoom too |

Jumping widens spread, and recoil nudges your view up each shot. **Headshots** hit harder, and damage **falls off**
with range. Your action bar shows ammo and a reload bar, and the gun's durability bar is the magazine.

## The guns

Damage is per pellet, in hit points (players have 20). Prices are at grade 1 and go up ×1.21 per grade.

| Gun | Role | Damage | Headshot | Magazine | Range | Ammo | Price |
| --- | --- | --- | --- | --- | --- | --- | --- |
| <img class="px" src="../../img/items/gun/rivet_pistol.png" alt=""> Rivet Pistol | Cheap, reliable sidearm | 4.5 | ×1.6 | 12 | 40 | Rivet Rounds | 15K |
| <img class="px" src="../../img/items/gun/scrap_smg.png" alt=""> Scrap SMG | 3-round bursts, close range | 2.6 | ×1.4 | 30 | 30 | Rivet Rounds | 60K + 4 parts |
| <img class="px" src="../../img/items/gun/breach_shotgun.png" alt=""> Breach Shotgun | 8 pellets, brutal up close | 2.4 ×8 | ×1.3 | 6 | 18 | Breach Shells | 90K + 6 parts |
| <img class="px" src="../../img/items/gun/bolt_rifle.png" alt=""> Bolt Rifle | Scoped, slow, pierces one target | 13 | ×1.75 | 4 | 90 | Bolt Slugs | 150K + 10 parts |
| <img class="px" src="../../img/items/gun/plasma_lance.png" alt=""> Plasma Lance | Accurate, pierces two (Prestige 1) | 8 | ×1.5 | 8 | 55 | Plasma Cells | 400K + 24 parts |

**Gun parts** come from Undercroft supply drops, Smuggled Tech Crates and hull monsters. Tech crates can also contain a
whole Bolt Rifle or Plasma Lance.

## Ammo

| Ammo | Per pack | Price at grade 1 |
| --- | --- | --- |
| Rivet Rounds | 24 | 300 |
| Breach Shells | 12 | 500 |
| Bolt Slugs | 10 | 700 |
| Plasma Cells | 8 | 1,500 |

## Weapon Rigs

Each gun **model** has a module grid that works like the drill's [Module Rig](drill.md#modules-and-the-module-rig).
The rig is yours, not the item's: every Rivet Pistol you pick up uses your Rivet Pistol rig, so losing a gun in the
rings doesn't lose the modules. Open it with `/rig gun <gun>` or the Weapon Rigs button at the gunsmith.

| Gun | Weapon Rig |
| --- | --- |
| Rivet Pistol | 2×2 |
| Scrap SMG | 3×2 |
| Breach Shotgun | 3×2 |
| Bolt Rifle | 4×2, 1 core cell |
| Plasma Lance | 4×3, 1 core cell |

Weapon modules multiply the gun's stats. For spread, recoil and reload time, lower is better.

| Module | Rarity | Family | Shape | Upside | Downside | Rule |
| --- | --- | --- | --- | --- | --- | --- |
| Extended Mag | Common | Ballistic | Bar 2 | Magazine +30% | Reload 15% slower | |
| Recoil Damper | Common | Optics | Dot | Recoil −25% | Fire rate −5% | |
| Laser Sight | Rare | Optics | Bar 2 | Spread −25% | Recoil +10% | Needs the edge |
| Hair Trigger | Rare | Ballistic | L | Fire rate +15% | Spread +20% | |
| Speed Loader | Rare | Ballistic | T | Reload 25% faster | Magazine −15% | |
| Long Barrel | Epic | Optics | Bar 3 | Range +30%, damage +6% | Fire rate −10% | |
| Hollow-Point Press | Epic | Ballistic | Square | Damage +12% | Headshot −10%, magazine −10% | Must touch Ballistic |
| Smart Targeter | Legendary | Optics | Zig-zag | Headshot +25%, spread −20% | Fire rate −12% | Core cell |

| Family | 2 online | 3 online |
| --- | --- | --- |
| Ballistic | Magazine +10% | Damage +5% |
| Optics | Spread −10% | Headshot +10%, recoil −15% |

There are two hidden combos on Weapon Rigs.

Weapon modules drop on **3% of Undercroft kills** and **5% of smuggling runs**, or build them at the
[Assembly Bench](workshop.md#the-assembly-bench). Everyone starts with Extended Mag. They fuse to Mk V, trade, and
survive prestige.

## Good to know

- The Static stim gives ×1.2 gun damage.
- Gangmates can't shoot each other.
- Every hit trains **Gunnery** ([skills](skills.md)). Its perks are handling only: spread, recoil, magazine, reload,
  ammo saving. Nothing in the game adds raw gun damage from skills.
