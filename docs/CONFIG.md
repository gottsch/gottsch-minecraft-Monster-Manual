# GMM Mob Config Reference

**gottsch's Monster Manual (GMM)** makes every monster's spawn rules, base stats, and much of its behavior **data-driven** through the `gmm:mob_config` datapack registry. A modpack maker or consuming mod can retune any value below — health, armor, speed, timings, ranges, probabilities, damage, on/off toggles — by shipping a small JSON file, with no code and no rebuild.

This page lists **every** config key GMM reads, per mob, along with its default and what it does.

> **TL;DR for modpack makers:** drop a JSON file at `data/<namespace>/gmm/mob_config/<name>.json`, set only the keys you want to change, `/reload`, and re-spawn the affected monster. Anything you omit keeps its default.

---

## How the system works

Each entry is keyed by a mob's registered `EntityType` id and placed under that mob's **owning namespace**. In the reference consumer, Dungeon Denizens, that namespace is `ddenizens`, so the Ghoul's file is `data/ddenizens/gmm/mob_config/ghoul.json`.

A config file has four optional blocks:

```json
{
  "spawn":       { ... },
  "netherSpawn": { ... },
  "properties":  { "someNumber": 4.0 },
  "flags":       { "someToggle": true }
}
```

| Block | Type | Purpose |
|-------|------|---------|
| `spawn` | object | Spawn gating in the overworld (and everywhere, unless `netherSpawn` overrides). |
| `netherSpawn` | object | Optional spawn gating used **only** in the Nether. Falls back to `spawn` when absent. |
| `properties` | string → number | Numeric behavior knobs (timings, ranges, probabilities, damage). |
| `flags` | string → boolean | On/off behavior toggles. |

GMM is a pure library and deliberately knows nothing about any specific mob, so `properties` and `flags` are generic string-keyed maps. Each mob's Java class reads the specific keys documented below; unknown keys are ignored, and any key you omit uses the code-side default. Every value is **hot-reloadable** via `/reload`.

> **Spawn weight & pack size are *not* here.** Those stay data-driven through Forge `add_spawns` biome modifiers (`data/<namespace>/forge/biome_modifier/...`). The `spawn` block only gates *whether and where* a mob may spawn.

---

## Spawn settings (every mob)

These five keys are valid in both the `spawn` and `netherSpawn` blocks of **any** mob.

| Key | Type | Default | What it does |
|-----|------|---------|--------------|
| `enabled` | boolean | `true` | Master switch. `false` prevents this mob from natural spawning entirely. |
| `minHeight` | int | `-64` | Lowest Y at which the mob may spawn. |
| `maxHeight` | int | `319` | Highest Y at which the mob may spawn. |
| `skyVisibility` | enum | `any` | Sky-exposure requirement: `any`, `visible` (must see sky), or `not_visible` (must be enclosed / underground). |
| `requiresDarkness` | boolean | `true` | When `true`, the mob only spawns in low light like a standard monster. |

**Example — cave-only Ghoul that never spawns under open sky, disabled in the Nether:**

```json
{
  "spawn": {
    "minHeight": -64,
    "maxHeight": 40,
    "skyVisibility": "not_visible",
    "requiresDarkness": true
  },
  "netherSpawn": { "enabled": false }
}
```

---

## Attribute overrides (every mob)

Every GMM monster — not just the ones with custom behavior below — also reads optional **vanilla attribute** overrides from its `properties` block. These sit on top of whatever the mob's `createAttributes()` set: a key is only touched when you set it, so a mob with no overrides behaves exactly as before (its code-side base value, still subject to vanilla systems like difficulty-scaled health or equipment-driven armor). Applied once, at spawn.

| Key | Vanilla attribute | What it does |
|-----|--------------------|---------------|
| `maxHealth` | `minecraft:generic.max_health` | Overrides max health; the mob is also healed to (the new) full on spawn. |
| `movementSpeed` | `minecraft:generic.movement_speed` | Overrides base movement speed. |
| `attackDamage` | `minecraft:generic.attack_damage` | Overrides base melee damage. |
| `attackKnockback` | `minecraft:generic.attack_knockback` | Overrides how far the mob's own hits knock a target back. |
| `knockbackResistance` | `minecraft:generic.knockback_resistance` | Overrides how much the mob resists being knocked back (0.0–1.0). |
| `armor` | `minecraft:generic.armor` | Overrides base armor value ("AC"). |
| `armorToughness` | `minecraft:generic.armor_toughness` | Overrides base armor toughness. |

**Example — a tankier, slower Bloody Bones (base game ships `maxHealth: 16`, `movementSpeed: 0.25`):**

```json
{
  "properties": {
    "maxHealth": 24.0,
    "movementSpeed": 0.2,
    "armor": 2.0
  }
}
```

> **Caveat:** these apply in `finalizeSpawn`, the same hook vanilla uses for zombie equipment RNG etc. That path runs for natural spawns, spawner-placed mobs, and GMM's own summon goals — but **not** `/summon` (the vanilla command skips it). A `/summon`'d mob keeps its code-side `createAttributes()` values.

---

## Behavior settings by mob

Keys below go in the `properties` (numbers) and `flags` (booleans) blocks. **Time values are in ticks (20 ticks = 1 second)** unless noted. Probability values are a **percent chance (0–100)** except where a key is explicitly a 0.0–1.0 fraction.

### Companion Spawning — shared

Not scoped to any one mob family -- `GMMMonster`/`GMMFlyingMonster` give **every** GMM mob this hook via
`getCompanionPool()` (default `null` = no companions; a mob opts in by overriding it to return its own
`gmm:<mob>/companions` tag, see [TAGS.md](TAGS.md#entity-type-tags)). Wired today: Beholder,
Wight, Kobold, Giant Cockroach, Stirge, Dire Wolf, Hellhound and Winter Wolf, each from its own tag.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `spawnCompanions` | flag | `true` | Whether this mob spawns companions at all. |
| `companionChance` | number | `1.0` | 0.0-1.0 chance a natural spawn rolls companions. |
| `companionMin` / `companionMax` | number | `1` / `2` | Min/max companions spawned per roll. Kobold and Giant Cockroach default to `2` / `4`, Stirge to `1` / `3`. |

Fires only on a true natural spawn (`MobSpawnType.NATURAL`) -- not spawn eggs, `/summon`, mob spawners, or
structure placement, though that allowlist can grow later with no safety implication (see below). The
actual runaway/cyclical-spawning guard isn't that list: it's that each companion is itself finalized with
`MobSpawnType.MOB_SUMMONED`, a spawn type deliberately left out of the trigger list, so even a companion
pool mistakenly containing the spawner's own type can recurse at most one level, by construction -- no
depth counter or NBT marker involved.

Actual placement logic (bounded 8-try search near the spawner, checked against the companion's own
vanilla spawn-position rules, finalized as `MOB_SUMMONED`) lives in `CompanionSpawner`
(`core/util/CompanionSpawner.java`) -- a small **public utility**, not private to this hook. A
consumer that wants a hand-picked, one-off escort for a specific encounter (e.g. a custom structure/room
spawner placing a mini-boss with a curated guard) can call it directly instead of going through
`getCompanionPool()`/tags at all:

```java
// spawn one exact companion type near an already-placed mob
CompanionSpawner.spawnNear(myMiniBoss, SomeEntityType.SKELETON_GUARD);
// or spawn `count` companions picked at random from a tag
CompanionSpawner.spawnNear(myMiniBoss, someTag, 3);
```

Since `CompanionSpawner` always finalizes with `MOB_SUMMONED`, calling it directly carries the exact same
recursion guarantee as the automatic path -- the two are safe to mix freely, and a manual call never
interacts with any mob's `getCompanionPool()` tag.

**To test it**, wait for a natural spawn, or call `CompanionSpawner` yourself. A spawn egg and `/summon`
bring no companions.

### Shield Blocking — shared

Not scoped to any one mob family — `RaiseShieldGoal` (`core/entity/ai/goal/`) is a reusable AI goal any
`Mob` can wire up. It doesn't equip anything itself (see each mob's own `populateDefaultEquipmentSlots`
and its `gmm:<mob>/shields` item tag, [TAGS.md](TAGS.md#item-tags)) — it only decides *when* to raise
whatever's already in the offhand slot. Skeleton Warrior, Skeleton Champion, and Wight are wired to it
today.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `shieldBlocking` | flag | `true` | Master switch for the goal itself. `false` leaves any equipped shield purely cosmetic (still renders, never raised). |
| `shieldBlockRange` | number | `4.0` | Blocks — raises the shield once a live, visible target closes to this distance. |
| `shieldBlockCooldown` | number | `40` | Ticks after lowering the shield before it can be raised again (~2 s). |
| `shieldMaxBlockTicks` | number | `100` | Cap on continuous block duration (~5 s) so it doesn't read as permanent turtling. `0` or negative = unlimited. |

Claims no `Goal.Flag`s, so it runs *concurrently* with `MeleeAttackGoal`/ranged attack goals — exactly
like a player holding block in one hand while swinging the other, not an alternative to fighting.
Raising the shield (`Mob#startUsingItem(InteractionHand.OFF_HAND)`) is enough on its own to get real
damage reduction: vanilla's `LivingEntity#isBlocking()`/`isDamageSourceBlocked()` are generic, not
player-locked, including the front-facing-only requirement — a mob has to actually be facing its
attacker for a raised shield to matter, same as a player.

**Equip chance** is a separate, per-mob concern (not a `RaiseShieldGoal` key, since the goal doesn't
equip anything):

| Key | Kind | Default | Read by |
|-----|------|---------|---------|
| `shieldProbability` | number | `0.35` | Skeleton Warrior, Wight — 0.0–1.0 chance a spawn rolls a shield at all. |

Skeleton Champion has no `shieldProbability` key — it always equips one (see its own section below), no
roll involved.

### Breath weapons — shared

`BreathAttackGoal` is used by the Hellhound, Winter Wolf, the mephits and the Bombardier Beetle. The aim is
fixed when the breath starts, and each victim is hurt once per breath.

| Key | Kind | What it does |
|-----|------|--------------|
| `breath` | flag | `false` turns the breath off. Default `true`. |
| `breathRange` | number | Length of the cone in blocks. |
| `breathAngle` | number | Degrees either side of the aim. |
| `breathDuration` | number | Ticks the breath lasts. |
| `breathDamage` | number | Damage to each victim, once per breath. |
| `breathRechargeInterval` | number | Ticks between rolls to recharge. |
| `breathRechargeChance` | number | 0.0–1.0 chance that a roll recharges it. |

Defaults:

| Mob | Range | Angle | Duration | Damage | Interval | Chance |
|-----|-------|-------|----------|--------|----------|--------|
| Hellhound | `5` | `30` | `30` | `8` | `40` | `0.333` |
| Winter Wolf | `6` | `30` | `30` | `6` | `40` | `0.333` |
| Magma Mephit | `4` | `30` | `20` | `3` | `60` | `0.4` |
| Mud Mephit | `4` | `35` | `20` | `0` | `60` | `0.5` |
| Smoke Mephit | `4` | `35` | `20` | `0` | `80` | `0.4` |
| Bombardier Beetle | `4` | `30` | `15` | `4` | `50` | `0.5` |

### Beholderkin (Beholder, Death Tyrant, Gazer, Spectator)

| Key | Kind | What it does |
|-----|------|--------------|
| `biteCooldownTime` | number | Ticks between melee bite attacks. |
| `maxFloatHeight` | number | How high (blocks above ground) the mob drifts while floating around. |
| `spellChargeTime` | number | Ticks to charge its gaze spell before firing. |
| `summonCooldownTime` | number | Ticks between attempts to summon reinforcement mobs. |
| `minSummonSpawns` / `maxSummonSpawns` | number | Min/max mobs summoned per successful summon. |
| `summonDaemonCooldownTime` | number | Ticks between (rarer) attempts to summon a Daemon. |
| `despawn` | flag | `false` keeps the mob from despawning when players wander off. |

#### Beholder
| Key | Default | | Key | Default |
|-----|---------|-|-----|---------|
| `biteCooldownTime` | `40` | | `summonCooldownTime` | `1200` |
| `maxFloatHeight` | `7` | | `minSummonSpawns` | `1` |
| `spellChargeTime` | `80` | | `maxSummonSpawns` | `1` |
| `summonDaemonCooldownTime` | `2400` | | `despawn` | `true` |
| `enthrallChargeTime` | `100` | | `maxThralls` | `6` |
| `enthrallCooldownTime` | `600` | | | |

Beholder-only (not shared by Death Tyrant/Gazer/Spectator, which don't wire `EnthrallGoal`): independently
of its combat target (`mob.getTarget()`, usually the player it's fighting), it scans nearby for the
nearest unowned mob whose type is in `gmm:beholder/enthrall_candidates` (see [TAGS.md](TAGS.md#entity-type-tags))
and in range/line of sight, charges for `enthrallChargeTime` ticks while locked onto it, then converts it
into a permanent `THRALL` (see [Ownership](#ownership--thrall) below). Capped at `maxThralls` concurrent
thralls and gated by `enthrallCooldownTime` between casts. Runs concurrently with combat -- a Beholder can
be fighting a player and charging Enthrall on a nearby zombie at the same time, since the two never
compete for the same target field. Eligibility is entirely tag-driven (no hardcoded mob-type check), so a
consumer mod can add its own custom mobs to the tag with no code change.

It also spawns with escorts (see [Companion Spawning](#companion-spawning--shared) above), from
`gmm:beholder/companions`.

#### Death Tyrant
| Key | Default | | Key | Default |
|-----|---------|-|-----|---------|
| `biteCooldownTime` | `40` | | `summonCooldownTime` | `1200` |
| `maxFloatHeight` | `8` | | `minSummonSpawns` | `2` |
| `spellChargeTime` | `80` | | `maxSummonSpawns` | `5` |
| `summonDaemonCooldownTime` | `2400` | | `despawn` | `true` |

#### Gazer
| Key | Default | | Key | Default |
|-----|---------|-|-----|---------|
| `biteCooldownTime` | `20` | | `summonCooldownTime` | `2400` |
| `maxFloatHeight` | `5` | | `minSummonSpawns` | `1` |
| `spellChargeTime` | `80` | | `maxSummonSpawns` | `1` |

#### Spectator
| Key | Default | What it does |
|-----|---------|--------------|
| `biteCooldownTime` | `20` | Ticks between bite attacks. |
| `maxFloatHeight` | `3` | Float height in blocks. |
| `spellChargeTime` | `80` | Gaze-spell charge time. (Spectator does not summon.) |

### Daemon

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `firespoutCooldownTime` | number | `200` | Ticks between firespout-spell volleys. |
| `firespoutMaxDistance` | number | `10` | Max number / spread distance of firespouts produced in a volley. |
| `fireballChargeTime` | number | `50` | Ticks to charge a Fireball. Only if the mod gives it one. |
| `fireballCooldownTime` | number | `80` | Ticks after a Fireball before it can charge another. It throws them at targets beyond the reach of its fire spouts. |
| `despawn` | flag | `true` | `false` prevents the Daemon from despawning. |

### Shadow

Light here is the light level at its feet, blocks and sky together. `blindnessProbability` and
`weaknessProbability` are percent chances (0–100); `weaponDropChance` is a 0.0–1.0 fraction.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `fleeLight` | number | `8` | Light level and up that sends it running for the dark. |
| `fleeSpeed` | number | `1.5` | Speed multiplier while it runs. |
| `lightNerve` | number | `80` | Ticks it braves the light on the hunt before it has to flee. It gets them back at the same pace in the dark. |
| `vanishLight` | number | `2` | Light level and below in which it cannot be seen. |
| `revealRange` | number | `3.0` | Blocks from a player or its target at which it shows itself. |
| `strikeDelay` | number | `10` | Ticks between showing itself and its first blow. |
| `lightRange` | number | `5.0` | Blocks within which a held light (`gmm:shadow/repellents`) shows it and keeps it off its holder's front. |
| `corneredTicks` | number | `100` | Ticks it stands and fights, whatever the light, when it has nowhere to run. |
| `blindnessProbability` | number | `75.0` | % chance a hit inflicts Blindness. |
| `blindnessDuration` | number | `60` | Blindness duration (ticks) when applied. |
| `weaknessProbability` | number | `20.0` | % chance a hit inflicts Weakness. |
| `weaknessDuration` | number | `100` | Weakness duration (ticks) when applied. |
| `weaponDropChance` | number | `0.75` | Chance it drops something from `gmm:shadow/weapons` when a player kills it. Each level of Looting adds 0.01. |

> The Shadow's metal resistance and full-damage-from-gold behavior are built in; flag specific anti-Shadow weapons via the `gmm:shadow/bane` tags (see [TAGS.md](TAGS.md)).

### Shadowlord

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `harmChargeTime` | number | `50` | Ticks to charge a spell, whichever one it is. It casts at targets out of melee range. |
| `summonCooldownTime` | number | `1200` | Ticks between reinforcement summons. |
| `minSummonSpawns` | number | `1` | Min mobs summoned per summon. |
| `maxSummonSpawns` | number | `2` | Max mobs summoned per summon. |
| `summonDaemonCooldownTime` | number | `2400` | Ticks between Daemon-summon attempts. |
| `summonDaemonProbability` | number | `25.0` | % chance a Daemon-summon attempt succeeds. |
| `drainCooldownTime` | number | `400` | Ticks between life-drain attacks. |
| `blindnessDuration` | number | `40` | Blindness duration (ticks) given by its aura. |
| `poisonProbability` | number | `25.0` | % chance a hit inflicts Poison. |
| `poisonDuration` | number | `200` | Poison duration (ticks) when applied. |
| `despawn` | flag | `false` | `true` lets the Shadowlord despawn. Set it if he spawns naturally in your mod. Before 1.2.0 the default was `true`. |

### Ghouls (Ghoul, Sewer Ghoul)

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `canOpenDoors` | flag | `true` | Whether the ghoul can open doors while pathing. |
| `healAmount` | number | `4.0` | Health restored when the ghoul eats a food item (see `gmm:ghoul/food` in [TAGS.md](TAGS.md)). |

### Orc

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `rangedProbability` | number | `0.15` | Fraction (0.0–1.0) of Orcs that spawn empty-handed as ranged rock-throwers instead of melee. |
| `breakDoors` | flag | `false` | Lets it break wooden doors to reach a target. |
| `doorBreakTime` | number | `240` | Ticks it takes to break one. |

### Orc Warlord

Reads the Orc's keys as well.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `summon` | flag | `true` | Whether he calls reinforcements. Only if the mod gives him some to call. |
| `summonCooldownTime` | number | `800` | Ticks between calls. |
| `summonChance` | number | `100.0` | % chance a call succeeds. |
| `minSummonSpawns` | number | `1` | Fewest orcs per call. |
| `maxSummonSpawns` | number | `2` | Most orcs per call. |
| `rally` | flag | `true` | Whether he gives nearby allies (`gmm:orc_warlord/rally_allies`) Strength and Speed. |
| `rallyRange` | number | `10.0` | Radius (blocks) of the rally. |
| `rallyInterval` | number | `200` | Ticks between rallies. |
| `rallyDuration` | number | `240` | Ticks the rally lasts. |
| `avoidCrowd` | flag | `true` | Keeps to the edge of his own troops. |
| `crowdRadius` | number | `4.0` | Radius (blocks) in which allies count as crowding him. |
| `minCrowd` | number | `2` | How many allies make a crowd. |
| `spacingMaxTargetDistance` | number | `12.0` | He only steps aside while his target is this close. |

### Orc Shaman

A caster variant of `Orc` — stands off at range/retreats when crowded rather than closing to melee
(never rolls a weapon, `rangedProbability` doesn't apply). Only casts if a consumer wires a
`OrcShaman.spellCaster` (Dungeon Denizens wires it to Spike Growth).

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `spellChargeTime` | number | `120` | Ticks to charge its spell before firing, and the minimum gap before it can start charging again (one shared timer) — Spike Growth is its only attack, so this is kept short. |
| `spellMinRange` | number | `4.0` | Blocks — won't start casting if the target is already this close (the standoff goal's own bare-fisted melee fallback handles point-blank instead). |

### Boulder

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `despawn` | flag | `true` | `false` prevents the Boulder from despawning. |

### Acid Skeleton

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `corrosion` | number | `15` | Corrosion "charge" applied to gear/targets on hit. |
| `corrodeGear` | flag | `true` | Whether its attacks damage/corrode the target's armor and weapons. |

### Electric Skeleton

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `chainRange` | number | `4.0` | Radius (blocks) chain lightning jumps between targets. |
| `chainTargets` | number | `3` | Max number of targets a chain can arc through. |
| `chainDamage` | number | `3.0` | Damage per chain arc. |
| `wetBonus` | number | `3.0` | Extra damage dealt to wet / water-logged targets. |
| `chainLightning` | flag | `true` | Enables the chain-lightning attack. |
| `bonusVsWet` | flag | `true` | Enables the bonus damage vs. wet targets. |

### Burning Skeleton

Never ignites itself, its summoner, allies (scoreboard-team), or anything tagged
`gmm:burning_skeleton/ignite_immune` (see [TAGS.md](TAGS.md)) — DD ships the vanilla + GMM undead
roster in that tag by default, so a Burning Skeleton doesn't cook the other skeletons standing next
to it in a dungeon room.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `auraRange` | number | `2.5` | Radius (blocks) of the ambient flame aura. |
| `auraFireSeconds` | number | `4` | Seconds of fire applied to entities caught in the aura. |
| `auraInterval` | number | `30` | Ticks between aura burn pulses. |
| `meleeFireSeconds` | number | `6` | Seconds of fire applied on a melee hit. |
| `deathFireRadius` | number | `3.0` | Radius (blocks) of the fire burst on death. |
| `deathFireSeconds` | number | `5` | Seconds the ground fire from the death burst lasts. |
| `flameAura` | flag | `true` | Enables the ambient flame aura. |
| `igniteOnHit` | flag | `true` | Whether melee hits set the target on fire. |
| `deathBurst` | flag | `true` | Whether it explodes into fire on death. |
| `deathFireBlocks` | flag | `true` | Whether the death burst places fire on the ground. |

### Tainted Skeleton

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `explosionRadius` | number | `1.5` | Radius (blocks) of its detonation. |
| `shrapnelCount` | number | `14` | Number of bone-shard projectiles thrown on detonation. |
| `destroyBlocks` | flag | `false` | Whether its explosion damages terrain. |

### Bloody Bones

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `maxResurrects` | number | `3` | How many times it can rise again after being downed. |
| `downedTicks` | number | `100` | Ticks it lies as a pile of bones before resurrecting (~5 s). |
| `reviveHealthPct` | number | `0.5` | Fraction (0.0–1.0) of max health restored on each revive. |
| `selfResurrect` | flag | `true` | Enables the self-resurrection mechanic. |

### Bloater

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `cloudRadius` | number | `3.0` | Radius (blocks) of the toxic cloud released on burst. |
| `cloudDuration` | number | `160` | Ticks the cloud persists (~8 s). |
| `poisonDuration` | number | `100` | Ticks of Poison applied on contact (~5 s). |
| `poisonAmplifier` | number | `0` | Poison level minus one (`0` = Poison I). |
| `burstOnDeath` | flag | `true` | Whether it bursts into a toxic cloud on death. |
| `hunger` | flag | `true` | Whether contact also applies Hunger. |
| `nausea` | flag | `true` | Whether contact also applies Nausea. |
| `launchArms` | flag | `true` | Whether a couple of arms tumble loose on death (cosmetic). |
| `armCount` | number | `2` | How many arms are flung loose on death. |

### Grave Zombie

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `detectRange` | number | `16.0` | Blocks — how far a dormant (burrowed) zombie can sense a player worth surfacing for. |
| `ambushMinRadius` | number | `2.0` | Minimum blocks from the target it will surface — keeps it from popping up on top of you. |
| `ambushMaxRadius` | number | `6.0` | Maximum blocks from the target it will surface. |
| `surfaceTicks` | number | `50` | Ticks of "digging up" telegraph (arms thrust up, fanning down to the normal shamble, dirt kicked up throughout) before it re-enables AI and attacks (~2.5 s). |
| `reburrowTicks` | number | `50` | Ticks of "digging down" telegraph (reverse of the above) before it vanishes (~2.5 s). |
| `loseSightTicks` | number | `100` | Ticks with no target or no line of sight to it before it gives up and reburrows (~5 s). |
| `ambush` | flag | `true` | Master switch for the whole burrow mechanic. `false` makes it spawn as a plain, always-visible zombie. |

Spawns fully invisible and AI-off (burrowed), teleporting only while still in this state. It periodically
scans for the nearest non-creative, non-spectator player (a creative-mode player is never a valid ambush
target, so it stays buried rather than surface for someone who isn't actually playing) and, once one is
found:
- if already within `ambushMaxRadius` of them, it just surfaces right where it's buried — no need to
  relocate somewhere it's already close enough to ambush from;
- otherwise it teleports — while still invisible, so nothing is seen sliding across the screen — to a
  clear spot within `[ambushMinRadius, ambushMaxRadius]` of them, which must be actual diggable ground
  (`minecraft:dirt` — dirt/grass/podzol/coarse dirt/mycelium/rooted dirt; never stone or other terrain).
  As a side effect this makes it a de facto surface mob, since dirt is rare deep underground. Natural
  biome spawning is gated the same way (DD's `checkGraveZombieSpawnRules`).

It then plays a dirt-burst pop, becomes visible, and spends `surfaceTicks` visibly digging itself out
(arms thrust straight up, fanning down to the normal shamble as it emerges, a shudder throughout, and a
steady trickle of dirt particles kicked up at its feet) before re-enabling AI and attacking. If it goes
`loseSightTicks` without seeing its target, it plays the same telegraph in reverse over `reburrowTicks`
(shamble to arms-up, shuddering, kicking up dirt) and sinks back into the ground, returning to scanning
rather than chasing openly — this also immediately extinguishes any fire it caught while active in
daylight, so a burning zombie can always finish reburrowing rather than being stuck re-interrupting
itself every fire tick. Being struck always surfaces it immediately in place (no reposition, and skips
straight to the animation) — a disguise shouldn't feel unresponsive, and (fire excepted — see above) this
works regardless of the attacker's game mode, so a creative-mode player can still preview the animation
by hitting it.

**Structure-placed graves**: call vanilla's own `Mob#restrictTo(BlockPos, int)` on a spawned instance
(the same mechanism villagers/iron golems use to stay near home — not a `gmm:mob_config` key, since it's
per-instance, not per-mob) to anchor it to a specific grave. A restricted instance never relocates (it
always rises exactly where it's buried, ignoring `ambushMinRadius`/`ambushMaxRadius`) and never despawns,
so a mapmaker or structure-placement feature can hand-place a graveyard of zombies that rise from their
own graves. The restriction is saved/restored across reload (vanilla `Mob` doesn't persist it itself).

### Wight

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `wither` | flag | `true` | Master switch for the life-drain bite. `false` disables the max-health debuff entirely (lifesteal still works). |
| `witherDuration` | number | `200` | Ticks the Withered debuff lasts before decaying, refreshed on every landed hit (~10 s). |
| `maxWitherStacks` | number | `5` | Cap on stacks (each stack is -2 max HP; full stacks = -10 HP). |
| `lifesteal` | number | `0.5` | Fraction of the damage it deals that it heals itself for. |
| `summonChargeTime` | number | `60` | Ticks the Summon cast takes to go off once it starts (~3 s). |
| `summonCooldownTime` | number | `600` | Ticks after a Summon cast before it can cast again (~30 s). |
| `summonSpawnRadius` | number | `2.5` | Blocks from the Wight the conjured thrall lands. |
| `enthrallChargeTime` | number | `100` | Ticks the Enthrall cast takes to go off once it starts (~5 s). |
| `enthrallCooldownTime` | number | `600` | Ticks after an Enthrall cast before it can cast again (~30 s). |
| `enthrallRange` | number | `16.0` | Blocks around the Wight it searches for an Enthrall candidate. |
| `maxThralls` | number | `3` | Shared cap on live thralls between Summon and Enthrall combined. |
| `shieldProbability` | number | `0.35` | Melee-rolled Wights only — 0.0–1.0 chance it also carries a shield (see [Shield Blocking](#shield-blocking--shared)). A bow-rolled Wight never rolls one. |
| `shieldBlocking` / `shieldBlockRange` / `shieldBlockCooldown` / `shieldMaxBlockTicks` | — | see [Shield Blocking](#shield-blocking--shared) | Same shared keys as every other shield-carrying mob. |

Weapon (sword or bow) is drawn from the `gmm:wight/weapons` item tag at spawn (gmm ships iron sword,
stone sword, and bow as defaults); holding a bow flips it onto ranged AI (`reassessWeaponGoal()`, the
same melee/ranged switch `BowSkeleton` uses), otherwise it fights in melee.

Every landed hit applies a stacking, temporary max-health reduction (the `gmm:withered` status effect)
to the target and heals the Wight for `lifesteal` of the damage dealt.

Alongside combat it runs two independent, continuously-cast abilities -- the same shape Beholder uses
for its own Enthrall + minion-summon kit, each gated by its own charge time and cooldown, sharing one
`maxThralls` cap:
- **Summon** (`SummonThrallGoal`) — while it has a target, casts over `summonChargeTime` and then
  conjures a fresh mob from the `gmm:wight/summon_allies` entity-type tag (ships `minecraft:zombie`)
  within `summonSpawnRadius` of itself, then stamps it a permanent thrall the same way Enthrall does;
  or
- **Enthrall** (`EnthrallGoal`) — casts over `enthrallChargeTime` on the nearest unowned, alive mob
  within `enthrallRange` matching the `gmm:wight/enthrall_candidates` entity-type tag (ships
  `minecraft:zombie`), dominating it into a permanent thrall directly (`Ownership.enthrall`).

Both tags are additive — a consumer can add its own zombie-family mobs to either without touching
Wight's code. Neither goal can start a new cast once `maxThralls` live thralls are already out (see
[Ownership & Thrall](#ownership--thrall)).

Also spawns with an escort (see [Companion Spawning](#companion-spawning--shared) above), from
`gmm:wight/companions` (empty by default) — distinct from the two thrall tags above, which are
combat-time abilities, not a spawn-time escort. A lone Wight is an easy-to-kite caster otherwise; the
guard makes the encounter read as an actual undead leader.

### Bodak

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `deathGaze` | flag | `true` | Master switch for Death Gaze entirely. |
| `gazeRange` | number | `8.0` | Blocks a player can be within to charge/trigger Death Gaze. |
| `gazeChargeTicks` | number | `60` | Ticks of continuous looking required for Death Gaze to fully charge (~3 s). |
| `gazeCooldownTicks` | number | `100` | Ticks after a Death Gaze fires before it can start charging again (~5 s). |
| `gazeDamage` | number | `14.0` | Flat damage on a full-charge Death Gaze (non-near-lethal roll). |
| `nearLethalChance` | number | `0.2` | Odds a full-charge Death Gaze rolls the near-lethal branch instead of flat damage. |
| `gazeConeDegrees` | number | `20.0` | Half-angle of the "looking at it" detection cone. |
| `nearLethalGazeAllowKill` | flag | `false` | If `true`, the near-lethal branch calls a true kill (bypasses `hurt()`/totem) instead of clamping to 1 HP. |
| `sunBonusDamage` | number | `2.0` | Extra instant damage on top of the normal sunburn tick. |
| `sunPanic` | flag | `true` | Master switch for the sunlight movement-speed burst while on fire. |
| `sunPanicSpeedBoost` | number | `0.12` | Additive `MOVEMENT_SPEED` bonus while panicking in sunlight. |
| `auraOfAnnihilation` | flag | `true` | Master switch for the Aura of Annihilation proximity damage (folded into the Death Gaze windup, see below). |
| `auraRadius` | number | `3.0` | Blocks around the Bodak the aura's damage/ring telegraph reaches. |
| `auraDamage` | number | `1.0` | Damage per pulse at full gaze charge (scales down linearly with lower charge). |
| `auraIntervalTicks` | number | `20` | Ticks between aura damage pulses while a charge is building (~1 s). |
| `jerkMinAngleDegrees` | number | `6.0` | Head-roll telegraph angle at zero gaze charge. |
| `jerkMaxAngleDegrees` | number | `12.0` | Head-roll telegraph angle at full gaze charge. |
| `jerkPeriodTicks` | number | `16` | Fixed cadence (not charge-scaled) the head-roll snaps back and forth on. |
| `spellChargeTime` | number | `50` | Ticks the Withering Gaze cast takes to go off once it starts (~2.5 s). |
| `spellMinRange` | number | `4.0` | Minimum blocks from the target before Withering Gaze will fire (melee handles anything closer). |
| `spellCooldownTime` | number | `100` | Ticks after a Withering Gaze cast before it can start charging again (~5 s). |

A nearby (non-creative, non-spectator) player who keeps looking at the Bodak within `gazeRange` charges
Death Gaze over `gazeChargeTicks`; the charge decays gradually (not a hard reset) when they look away,
break line of sight, leave range, or wear a `gmm:bodak/gaze_ward`-tagged helmet (carved pumpkin by
default). On full charge it deals `gazeDamage`, or — on the `nearLethalChance` roll — drops the target
to 1 HP (or a true kill if `nearLethalGazeAllowKill` is set), then goes on `gazeCooldownTicks` cooldown.

**Aura of Annihilation** is not an independent ability — it's folded directly into the Death Gaze windup
above. While a charge is building (`getGazeCharge() > 0`), any non-warded player within `auraRadius`
takes `auraDamage` scaled by the current charge (0..1) every `auraIntervalTicks`, telegraphed client-side
by the same black smoke used at the mouth/eyes now also rising from the ground in a ring at `auraRadius`
— the ring is a fixed radius (not charge-scaled) so it's always an honest boundary cue, only its density
increases with charge. It's never active outside a Death Gaze charge window.

Sunlight deals `sunBonusDamage` on top of the normal sunburn tick, and while on fire the Bodak gets a
`sunPanicSpeedBoost` movement-speed burst (riding the existing flee-sunlight pathing) if `sunPanic` is
enabled. Withering Gaze (`spellChargeTime`/`spellMinRange`/`spellCooldownTime`) is the ranged companion
to melee-range Death Gaze — a plain damage bolt with no look-direction requirement, gated to not fire
point-blank.

### Gelatinous Cube

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `size` | number | `1.0` | Scales its hitbox and render size. Applied once at spawn (`finalizeSpawn`), synced to the client, and persisted across save/reload — changing the config only affects newly spawned cubes. Must be > 0 (a non-positive value falls back to `1.0`). |
| `holdDuration` | number | `20` | Ticks of `gmm:paralyzed` (a genuine full-movement root, not Slowness) applied on hit (~1 s) — the actual "held" window. `0` disables the hold, leaving only the instant velocity-zero + Slowness below. |
| `slownessDuration` | number | `100` | Ticks of Slowness applied on a successful hit (~5 s) — outlasts `holdDuration`, so the target reads as "wriggling free" (slowed, not stuck) once the hold expires. |
| `slownessAmplifier` | number | `1` | Slowness level minus one (`1` = Slowness II). |
| `acidDuration` | number | `60` | Ticks of Poison (standing in for an acid DoT) applied on hit (~3 s). |
| `acidAmplifier` | number | `0` | Poison level minus one (`0` = Poison I). |
| `corrosion` | number | `8` | Durability stripped from one random equipped item on hit (conservative — half Acid Skeleton's). |
| `attackCooldown` | number | `40` | Minimum ticks between actual hits (~2 s). Vanilla `MeleeAttackGoal` still swings/attempts every 20 ticks internally; an attempt inside this cooldown is a no-op (no damage, no engulf). |
| `engulf` | flag | `true` | Master switch for the on-hit "engulf": instant velocity-zero + brief `gmm:paralyzed` hold + lingering Slowness + acid DoT. |
| `corrodeGear` | flag | `true` | Whether hits also nibble a random equipped item's durability, independent of `engulf`. |

### Ochre Jelly

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `fireDamageMultiplier` | number | `1.5` | Damage multiplier applied when hurt by fire — its one weakness, and it never triggers a split. |
| `maxSplits` | number | `2` | How many times a single jelly (read at spawn) is allowed to trigger a split. A jelly spawned *by* a split always starts at 0 and can never split itself, so growth is linear, not exponential: one jelly caps out at `1 + maxSplits` total (default: up to 3). |
| `splitHealthFraction` | number | `0.75` | Fraction of the splitting jelly's max health the new (full-size) jelly spawns with (floored at 4). |
| `attackCooldown` | number | `40` | Same purpose as Gelatinous Cube's — throttles actual hits below vanilla `MeleeAttackGoal`'s 20-tick attempt cadence. |
| `split` | flag | `true` | Master switch for the whole split mechanic. |

Splitting only triggers on a direct melee strike (sword, axe, shovel, bare fist, etc.) — arrows,
explosions, and magic (spells/potions) never trigger it, though they still damage the jelly normally
(fire additionally gets the bonus-damage multiplier above).

### Black Pudding

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `tendrilLash` | flag | `true` | Gives an adult the longer reach below. |
| `reachBonus` | number | `1.0` | Extra blocks of reach. |
| `attackCooldown` | number | `30` | Fewest ticks between hits. |
| `split` | flag | `true` | Master switch for splitting. |
| `maxSplits` | number | `1` | How many times each pudding can split. |
| `maxGeneration` | number | `3` | How many generations of puddings there can be. |
| `splitHealthFraction` | number | `0.5` | Fraction of max health a new pudding spawns with. |

### Gray Ooze

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `corrosion` | number | `40` | Durability stripped from one random equipped item on hit — much heavier than Acid Skeleton/Gelatinous Cube's incidental nibble, since here it's the whole attack. |
| `attackCooldown` | number | `60` | Minimum ticks between attacks (~3 s) — slower than the other oozes' 40, a single heavy deliberate strike rather than a flurry. |
| `revealRange` | number | `3.0` | Blocks — a player within this range (or the ooze already having a target) starts the reveal transition. |
| `quietTicks` | number | `100` | Ticks with nobody nearby and no target before it starts re-hiding (~5 s). |
| `camouflage` | flag | `true` | Master switch for the whole disguise mechanic. `false` makes it permanently revealed/active (a plain ambush-less corrosion ooze). |

Its attack deals **zero HP damage** — `doHurtTarget` never calls `target.hurt(...)` at all, only the
gear corrosion above. Since that means no vanilla hurt sound/red-flash ever happens, a successful
corrosion hit gets its own feedback instead: a stone-break sound plus a burst of stone-crumble
particles at the target, so it's obvious something happened even though no damage numbers appear.

While hidden it's squashed to barely poke above the ground (less than a pressure plate), textured with
an actual crop of vanilla's `stone.png` (not a recolor), and its facing is snapped to the nearest
cardinal direction (0/90/180/270) — a real placed block is always axis-aligned, so this matters for the
illusion. It reveals the instant it's struck (immediately, not gradually) or a player comes within
`revealRange`; after `quietTicks` of no one nearby and no target it re-hides (and re-squares its
facing).

### Winged Humanoids (Gargoyle, Margoyle)

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `landProximity` | number | `2.0` | Distance (blocks) to a target at which the flyer decides to land and fight on the ground. |

### Skeleton Warrior

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `shieldProbability` | number | `0.35` | 0.0–1.0 chance a spawn is armed with a shield (see [Shield Blocking](#shield-blocking--shared)) on top of its always-rolled weapon/armor. |
| `shieldBlocking` / `shieldBlockRange` / `shieldBlockCooldown` / `shieldMaxBlockTicks` | — | see [Shield Blocking](#shield-blocking--shared) | Only relevant if the shield roll above succeeds. |

### Skeleton Champion

Provided by GMM as a "rally / spacing" elite skeleton — a pack leader that buffs nearby tagged allies
(see `gmm:skeleton_champion/rally_allies` in [TAGS.md](TAGS.md)) while stepping to the edge of its own
group so a player's sweep/AoE catches its minions, not it. Registered end-to-end in the reference
Dungeon Denizens set (dedicated Blockbench rig, `ItemInHandLayer` for its tag-rolled weapon —
`gmm:skeleton_champion/weapons`, diamond/netherite by default — plus a 1.2x visual/hitbox scale to
read as physically bigger than the rank-and-file skeletons it leads). Its armor is baked into the rig
texture rather than equipped `ArmorItem`s, so the damage reduction is a flat attribute instead:
`ARMOR 15.0` / `ARMOR_TOUGHNESS 0.0`, matching a full vanilla iron armor set. Always carries a shield
too (`gmm:skeleton_champion/shields`, vanilla shield by default) — no probability roll, unlike Skeleton
Warrior/Wight; see [Shield Blocking](#shield-blocking--shared).

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `avoidCrowd` | flag | `true` | Enables crowd-spacing behavior (spreads out from allies). |
| `crowdRadius` | number | `4.0` | Radius (blocks) within which nearby allies count as "crowding." |
| `minCrowd` | number | `2` | How many nearby allies trigger the spacing move. |
| `spacingMaxTargetDistance` | number | `12.0` | It only bothers spacing out while within this distance of its target. |
| `rally` | flag | `true` | Enables the rally buff to nearby allies. |
| `rallyRange` | number | `8.0` | Radius (blocks) of the rally effect. |
| `rallyInterval` | number | `200` | Ticks between rally pulses (~10s — raised from an original `60` that re-triggered the war-cry burst every 3s, reading as constant spam rather than a periodic rally). |
| `rallyDuration` | number | `240` | Ticks the rally buff lasts (kept longer than the interval so a held pack stays continuously buffed without flicker). |
| `shieldBlocking` / `shieldBlockRange` / `shieldBlockCooldown` / `shieldMaxBlockTicks` | — | see [Shield Blocking](#shield-blocking--shared) | Same shared keys as every other shield-carrying mob. |

### Mimic (Chest Mimic, Barrel Mimic)

Reads no `properties`/`flags` keys — the ambush timing and reveal transition are fixed, not
config-driven. It spawns fully closed, centered and cardinal-facing in its block (a real placed chest/
barrel is always axis-aligned and block-centered), and stays completely motionless — every AI goal,
including idle look-around, is gated off — until a player either hits it or right-clicks it as if it
were the container it's disguised as. That trigger is instant (no delay in reacting), but the lid then
plays out a roughly 1-second opening animation rather than snapping straight to fully open.

Any consumer can give an individual spawned Mimic its own loot table via
`mimic.setLootTable(ResourceLocation)`, overriding the entity type's normally-registered
(`data/<namespace>/loot_tables/entities/<id>.json`) one — useful when the same Mimic class is meant to
represent multiple loot rarities or skins depending on what it replaced.

### Shrieker

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `alertRange` | number | `6.0` | Blocks — proximity that triggers detection of a nearby player. |
| `broadcastRange` | number | `16.0` | Blocks — how far the alert pulse reaches to call in GMM allies (deliberately separate from `alertRange`: how close a player must get vs. how far the alarm carries are different questions). |
| `alertCooldownTicks` | number | `200` | Minimum ticks between pulses (~10 s). |
| `maxAlerts` | number | `-1` | Lifetime pulse cap. Negative = unlimited (the default — a permanent dungeon alarm should keep alarming unless explicitly capped). |
| `swayDurationTicks` | number | `40` | Ticks the stalk-sway + spore-puff visual tell plays per pulse (~2 s). |
| `darknessSeconds` | number | `5` | Seconds the darkness effect lasts on whoever triggered the alert. |
| `darknessOpacity` | number | `0.92` | 0..1 fraction — the capped screen-darkening opacity (never a true blackout, unlike vanilla `MobEffects.DARKNESS`, which has no partial-intensity control at all). Encoded into the applied effect's amplifier so the client-side overlay can decode it without GMM needing to know any consumer's config namespace. |
| `alertsAllies` | flag | `true` | Whether the pulse calls in nearby GMM allies at all. `false` makes it pure atmosphere/telegraph with no mechanical effect. |

Permanently rooted (`setNoAi(true)` at spawn) — it never moves, never fights, and has no goals at all;
the whole alert cycle runs from an overridden `tick()` instead of the usual goal/AI systems. Periodically
scans for the nearest non-creative/non-spectator player within `alertRange` and, subject to
`alertCooldownTicks` and `maxAlerts`, pulses: alerts nearby GMM allies (any mob whose `EntityType` is in
the consumer-populated `gmm:shrieker/allies` tag) to the intruder, applies the capped darkness, and plays
vanilla's own Sculk Shrieker shriek sound. `maxAlerts`' running count is saved/restored across reload.

### Violet Fungus

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `lashRange` | number | `3.0` | Blocks — reach of the lash attack, a bit past vanilla melee reach. |
| `lashCooldownTicks` | number | `30` | Minimum ticks between lashes (~1.5 s). |
| `witherDurationTicks` | number | `100` | Ticks the anti-heal `withered` stack lasts per hit (~5 s). |
| `maxWitherStacks` | number | `2` | Cap on stacked `withered` amplifier levels — kept low so it reads as "a weak tick," not Wight's own harsher drain. |
| `appliesWither` | flag | `true` | Whether a landed lash applies the anti-heal tick at all. |

Permanently rooted like Shrieker, but it actually fights: every `lashCooldownTicks` it scans for the
nearest non-creative/non-spectator player within `lashRange` and, if one is in range, attacks it directly
(bypassing the goal system entirely, since a rooted mob has no `MeleeAttackGoal` equivalent to drive it).
A landed hit applies the shared `gmm:withered` effect (Wight's own max-HP-drain effect, reused as-is with
weaker defaults) and draws a green particle-streak reach telegraph.

### Wood Golem

Neutral by default — a golem is a *protector*, not an intrinsically hostile monster the way a zombie or
skeleton is, so who it fights is entirely a deployment decision.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `attacksMonsters` | flag | `true` | Targets whatever matches `gmm:category/hostile_monsters` (see [TAGS.md](TAGS.md#category-tags-cross-cutting-not-per-mob)) — a shared, cross-cutting tag, so a consumer never has to enumerate a monster roster just to make a golem defend its post. |
| `attacksPlayers` | flag | `false` | Whether it's hostile to players at all. A separate binary toggle rather than a tag entry — unlike monster hostility, this isn't really a "which type" question. |

Both are independent — a golem can be set to guard against monsters only, players only, both, or
neither (a purely decorative/summoned-ally instance). Treasure2's original also hardcoded Iron Golem
hostility ("the other faction's golem"); that's gone entirely — iron golems aren't in the default
hostile-monsters tag, so golems no longer fight each other out of the box.

### Canines (Dire Wolf, Hellhound, Winter Wolf)

All three read these, and the [companion](#companion-spawning--shared) keys. The Hellhound and Winter Wolf also
read the [breath](#breath-weapons--shared) keys.

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `howl` | flag | `true` | Whether it howls and calls its pack (`gmm:<mob>/pack`) onto its target. |
| `howlRange` | number | `16.0` | Blocks the call carries. |
| `howlCooldown` | number | `200` | Ticks between howls. Only the sound waits: the pack is always called. |
| `packTactics` | flag | `true` | Whether it bites harder with a pack mate beside its target. |
| `packTacticsRange` | number | `3.0` | How close (blocks) the pack mate has to be. |
| `packTacticsMultiplier` | number | `1.25` | Damage multiplier for that bite. |
| `ramRetaliation` | flag | `true` | Whether it turns on whoever rams it with damage that normally angers nobody. |

**Dire Wolf**

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `prone` | flag | `true` | Whether a bite can knock its target down. |
| `proneChance` | number | `0.3` | 0.0–1.0 chance that it does. |
| `proneTicks` | number | `20` | Ticks the target is held. |
| `proneCooldown` | number | `100` | Ticks before the same wolf can do it again. |

**Hellhound**

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `breathFireSeconds` | number | `4` | Seconds its breath sets a victim alight. |

**Winter Wolf**

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `breathSlowTicks` | number | `100` | Ticks of Slowness from its breath. |
| `breathSlowAmplifier` | number | `1` | Slowness level minus one (`1` = Slowness II). |
| `breathFreezeTicks` | number | `140` | Ticks of powder-snow freezing. |

### Blink Dog

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `blink` | flag | `true` | Whether it can teleport. |
| `blinkRange` | number | `8.0` | Farthest it blinks, in blocks. |
| `blinkCooldown` | number | `100` | Ticks between blinks. |
| `blinkAwayHealth` | number | `0.35` | Fraction of its health below which a hit makes it blink away. |
| `foodChance` | number | `0.333` | 0.0–1.0 chance that a piece of meat wins it over. |
| `friendshipChance` | number | `0.333` | 0.0–1.0 chance that killing a monster near a wild one wins it over. The mod has to pass the kill on. |
| `friendshipRange` | number | `16.0` | How near (blocks) the kill has to be. |

### Ember Hound

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `igniteOnHit` | flag | `true` | Whether its bite sets the target alight. |
| `meleeFireSeconds` | number | `4` | Seconds of fire from a bite. |
| `fireForm` | flag | `true` | Whether hitting it in melee sets the attacker alight. |
| `fireFormSeconds` | number | `3` | Seconds of fire for that. |
| `stoked` | flag | `true` | Whether fire and lava heal it. |
| `stokeHeal` | number | `1.0` | Health per heal. |
| `stokeInterval` | number | `20` | Ticks between heals. |
| `doused` | flag | `true` | Whether water douses it. |
| `wetDousedTicks` | number | `100` | Ticks doused by water or rain. |
| `splashDousedTicks` | number | `200` | Ticks doused by a splash water bottle. |
| `dousedSlow` | number | `0.3` | Fraction of its speed lost while doused. |
| `hurtByWater` | flag | `false` | `true` makes water hurt it, as it does a Blaze. |

### Mages (Brown, Red, Black)

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `spellChargeTime` | number | `65` | Ticks to charge a spell. Red Mage `70`, Black Mage `60`. |
| `spellCooldown` | number | `40` | Ticks between spells. Black Mage `30`. |
| `interruptible` | flag | `true` | Whether a melee hit breaks the spell it is casting. |
| `summon` | flag | `true` | Whether it summons its mephit. |
| `summonChargeTime` | number | `40` | Ticks to charge the summoning. |
| `summonCooldown` | number | `2400` | Ticks before it can summon again. |

**Black Mage**

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `harmDamage` | number | `8.0` | Damage of its own, stronger Harm. |
| `harmWither` | number | `2` | Hearts of maximum health that one hit takes. |
| `harmMaxWither` | number | `4` | Most hearts it can take. |
| `harmWitherTicks` | number | `400` | Ticks before they come back. |
| `blink` | flag | `true` | Whether it blinks away when crowded. |
| `blinkTrigger` | number | `4.0` | How close (blocks) is too close. |
| `blinkRange` | number | `8.0` | Farthest it blinks, in blocks. |
| `blinkCooldown` | number | `160` | Ticks between blinks. |

### Mephits (Magma, Mud, Smoke)

All three read the [breath](#breath-weapons--shared) keys. A summoned one also reads `summonLifespan` (see
[Summoned mobs](#summoned-mobs)). `movementSpeed` is their flying speed too.

| Key | Mob | Kind | Default | What it does |
|-----|-----|------|---------|--------------|
| `burst` | All | flag | `true` | Whether it bursts when it dies. |
| `burstRadius` | All | number | `2.0` | Radius (blocks) of the burst. Smoke Mephit `2.5`. |
| `breathFireSeconds` | Magma | number | `2` | Seconds its breath sets a victim alight. |
| `burstDamage` | Magma | number | `3.0` | Damage of the burst. |
| `burstFireSeconds` | Magma | number | `2` | Seconds the burst sets a victim alight. |
| `breathSlowTicks` | Mud | number | `60` | Ticks of Slowness from its breath. |
| `breathSlowAmplifier` | Mud | number | `2` | Slowness level minus one (`2` = Slowness III). |
| `burstSlowTicks` | Mud | number | `40` | Ticks of Slowness from the burst. |
| `burstSlowAmplifier` | Mud | number | `1` | Slowness level minus one. |
| `breathBlindTicks` | Smoke | number | `60` | Ticks of Blindness from its breath. |
| `burstBlindTicks` | Smoke | number | `40` | Ticks of Blindness from the burst. |

### Kobold

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `braveAllies` | number | `2` | How many allies (`gmm:kobold/allies`) close by make it brave. |
| `braveRange` | number | `10.0` | How close (blocks) they have to be. |
| `fetchPack` | flag | `true` | Whether a lone one runs to fetch others. |
| `fetchRange` | number | `24.0` | Blocks it looks for them. |
| `packTactics` | flag | `true` | Whether it hits harder with an ally beside its target. |
| `packTacticsRange` | number | `3.0` | How close (blocks) that ally has to be. |
| `packTacticsMultiplier` | number | `1.5` | Damage multiplier for that hit. |
| `slingerProbability` | number | `0.33` | 0.0–1.0 chance it spawns as a slinger, who always hangs back. |

### Leech and Giant Leech

One class, registered twice. Which defaults apply goes by the registered size.

| Key | Kind | Leech | Giant Leech | What it does |
|-----|------|-------|-------------|--------------|
| `maxAttached` | number | `5` | `1` | Most of its kind on one player. |
| `ignoresArmor` | flag | `false` | `true` | Whether leggings can stop it latching on. |
| `armorThreshold` | number | `5.0` | `5.0` | Armor points the leggings need (iron is 5). |
| `armorBounceChance` | number | `0.8` | `0.8` | 0.0–1.0 chance that they stop it. |
| `ripDamage` | number | `2.0` | `6.0` | Health lost by ripping it off. |
| `feedTicks` | number | `1200` | `1800` | Ticks until it is full and drops off. |
| `satedTicks` | number | `1200` | `1200` | Ticks a full one leaves players alone. |
| `reattachCooldown` | number | `100` | `100` | Ticks before one that was pulled off can try again. |
| `drainAmount` | number | `0.0` | `1.0` | Health drained each time. |
| `drainInterval` | number | `80` | `80` | Ticks between drains. |
| `slows` | flag | `false` | `true` | Whether it slows its victim. |

### Beetles (Giant, Fire, Bombardier)

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `shell` | flag | `true` | Whether the shell protects its front. |
| `shellDamage` | number | `0.25` | Fraction of the damage that gets through. |
| `shellAngle` | number | `120.0` | Degrees across the front that it covers. |
| `turnSpeed` | number | `5.0` | Degrees it can turn in a tick. |

The Bombardier Beetle's spray uses the [breath](#breath-weapons--shared) keys.

**Fire Beetle**

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `flare` | flag | `true` | Whether it flares when hurt. |
| `flareHealth` | number | `1.0` | Fraction of its health below which a hit sets it off. |
| `flareDelay` | number | `20` | Ticks of warning. |
| `flareRadius` | number | `2.0` | Radius (blocks) of the burst. |
| `flareDamage` | number | `0.0` | Damage, on top of the burning. |
| `flareFireSeconds` | number | `3.0` | Seconds it sets a victim alight. |

### Giant Centipede

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `poison` | flag | `true` | Whether its bite poisons. |
| `poisonTicks` | number | `140` | Ticks of Poison. |
| `poisonAmplifier` | number | `0` | Poison level minus one. |
| `paralysis` | flag | `true` | Whether it paralyzes a poisoned target that is nearly dead. |
| `paralysisHealth` | number | `2.0` | Health at or below which it does. |
| `paralysisTicks` | number | `40` | Ticks the target is held. |

### Giant Cockroach

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `lightFear` | flag | `true` | Whether a held light (`gmm:giant_cockroach/repellents`) keeps it off its holder's front. |
| `lightRange` | number | `5.0` | Blocks within which it minds the light. |
| `lightEntitiesScatter` | flag | `true` | Whether glowing creatures (`gmm:giant_cockroach/lights`) scatter even the hunting ones. |
| `angerTicks` | number | `80` | Ticks it forgets the light after being hit. |

### Stirge

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `roost` | flag | `true` | Whether it hangs under ceilings. |
| `roostRange` | number | `8.0` | Blocks at which it drops on a player. |
| `maxAttached` | number | `3` | Most of them on one victim. |
| `drainDamage` | number | `1.0` | Health drunk each time. |
| `drainInterval` | number | `20` | Ticks between drinks. |
| `drainTotal` | number | `4.0` | Health it drinks before it is full. |
| `satedTicks` | number | `1200` | Ticks a full one leaves players alone. |
| `swatSwings` | number | `2` | Arm swings that knock it off. |
| `stunTicks` | number | `20` | Ticks it lies stunned after that. |

### Carrion Crawler

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `lash` | flag | `true` | Whether it lashes out with its tentacles. |
| `lashWindup` | number | `20` | Ticks it stays reared up first. |
| `lashCooldown` | number | `100` | Ticks between lashes. |
| `lashRange` | number | `2.5` | Reach of the lash in blocks. |
| `lashAngle` | number | `35.0` | Degrees either side of the aim. |
| `lashDamage` | number | `1.0` | Damage of the lash. |
| `paralysisTicks` | number | `40` | Ticks the victim is held. |
| `paralysisImmunity` | number | `120` | Ticks after that in which no crawler can hold them again. |
| `lightDraw` | number | `1.5` | How much further it notices a player holding a light (`gmm:carrion_crawler/lures`). |

---

## Spell / projectile settings

GMM's spell projectiles are themselves registered entities, so they take their own `gmm/mob_config` entries keyed by the projectile id. Values scale the caster's magic without touching the caster mob.

| Projectile (DD id) | Key | Kind | Default | What it does |
|--------------------|-----|------|---------|--------------|
| Disintegrate (`disintegrate`) | `damage` | number | `8.0` | Impact damage. |
| Firespout (`firespout`) | `maxHeight` | number | `5.0` | Max height (blocks) the spout rises. |
| Firespout (`firespout`) | `damage` | number | `6.0` | Impact damage. |
| Firespout (`firespout`) | `explosionRadius` | number | `1.0` | Radius of the terminal explosion. |
| Harm (`harm`) | `damage` | number | `6.0` | Impact damage. |
| Paralysis / Slow (`slow`) | `damage` | number | `2.0` | Impact damage. |
| Paralysis / Slow (`slow`) | `duration` | number | `30` | Ticks of `gmm:paralyzed` (full movement root, not Slowness) applied on hit. |
| Dark Star (`dark_star`) | `damage` | number | `10.0` | Damage at the middle of the collapse. |
| Dark Star (`dark_star`) | `edgeDamage` | number | `0.5` | Fraction of that at the rim. |
| Dark Star (`dark_star`) | `blastRadius` | number | `3.0` | Radius (blocks) of the collapse. |
| Dark Star (`dark_star`) | `pullRadius` | number | `6.0` | Radius (blocks) of the pull. |
| Dark Star (`dark_star`) | `pull` | number | `0.07` | Strength of the pull at the middle. |
| Dark Star (`dark_star`) | `pullTicks` | number | `60` | Ticks it pulls. |
| Dark Star (`dark_star`) | `speed` | number | `0.3` | Blocks a tick. |
| Enervation (`enervation`) | `damage` | number | `2.0` | Damage per pulse. |
| Enervation (`enervation`) | `heal` | number | `0.5` | Fraction of the damage that heals the caster. |
| Enervation (`enervation`) | `interval` | number | `10` | Ticks of contact to a pulse. |
| Enervation (`enervation`) | `duration` | number | `80` | Ticks the beam lasts. |
| Enervation (`enervation`) | `range` | number | `14.0` | Reach in blocks. |
| Enervation (`enervation`) | `trackSpeed` | number | `0.22` | Blocks a tick it sweeps after its target. A walk is 0.22, a sprint 0.28. |
| Finger of Death (`finger_of_death`) | `damage` | number | `14.0` | Impact damage. Ignores armor. |
| Finger of Death (`finger_of_death`) | `chargeTime` | number | `100` | Ticks to charge, whoever casts it. |
| Finger of Death (`finger_of_death`) | `speed` | number | `1.6` | Blocks a tick. |
| Finger of Death (`finger_of_death`) | `lifetime` | number | `30` | Ticks it flies. |
| Fireball (`fireball`) | `damage` | number | `8.0` | Damage at the middle of the burst. |
| Fireball (`fireball`) | `edgeDamage` | number | `0.4` | Fraction of that at the rim. |
| Fireball (`fireball`) | `radius` | number | `2.5` | Radius (blocks) of the burst. |
| Fireball (`fireball`) | `fireSeconds` | number | `4` | Seconds it sets a victim alight. |
| Fireball (`fireball`) | `lightFires` | flag | `true` | Whether it leaves fires on the ground, where `mobGriefing` allows. |
| Fireball (`fireball`) | `speed` | number | `0.45` | Blocks a tick. |
| Fireball (`fireball`) | `lifetime` | number | `100` | Ticks it flies. |
| Firewall (`firewall_column`) | `columns` | number | `9` | Columns in the row, counting the gap. |
| Firewall (`firewall_column`) | `gap` | number | `2` | Columns left open. |
| Firewall (`firewall_column`) | `columnHeight` | number | `2.5` | Height in blocks. |
| Firewall (`firewall_column`) | `wallRange` | number | `16.0` | Blocks the row travels. |
| Firewall (`firewall_column`) | `speed` | number | `0.35` | Blocks a tick. |
| Firewall (`firewall_column`) | `damage` | number | `4.0` | Damage of a column passing through. |
| Firewall (`firewall_column`) | `fireSeconds` | number | `3` | Seconds it sets a victim alight. |
| Firewall (`firewall_column`) | `burstRadius` | number | `1.5` | Radius (blocks) when a column hits a wall. |
| Firewall (`firewall_column`) | `burstDamage` | number | `2.0` | Damage of that burst. |
| Magic Missile (`magic_missile`) | `damage` | number | `2.0` | Damage per dart. |
| Magic Missile (`magic_missile`) | `darts` | number | `3` | Darts per cast. |
| Magic Missile (`magic_missile`) | `speed` | number | `0.5` | Blocks a tick. |
| Magic Missile (`magic_missile`) | `turnRate` | number | `8.0` | Degrees a tick it can turn. |
| Magic Missile (`magic_missile`) | `lifetime` | number | `80` | Ticks it flies. |
| Ray of Frost (`ray_of_frost`) | `damage` | number | `3.0` | Impact damage. |
| Ray of Frost (`ray_of_frost`) | `slowLevel` | number | `2` | Slowness level (`2` = Slowness II). |
| Ray of Frost (`ray_of_frost`) | `slowTicks` | number | `40` | Ticks of Slowness. |
| Ray of Frost (`ray_of_frost`) | `speed` | number | `0.8` | Blocks a tick. |
| Ray of Frost (`ray_of_frost`) | `lifetime` | number | `40` | Ticks it flies. |
| Scorching Ray (`scorching_ray`) | `damage` | number | `2.0` | Damage per ray. |
| Scorching Ray (`scorching_ray`) | `rays` | number | `3` | Rays per cast. |
| Scorching Ray (`scorching_ray`) | `interval` | number | `10` | Ticks between rays. |
| Scorching Ray (`scorching_ray`) | `speed` | number | `0.9` | Blocks a tick. |
| Scorching Ray (`scorching_ray`) | `lifetime` | number | `40` | Ticks it flies. |
| Sling stone (`sling_stone`) | `damage` | number | `2.0` | Impact damage. |
| Sling stone (`sling_stone`) | `speed` | number | `0.8` | Blocks a tick, along the ground. |
| Spike Growth (`spike_growth`) | `damage` | number | `5.0` | Damage of the spikes. |
| Spike Growth (`spike_growth`) | `radius` | number | `1.5` | Radius (blocks) each spike hits. |
| Spike Growth (`spike_growth`) | `knockupHeight` | number | `2.0` | Blocks a victim is thrown up. |
| Spike Growth (`spike_growth`) | `telegraphTicks` | number | `40.0` | Ticks of warning. |
| Spike Growth (`spike_growth`) | `lingerTicks` | number | `30.0` | Ticks the spikes stay. |
| Spike Growth (`spike_growth`) | `riseTicks` | number | `6.0` | Ticks they take to rise. |
| Spike Growth (`spike_growth`) | `columnHeight` | number | `2.0` | Height in blocks. |
| Spike Growth (`spike_growth`) | `backOffset` | number | `1.5` | How far back (blocks) the two side spikes are. |
| Spike Growth (`spike_growth`) | `sideOffset` | number | `1.5` | How far to the side (blocks) they are. |
| Withering Gaze (`withering_gaze`) | `damage` | number | `8.0` | Impact damage. |

The ids are the ones Dungeon Denizens uses, or that GMM suggests; a mod can register a spell under another.
Disarm has no keys.

---

## Summoned mobs

Any mob summoned by another (via GMM's summon AI) reads one extra key from **its own** config entry:

| Key | Kind | Default | What it does |
|-----|------|---------|--------------|
| `summonLifespan` | number | `2400` | Ticks a summoned instance survives before expiring (~2 min). `3600` for one summoned by a mage. |

Set this in the summoned mob's file (e.g. the reinforcement skeleton), not the summoner's.

---

## Ownership & Thrall

Not a `gmm:mob_config` key block -- this is the AI/data system behind `SUMMONED`/`THRALL` ownership
(`mod.gottsch.forge.gmm.core.entity.ownership`), documented here since it has no other home. An "owner"
in GMM is always another **mob** (e.g. a Beholder), never a player -- there's no player-facing command UI.

- **`OwnershipType`**: `NONE` (default) · `REINFORCEMENT` (owner recorded, otherwise a normal permanent
  spawn) · `SUMMONED` (temporary conjuration with a `summonLifespan`, see above) · `THRALL` (permanent,
  obeys a standing order from its owner).
- **`ThrallOrder`** (THRALL only): `FOLLOW` (default -- stays near its owner, assists the owner's combat
  target) · `STAY` (holds its current position; still fights back if attacked, never wanders/approaches)
  · `GUARD` (holds a specific bound position, independent of the owner's own location) · `ATTACK`
  (one-shot: pursues a specific owner-designated target, then reverts to `FOLLOW` once that target is
  gone). Orders are issued in code via `Ownership.issueOrder`/`issueGuardOrder`/`issueAttackOrder` -- a
  consumer mob's own AI decides when to call these, there's no external trigger for it yet.
- **Becoming a THRALL**: `Ownership.enthrall(target, owner)` stamps ownership and, the first time a mob
  is enthralled, adds the reusable Thrall goals directly to its own `goalSelector`/`targetSelector` --
  this works on *any* `Mob`, not just GMM's own, so a vanilla mob (or another mod's) can be enthralled.
  Beholder's and Wight's `EnthrallGoal` (see their config entries above) cast this today.
- **The owner's thrall list**: any GMM mob that can enthrall (Beholder and Wight) tracks its own
  thralls as a persisted `List<UUID>` (`IGMMMonster#getThralls()`); `Ownership.getLiveThralls(owner)`
  resolves that list to live `Mob` references, pruning any UUID that no longer resolves (e.g. it died).

---

## Mobs with spawn-only config

These mobs read no `properties`/`flags` keys — their only tunable config is the universal `spawn` / `netherSpawn` block above. (Several are customized instead via `gmm:` tags — see [TAGS.md](TAGS.md).)

Winged Skeleton, Iron Skeleton, Magma Skeleton, Frost Skeleton, Headless, Rat, Alligator Gar, Animated Armor,
Animated Weapon, Minotaur, Stone Colossus. The [attribute overrides](#attribute-overrides-every-mob) work on these too.

---

## Full example

A complete Bloody Bones entry using every block, matching the shipped defaults:

```json
{
  "spawn": {
    "enabled": true,
    "minHeight": -64,
    "maxHeight": 319,
    "skyVisibility": "any",
    "requiresDarkness": true
  },
  "properties": {
    "maxResurrects": 3.0,
    "downedTicks": 100.0,
    "reviveHealthPct": 0.5
  },
  "flags": {
    "selfResurrect": true
  }
}
```

---

## See also

- **[TAGS.md](TAGS.md)** — the `gmm:` tag system (weapon/armor/food pools, ally-alert). Tags and mob config are complementary: tags control *what items/mobs* a monster uses; mob config controls *timings, ranges, and toggles*.
- **[README.md](../README.md#for-modpack-makers)** — overview of the data-driven design.
- GMM itself adds **no** content to your world; these values only take effect when a consuming mod (e.g. Dungeon Denizens) registers the monsters that read them.
