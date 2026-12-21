# Changelog for gottsch's Monster Manual (NeoForge)

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.1] (Minecraft 26.1.2) - 2026-12-21

Port of 1.1.1 from NeoForge 1.21.1 to NeoForge 26.1.2 (Java 25). Every monster looks, moves and fights as it does on 1.21.1, and mobs saved in 1.21.1 worlds load with their health, gear and owners. Needs Gottsch Core 2.10.0. Mod developers: the API changes are in `CHANGELOG_DEV.md`.

### Fixed (worlds from 1.21.1)
- Mobs keep their weapons, armour and drop chances, and their spawn bonuses (such as extra health), when a 1.21.1 world is opened. Minecraft's own upgrade skips modded mobs, so they were losing all of these.
- Orcs keep their shoulder pads and other looks. Their saved setting used a name that 26.1 now uses for something else.

### Changed
- Glowing particles (the Burning Skeleton's flames, the Electric Skeleton's sparks and the Beholder's orbs) are drawn with their own additive render pipeline, as 26.1 requires.

## [1.1.1] - 2026-12-17 (Minecraft 1.21.1)

### Fixed
- The Stone Colossus slams twice as often as before. Its slam cooldown, and the boulder throw's (used by Dungeons2), were running at half speed, so a 7-second cooldown lasted 14.
- The Stone Colossus starts fighting as soon as it has finished standing up, instead of standing still for another two seconds.
- The Beholder and the Wight can enthrall again after their first thrall, and the Wight can summon again after its first summon. Their cooldowns never ran out, so each could only do it once.
- The Orc Warlord and the Skeleton Champion reposition away from crowds as often as intended.

## [1.1.0] - 2026-12-15

First NeoForge 1.21.1 release, with the same content as Forge 1.20.1 1.1.0 (2026-10-30). There was no
NeoForge 1.0.x; the 1.0.x notes below are kept because their content ships here too. Mod developers:
the porting notes and the full detail are in `CHANGELOG_DEV.md`.

GMM is a library mod, so new mobs and features appear in game through the mods that use it, such as Dungeon Denizens.

### New Monsters
- **Leech and Giant Leech:** Water ambushers that attach to you and stop all healing until they're gone. Burn them off, rip them off for some damage, or have another player pull them off.
- **Ember Hound:** A hound made of embers that sets targets alight and burns anyone who hits it in melee. Fire and lava heal it, while water douses its flames and slows it down.
- **Stone Colossus:** A towering construct that stands like a statue until you get close, then attacks with ground slams. Arrows barely hurt it, but pickaxes hit hard.
- **Minotaur:** A heavy brute that winds up and charges at you. Sidestep the charge, as it won't change course once it starts running.
- **Orc Warlord:** An orc chief who calls in reinforcements, buffs nearby allies and alerts them when he spots you. He also tries to stay at the edge of the fight.
- **Black Pudding:** The fastest and deadliest ooze, with a long-reach lash. Swords, axes and lightning split it, but other attacks don't.

### Changes
- **Orc doors:** Orcs can now break wooden doors to reach you, if the mod you're playing with turns this on. Iron doors still stop them.
- **Spell blocking:** Shields can now block Harm, Disintegrate, Fire Spout, Firewall Column, Spike Growth and Withering Gaze.
- **Spell damage:** Those six spells now scale with difficulty, so they hit harder on Hard.
- **Orc textures:** Orcs have new green skin, and Orc Shamans have ashen grey skin.

### Fixes
- Animated Armor now wakes up when a player comes near. Before, about half of them never did, and stayed still until they were hit.
- Orcs now hold items properly in their hands, including while swinging.
- Buried Grave Zombies no longer show a head sticking out of the ground after a chunk reloads.
- Shriekers and Violet Fungi can no longer be pushed or knocked out of place.

## [1.0.1] - 2026- 07-17

### Added
- mod logo

### Fixed
- Shield-holding mobs (Skeleton Warrior, Skeleton Champion, Wight) no longer block and attack
  simultaneously. `RaiseShieldGoal` now lowers the shield for the duration of a mainhand attack
  swing and applies the existing block cooldown before the shield can be raised again.

## [1.0.0] - 2026- 07-17

gottsch's Monster Manual (GMM) is a Minecraft Forge library mod for the 1.20.1 "Dungeon Denizens"
family of mods. It provides shared, dependency-free infrastructure for building D&D-flavored
monsters — base entity classes, AI goals, an ownership/thrall system, a spell/projectile framework,
config-driven tuning (`gmm:mob_config`), and shared sounds/particles/tags — plus a growing roster of
ready-to-use monsters (oozes, zombies, undead, beholder-kin, orcs, and more) that consumer mods
register and skin. GMM itself registers no `EntityType`s or items; it's infrastructure other mods
build on top of.
