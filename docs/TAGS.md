# GMM Tags Reference

**gottsch's Monster Manual (GMM)** exposes its customizable behavior through `gmm:`-namespaced **tags**. Any mod or datapack can add (or replace) entries in these tags to change what GMM's monsters wield, eat, or respond to — without touching code or needing GMM to know your mod exists.

This page lists every tag GMM reads, what it does, and how to contribute to it.

> **TL;DR for modpack makers:** drop a JSON file into your datapack at the path shown for each tag, list the items/mobs you want, `/reload`, and re-spawn the affected monster.

---

## How to add entries

Minecraft merges a tag from **every** datapack and mod that defines it. To contribute to a GMM tag, ship a JSON file **under the tag's own namespace** (`gmm`) — not your mod's namespace — in your datapack or mod:

- **Item tags →** `data/gmm/tags/items/<path>.json`
- **Entity-type tags →** `data/gmm/tags/entity_types/<path>.json`
- **Damage-type tags →** `data/gmm/tags/damage_type/<path>.json`

*(On Minecraft 1.20.1, `items` and `entity_types` are plural, and `damage_type` is not.)*

Example file body:

```json
{
  "replace": false,
  "values": [
    "minecraft:iron_sword",
    "yourmod:cursed_blade"
  ]
}
```

- `"replace": false` (the default) **adds** your entries on top of everyone else's, including GMM's defaults.
- `"replace": true` **discards** all other contributions and uses only your list — use this to fully override a monster's pool.
- Entries can be item/entity IDs, or other tags with a `#` prefix (e.g. `"#minecraft:swords"`).

You do **not** need GMM's source or a Java mod to do any of this — a resource/datapack is enough.

---

## Item tags

| Tag | Read by | What it controls | GMM ships defaults? |
|-----|---------|------------------|---------------------|
| `gmm:ghoul/food` | Ghoul, Sewer Ghoul | Items the ghoul hunts for and eats to heal itself | ✅ Yes — raw & cooked meats, fish, plus bone, leather, rabbit hide, feather |
| `gmm:skeleton_warrior/weapons` | Skeleton Warrior | Mainhand weapon pool (one drawn at random per spawn) | ✅ Yes — wood/stone/gold/iron swords & axes |
| `gmm:skeleton_warrior/helmets` | Skeleton Warrior | Helmet pool | ✅ Yes — leather, gold, chainmail, iron |
| `gmm:skeleton_warrior/chestplates` | Skeleton Warrior | Chestplate pool | ✅ Yes — leather, gold, chainmail |
| `gmm:skeleton_warrior/leggings` | Skeleton Warrior | Leggings pool | ✅ Yes — leather, gold, chainmail |
| `gmm:skeleton_warrior/boots` | Skeleton Warrior | Boots pool | ✅ Yes — leather, gold, chainmail |
| `gmm:orc/weapons` | Orc | Weapon pool for armed Orcs (an Orc left empty-handed becomes a ranged rock-thrower) | ✅ Yes — stone sword & stone axe |
| `gmm:skeleton_champion/weapons` | Skeleton Champion | Mainhand weapon pool | ✅ Yes — diamond & netherite swords |
| `gmm:wight/weapons` | Wight | Mainhand weapon pool (a bow flips it onto ranged AI, see `Wight#reassessWeaponGoal`) | ✅ Yes — iron & stone swords, bow |
| `gmm:skeleton_warrior/shields` | Skeleton Warrior | Offhand shield pool — a configurable-chance roll (`shieldProbability`, see [CONFIG.md](CONFIG.md#shield-blocking--shared)), not every warrior carries one | ✅ Yes — vanilla shield |
| `gmm:skeleton_champion/shields` | Skeleton Champion | Offhand shield pool — always rolled, no probability gate (the pack leader is never left without one) | ✅ Yes — vanilla shield |
| `gmm:wight/shields` | Wight | Offhand shield pool — melee-rolled Wights only, at a configurable chance; a bow-rolled Wight never gets one | ✅ Yes — vanilla shield |
| `gmm:corrosion_immune` | Acid Skeleton, Gelatinous Cube | Equipment their on-hit corrosion can't damage — a material property, not a per-mob pool, so it's shared across every mob that corrodes gear | ✅ Yes — diamond & netherite armor + tools/weapons |
| `gmm:orc_warlord/weapons` | Orc Warlord | Weapon pool. If it is emptied he takes from `gmm:orc/weapons` | ✅ Yes — iron, diamond & netherite axes |
| `gmm:kobold/weapons` | Kobold | Weapon pool. The weapon's damage is added to its own 1, so keep them weak | ✅ Yes — wooden & stone pickaxes |
| `gmm:minotaur/weapons` | Minotaur | Weapon pool. Empty means bare fists | ❌ Empty |
| `gmm:animated_armor/helmets` | Animated Armor | Helmet pool | ✅ Yes — iron, chainmail |
| `gmm:animated_armor/chestplates` | Animated Armor | Chestplate pool | ✅ Yes — iron, chainmail |
| `gmm:animated_armor/leggings` | Animated Armor | Leggings pool | ✅ Yes — iron, chainmail |
| `gmm:animated_armor/boots` | Animated Armor | Boots pool | ✅ Yes — iron, chainmail |
| `gmm:animated_weapon/weapons` | Animated Weapon | The weapon it is. Rolled at spawn and always dropped | ✅ Yes — stone, iron & diamond swords & axes |
| `gmm:bodak/gaze_ward` | Bodak | Helmets that block its Death Gaze | ✅ Yes — carved pumpkin |
| `gmm:leech/burners` | Leech, Giant Leech | Items that burn a leech off you (sneak and use) | ✅ Yes — torches, flint and steel, fire charge |
| `gmm:giant_cockroach/repellents` | Giant Cockroach | Held lights it will not come at from the front | ✅ Yes — torches, lanterns, campfires, glowstone and other vanilla lights, lava bucket |
| `gmm:carrion_crawler/lures` | Carrion Crawler | Held lights that draw it from further away | ✅ Yes — the cockroach's list |
| `gmm:shadow/repellents` | Shadow | Held lights that show it up close and keep it off their holder's front | ✅ Yes — the cockroach's list |
| `gmm:shadow/weapons` | Shadow | What it may drop. It no longer carries a weapon (1.2.0) | ❌ Empty |
| `gmm:shadow/bane` | Shadow, Shadowlord | Weapons that **bypass their metal resistance**, deal **+2** bonus damage, and negate the Shadow's weakness debuff | ❌ Empty |
| `gmm:shadow/minor_bane` | Shadow | Same as `shadow/bane` but **+1** bonus damage | ❌ Empty |

**Notes**

- The tags GMM ships defaults for work out of the box; your entries stack on top.
- The empty tags are filled by consuming mods such as Dungeon Denizens. Until something fills `gmm:shadow/weapons`, for example, Shadows drop no weapon.
- **Shadow combat:** the Shadow's metal resistance and its full-damage-from-gold behavior are built in. The `shadow/bane` / `shadow/minor_bane` tags exist so you can flag *specific* weapons as anti-Shadow; you don't need them just to fight Shadows.

---

## Entity-type tags

These say who a monster calls on, spares, hunts, brings along or can enthrall.

| Tag | Read by | What it controls | GMM ships defaults? |
|-----|---------|------------------|---------------------|
| `gmm:headless/hurt_allies` | Headless | Mob types that turn on the Headless's **attacker** when the Headless is hurt | ❌ Empty |
| `gmm:headless/target_allies` | Headless | Mob types that turn on the Headless's **target** when it acquires one | ❌ Empty |
| `gmm:skeleton_champion/rally_allies` | Skeleton Champion | Mob types the champion rallies (buffs) while alive | ❌ Empty |
| `gmm:burning_skeleton/ignite_immune` | Burning Skeleton | Mob types its flame (aura pulse, melee bite, death burst) will **not** ignite, on top of itself/its summoner/scoreboard allies | ❌ Empty |
| `gmm:beholder/enthrall_candidates` | Beholder (`EnthrallGoal`) | Mob types eligible to be Enthralled (converted to a permanent `THRALL` — see [Ownership & Thrall](CONFIG.md#ownership--thrall)) | ✅ Common hostiles (zombie/husk/drowned, skeleton/stray, spider/cave spider, creeper, witch, pillager/vindicator, blaze, piglin) |
| `gmm:wight/summon_allies` | Wight (`SummonThrallGoal`) | Mob types it may conjure fresh and stamp as a permanent thrall | ✅ Yes — `minecraft:zombie` |
| `gmm:wight/enthrall_candidates` | Wight (`EnthrallGoal`) | Mob types it may instead Enthrall (dominate an existing nearby live mob) into a permanent thrall | ✅ Yes — `minecraft:zombie` |
| `gmm:shrieker/allies` | Shrieker (`AllyAlertUtil`) | Mob types alerted when the Shrieker pulses on a nearby player (a proximity broadcast, not a combat-acquired-target one — the Shrieker itself never fights) | ❌ Empty |
| `gmm:beholder/companions` | Beholder (`GMMFlyingMonster#getCompanionPool`) | Mob types that may spawn as escorts alongside a natural Beholder spawn (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:wight/companions` | Wight (`GMMMonster#getCompanionPool`) | Mob types that may spawn as escorts alongside a natural Wight spawn — distinct from `wight/summon_allies`/`wight/enthrall_candidates` above, which are combat-time thrall-raising, not a spawn-time escort (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:orc_warlord/rally_allies` | Orc Warlord | Mob types he rallies, and alerts when he sees you | ❌ Empty |
| `gmm:kobold/allies` | Kobold | Mob types that make it brave, that it fetches, and that it never attacks. Put the kobold itself in it | ❌ Empty |
| `gmm:mage/allies` | Mages | Mob types they never target and their spells spare. Put the mages in it | ❌ Empty |
| `gmm:mephit/allies` | Mephits | Mob types they never target and their breath and burst spare. Put the mephits and mages in it | ❌ Empty |
| `gmm:giant_beetle/allies` | Beetles | Mob types their acid and fire spare. Put the beetles in it | ❌ Empty |
| `gmm:dire_wolf/pack` | Dire Wolf | Its pack mates: who its howl calls and who helps it bite harder. Put the mob itself in it, or it has no pack | ❌ Empty |
| `gmm:hellhound/pack` | Hellhound | The same, and who its breath spares | ❌ Empty |
| `gmm:winter_wolf/pack` | Winter Wolf | The same, and who its breath spares | ❌ Empty |
| `gmm:blink_dog/prey` | Blink Dog | What it hunts. Leave creepers out, or it blinks into the blast | ✅ Yes — vanilla zombies, skeletons & spiders |
| `gmm:giant_cockroach/lights` | Giant Cockroach | Glowing creatures and light spells that scatter it | ✅ Yes — blaze, magma cube |
| `gmm:dire_wolf/companions` | Dire Wolf | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:hellhound/companions` | Hellhound | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:winter_wolf/companions` | Winter Wolf | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:kobold/companions` | Kobold | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:giant_cockroach/companions` | Giant Cockroach | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |
| `gmm:stirge/companions` | Stirge | Mob types that may spawn alongside it (see [Companion Spawning](CONFIG.md#companion-spawning--shared)) | ❌ Empty |

Add any mob type (vanilla or modded) to make it answer a Headless's call — for example, put `minecraft:zombie` in `gmm:headless/hurt_allies` and nearby zombies will swarm whoever hits a Headless.

Enthrall eligibility is **entirely** tag-driven (no hardcoded Java type check) — this is scoped
**per-caster** rather than shared, so a future enthraller with a different theme (e.g. a Shadowlord that
can only dominate shadows and lesser mobs) gets its own `gmm:<mob>/enthrall_candidates` tag with its own
default population, instead of every enthraller sharing one pool.

### Category tags (cross-cutting, not per-mob)

Every tag above is scoped to one specific mob's own pool. `gmm:category/*` tags are different: they're
shared, broad groupings any consumer of "who counts as X" logic can reuse, instead of every mob
re-enumerating its own version of the same roster.

| Tag | Read by | What it controls | GMM ships defaults? |
|-----|---------|------------------|---------------------|
| `gmm:category/hostile_monsters` | Wood Golem (`attacksMonsters`, see [CONFIG.md](CONFIG.md#wood-golem)) | Mob types a "protector"-style mob defends against, without the consumer having to list out a monster roster themselves | ✅ Common hostiles (zombie/husk/drowned, skeleton/stray, spider/cave spider, creeper, witch, pillager/vindicator, blaze, piglin) — same roster as `beholder/enthrall_candidates` |

---

## Damage-type tags

| Tag | Read by | What it controls | GMM ships defaults? |
|-----|---------|------------------|---------------------|
| `gmm:bloody_bones/true_kill` | Bloody Bones | Damage that kills it for good, with no rising again. Fire and lava always do | ❌ Empty |

---

## Worked examples

**Arm Orcs with a modded weapon** — `data/gmm/tags/items/orc/weapons.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:iron_axe",
    "yourmod:jagged_cleaver"
  ]
}
```

**Feed Ghouls a modded food** — `data/gmm/tags/items/ghoul/food.json`:

```json
{
  "replace": false,
  "values": [ "yourmod:haunch_of_meat" ]
}
```

**Make skeletons rally to a Headless** — `data/gmm/tags/entity_types/headless/target_allies.json`:

```json
{
  "replace": false,
  "values": [
    "minecraft:skeleton",
    "minecraft:stray"
  ]
}
```

---

## See also

- **Spawn & behavior tuning** is also data-driven, via the `gmm:mob_config` datapack registry (`data/<namespace>/gmm/mob_config/<name>.json`). See **[CONFIG.md](CONFIG.md)** for the full per-mob reference of every key, default, and what it controls — spawn gating (enabled, height band, sky-visibility, darkness) and per-mob behavior values.
- GMM itself adds **no** content to your world; these tags only take effect when a consuming mod (e.g. Dungeon Denizens) registers the monsters that read them.
