# gottsch's Monster Manual (GMM)

![Hellhound, Shadowlord, Beholder, Black Mage and Carrion Crawler](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/lineup.png)

**A base-class monster library any Forge mod can build on.**

GMM doesn't add anything to your world by itself. It's a base-class library — a shared collection of mob classes, AI goals, models, renderers, and textures that other mods build their monsters on top of. It isn't tied to any one developer or family of mods — if you have a mod like **Dungeon Denizens** installed, GMM is the engine running underneath it, but that's one example, not the whole story.

---

## How it works

Vanilla monster code isn't built to be shared across mods. Every dungeon mod usually reinvents its own flying AI, its own spell-casting goals, its own summon logic — even when the mobs behave almost identically. GMM fixes that by pulling the reusable parts out into one place.

GMM registers **zero** entities, items, or blocks of its own. It only supplies:

- Base mob classes (`GMMMonster`, `GMMFlyingMonster`, `WingedHumanoid`, and family-specific bases like `BowSkeleton` and `Beholderkin`)
- Reusable AI goals (ranged/thrown-projectile attacks, spell casting, mob summoning, ally alerts, volant flight & landing, shield blocking, thrall/ownership orders)
- Shared models, renderers, and textures
- A datapack-driven config system for tuning spawn gating and mob behavior without touching code

| ![Gargoyle](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/gargoyle.png) | ![Winged Skeleton](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/winged_skeleton.png) |
|:---:|:---:|
| **Gargoyle**: takes off to close the distance, then lands to strike | **Winged Skeleton**: rains arrows on you from the air |

Consuming mods (Dungeon Denizens and Dungeons2 today, and any other mod that wants to) register their own `EntityType`s that point at GMM's classes, and reuse GMM's assets. When two mods need the same monster behavior, they share one implementation instead of maintaining two.

---

## What's inside

GMM provides base classes and assets for more than 60 D&D-flavored monsters and animals: oozes, zombies, skeletons, shadows, beholderkin, orcs, constructs, mages, mephits, canines, giant vermin and more.

### A few of the monsters

| ![Hellhound](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/hellhound.png) | ![Black Mage](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/black_mage.png) | ![Shadowlord](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/shadowlord.png) |
|:---:|:---:|:---:|
| **Hellhound**: hunts in packs and breathes fire | **Black Mage**: blinks away when you get close | **Shadowlord**: shrugs off most metal weapons |

| ![Beholder](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/beholder.png) | ![Carrion Crawler](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/carrion_crawler.png) | ![Minotaur](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/minotaur.png) |
|:---:|:---:|:---:|
| **Beholder**: enthralls other monsters to fight for it | **Carrion Crawler**: paralyzes you with its tentacles | **Minotaur**: lowers its horns and runs you down |

| ![Stone Colossus](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/stone_colossus.png) | ![Daemon](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/daemon.png) | ![Orc Warlord](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/orc_warlord.png) | ![Magma Mephit](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/magma_mephit.png) |
|:---:|:---:|:---:|:---:|
| **Stone Colossus**: a statue, until you walk up to it | **Daemon**: sends a row of fire spouts at you | **Orc Warlord**: blows a horn to call more orcs | **Magma Mephit**: breathes fire, and bursts when it dies |

📖 **Full mob roster, lore, and abilities:** see the [GitHub Wiki](https://github.com/gottsch/gottsch-minecraft-Monster-Manual/wiki).

Every family shares its behavior through the same base classes, so a bug fix or improvement in GMM benefits every mod built on it at once.

---

## For modpack makers

Mob spawn gating and many behavior values (timings, probabilities, despawn rules, etc.) are **data-driven**, not hardcoded. Consuming mods ship JSON under `data/<namespace>/gmm/mob_config/<name>.json`, and you can override any of it with your own datapack:

```json
{
  "spawn": { "enabled": true, "minHeight": 0, "maxHeight": 255 },
  "properties": { "rangedProbability": 0.5 },
  "flags": { "someToggle": true }
}
```

Edit the JSON and run `/reload` — changes apply the next time a mob spawns. No recompiling, no mixins. See the **[Mob Config Reference](https://github.com/gottsch/gottsch-minecraft-Monster-Manual/blob/1.20.1-main/docs/CONFIG.md)** for every key each mob reads, its default, and what it controls.

| ![Chest Mimic](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/chest_mimic.png) | ![Gelatinous Cube](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/gelatinous_cube.png) |
|:---:|:---:|
| **Chest Mimic**: an ordinary chest, until you touch it | **Gelatinous Cube**: engulfs you and holds you in place |

You can also customize what GMM's monsters wield, eat, and respond to through its **tag system** — see the **[Tags Reference](https://github.com/gottsch/gottsch-minecraft-Monster-Manual/blob/1.20.1-main/docs/TAGS.md)** for the full list (weapon/armor pools, ghoul food, packs and allies) and copy-paste datapack examples.

| ![Skeleton Champion](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/skeleton_champion.png) | ![Ghoul](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/ghoul.png) | ![Kobold](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/kobold.png) |
|:---:|:---:|:---:|
| **Skeleton Champion**: its war cry strengthens every skeleton nearby | **Ghoul**: eats stashed food to heal mid-fight | **Kobold**: brave in a group, and a coward alone |

---

## For developers

GMM exists so dungeon-mob mods don't have to duplicate AI and rendering code. If you're building a mod that wants D&D-flavored monsters:

- Depend on GMM and register your own `EntityType`s pointing at its base classes
- Contribute equipment, allies, and summon targets through GMM's tag system (`gmm:`-namespaced entity-type and item tags) instead of hardcoding cross-mod references — see the **[Tags Reference](https://github.com/gottsch/gottsch-minecraft-Monster-Manual/blob/1.20.1-main/docs/TAGS.md)**
- Reuse GMM's models/renderers/textures, or extend its base classes for your own variants

| ![Red Mage](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/red_mage.png) | ![Orc Shaman](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/orc_shaman.png) |
|:---:|:---:|
| **Red Mage**: casts Scorching Ray, Fireball and Firewall | **Orc Shaman**: raises rows of ground spikes from a distance |

GMM never references a consumer mod's classes — all cross-mod coupling flows through tags, datapack config, or a small set of static hook points that consumers wire up (e.g. a mob's projectile launcher or ambient sound).

---

## Compatibility

- ✅ Adds no new content by itself — installing GMM alone changes nothing in your world
- ✅ Required by any mod that depends on it (check that mod's page for the specific dependency)
- ✅ Behavior/spawn tuning is datapack-driven, so modpacks can retune monsters without a code change

---

## Companion mods

GMM is required by:

- **[Dungeon Denizens](https://www.curseforge.com/minecraft/mc-mods/dungeon-denizens)** — the full roster of dungeon monsters, spawning in your world
- **[Dungeons2](https://www.curseforge.com/minecraft/mc-mods/dungeons2)** — underground dungeons that GMM's monsters live in

| ![Giant Centipede](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/giant_centipede.png) | ![Ember Hound](https://raw.githubusercontent.com/wiki/gottsch/gottsch-minecraft-Monster-Manual/images/curseforge/ember_hound.png) |
|:---:|:---:|
| **Giant Centipede**: its body follows its head around corners and up walls | **Ember Hound**: sets you alight if you hit it up close |

---

## License

Licensed under the **GNU Lesser General Public License (LGPL)**. Source available on [GitHub](https://github.com/gottsch/gottsch-minecraft-Monster-Manual).
