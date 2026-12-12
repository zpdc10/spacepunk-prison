---
title: Guns
art: items/gun/bolt_rifle.png
kicker: Fighting
lede: The server has five guns with recoil, spread, headshots and damage falloff. They only fire in the Undercroft rings and the Derelict Hulls.
---

If you die in the Undercroft, you drop your guns with the rest of your gear. For close-range weapons, see
[melee weapons](melee.md).

## Commands

| Command | What it does |
| --- | --- |
| `/gunsmith` (`/guns`) | Buy guns and ammo |
| `/gun` | How guns work |
| `/rig gun <gun>` | Open that gun's Weapon Rig |

## Controls

| Do | How |
| --- | --- |
| Fire | **Right-click**. Hold it to fire the SMG's bursts |
| Reload | <kbd>Q</kbd> or <kbd>F</kbd>, from ammo in your inventory |
| Aim | <kbd>Sneak</kbd> tightens spread. The Bolt Rifle and Plasma Lance zoom too |

Spread is wider while you jump. Recoil moves your view up with each shot. **Headshots** do more damage, and damage
**drops** over range. The action bar shows your ammo and a reload bar. The gun's durability bar shows the rounds left
in the magazine.

## The guns

Damage is per pellet, in hit points. Players have 20 hit points. Prices are for grade 1, and they rise 1.21 times for
each grade.

| Gun | Role | Damage | Headshot | Magazine | Range | Ammo | Price |
| --- | --- | --- | --- | --- | --- | --- | --- |
| <img class="px" src="../../img/items/gun/rivet_pistol.png" alt=""> Rivet Pistol | Cheap sidearm | 4.5 | ×1.6 | 12 | 40 | Rivet Rounds | 15K |
| <img class="px" src="../../img/items/gun/scrap_smg.png" alt=""> Scrap SMG | 3-round bursts, close range | 2.6 | ×1.4 | 30 | 30 | Rivet Rounds | 60K + 4 parts |
| <img class="px" src="../../img/items/gun/breach_shotgun.png" alt=""> Breach Shotgun | 8 pellets, strongest at close range | 2.4 ×8 | ×1.3 | 6 | 18 | Breach Shells | 90K + 6 parts |
| <img class="px" src="../../img/items/gun/bolt_rifle.png" alt=""> Bolt Rifle | Scoped, slow, pierces one target | 13 | ×1.75 | 4 | 90 | Bolt Slugs | 150K + 10 parts |
| <img class="px" src="../../img/items/gun/plasma_lance.png" alt=""> Plasma Lance | Accurate, pierces two (Prestige 1) | 8 | ×1.5 | 8 | 55 | Plasma Cells | 400K + 24 parts |

**Gun parts** drop from Undercroft supply drops, Smuggled Tech Crates and hull monsters. A Tech Crate can also hold a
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
The rig belongs to you, not to the gun item. Every Rivet Pistol you hold uses your Rivet Pistol rig. If you lose a gun
in the rings, you keep its modules. Open a rig with `/rig gun <gun>` or with the Weapon Rigs button at the gunsmith.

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

Weapon Rigs have two hidden combos.

Weapon modules drop from **3% of Undercroft kills** and **5% of smuggling runs**. You can also build them at the
[Assembly Bench](workshop.md#the-assembly-bench). Every player starts with the Extended Mag schematic. You can fuse
weapon modules up to Mk V and trade them. Prestige doesn't remove them.

## Damage and skills

- The Static stim multiplies gun damage by 1.2.
- Members of the same gang can't shoot each other.
- Every hit trains the **Gunnery** [skill](skills.md). Its perks improve spread, recoil, magazine size, reload time and
  ammo use. No skill raises gun damage.
