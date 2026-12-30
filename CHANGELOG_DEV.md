# Changelog for gottsch's Monster Manual (Forge 1.20.1)

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.3.0] - Unreleased

### Added
- 🧻 **Mummy** (`Mummy`, 0.7 x 1.95, 34 HP, 5 damage, undead) — its blows stop its victim healing.
  - New effect `gmm:mummy_rot`, set by `GMMMobEffects.rot(target, levels, maxLevels, ticks, source)`: each level takes half of all
    healing (`GMMMobEffects.healingLeft`, applied by `MummyRotEvents` on `LivingHealEvent`). Any mob's curse can use it.
    `rotLevel` (1), `rotMaxLevel` (1), `rotTicks` (300).
  - `minecraft:is_fire` damage counts `fireDamage` (1.5) times and sets it alight for `burnTime` (8 s). Alight, its blows burn
    for `burningTouchTime` (3 s; flag `burningTouch`). Mummies never fight each other unless one is a thrall.
  - `MummyModel` (64x64, layer `gmm:mummy#main`). Its texture is `mummy_wrapped.png`; the old `mummy.png` is still unused.
- 👑 **Mummy Lord** (`MummyLord extends Mummy`, 0.9 x 2.9, 100 HP, 8 damage) — a boss that raises mummies.
  - Set `MummyLord.spells`, usually `MummyLord.createSpells(graspingWrap, harm)`, and `MummyLord.servantType`. Without spells he raises nothing.
    `spellChargeTime` (35), `spellCooldown` (80).
  - Raising (flag `raise`): `raiseCount` (2), `maxServants` (4), `raiseChargeTime` (45), `raiseCooldown` (500), `servantLifespan` (-1).
  - `GraspingWrapSpell` (`StraightSpell`; size it 0.4 x 0.4): `damage` (4), `speed` (0.9), `lifetime` (14), `pull` (0.2). Cast from 4 blocks
    to as far as it reaches. New damage type `gmm:grasping_wrap`: armor and shields stop it. Drawn by `GraspingWrapRenderer`.
  - Rot to two levels; `fireDamage` (1.25). Never despawns unless the `despawn` flag (false) is set. No boss bar.
  - `MummyLordModel` (256x128, layer `gmm:mummy_lord#main`), drawn at 0.69 by `MummyLordRenderer`.
- ☠️ **Lich** (`Lich extends Mage`, 0.9 x 2.9, 120 HP, undead) and **Phylactery** (`Phylactery`, 0.55 x 0.8, 24 HP).
  - Set `Lich.spells`, usually `Lich.createSpells(...)`, `Lich.summonMobs` and `Lich.phylacteryType`. With no phylactery type it is mortal.
  - 20 ticks after it appears it takes the nearest phylactery within 32 blocks that belongs to no lich, or else hides one within
    `phylacteryRange` (16), out of sight if it can. `Lich#bindTo` binds one by hand. Structures can place both. Flag `phylactery` (true).
  - `die` leaves it alive as an untouchable heap for `reformTime` (300 ticks), then it stands up by the phylactery at `reformHealth`
    (0.5). Breaking the phylactery ends a fallen lich at once, and leaves a standing one mortal. Loot, XP and the death event come only
    with the real death. `/kill` and the void take it outright, and its phylactery.
  - `summonMin` (2), `summonMax` (3), `touchSlowTicks` (60), `spellChargeTime` (40), `spellCooldown` (25), and `BlinkAwayGoal`'s settings,
    with `blinkCooldown` 100 by default.
    Blows do not break its spells (`interruptible`, false here).
  - Every 10 ticks, unless it is casting, it turns on the nearest enemy within `closeRange` (5). With none that near it goes for the
    owner of a summoned target. Flag `switchTargets` (true).
  - It raises more every `summonCooldown` (700) ticks once fewer than `summonAgainBelow` (2) are left. Other mages still wait for all to fall.
  - `SoulBurstGoal` (new, for any `ICastingMob`): `burstEnemies` (2) within `burstTrigger` (4) set it off. After `burstWindup` (24) it hurts
    everyone within `burstRadius` (5) for `burstDamage` (6), throws them back and slows them for `burstSlowTicks` (60). `burstCooldown` (160),
    flag `burst` (true).
  - Tag `gmm:lich/allies` (entity types; empty): put the lich in it, and the dead it raises.
  - `LichModel` (256x128, layer `gmm:lich#main`, drawn at 0.8 by `LichRenderer`), `PhylacteryModel` (64x32, layer `gmm:phylactery#main`).
- `Mage`: `summon`, `startSummonCooldown`, `breakSpell`, `isKin` and `isInterruptibleByDefault` are now protected, for subclasses.
- `Mage`: `wantsSummon`, `summonWaitsForLoss` and `getDefaultSummonCooldown` can be overridden. `BlinkAwayGoal` takes a default cooldown.
- `FingeredArm`, taken out of `ShadowlordModel` for the Lich to share.
- `ShadowlordModel`: his arms swing further and faster as he walks.
- 👻 **Banshee** (`Banshee`, 0.6 x 1.95, 30 HP, claw 3, undead) — a wail that hurts and puts out torches.
  - `BreathAttackGoal` cone (8 blocks, 35 degrees either side, 40 ticks, 6 damage, recharge 0.33 every 60)
    after `wailWindup` (30 ticks, at most 55). `wailSpeed` (0.4 blocks a tick) is the first ring's speed.
    New damage type `gmm:wail`: armor and shields stop it.
  - Breaks `gmm:banshee/breakable_lights` (block tag; torches and soul torches) all round her, as far off as
    the first ring has got, in line of sight. Needs `mobGriefing`; off with `breakLights` (flag, true). They drop as items.
  - `BansheeRenderer` draws the rings, the first of them exactly where the wail has got to.
  - Tag `gmm:banshee/allies` (entity types; empty): spared by the wail. Put the banshee itself in it.
  - `BansheeModel` (64x64, layer `gmm:banshee#main`). The long hair is flat sheets, one face each.
- 🧟 **Flesh Golem** (`FleshGolem`, 0.9 x 1.95, 44 HP, 9 damage) — hostile to players by default.
  - `minecraft:is_lightning` damage heals it by that amount. Each `minecraft:is_fire` hurt has
    `berserkChance` (0.34) to drive it berserk for `berserkDuration` (200 ticks): `berserkSpeed` (0.35)
    faster, `berserkDamage` (0.25) harder, always after the nearest living thing in `berserkRange` (12).
  - **Guardian mode:** `FleshGolem#guard(BlockPos)`, `Guardian:1b` in the NBT, or the `guardian` flag (false) for
    all of a type. Dormant at its post until an intruder it can see is within `wakeRange` (4), a player opens or
    breaks a container within `chestRange` (8; `GuardianEvents`), or it is hurt. Then it walks back and goes
    dormant again. `guardRadius` (8). Never despawns. Ignores Creative players and its owner.
  - Flags: `berserk` (true), `attacksPlayers` (true), `attacksMonsters` (false).
  - `FleshGolemModel` (64x64, layer `gmm:flesh_golem#main`); its eyes glow while berserk.
- 💀 **Flameskull** (`Flameskull`, 0.65 x 0.8, 20 HP, undead; register it `fireImmune()`) — hovers, spits, dashes, and rekindles.
  - Set `Flameskull.spellCaster`, e.g. `GMMHurtingProjectile.launcher(SKULLFIRE.get(), -1)`:
    with no color of its own, it charges in green flame.
    `spellChargeTime` (35), `spellCooldown` (45), `hoverDistance` (6).
  - `SkullfireSpell` (`StraightSpell`; size it 0.3 x 0.3): `damage` (4), `burnTime` (2 s), `speed` (0.55), `lifetime` (60).
    New damage type `gmm:skullfire_spell`, in `minecraft:is_fire`. Drawn by `SkullfireRenderer` / `SkullfireModel`.
  - Dash (flag `dash`): `dashWindup` (22), `dashSpeed` (0.75), `dashRange` (12), `dashDamage` (6), `dashBurn` (3 s),
    `dashCooldown` (120). A wall or a raised shield dazes it for `dazeTime` (50), taking `dazedDamage` (1.5) times as much.
  - Rekindle (flag `rekindle`): `die` leaves it alive as a bare skull with `skullHealth` (6), lit again after
    `rekindleTime` (160) at `rekindleHealth` (0.6). Water, rain, a splash water bottle or a snowball ends it. Loot, XP and the
    death event come only with the real death. `/kill` and the void skip the skull.
  - New effect `gmm:skullfire`, set by `SkullfireEffect.ignite(victim, seconds, damage, source)`: green fire, `burnDamage`
    (0.5 a second, half of vanilla's; a key of both the skull and its bolt, in steps of 0.5). Damage type `gmm:skullfire`, in
    `is_fire` and `bypasses_armor`. Fire Protection shortens it, Fire Resistance stops the damage, and water, rain, powder
    snow or a splash water bottle puts it out (`SkullfireEvents`, which also tells other clients, with vanilla's packets).
  - `SkullfireOverlay` draws it on mobs and across the screen, from soul fire's sprites tinted green. New particle `gmm:green_flame`.
  - `FlameskullModel` (64x64, layer `gmm:flameskull#main`), `SkullfireModel` (32x32, layer `gmm:skullfire#main`).
- 🕷️ **Web Spider** (`WebSpider`, 0.95 x 0.9, 18 HP, bite 3) — spits a web at a target 3 to 12 blocks away.
  - Consumer hook: `WebSpider.webLauncher`, usually `WebGlob.spit(globType, webType, ...)`. Without it, it only bites.
  - `webRange` (12), `webMinRange` (3), `webWindup` (20 ticks), `webCooldown` (100). Not at a target already `gmm:webbed`.
  - `WebGlob` (projectile; 0.35 in the test mod) does no damage; `speed` (0.6). `WebGlobRenderer` needs `SlingStoneModel`'s layer.
  - `WebSnare` (plain entity, `WIDTH` x `HEIGHT` 1.5 x 0.4; no block is placed): `duration` (300 ticks), `slowness`
    (4 levels), `toughness` (3 damage). Spares its own spider and the entity type tag `gmm:web_immune` (vanilla spiders;
    add your own). `WebSnareRenderer`, `WebSnareModel` (layer `gmm:web_snare#main`).
  - New effect `gmm:webbed`: each level takes a tenth off movement speed.
- 🕸️ **Crypt Spider** (`CryptSpider`, 0.95 x 0.9, 30 HP, 4 armor, bite 5) — lays its cocoons on its first tick. Not when
  it was itself summoned or converted.
  - Consumer hooks: `CryptSpider.cocoonType`, `Cocoon.spiderlingType` (set both after registration).
  - `cocoons` (flag, true), `cocoonMin` (2), `cocoonMax` (3). On sturdy floor, in the open, in its sight,
    within 3 blocks and a block up or down.
  - `Cocoon` (a mob, 0.6 x 0.85, 6 HP): waits for a Survival player in sight within `wakeRange` (8), then hatches after
    `hatchTime` (200 ticks, plus up to 40) into `hatchMin` (2) to `hatchMax` (3); rocks for the last `warning` (40).
  - `CryptSpiderling` (0.45 x 0.35, 4 HP, bite 1.5), drawn with the Crypt Spider's model at 0.4.
  - `WallClimb.Navigation` moves on from a step once the mob stands in the middle of it. At 0.95 wide a mob placed there,
    as a spawn egg does, had a path but never took a step.
  - `WebSnareRenderer` culls back faces and spreads overlapping webs over five heights, so that neither flickers.
  - Layers `gmm:web_spider#main`, `gmm:crypt_spider#main` (both 128x128), `gmm:cocoon#main`.
- `GMMSpider` — base for both: climbs, ignores cobwebs and poison, hunts by day too.
- `HoveringMonster` — the mephits' flight, now a base class shared with the Banshee. Mephits unchanged.
- `IBreathingMob` — `hasBreathParticles`, `getBreathFrontSpeed`, `onBreathBegin` and `onBreathAdvance`, for a
  breath the mob draws itself or that does something along the way. The defaults change nothing.
- Egg pictures: `gmm:item/egg/banshee`, `flesh_golem`, `web_spider` and `crypt_spider`.

### Changed
- Dev clients now load Jade (`runtimeOnly`; left out of datagen, the game tests and the jar).
- **Shadowlord** — new model, texture and abilities. Health, spells, minions, the aura and the metal/gold rules are unchanged.
  - `cloakedDamage` (0.5): the share of any damage that reaches him at light `darkLight` (2) or less, rising to all of it
    at `brightLight` (8). Not for gold, `SHADOW_BANE` or damage that bypasses invulnerability. `isCloaked()` is synced.
  - Shadow step: `shadowStep` (flag, true), `stepCooldown` (200 ticks), `stepMinRange` (6), `stepRange` (20). Both ends
    must be darker than `brightLight` and the far one in his sight. A blow in the first 22 ticks stops it.
  - `SHADOW_MINOR_BANE` now works on him as on the Shadow: +1 damage, and it goes through half of the cloak.
  - The step opens a pool first (synced `isPoolOpen()`, `getPool(partialTick)`, texture `shadow_pool.png`): it spreads, he
    sinks, it closes, he moves, and the same in reverse. While `isUnder()` he cannot be picked, hit or hurt.
  - `getCastingPoint()` is his outstretched left hand, so spells no longer leave from his eyes. The pose is
    `getCastPose(partialTick)`, client only, from a synced casting flag. `ShadowlordModel` is now for `Shadowlord` only.
  - New consumer hook `Shadowlord.shedMob` (usually the Shadow): `shedCount` (2) of them, once, at `shedHealth` (0.5).
    Without it he sheds nothing. They are stamped as his, `SUMMONED`.
  - Removed: the poison (`poisonProbability`, `poisonDuration`) and the Daemon (`summonDaemon*`). `Shadowlord.summonDaemon`
    is deprecated and ignored, so mods that set it still compile.
  - `ShadowlordModel` is a `HierarchicalModel` (was `HumanoidModel`), 128x128; the hands close round a held item. Same
    layer. `ShadowlordEyeLayer` is gone (`GMMEyesLayer`); `shadowlord_2.png` is now `shadowlord.png`.
- `ICastingMob#isTooBusyToCast` — asked by `CastSpellGoal` where it asked `isChanneling`, which is the default answer.
- `BlinkUtil` — `landingSpot` is public, and `blink` can take its own sound.
- **Headless** — each arm folds in where a wall would cut through it, here or half a block ahead: 1.7 blocks
  across held wide, 0.95 folded. Drawing only; the hitbox is unchanged. `Headless#isArmCramped`, `#getArmFold`.
- `RockRenderer` — protected constructor that takes a texture.

## [1.2.0] - 2026-12-29

### Upgrading from 1.1.2
What can change or break in a mod that already uses these. Details are in the entries below.
- **Shadow:** it has a new model, light rules and no weapon, and hits for 7. Code that extends `ShadowModel` or uses
  `Shadow.ShadowFleeGoal` will not compile. `gmm:shadow/weapons` is now what it may drop.
- **Firewall:** launch it with `FirewallColumnSpell.cast(type, caster, target)`, which sends the whole row. It goes
  twice as far by default, and draws no flames of its own unless you register `FirewallColumnRenderer`.
- **Shadowlord:** no longer despawns by default. Set the `despawn` flag to true if he spawns naturally.
- **Bosses:** more health and XP, unless your `mob_config` sets the health.
- **Harm, Paralysis, Disintegrate:** their trails are now colored dust, and they pass through the caster's allies.
- **Disintegrate:** breaks no blocks while `mobGriefing` is off.
- New spell lists, 3D spell and rock models, and egg pictures are opt-in: they do nothing until you set them.

### Added
- 🌑 **Shadow rework** — a flat model, and behaviour that turns on light (blocks and sky together).
  - `fleeLight` (8) and up: runs for the dark at `fleeSpeed` (1.5), but on the hunt only after `lightNerve` (80)
    ticks of it, which it gets back at the same pace in the dark. `vanishLight` (2) and down: not drawn at
    all. With its nerve gone it leaves a target in `fleeLight` alone. After a blow given or taken it goes off to another side.
  - Shows itself `revealRange` (3) blocks away, then waits `strikeDelay` (10 ticks) before it can hit.
  - Item tag `gmm:shadow/repellents` (ships the cockroach's list): within `lightRange` (5) such a held light
    shows it, and keeps it off its holder's front.
  - Nowhere to run, from the light or from a target within 6 blocks: cornered, and fights for `corneredTicks`
    (100), whatever the light. Being struck in a dim dead end counts. Its reach is half a block longer.
  - **Changed for consumers:** it carries no weapon. Base attack damage 2 -> 7, about what it did with an iron
    sword. `gmm:shadow/weapons` is now what it may drop when killed by a player (`weaponDropChance`, 0.75).
    `ShadowModel` is no longer a `HumanoidModel`, and `Shadow.ShadowFleeGoal` is gone. Registration is the same.
  - Unchanged: metal resistance, gold and the bane tags, blindness and the golden helmet, weakness, sunlight.
  - Two looks by UUID (`Shadow#hasLegs`): on legs, or floating. It leans into its way and the legs or hem ripple.
  - `getPickRadius` 0.35: a blow aimed at its arms lands. The hitbox itself is up to the consumer, as before.
  - See-through: 45% solid at `vanishLight`, 80% at `fleeLight`; the eyes stay bright. `ShadowRenderTypes` draws
    it in two passes so that overlapping parts do not come out darker.
- 🥚 **Spawn egg pictures** — item models `gmm:item/egg/<mob>` with the mob's face on the egg, for the 1.2.0 mobs,
  the Shadow and the Shadowlord. To use one, give the egg's item model that parent and set both of the
  `ForgeSpawnEggItem` colours to `0xFFFFFF`, or they tint the picture. Nothing changes for eggs that do not.
- `SeekDarknessGoal` — sends a mob to a reachable darker spot, on the far side of its target if it has one.
  It looks through everywhere it can walk to within 15 steps, so it works in one-block tunnels too.
- 🦎 **Kobold** (`Kobold`, 0.6 x 1.2, 8 HP, 1 damage plus its pick's 1-2, 0.28 speed) — brave with
  allies, a coward without.
  - **Nerve.** `isBrave()`, looked at every 10 ticks: at least `braveAllies` (2) living mobs in
    `gmm:kobold/allies` within `braveRange` (10.0), or it has an owner. Brave, it melees.
  - **Runs for help**: new `FetchPackGoal`, usable by any mob. Runs to the nearest reachable ally
    outside `braveRange` and within `fetchRange` (24.0), skipping any the target is nearer to, then
    alerts it. Off with `fetchPack` (flag, true).
  - **Slings** when short of allies, or always if a slinger (`slingerProbability`, 0.33):
    `ThrowProjectileGoal` at 10 blocks, launcher from the consumer in `Kobold.stoneLauncher`.
  - `SlingStone`, a `Rock` with its own 3D model (`SlingStoneRenderer`), passes through allies. Keys
    under its own id: `damage` (2), `speed` (0.8). `Rock` gains `getDamage()` and its constructor
    takes `EntityType<? extends Rock>`.
  - New `RockRenderer` draws any `Rock` as the same tumbling 3D stone (scale 1.35, or pass your own);
    `SlingStoneRenderer` is that at 0.7. To replace an Orc's flat rock icon, register `RockRenderer`
    for your rock type along with `SlingStoneModel`'s layer. `Rock.itemSupplier` is then unused.
  - **Pack Tactics** now in `PackTactics`, shared with the canines, who behave as before. Kobold keys:
    `packTactics`, `packTacticsMultiplier` (1.5), `packTacticsRange` (3.0).
  - Tags: `gmm:kobold/weapons` (items; wooden and stone pickaxes), `gmm:kobold/allies` and
    `gmm:kobold/companions` (entity types; empty, put the kobold in both). 2-4 companions.
  - `KoboldModel` (64x64, layer `gmm:kobold#main`), three textures by `getVariant()`: rust, brown, green.
- **Companions find room on uneven ground.** `CompanionSpawner` tried only the leader's exact height, so
  packs on slopes often came alone. It now looks up to 3 blocks above and below, only where the leader
  can see, and never places a companion partly inside a block. Applies to every mob with companions.
- 🐺 **Canine family** — pack hunters from D&D, on one shared base, `GMMCanine`
  (`core.entity.monster.canine`). The Ember Hound is not one of them and is unchanged: it is a fire
  elemental in hound shape and keeps none of the family's breath, pack or howl.
  - **Packs spawn together.** Each canine returns its `gmm:<mob>/companions` tag from
    `getCompanionPool()`, so a natural spawn brings 1-2 more (GMMMonster's companion keys:
    `spawnCompanions`, `companionChance`, `companionMin`, `companionMax`).
  - **The howl.** When one picks out a player or is hurt, it howls and every idle mob in its
    `gmm:<mob>/pack` tag within `howlRange` takes the same target. The pack is always alerted; only
    the sound is held to `howlCooldown`.
  - **Pack Tactics.** A bite does `packTacticsMultiplier` times damage while another living pack
    mate is within `packTacticsRange` blocks of the target. The bonus is a transient attribute
    modifier on that one bite, so vanilla's damage maths sees it.
  - **Hits back at goats.** A goat's ram is "no anger" damage, which vanilla mobs ignore; canines
    retaliate, and howl the pack onto it. Turn off with `ramRetaliation` (flag, true).
  - `gmm:mob_config` keys, every canine: `packTactics` (flag, true), `packTacticsMultiplier` (1.25),
    `packTacticsRange` (3.0), `howl` (flag, true), `howlRange` (16.0), `howlCooldown` (200 ticks).
  - Shared rig `CanineModel` (vanilla wolf geometry and UVs, 64x32, layer `gmm:canine#main`) for the
    two wolves, and
    `CanineRenderer(context, texture, scale, eyesTexture)`.
  - **Dire Wolf** — a pony-sized wolf, 1.3x vanilla (`DireWolf.WIDTH`/`HEIGHT` 0.8 x 1.1, renderer
    scale 1.3). 30 HP, 6 bite, 0.32 speed, 2 armour, 0.2 knockback resistance, 24 follow range. No
    breath; its bite can knock a target **prone**: a brief full root (the existing `gmm:paralyzed`).
    A target already rooted is not rooted again, and each wolf has its own cooldown, so a pack can
    pin a player but not chain-lock one. Keys: `prone` (flag, true), `proneChance` (0.3),
    `proneTicks` (20), `proneCooldown` (100). Texture `gmm:textures/entity/dire_wolf.png`.
  - **Hellhound** — the D&D fiend: a black hound with ember markings and full-bright eyes (only the
    eyes; the coat takes world light), 0.7 x 1.05 at renderer scale 0.95. 40 HP, 7 bite, 0.33 speed,
    4 armour. **Fire breath** (`gmm:fire_breath`) that sets whoever it catches alight; immune to fire
    and lava whatever the consumer's builder says, and paths through fire. Distinct from the Ember
    Hound in every way that shows: flesh rather than embers, an ordinary bite, unaffected by water,
    and the breath, pack and howl the Ember Hound does not have. Breath defaults: `breathRange` 5,
    `breathAngle` 30, `breathDuration` 30, `breathDamage` 8, `breathRechargeInterval` 40,
    `breathRechargeChance` 0.333; plus `breathFireSeconds` (4). Textures
    `gmm:textures/entity/hellhound.png` and `layer/hellhound_eyes.png`.
    Its feet leave flames on the ground (`gmm:lingering_flame`, a new particle that stays put for
    50-70 ticks): client-side and cosmetic, a diagonal pair every 3 ticks moving, every 10 standing.
    It has its own rig, `HellhoundModel` (64x64, layer `gmm:hellhound#main`): a lean mastiff with a
    deep chest, square muzzle, bared teeth, upright ears and whip tail. It extends `CanineModel` for the animations
    and adds a jaw that opens for the breath. Coat and eyes come from `art/make_hellhound_texture.py`.
  - **Winter Wolf** — large, white and pale blue, with full-bright ice-blue eyes; 0.85 x 1.2 at
    renderer scale 1.4. 44 HP, 6 bite, 0.3 speed, 2 armour, 0.3 knockback resistance. **Frost
    breath** (`gmm:frost_breath`) that chills whoever it catches exactly as the Frost Skeleton's blow
    does (Slowness plus vanilla's powder-snow freeze shiver); cannot freeze, so powder snow and
    freezing never hurt it. Breath defaults as the Hellhound's but `breathRange` 6 and `breathDamage` 6; plus
    `breathSlowTicks` (100), `breathSlowAmplifier` (1), `breathFreezeTicks` (140). Textures
    `gmm:textures/entity/winter_wolf.png` and `layer/winter_wolf_eyes.png`.
  - Placeholder textures: vanilla's wolf texture recoloured through a fixed 0-255 luminance ramp
    per wolf, so the UVs match the rig exactly. Fine to repaint.
  - **Consumer contract** (GMM registers none of these): entity types sized from each mob's
    `WIDTH`/`HEIGHT`, attributes from `createAttributes()`, the model layers
    `CanineModel.LAYER_LOCATION` with `CanineModel::createBodyLayer` and `HellhoundModel.LAYER_LOCATION`
    with `HellhoundModel::createBodyLayer`, renderers `DireWolfRenderer::new`,
    `HellhoundRenderer::new`, `WinterWolfRenderer::new`, and the six tags
    `gmm:{dire_wolf,hellhound,winter_wolf}/{pack,companions}`, which gmm ships empty: put at least the
    mob itself in each.
- 🌬️ **`BreathAttackGoal`** — a breath weapon for any `Mob & IBreathingMob`. A forward cone, aimed
  once at the target as it stood when the breath began and never tracking, so stepping sideways is
  the counterplay. The breath crosses the cone at half a block a tick, particles first, and hurts
  whoever it reaches **once**, four ticks after the particles get to them, with line of
  sight; the mob's own allies (`IBreathingMob#isBreathAlly`) are spared. Once spent it recharges
  D&D-style ("recharge 5-6"): a `breathRechargeChance` roll every `breathRechargeInterval` ticks,
  about six seconds on average at the defaults. Per-mob keys, with code defaults the mob passes in:
  `breath` (flag), `breathRange`, `breathAngle` (half-angle, degrees), `breathDuration`,
  `breathDamage`, `breathRechargeInterval`, `breathRechargeChance`.
  Two data-driven damage types go with it, named for the element so the next breather reuses them:
  `gmm:fire_breath` (in `minecraft:is_fire`: fire-immune mobs ignore it, Fire Protection reduces it)
  and `gmm:frost_breath` (in `minecraft:is_freezing`), each with a death message.

- 🐛 **Giant Centipede** (`core.entity.monster.vermin.GiantCentipede`) — D&D's, grown to four blocks
  long. 20 HP, 3 bite, 0.27 speed, 3 armour; arthropod, immune to poison.
  - **Bite:** Poison I for 7 s. A bite on a target already poisoned and at or below `paralysisHealth`
    does no damage and applies `gmm:paralyzed` instead (a shield still blocks it); the bite after that
    is ordinary. Vanilla poison stops at half a heart, so a damaging bite there would only ever kill.
  - **Climbs** with the vanilla spider's movement, but turns up the wall with its legs to it. Up only:
    no ceilings, and it drops off ledges. Unlike a spider it finishes a climb it has started, rather than
    letting go to try a new path.
  - `gmm:mob_config` keys: `poison` (flag, true), `poisonTicks` (140), `poisonAmplifier` (0),
    `paralysis` (flag, true), `paralysisHealth` (2.0), `paralysisTicks` (40).
  - **Consumer contract:** entity type sized `GiantCentipede.WIDTH`/`HEIGHT` (the head),
    `GiantCentipede.createAttributes()`, layer `GiantCentipedeModel.LAYER_LOCATION` with
    `GiantCentipedeModel::createBodyLayer`, renderer `GiantCentipedeRenderer::new`.
  - Placeholder texture from `art/make_giant_centipede_texture.py`.
- 🪳 **Giant Cockroach** (`core.entity.monster.vermin.GiantCockroach`) — 6 HP, 1 bite, 0.33 speed, 0.7 x 0.3.
  Climbs and turns up walls, flutters down (no fall damage), spawns naturally with 2-4 companions.
  - **Held light:** idle, it runs from anyone near with a light, Creative players included
    (`FleeLightGoal`). Hunting, `CircleHeldLightGoal` keeps it out of the front half of a target holding anything in
    the `gmm:giant_cockroach/repellents` item tag, and sends it round behind. Placed light does not stop it.
  - **Light entities:** the `gmm:giant_cockroach/lights` entity tag, for light spells and glowing mobs. Every
    cockroach flees them in all directions, hunting ones too unless `lightEntitiesScatter` (flag, true) is
    off. Ships with the Blaze and Magma Cube; consumers add their own spells, and their registrations of
    GMM's Burning Skeleton and Ember Hound.
  - `gmm:mob_config` keys: `lightFear` (flag, true), `lightRange` (5.0), `angerTicks` (80), companion keys.
  - **Consumer contract:** entity type sized `WIDTH`/`HEIGHT`, `createAttributes()`, layer
    `GiantCockroachModel.LAYER_LOCATION`, renderer `GiantCockroachRenderer::new`, and itself in the
    `gmm:giant_cockroach/companions` tag, or it comes alone.
- 🪲 **Giant Beetle** (`core.entity.monster.vermin.GiantBeetle`) — 24 HP, 5 bite, 4 armour, 0.18 speed,
  1.3 x 0.9.
  - **Shell:** 25% damage from the front 120 degrees. Projectiles are judged by their flight. Damage that
    ignores armour or has no direction ignores the shell.
  - Turns 5 degrees a tick at most, and bites only what is within 70 degrees of straight ahead.
  - `gmm:mob_config` keys: `shell` (flag, true), `shellAngle` (120), `shellDamage` (0.25), `turnSpeed` (5.0).
  - **Consumer contract:** entity type sized `WIDTH`/`HEIGHT`, `createAttributes()`, layer
    `GiantBeetleModel.LAYER_LOCATION`, renderer `GiantBeetleRenderer::new`.
- 🪲 **Fire Beetle** (`vermin.FireBeetle`) — a small `GiantBeetle`: 10 HP, 2 bite, 2 armour, 0.22 speed, 0.8 x 0.5.
  Three glands drawn full-bright (`FireBeetleGlandsLayer`); it does not light the room.
  - **Flare:** set off by the first attack it survives, one second of warning, then everyone within 2 blocks burns for 3
    seconds. Once only, saved. Never touches blocks. Spares `gmm:giant_beetle/allies`; a raised shield stops it.
    New damage type `gmm:fire_flare`, used only if `flareDamage` is set.
  - `gmm:mob_config` keys: the Giant Beetle's, `flare` (flag, true), `flareHealth` (1.0), `flareDelay` (20),
    `flareRadius` (2.0), `flareFireSeconds` (3), `flareDamage` (0).
- 🪲 **Bombardier Beetle** (`vermin.BombardierBeetle`) — a `GiantBeetle` with a rear acid spray: 18 HP, 3 bite,
  3 armour, 0.2 speed, 1.1 x 0.7. Turns its back at its usual pace, tail raised, then sprays: 4 damage, 4 blocks,
  30 degrees either side. New damage type `gmm:acid_spray`.
  - `gmm:mob_config` keys: the Giant Beetle's and the breath keys.
  - **Consumer contract, both:** entity type sized `WIDTH`/`HEIGHT`, `createAttributes()`, layer
    `<Name>Model.LAYER_LOCATION`, renderer `<Name>Renderer::new`. Put all the beetles in
    `gmm:giant_beetle/allies` (new, ships empty), or the spray and the flare hurt them.
- 🦟 **Stirge** (`vermin.Stirge`) — 4 HP, 0.15 flying speed, 0.4 x 0.4. Roosts under a ceiling, dives, and snaps to a
  `BodySocket` on its victim. Drains 1 a second through armour up to 4, then leaves people alone for a minute.
  - Two arm swings by the victim (read server side from `swingTime`, no packet) knock it off, stunned. So does any
    damage to it, or its victim going under water. A raised shield stops the latch.
  - New damage type `gmm:stirge_drain`, in `bypasses_armor`, `bypasses_shield` and `no_impact`.
  - `gmm:mob_config` keys: `drainDamage` (1), `drainInterval` (20), `drainTotal` (4), `maxAttached` (3), `swatSwings`
    (2), `stunTicks` (20), `satedTicks` (1200), `roost` (flag, true), `roostRange` (8), the companion keys (1-3).
  - New entity tag `gmm:stirge/companions`, ships empty: put the stirge in it, or it spawns alone.
- 🐛 **Carrion Crawler** (`vermin.CarrionCrawler`) — a `SegmentedMonster` with 10 segments: 36 HP (below the 46 that D&D's 51 gives by the
  20/22 rule), 4 bite, 2 armour, 0.2 speed, 0.9 x 0.8. Tested down a 1x1 tunnel with a corner in it.
  - **Lash:** rears for a second with its aim fixed, then 1 damage and `gmm:paralyzed` for 2 seconds, 2.5 blocks ahead.
    No crawler can paralyse the same victim again until 6 seconds after that wears off.
  - Looks like a grub: cream, swollen segments, a flushed belly, black legs, dark eyes on the sides of its head.
  - Legs have a thigh and an angled shin like the Centipede's. Each segment folds its own in when a wall is beside it
    (client only, `getLegSpread`), so they stay within a one-block corridor.
  - Its hitbox grows with it when it rears, as far as the ceiling allows. Climbs only when its target is above it.
  - `gmm:mob_config` keys: `lash` (flag, true), `lashDamage` (1), `lashRange` (2.5), `lashAngle` (35), `lashWindup` (20),
    `lashCooldown` (100), `paralysisTicks` (40), `paralysisImmunity` (120), `lightDraw` (1.5).
  - New item tag `gmm:carrion_crawler/lures`, the held lights that draw it. Ships with the cockroach's repellents.
  - **Consumer contract, both:** entity type sized `WIDTH`/`HEIGHT`, `createAttributes()`, layer
    `<Name>Model.LAYER_LOCATION`, renderer `<Name>Renderer::new`.
- `BodySocket` and the client's `SocketPose` — holding on to a victim, pulled out of the Leech, which behaves as before.
- `SegmentedMoveControl` and `SegmentedNodeEvaluator` — a `SegmentedMonster` (Giant Centipede, Carrion Crawler) goes
  round its own body instead of through it. Paths avoid it where they can, and the head turns aside to the nearest
  clear direction. With no room to turn, as in a one-wide dead end, it waits half a second and squeezes back past
  itself, or it would be stuck. The path part needs a navigation built on `WallClimb.Navigation`.
  - If the only way round is up a block, it walks up against it before jumping. Directly under a target it cannot
    reach, it waits rather than circling.
- `SegmentedMonster` — the head turns at most 45 degrees from the neck, and the skull 15 more. Standing still, it used to
  spin right round on the end of the body. `BiteGoal` (both mobs) and the crawler's lash wait until the target is within
  that turn (`canFace`); until then the mob keeps moving, and so comes round. On a wall there is no limit.
- `SegmentChain` — going up and back down on the spot no longer counts as distance travelled. It used to reel the body
  in with every hop, until it was all in a heap under the head.
- `SegmentedMobRenderer.getLift` — a segmented mob can raise its head, and the front of its body curves up to it.
- `BreathAttackGoal` — `IBreathingMob.readyToBreathe` lets a mob turn or rear up before the aim is fixed (up to 3
  seconds, then it gives up), and `breathesBackward` sends the breath out of its back. Defaults change nothing.
- `WallClimb` — the Giant Centipede's climbing, now shared. `InsectLegs` — a shared six-legged walk.
- `GMMMonster.getDefaultCompanionMin()/Max()` — a mob can default to a bigger group.
- `runTestGameTestServer` starts from a fresh, empty, flat world each time. Leftover mobs, and villages that
  generated among the tests, broke them at random.
- The Giant Centipede's legs lift on the forward swing; they lifted on the way back.
- **Segmented bodies** — `SegmentedMonster`, a reusable base for long mobs. The entity is the head; a
  `SegmentChain` of `BodySegment`s (Forge `PartEntity`) sits at fixed distances back along the head's
  trail. One health pool. Nothing is synced: each side builds the trail from its own copy of the head.
  Drawn by `SegmentedMobRenderer`, with a model that implements `ISegmentModel`.

- 🐕 **Blink Dog** — `BlinkDog` (`core.entity.animal`), from D&D, with Pathfinder's look. A vanilla `Wolf`
  underneath, not a `GMMCanine`: it is an animal, so it stays on Peaceful and golems ignore it. 22 HP,
  4 bite, 0.33 speed, 0.7 x 0.95.
  - **Blink:** up to 8 blocks, to land behind its target and bite, or to get clear when badly hurt.
  - **Prey:** the `gmm:blink_dog/prey` tag. Ships with vanilla's zombies, skeletons and spiders.
  - **Friendship:** meat, or a player killing a monster nearby (`BlinkDogEvents`; the nearest wild dog
    gets the one chance). Bones do nothing. Tamed, it keeps its own health and damage. No breeding.
  - `gmm:mob_config` keys: `blink` (flag, true), `blinkRange` (8.0), `blinkCooldown` (100),
    `blinkAwayHealth` (0.35 of maximum), `foodChance` (0.333), `friendshipChance` (0.333),
    `friendshipRange` (16.0), and the usual attribute keys.
  - `BlinkDogModel` (64x64, layer `gmm:blink_dog#main`) is the Hellhound's body with taller ears and a
    sitting pose. Textures, with a dyeable collar and a glow, from `art/make_blink_dog_texture.py`.
  - **Consumer contract:** entity type in `MobCategory.CREATURE` sized `BlinkDog.WIDTH`/`HEIGHT`,
    `BlinkDog.createAttributes()`, the layer above, `BlinkDogRenderer::new`, spawns in groups of 1-4.
- `BlinkUtil` — safe short teleports for mobs: a spot behind a target, a spot away from a threat, and the
  jump itself, which fires Forge's `EntityTeleportEvent.EnderEntity`.
- `MobConfigHelper.applyAttributes(mob, config)` replaces the identical private copies in `GMMMonster` and
  `GMMFlyingMonster`. No change in behaviour.
- 🧙 **Mage family** — `Mage` (`core.entity.monster.mage`), a shared base for robed casters, and its first
  member. Holds its distance like the Orc Shaman, with a weak strike when cornered.
  - **Brown Mage** — the apprentice. 16 HP, 2 damage, 0.25 speed, meant to know one spell.
  - **Telegraph:** it turns its right shoulder forward and points at its target; that hand glows in the
    coming spell's color, with motes to match. The arm stays out for 16 ticks after the cast.
  - **Broken concentration:** a melee hit during the charge breaks the spell and starts the cooldown.
    Arrows and spells do not.
  - Mobs in `gmm:mage/allies` are never targeted and are spared by its spells.
  - `gmm:mob_config` keys: `spellChargeTime` (65), `spellCooldown` (40), `interruptible` (flag, true).
  - **Summoning:** a mage with `getSummonMobs()` casts it first in a fight, then again `summonCooldown`
    (2400 ticks) after the creature is gone. One at a time, breakable like any spell, and unsummoned
    when the mage dies. Keys: `summon` (flag, true), `summonChargeTime` (40 ticks,
    whatever the mage's own charge), `summonCooldown`; `summonLifespan` (3600) on the
    creature. `delaySummon(ticks)` holds it off.
  - Rig `MageModel` (64x128, layer `gmm:mage#main`, empty-handed), one texture per mage, and
    `MageRenderer(context, texture, eyesTexture)`; the eyes are full-bright. A cowl with a clear front over a black face, and a robe of
    two overlapping flaps like the Orc Shaman's, in the Shaman's cloth (`art/paint_mage_robe.py`).
  - **Consumer contract:** entity type sized `Mage.WIDTH`/`HEIGHT`, `BrownMage.createAttributes()`,
    `BrownMage.spellCaster` and
    `BrownMage.summonMobs` (optional) set in common setup, the mage in `gmm:mage/allies`, layer
    `MageModel.LAYER_LOCATION`, renderer `BrownMageRenderer::new`.
- 🔥 **Red Mage** and ⚫ **Black Mage** (`core.entity.monster.mage`), on the shared mage rig.
  - **Red Mage** — 26 HP, 3 damage, charge 70, cooldown 40. Meant to know Scorching Ray (3), Fireball (2) and
    Firewall (1) and to summon a Magma Mephit. Register the entity type `fireImmune()`.
  - **Black Mage** — 40 HP, 4 damage, charge 60, cooldown 30. Knows its own Harm (3), Dark Star (2),
    Enervation (2) and Finger of Death (1), and is meant to summon a Smoke Mephit. New `BlinkAwayGoal`: crowded, it teleports clear, never while
    a spell is charging. Keys: `blink` (flag, true), `blinkRange` (8), `blinkTrigger` (4), `blinkCooldown` (160).
  - **Consumer contract:** as the Brown Mage's, with `RedMage`/`BlackMage` `spellCaster` and `summonMobs`,
    `RedMageRenderer` and `BlackMageRenderer`. Launch Harm, Paralysis and Disintegrate with
    `GMMHurtingProjectile.launch(spell, caster, target)`; each now has a `COLOR` for `CastSpellGoal.telegraphed`.
- ⚫ **The Black Mage's spells.** `BlackMage.createSpells(harm, darkStar, enervation, fingerOfDeath)` makes
  the pool for `BlackMage.spellCaster` from your entity types. None needs an item.
  - **Harm, master's version** — `HarmSpell.empower(...)`, cast with `BlackMage.castHarm`. Keys under the mage's
    id: `harmDamage` (8), `harmWither` (2 levels of `gmm:withered`), `harmMaxWither` (4), `harmWitherTicks` (400).
    Other casters' Harm is unchanged.
  - `DarkStarSpell` (0.3 x 0.3) — keys `damage` (10), `edgeDamage` (0.5), `blastRadius` (3), `pullRadius` (6),
    `pull` (0.07), `pullTicks` (60), `speed` (0.3). Cannot be hit; goes out with its caster.
    `DarkStarModel`, `DarkStarRenderer`.
  - `EnervationSpell` (0.2 x 0.2, register it `noSave()`) — keys `damage` (2, per pulse), `interval` (10 ticks of
    unbroken contact), `duration` (80), `heal` (0.5 of the damage), `range` (14), `trackSpeed` (0.22). It chases
    its target as fast as a walk (a sprint is 0.28) and drains whoever it touches. `EnervationRenderer`, no model layer.
  - `FingerOfDeathSpell` (0.4 x 0.4) — keys `damage` (14), `chargeTime` (100), `speed` (1.6), `lifetime` (30). In
    `bypasses_armor`, so vanilla shields miss it; the shield block is the spell's own. Damage does not scale
    with difficulty: 1.5x on Hard would kill from full health. Never begun with a Dark Star near the target.
    `FingerOfDeathModel`, `FingerOfDeathRenderer`.
  - New effect `gmm:death_ward`, spent by a Finger of Death or a Bodak's Death Gaze (not its aura). Any attack
    of death magic can heed it: call `GMMMobEffects.spendDeathWard(victim)` first.
  - New potion `gmm:death_ward` (`GMMPotions`): 8 minutes, Awkward Potion + golden apple, with splash, lingering
    and tipped arrow. Consumers register nothing; add it to loot with `minecraft:set_potion`.
  - New damage types `gmm:dark_star_spell`, `gmm:enervation_spell`, `gmm:finger_of_death_spell`.
  - Tests: `BlackMageGameTests`.
- `CastSpellGoal.SpellLauncher` gains `canCast`, `chargeTime` and `charging` (all optional), and
  `ICastingMob` gains `isChanneling`. `Mage.channel(entity)` holds a spell until it ends or a blow breaks it.
- `GMMMobEffects.wither(...)`, the Wight's stacking max-health drain, now shared.
- 👁️ **New spell lists for the older casters.** Each has a static `createSpells(...)` that makes the pool
  from your entity types, every spell with its own charge color. The spells fly from the caster's eyes.
  - `Beholder.spellCaster`: Paralysis 2, Enervation 2, Disintegrate 1, Disarm 1.
  - `DeathTyrant.spells`: Harm 2, Paralysis 1, Finger of Death 1.
  - `Gazer.spellCaster`: Ray of Frost 3, Paralysis 1.
  - `Spectator.spells`: Harm 3, Paralysis 1.
  - `Shadowlord.spells`: Enervation 2, Harm 1.
  - **Daemon:** `Daemon.fireballLauncher = Daemon.createFireball(type)` throws a Fireball at a target out
    of its fire spouts' reach. Keys: `fireballChargeTime` (50), `fireballCooldownTime` (80).
  - Nothing changes for a mod until it sets these.
- **Every caster can take a weighted pool.** `DeathTyrant`, `Spectator`, `Shadowlord`, `Bodak` and
  `OrcShaman` gain a static `spells`, which wins over their single `spellCaster`. That still works.
- **Any `ICastingMob` can hold a beam.** New default method `ICastingMob.channel(entity)`, with the
  helpers `HeldSpell` (a melee hit breaks it) and `HoldSpellGoal` (stand and face the target).
  `Beholderkin` and `Shadowlord` now implement `ICastingMob`; eye tyrants go on floating meanwhile.
- ❄️ **Ray of Frost** (`RayOfFrostSpell`): straight ice shard. Keys: `damage` (3), `slowTicks` (40),
  `slowLevel` (2), `speed` (0.8), `lifetime` (40). Damage type `gmm:ray_of_frost_spell`.
- **3D models for Disarm, Withering Gaze** and Ray of Frost: register `DisarmRenderer`,
  `WitheringGazeRenderer`, `RayOfFrostRenderer` and their models' layers.
  `itemSupplier` is then unused. Suggested size 0.3.
- `GMMHurtingProjectile.launcher(type, color)`: a pool entry for any bolt that needs no more than launching.
- Disarm spares its caster's allies and other spells, and trails gold dust.
- 🔥 **Fire spells**, on a new base `StraightSpell` (constant speed, synched heading). All have a static
  `cast(type, caster, target)`, a `COLOR`, and fire damage. None needs an item.
  - `FireballSpell` — keys `damage` (8), `edgeDamage` (0.4), `radius` (2.5), `fireSeconds` (4), `speed` (0.45),
    `lifetime` (100), `lightFires` (flag, true; also needs `mobGriefing`). `FireballModel`, `FireballRenderer`.
  - `ScorchingRaySpell` — keys `damage` (2, per ray), `rays` (3), `interval` (10), `speed` (0.9), `lifetime` (40).
    In `minecraft:bypasses_cooldown`. `ScorchingRayModel`, `ScorchingRayRenderer`.
  - New damage types `gmm:fireball_spell`, `gmm:scorching_ray_spell`.
  - Register both layers (`LAYER_LOCATION`, `createBodyLayer`).
- 🟤 **Mephit family** — `Mephit` (`core.entity.monster.mephit`), a shared base for D&D's small elemental
  imps: flies by pathfinding, claws, breathes, bursts on death, immune to poison. Wild or summoned.
  - **Mud Mephit** — 12 HP, 2 claw damage, 0.12 speed, 0.5 x 0.9. Breath: 4 blocks, no damage,
    Slowness III for 3 s; a raised shield stops it. Burst: Slowness II for 2 s within 2 blocks.
  - `gmm:mob_config` keys: the breath keys, `breathSlowTicks` (60), `breathSlowAmplifier` (2), `burst`
    (flag, true), `burstRadius` (2.0), `burstSlowTicks` (40), `burstSlowAmplifier` (1). `movementSpeed`
    sets its flying speed too.
  - **Consumer contract:** entity type sized `Mephit.WIDTH`/`HEIGHT`, `MudMephit.createAttributes()`,
    layer `MephitModel.LAYER_LOCATION`, renderer `MudMephitRenderer::new`, and mages and mephits in both
    `gmm:mephit/allies` and `gmm:mage/allies`, or they fight each other.
- `CastSpellGoal.castFirst(spell, ready)` — a spell cast ahead of the weighted pool when a condition holds.
  - **Magma Mephit** — fire breath: 3 damage, 4 blocks, sets alight; its burst does 3 within 2 blocks. Keys beside
    the breath's: `breathFireSeconds` (2), `burst`, `burstRadius` (2), `burstDamage` (3), `burstFireSeconds` (2).
  - **Smoke Mephit** — harmless breath that blinds. Keys: `breathBlindTicks` (60), `burst`, `burstRadius` (2.5),
    `burstBlindTicks` (40). New damage type `gmm:smoke_breath`.
  - Register both `fireImmune()`. Stats as the Mud Mephit's; renderers `MagmaMephitRenderer`, `SmokeMephitRenderer`.
- **`FirewallColumnSpell` rewritten.** `cast` launches the whole row, with a gap that is never straight ahead of the
  target. Columns follow the ground, burst against anything over a block high, go out in water, spare the caster's allies, set victims alight and
  cannot be knocked back. `gmm:firewall_spell` is now in `minecraft:is_fire`. `wallRange` defaults to 16 (was 8);
  new keys `columns` (9), `gap` (2), `speed` (0.35), `fireSeconds` (3), `burstDamage` (2), `burstRadius` (1.5). Draw it with `FirewallColumnRenderer`
  (standing flames): it no longer draws its own particle column.
- `GMMHurtingProjectile.spares(entity)`: opt-in test for allies, the caster and other spells, now used by Magic
  Missile, Harm, Paralysis and Disintegrate. Disintegrate stops at the first block where `mobGriefing` is off.
- **3D models for Harm, Paralysis and Disintegrate:** `HarmModel`, `ParalysisModel` and `DisintegrateModel`, with
  `HarmRenderer`, `ParalysisRenderer` and `DisintegrateRenderer` on a new base, `SpellRenderer`. Opt-in: register
  the layer and the renderer in place of the item renderer. `itemSupplier` still works for consumers that keep it.
  Their trails are now dust in the spell's `COLOR` for everyone (were smoke, crimson spores and portal motes).
- `ThrowProjectileGoal.holdGroundWhile(condition)`: does not back away while it is true. Mages use it to stand still
  from the start of a charge until 22 ticks after the cast.
- Death messages for Harm, Disintegrate and Firewall, which had none.
- `BreathAttackGoal` supports a breath with 0 damage: `onBreathHit` still runs, unless a shield blocks it.
  `IBreathingMob.getBreathParticleSpeed()` throws heavier particles harder. New damage type `gmm:mud_breath`.
- **Magic Missile** — `MagicMissileSpell`: three darts that wait at the caster's hand, leave 6 ticks apart in a fan
  and curve toward the target. Cast with `MagicMissileSpell.cast(type, caster, target)`. Hitting a dart
  knocks it away. Damage type `gmm:magic_missile_spell`, in `minecraft:bypasses_cooldown` so every dart
  counts. Keys, under the projectile's id: `damage` (2, per dart), `darts` (3), `speed` (0.5), `turnRate`
  (8 degrees a tick), `lifetime` (80). Needs layer `MagicMissileModel.LAYER_LOCATION` and
  `MagicMissileRenderer::new`; no item.
- `CastSpellGoal`: `telegraphed(rgb, launcher)` gives a spell its own mote color; `interrupt()` breaks a
  charge; `ICastingMob` casters are told when a charge starts and ends. `ICastingMob` gains the default
  methods `setCastColor` and `getCastingPoint`. The spell is now chosen as the charge begins, not as it
  ends; existing casters look and behave as before.

- **`gmmtest`**, a dev-only consumer in `src/testmod`, never in the jar. It registers every
  monster and animal new in 1.2.0, the older casters, the Orc and the Shadow, with spawn eggs, and the spells and pack tags. `runTestClient` opens a client with it; `runTestGameTestServer` runs
  its headless tests (stats, packs, howl, both breaths; the centipede's body, climb and bite). `/gmmtest pack <wolf>` spawns one as a natural
  spawn, since eggs and `/summon` bring no companions.

### Changed
- Boss health and XP, set in code: Shadowlord 80 HP, 40 XP; Beholder 50 HP, 35 XP; Death Tyrant 50 HP, 40 XP; Daemon 50 XP; Minotaur,
  Skeleton Champion, Bodak and Wight 15 XP. Mobs already in a world keep the health they were saved with.
- `Daemon#shouldDropExperience`: a SUMMONED one gives none, like the mephits.
- The Shadowlord's `despawn` flag now defaults to false. A consumer that spawns him naturally should set it to true in his `mob_config`,
  or they pile up.

### Fixed
- Thralls lost their four Thrall goals when their chunk or world was reloaded, and enthralling them again did
  not help, because `Ownership.enthrall` went by the saved ownership type. It now adds whichever goals the mob
  does not have. `Ownership.restoreThrall`, called by `ThrallEvents` as a mob joins a level, does the same for
  loaded thralls, vanilla ones included. FOLLOW, STAY and GUARD orders are kept. An ATTACK order without a target
  becomes FOLLOW, since targets are not saved.

## [1.1.2] - 2026-12-17

### Fixed
- Cooldowns counted down in `canUse()` ran at half speed: `Mob#serverAiStep` only calls
  `GoalSelector#tick` (which calls `canUse`) every other tick, and runs the other ticks through
  `tickRunningGoals(false)`. `GroundSlamGoal`, `ThrowBoulderGoal` and `AvoidCrowdGoal` now store a
  `readyAt` on `mob.tickCount`, as `RaiseShieldGoal` already did.
- `EnthrallGoal` and `SummonThrallGoal` counted their cooldown down in `tick()`, which only runs
  while the goal does, but `canUse()` refused to start while it was set, so it never ran out. Both
  use `readyAt` on `mob.tickCount` now.
- `DormancyGoal` overrides `requiresUpdateEveryTick()`, so its wake count matches the 40-tick rise
  `StoneColossusModel` plays instead of taking 80.
- Not changed: `ChargeAttackGoal` (Minotaur) and `RaiseShieldGoal` still count their wind-up,
  charge and block durations every other tick. Those lengths were tuned by feel at that rate.

## [1.1.1] - 2026-12-15

### Fixed
- `ProximityActivateGoal` (Animated Armor's wake-up) now runs its nearest-player scan at random, about
  once per `scanInterval`, instead of on `tickCount % scanInterval == 0`. A `Mob` only asks
  `canUse` on ticks where `tickCount + getId()` is even, so the old check was never asked for a mob
  with an odd entity id, and about half of all Animated Armor never activated by proximity. The
  constructors and `scanInterval` are unchanged.

## [1.1.0] - 2026-10-09

### Added
- 🩸 **Leech and Giant Leech** — a water ambusher that does not bite. One class, `Leech`, for two
  tiers, registered by the consumer the `Rat` / `giant_rat` way (`sized(WIDTH, HEIGHT)` and
  `sized(WIDTH, HEIGHT * 2)`, the giant rendered with `new LeechRenderer<>(context, 2.0F)`). A leech
  swims at a player in its water and **attaches** on contact. It stays on when they climb out, and
  while any leech is on a player they **cannot heal at all** (the new `gmm:leeched` effect, whose
  level shows how many). It falls off fed after 60 s (giant 90 s), growing visibly as it feeds.
  - **Small:** up to 5 per player; iron-or-better leggings make 80% of attempts bounce off.
  - **Giant:** one per player; ignores armour; also gives Slowness I and drains 1 HP every 4 s.
  - **Getting them off:** catching fire burns them all off; sneak + use a torch, soul torch, flint
    and steel or fire charge (`gmm:leech/burners`) burns one off; sneak + use an empty hand on a block
    rips one off for 2 health (giant 6), through armour; another player right-clicking you pulls one
    off for free. A 1 s cooldown applies to each. The first attach shows the controls in the action
    bar.
  - Attached leeches are world entities placed on body sockets (shins, thighs, belly, back; the
    giant down the back), so a player sees the ones on their legs by looking down in first person.
  - Swimming boxes are 0.75 and 0.9 long, under 1.0 so the pathfinder can use 1-wide channels.
  - `gmm:mob_config` keys, per entity id, defaults by tier: `maxAttached`, `ignoresArmor`,
    `armorThreshold`, `armorBounceChance`, `feedTicks`, `drainAmount`, `drainInterval`, `slows`,
    `ripDamage`, `reattachCooldown`, `satedTicks`.
  - Consumer contract: `Leech.createAttributes()`, `Leech.createGiantAttributes()`, `Leech.WIDTH`,
    `Leech.HEIGHT`, `LeechModel.LAYER_LOCATION` / `createBodyLayer()`, `LeechRenderer(context[,
    texture][, scale])`. Textures `gmm:textures/entity/leech.png` and an optional darker
    `giant_leech.png`.
- 🔥 **Ember Hound** — a wolf-shaped hound made entirely of embers, imported from Mage Flame. Only
  the rig and texture came over; Mage Flame's summoned-companion behaviour did not, so here it is a
  plain hostile mob. It hunts like a wolf (leaps in, then bites), and the bite sets the target alight
  for 4 s. It trails flame and smoke and renders full-bright. Being fire, it is fire-immune whatever
  the consumer's `EntityType.Builder` says. Stats are anchored to a tamed wolf (20 HP, 4 bite, 0.3
  speed) rather than Mage Flame's 40 / 8, which was tuned as a player's ally.

  It is a minor fire elemental in hound shape, not a Hell Hound (that fiend, with its breath and
  pack tactics, is kept for a future canine family). Its three abilities are the D&D fire
  elemental's, translated:
  - **Fire Form** — a creature that hits it in melee from within 3 blocks is set alight for 3 s.
    Projectiles are safe, so the answer is a bow.
  - **Stoked** — standing in fire or lava heals it 1 HP a second and dries it off at once.
  - **Doused** — water, rain or a splash water bottle douses it: no ignition from its bite or Fire
    Form, −30% speed, its glow drops to world light and its coat darkens, and it only steams. It
    stays doused 5 s after leaving the water, or 10 s after a splash bottle. This *replaces* a
    Blaze's water damage, which would kill an overworld mob in its first rain shower.
    `isSensitiveToWater()` still returns true, because that is the only way vanilla's splash bottle
    finds a mob; the 1.0 `DROWN` tick it causes is cancelled in `hurt`, which tells it from real
    drowning (2.0).

  `gmm:mob_config` knobs: `igniteOnHit`, `meleeFireSeconds`, `fireForm`, `fireFormSeconds`,
  `stoked`, `stokeHeal`, `stokeInterval`, `doused`, `wetDousedTicks`, `splashDousedTicks`,
  `dousedSlow`, and `hurtByWater` (off by default; on brings back the Blaze-style damage).
  Mage Flame's `EmberHoundGlowLayer` was not ported: it was never attached to the renderer, and its
  texture (`emberhound_glow.png`) does not exist.

- 🗿 **Stone Colossus** — a tall, lean armoured construct that stands as scenery until someone walks
  up to it. Slow, immovable (knockback resistance 1.0) and heavily armoured rather than
  high-health: 120 HP behind 14 armour and 6 toughness, a low attack rate, and speed under the
  Minotaur's. Deliberately the Minotaur's opposite — that mob owns the charge, and two brutes
  sharing one tell would be one mob with two models.

  **Dormancy is the mob**, not a spawn optimisation. `IDormantMob` (modelled on `IChargingMob`,
  and for the same reason — the pose is a client-side read) carries synched `dormant` and `waking`
  **flags**; `DormancyGoal` holds the mob still, wakes it when a non-creative player comes within
  8 blocks, and counts the rise out server-side.

  Two things in there are worth copying for the next ambush mob:
  - **A goal, not `setNoAi`.** NoAi stops the mob being ticked as a mob, which also stops gravity —
    a statue spawned a block above its floor would hang there for ever. The goal claims every flag
    the goal selector hands out at priority 0 instead, so the mob still falls, burns and takes
    damage while owning no behaviour. It cannot starve the *target* goals, since `Mob` keeps a
    separate `GoalSelector` for those with its own locked flags, so it clears the target each tick.
  - **A flag and a per-side clock, not a synched tick.** Two earlier cuts were wrong. Synching a
    counter and decrementing it every tick made the client see twenty discrete values a second, so
    the rise visibly stepped. Synching the server's `tickCount` and measuring it against the
    model's own `ageInTicks` was worse and subtler — `tickCount` is per side, so a colossus woken
    out of view or seen after a chunk reload read a start tick far in its own future and stayed a
    statue for ever. What works is the slam's shape: a synched boolean, the server counting the
    window in `DormancyGoal`, and each client starting its own clock the tick it first sees the
    flag. The animation is smooth at any frame rate and costs one packet instead of one per tick.

  `StoneColossusModel` extends `HumanoidModel` for its *animation* the way `MinotaurModel` does —
  seven empty vanilla parts, posed by `super.setupAnim`, read back onto the real rig. Its rig
  fields are `rig`-prefixed: same-named fields would **hide** the inherited ones rather than
  replace them, leaving two parts one keystroke apart, one of which draws nothing. The statue is a
  distinct pose (head bowed, shoulders forward, forearms drawn up) that the rise smoothsteps out
  of, and the six belt cloths are pushed by the leg on their own side, each only in the direction
  that leg can actually push it. Its chest and belt gems are a full-bright layer
  (`StoneColossusGemLayer`) **gated on dormancy** — dark while it is scenery, lit from the first
  tick of the rise, so a player can tell a statue from a boss that has already noticed them.

  Damage rules are the mob's identity too: `IS_PROJECTILE` damage ×0.5 ("arrows chip, they do not
  wound") and `minecraft:pickaxes` ×1.75 — the answer to a thing made of stone is to mine it. Any
  damage wakes it, so it can never be shot to death as a statue. Construct: immune to poison and
  wither, *not* fire.

  GMM ships the class, rig and texture; it registers nothing, so the size it is drawn at belongs to
  the consumer — Dungeons2 draws it at 7 blocks from a 2.75-block rig.

- 🎯 **`StalkGoal`** — keeps a mob pressing toward a target it *cannot reach*, standing as close
  under it as the floor allows instead of stopping wherever its path gave out. Written for the
  arena case that reads worst: a player up on a ledge or gallery plinking at a melee boss that
  stands in the middle of the room doing nothing. The stalk point is found by probing **back** from
  the target one block at a time until the navigation reports a reachable point, so it lands under
  the player rather than at the end of a path that quit early; the reach test and the probe are
  both cached on cooldowns, since each is a full path search. Ranks above the melee goal — a
  lower-priority goal can never take a flag a higher one holds — and its entry test is melee's
  exact complement, so it can never starve a mob that could be attacking instead.

- 📏 **`TallMeleeAttackGoal`** — melee reach for mobs tall enough that vanilla's test lies to them.
  Vanilla measures one 3D distance from the mob's feet to the target's feet, which for a seven-block
  construct counts its own height against it: a player standing level with its head is an arm's
  length from its face and six blocks away by that arithmetic, so it never swings and instead walks
  about below them looking for level ground (found in play, 2026-09-13). This splits the question —
  the vanilla reach horizontally, and vertically anywhere the mob's own body spans plus a block at
  each end. It does **not** widen the horizontal reach, so nothing becomes hittable that was not
  already hittable from the same floor.

  It also takes an optional **swing interval**, because vanilla's is a hard-coded 20 ticks inside
  `resetAttackCooldown()` and the field it sets is private — there is no override that changes it,
  so the goal keeps its own counter instead. A heavy mob should not swing at a light mob's rate.
  The counter deliberately survives goal restarts: melee stops and starts constantly in a real
  fight, and clearing it on entry would let a mob swing every time it re-engaged.

- 💥 **`GroundSlamGoal`** — the Stone Colossus's signature attack: wind up with both fists overhead,
  then hit everything in a radius at once. A single-target swing is beaten by circling; an area is
  beaten by *distance*, which turns the fight from a dodging problem into a positioning one. The
  wind-up is the point rather than a cost — the model raises the fists over exactly the ticks the
  goal counts before striking (`ISlammingMob` publishes that number, so the animation and the blow
  can never drift apart), so what the player sees **is** the timer. Damage falls off toward the rim
  but never to nothing, knockback lifts as well as shoves, and everything caught takes Slowness.

  Two consumer statics, unset by default: `damageSource` (a consumer with its own damage type gets
  attribution, a death message and something its gear can test for) and `blockEffect` — **whether a
  slam may break the world is a property of the world**, so a library that cannot know whose walls
  these are breaks nothing at all until told otherwise.

  Hits players and the mob's current target only, like the Annihilation Ray: a boss that knocks its
  own escort about disarms its own encounter, and stray hits turn `HurtByTargetGoal` into infighting
  the player watches instead of joining.

- 👊 **`IBurstingMob`** — the pose hook for a mob that takes a wall down with one wound-up punch,
  and the Stone Colossus's `burstPose`. Same timing contract as `ISlammingMob` (a synched flag, a
  server that counts its own ticks, a client that starts its own clock on the rising edge), because
  that contract is the fix for a real bug and not a style; **what differs is the pose, and it
  differs in the one way that matters** — a slam drives both fists into the FLOOR, a burst drives
  one fist horizontally into something at chest height. Reusing the slam's flag would have cost
  nothing to write and shown a wall falling while the mob punched the ground in front of it.

  The arm cocks back and **holds** — the hold is the tell, the same shape the slam's raise uses —
  with the striking shoulder drawn back, then comes through on the impact tick while the head
  counter-rotates and keeps watching the wall. Which fist is **synched rather than derived**: taking
  it from the animation clock would have been free and would have let two players watching the same
  blow see different arms, since each client's clock starts when the entity loaded there.

  A mob may implement both interfaces. They must not run at once, and **the model resolves that
  rather than the goals** — the two poses own the same arms, which is a fact about the rig that no
  goal can see. The slam wins: it is the attack that hurts somebody, and a wall that comes down a
  blow late costs nothing. The consumer of all this is Dungeons2's `SmashBlocksGoal`, which is where
  the decision that these walls may be broken belongs.

- 🪨 **`IHurlingMob` and `ThrowBoulderGoal`** — a heave and a throw for a mob that does NOT
  chase. `ThrowProjectileGoal` was already there and is the wrong shape for this: it is a thrower's
  whole fight (approach when out of range, back away when crowded, fists at point blank), and a slow
  brute that owns one room must not retreat and already has goals for closing and for point blank.
  What was missing is only the throw — stand still, heave, let go — so this is the narrow version.
  It **roots** the mob for the whole blow, requires **line of sight**, and has a range FLOOR as well
  as a ceiling, because a mob lobbing rocks at someone standing on its foot reads as broken.

  The pose is the third member of the slam/burst family and shares their timing contract. It reuses
  `ThrowProjectileGoal.ProjectileLauncher` rather than declaring a second identical interface, and
  the projectile stays the consumer's: whether a thrown rock may break the wall it lands on is a
  property of the world, so a library that cannot know whose walls these are throws nothing of its
  own.

- 🐂 **Minotaur** — a bull-headed brute built to close distance violently. Slow, heavy, hard to
  stagger and hard to run from: high knockback resistance, an attack that throws its target, and a
  charge (below). Ships with `MinotaurModel`, `MinotaurRenderer` and the `gmm:minotaur/weapons` item
  tag.

  It swings every **30 ticks**, not vanilla's 20: twelve damage landing three times in two seconds
  reads as a flurry rather than a heavy blow. Its melee goal is `TallMeleeAttackGoal` (below), since at
  2.6 blocks a player on a one-block step is measured further away than they look. Consumers that
  replace the Minotaur's melee goal (Dungeons2 swaps it for a pursuing one) must re-add the *tall*
  goal, not the vanilla one: `TallMeleeAttackGoal` is a `MeleeAttackGoal`, so a filter that removes
  the latter takes this with it.

  The tag is **deliberately empty in gmm**, unlike every other weapon pool here. The Minotaur has a
  signature weapon — a great axe — and the art for it lives in the consumers, so a vanilla-axe
  default would mean a consumer supplying the real thing still rolled a plain one two times in three.
  A gmm install with no consumer leaves the Minotaur bare-fisted, which
  `Minotaur#populateDefaultEquipmentSlots` documents as an intended look rather than a gap.

  `MinotaurModel` extends `HumanoidModel` for its *animation*, not its geometry: the seven vanilla
  part names are registered with **no cubes**, `super.setupAnim` poses them, and the real parts read
  the rotations back out. `translateToHand` walks the real arm chain, since the inherited version
  applies only the (now empty) vanilla arm's transform and would drop a held item at the mob's feet.
  The digitigrade leg half-cancels its thigh swing at the foot so the hoof stays level through a
  stride; the head is damped and clamped rather than tracking like a biped's; the two-segment tail
  gives its lower joint the base's angle from a fixed phase earlier, which is what makes it read as a
  tail rather than a rod.

- 🏃 **`ChargeAttackGoal`** — a wind-up, a run and one heavy hit, usable by any `PathfinderMob`.
  Fires only from the middle distance, so it is a way to *close* distance rather than a second melee
  attack. It stops the mob dead for the wind-up (the telegraph), then **locks the target's position**
  at the moment the run starts — a charge that steers is a homing missile, and a dodge should be
  rewarded. Movement goes through `PathNavigation` rather than `deltaMovement`, so the charge follows
  the floor, handles a step up, and does not bury the mob in a corridor wall. The impact reuses
  `doHurtTarget`, so armour, enchantments, damage events and knockback resistance all behave
  normally.

  Its extra damage is a **flat** `ADDITION`, not a multiplier, and this matters:
  `AttributeInstance.calculateValue` applies `MULTIPLY_BASE` *after* every `ADDITION`, and a held
  weapon's damage is an `ADDITION`. A percentage bonus would therefore compound with whatever is in
  the mob's hand, so arming a charging mob better would silently make its charge better, without
  limit and without anyone choosing it.

- 🐂 **`IChargingMob`** — opt-in pose hook for a mob that wants a visible tell while
  `ChargeAttackGoal` is winding up and running. Same contract as `ICastingMob`: called only via
  `instanceof`, never a hard cast, so a charging mob that wants no pose change simply does not
  implement it.

- 🗡️ **Orc Warlord** — the war-chief of an orc band: an `Orc` that leads rather than swings
  first. Three abilities that are one fight rather than three buttons. He **calls** reinforcements,
  he **rallies** what arrives (a periodic Strength + Speed refresh over a data-driven ally set), and
  he **alerts** that same set the moment he acquires a target — so spotting the chief is being
  spotted by the whole warband. He also keeps to the *edge* of his own troops (`AvoidCrowdGoal`), so
  a player's sweep or AoE catches grunts instead of him.

  **Extends `Orc`, not `GMMMonster`, and that is load-bearing:** `OrcModel.setupAnim` casts its
  entity to `Orc` to read the shoulder-pad/hair/bracer bits, so a warlord that were not an Orc would
  crash the renderer on first sight of one. It also inherits the cosmetic roll, the data-driven
  weapon and the ranged-throw option, which is why he reads as *his own warband's* leader rather
  than a different monster wearing red. The two ally-alerting target goals **replace** the pair `Orc`
  installs rather than sitting above them — both share `Goal.Flag.TARGET`, so a leftover pair would
  never run and would read as intent to whoever came next.

  Rally cadence and crowd-spacing are `SkeletonChampion`'s deliberately, down to the same
  `gmm:mob_config` keys — two pack leaders behaving by different rules would be two things to learn
  for no gain. The **summon is four times the rally's cadence, not twice**: the rally refreshes a
  buff and can afford to be frequent, while the horn adds *bodies*, and bodies do not expire.

  **Two consumer hooks, and both fail silently** — the same trap as `Orc.projectileLauncher`, so
  they are documented on the class rather than left to be discovered:
  `OrcWarlord.summonMobs` (unset, the horn goal is never added and the chief never calls anyone) and
  the `gmm:orc_warlord/rally_allies` entity-type tag, which gmm ships **empty** because gmm registers
  no entities (unpopulated, both the rally and the alert reach nothing). A warlord with neither is a
  slightly tough orc that looks like a boss.

  Ships with `OrcWarlordRenderer` (a visual-only 1.2× scale over the rank and file — consumers should
  size the hitbox as a plain Orc, or the chief wedges in the doorways his own warband walks through)
  and the `gmm:orc_warlord/weapons` item tag, defaulting to iron/diamond/netherite axes so a chief
  carries a real weapon rather than the warband's chipped stone one. An emptied pool falls back to
  `gmm:orc/weapons` rather than to bare fists.

  He always spawns in his **full kit** — both shoulder pads, the hair and the bracers — because the
  kit is what tells a player at a glance which orc is the chief. `Orc#finalizeSpawn` rolls each bit
  as an independent coin flip, so `OrcWarlord#finalizeSpawn` sets all four *after* calling `super`.
  The bits are named by `Orc.ALL_APPAREL`, composed from the four position constants (now
  `protected`) rather than written as `0b1111`, so a fifth model part is worn by whoever asks for the
  full set. `ALL_APPAREL` includes HAIR, which is not armour: the byte is one model-part field.

- ⚓ **Anchoring, for every GMM mob** — a consumer can post any GMM mob to guard a position by
  calling vanilla's own `Mob#restrictTo(BlockPos, int)` on the instance it just placed. An anchored
  mob keeps to its post while idle and never despawns; an unanchored one is untouched, so this is
  opt-in per *instance*, not per mob type. New `Anchor` helper plus four members on `GMMMonster` and
  `GMMFlyingMonster`.

  Vanilla leaves two holes that make `restrictTo` alone insufficient, and both are now closed in one
  place: `Mob#checkDespawn` never consults the restriction, so a posted guardian wandered off the
  despawn cliff like any natural spawn; and the restrict centre/radius are persisted by nothing at
  all (`Entity#saveWithoutId` writes `Glowing`, `Silent`, `NoGravity` and `Invulnerable` — vanilla
  only ever sets a restriction on villagers, whose brain re-derives a home from a bed), so a
  guardian came back from a chunk unload free to wander and free to despawn.

  Anchoring is deliberately **not a leash**. The radius gates despawning and the positions the
  wander goals pick — `WaterAvoidingRandomStrollGoal` runs its candidates through
  `isWithinRestriction`, which is what keeps an idle guardian in its room with no extra goal — and
  it is suspended while the mob is engaged. Left unqualified it does something worse than leash: a
  guardian that chased an intruder out of its room spends the rest of its life trying to wander
  back, mid-fight included. `isAnchorSuspended()` is the overridable hook, defaulting to "has a
  target"; a mob with a dormant/active split of its own overrides it. No goals are installed — a
  consumer wanting a mob to actively walk back to its post adds `MoveTowardsRestrictionGoal`.

- 🎨 **Art for the Paralysis, Harm, Disintegrate and Disarm spells** —
  `gmm:item/paralysis_spell`, `harm_spell`, `disintegrate_spell` and `disarm_spell`, animated
  (each with its `.mcmeta`), from Dungeon Denizens (where Paralysis's is `slow.png`). gmm still
  registers no items: a consumer registers an art-only item whose model points at the texture and sets
  the spell's `itemSupplier`, exactly as for `rock` and `withering_gaze_spell`. Left unset, the
  spells keep drawing as a fire charge — which reads as the wrong spell, since Fire Spout is the one
  that really is fire.

- 🎯 **`GMMDamageTypes.source(level, key, direct, causing)`** — the entity-carrying form, for
  anything thrown. The entity-less `source(level, key)` has no position, and vanilla's shield test
  (`LivingEntity#isDamageSourceBlocked`) answers "not blocked" the moment the source position is
  null, because it cannot tell whether the hit came from in front.

- 🟪 **Black Pudding** — the ooze family's fastest and deadliest member. Where the Gelatinous Cube
  is a slow trap and the Gray Ooze a stationary ambusher, this one actively runs you down: 30 HP,
  7 attack damage, and 0.22 movement speed — the family's fastest by a clear margin (Ochre Jelly's
  0.18 was the previous high), but deliberately still under a vanilla Zombie's 0.23, so it outpaces
  the other oozes without outpacing the player. Walking away from it stays a viable option.
- Two mechanics on top of the stat line, each deliberately bounded so they don't cancel the other's
  counterplay:
  - **Tendril lash** — an adult strikes from `reachBonus` blocks (default 1.0) beyond normal melee
    range, so backpedaling doesn't buy the usual safety margin. Note
    that vanilla's base range for this mob is already 1.96 blocks centre-to-centre, so the bonus
    lands the strike at ~2.96 blocks — about 2.2 blocks of visible air.
    The strike is animated by a **pseudopod** drawn procedurally by the new shared `TendrilRenderer`:
    a tapered tube generated at runtime between the body's front face and the victim, whipping out
    along an arc that bows mid-strike and straightens as it lands, then retracting. Not cuboid
    geometry — a stretched `ModelPart` can only ever be a straight line, and cannot arc at all.
    No wind-up — damage lands first and the strike follows through, the way a zombie's swing *is* its
    hit, rather than telegraphing like the Bodak's death gaze. Crucially it
    fires off a **landed-hit counter, not vanilla swing state**: `MeleeAttackGoal` swings before
    `doHurtTarget` and the cooldown gate rejects roughly half those attempts, so animating off the
    swing would show a strike on blows dealing no damage.
  - **Split on slashing/lightning** — the D&D-canonical trigger, translated to Minecraft as "struck
    by a sword or an axe, or by lightning" — Minecraft has no slashing/blunt damage typing, so the
    trigger reads the attacker's mainhand item against `ItemTags.SWORDS`/`ItemTags.AXES` rather than a
    damage category. Unlike Ochre Jelly, which splits on *any* melee hit, this is narrow on purpose:
    a pickaxe, a shovel, a bare fist, arrows, or fire all kill it without splitting, and that
    asymmetry is the mechanic's entire counterplay.
- Split children are bounded and strictly weaker in kind, not just in numbers: each pudding has its
  own split budget, `maxSplits` (default 1, saved as `SplitsRemaining` so a chunk reload can't refill
  it), `maxGeneration` (default 3) caps the chain, each generation halves max health, and **only a
  generation-0 adult can lash** — so only the adult has the extended reach, and the strike itself is the tell for which one
  out-reaches you. Without that, a corridor of puddings would be an unbroken wall of long-reach
  attackers with no gap to retreat through. One adult yields at most `s + s² + … + s^G` descendants
  (`s = maxSplits`, `G = maxGeneration`), which is 3 at the defaults.
- **`TendrilRenderer`** — shared, library-level geometry for "a limb that reaches far beyond its
  body": a tapered, arcing tube generated between two points, with length, taper and curvature all
  continuous parameters. Endpoints are resolved per frame rather than baked, so a caller can either
  fire and forget (Black Pudding's strike) or track a live, moving target (the planned Roper/Reaper
  grapple-and-reel tentacle). Uses the caller's own `VertexConsumer`, so the tube inherits its
  parent's texture, render type, lighting and hurt-flash for free — deliberately not the beacon-beam
  render type, which is full-bright and translucent and would make a wet physical limb glow.
- **`ExtendedReachMeleeAttackGoal`** — a `MeleeAttackGoal` whose reach takes a supplied bonus, so a
  mob can vary it live or return zero. Needed because overriding `Mob#getMeleeAttackRangeSqr` looks
  like the hook but does nothing for melee: in 1.20.1 `MeleeAttackGoal` never calls it, and its own
  `getAttackReachSqr` recomputes the range inline from `mob.getBbWidth()`. Black Pudding uses it; the
  planned Roper/Reaper tentacle will need the same.
- `BlackPuddingModel` — a single body cube at vanilla slime's exact dimensions, so the family keeps
  one silhouette. It needs its own model class purely to host the procedural lash; there is no other
  geometry. Decorative cuboids were tried in three passes (four corner tendrils, then trailing slime
  shapes, then a blob on the leading face) and all were cut after in-game review — the mob is
  deliberately a plain black cube distinguished by what it does, not what it grows. No translucent
  outer layer: a black pudding is opaque.

### Changed
- 🚪 **Orcs can break doors to reach a target — opt-in per entity id.** With the `gmm:mob_config`
  flag `breakDoors` set (under `"flags"`), an `Orc`, Orc Shaman or Orc Warlord breaks wooden doors in
  its way while it has a target, on any difficulty, through the new `HuntingBreakDoorGoal`. With no
  target it treats doors as walls, so wandering orcs do not plan paths into doors they will not
  break. It also breaks an *open* door when the mob is too wide to get past the panel (over 0.625):
  a door-walking orc registered at 0.9 would otherwise jam against it. **Off by default**, so a
  consumer's overworld orcs keep leaving village doors alone; a dungeon consumer turns it on for its
  own entity ids (each of the three reads its own). Needs the `mobGriefing` game rule; iron doors
  stop it. `doorBreakTime` (under `"properties"`, ticks, default 240 like a zombie; unlike vanilla,
  values under 240 are honoured).

  **Consumers: register orcs under 1.0 wide (0.9).** The pathfinder sizes a mob as
  `floor(width + 1)` blocks, so at exactly 1.0 an orc counts as two blocks wide and never plans a
  path through a 1-wide doorway, so it never reaches the door to break it. See `Orc`'s javadoc.

  **Once an orc starts on a door, it finishes.** It needs a target to start, but not to carry on:
  a shut door blocks the orc's sight, and a mob forgets a target it cannot see after 3 seconds, so
  without this it gave up long before the door broke. **Any wooden door counts**, not only vanilla
  door blocks: a modded door that tells the pathfinder it is a shut wooden door (Forge's
  `getBlockPathType`) is found and broken too, such as DungeonBlocks' three- and four-tall doors.
  **An orc remembers its quarry for 10 seconds and breaks the door in the way.** It no longer
  needs the door on its planned path: stopped within a block and a half of a door that stands
  between it and where its quarry was, it hacks at it. Before, an orc that saw you through a door
  too narrow for it, or lost sight of you as the door shut, often just stood there.

- 🛡️ **Six spells now carry their caster: Harm, Disintegrate, Fire Spout, Firewall Column, Spike
  Growth and Withering Gaze.** Each hurts through the new `source(level, key, this, owner)`. Until
  now **no shield could block any of them**, whichever way the player faced — see the `source`
  entry above. Carrying the entities also gives the kill credit, the retaliation target and the
  "… by X" death message their attacker.

  **Balance note:** these damage types are `when_caused_by_living_non_player`, which only scales
  with difficulty when a living non-player caused the damage — so until now none of them scaled, and
  now they do, as arrows always have. On Hard, Harm's 6 becomes 9. Paralysis and Rock already carried
  their entities and are unchanged. **Bodak's Death Gaze is deliberately not changed** (it builds the
  same entity-less source): making the Bodak's near-lethal stare shield-blockable is a balance call
  about the Bodak, not a fix.

- 🗡️ **`OrcModel` and `OrcShamanModel` no longer use the hidden-cubes hack.** Both registered the
  seven vanilla parts as *real cubes* and hid them with `visible = false`, then placed a held item by
  hand-tuning the hidden `rightArm` to `(-6.5, 4.0)` so the inherited `translateToHand` happened to
  land near the fist. The vanilla names are now registered with **no cubes** and `translateToHand`
  walks the real arm chain (`orcBody > orc*Arm > orc*LowerArm`), which is the same pattern
  `MinotaurModel` uses.

  The hack drifted with the swing, which is exactly what the model's original comment complained
  about ("can't get the held item to rotate/swing properly with the arm") — a single rotation about
  the hidden arm's pivot cannot reproduce a two-bone arm with an elbow bend. Measured distance from
  the item origin to the forearm's fist point: **0.64 units at rest, 3.03 at ±60° of swing**; the chain
  version is 0.00 at every angle. Right-hand placement at rest is unchanged to within 0.1 units, so
  nothing visibly moves for an existing orc. The hidden cubes also overlapped real orc UV regions
  (`texOffs(0,0)` is the torso), harmless only because they never rendered.

- ⚓ **Grave Zombie, Animated Armor and Wood Golem now share the one anchor implementation.** All
  three had grown their own copy of the same `checkDespawn` override, the same `isWithinRestriction`
  exemption and the same `HomePosX/Y/Z` + `HomeRadius` save-data block. Behaviour is unchanged and
  the tag names are kept verbatim, so guardians already standing in an existing world stay anchored;
  each mob now only states the part that was ever specific to it — the grave zombie's anchor holds
  until it rises (its active *phase*, not merely having a target) and the armour's until it
  activates, both now expressed as one-line `isAnchorSuspended()` overrides.

- **Orc and Orc Shaman skin retextured.** The skin was a cool steel blue (`#37627A`) painted as a
  smooth gradient — the orc's body panel alone carried 164 unique colours, its head another 136,
  which reads as an airbrushed model rather than a Minecraft mob. Skin is now quantised to four flat
  shades chosen from a fixed lookup table, with a low-amplitude deterministic speckle so large flat
  panels do not read as vinyl. Orc is green (`#2A3822` / `#3B4E2C` / `#4C6438` / `#5C7744`); Orc
  Shaman is ashen grey (`#2E332E` / `#414841` / `#555D55` / `#677067`). Clothing, belt, staff, eyes
  and tusks are untouched — the recolour is hue-masked to skin only.
- The two textures needed different luminance band cut-offs (orc 58/76/90, shaman 150/163/172)
  because the shaman's source blue was much lighter, but both map onto the same four palette values
  so the two mobs read as one species. The shaman is therefore noticeably darker-skinned than it was.

Originals and the generator live in `art/` (`art/reskin_orc.py`, `art/textures/entity/`), outside
`src/main/resources` so none of it ships in the jar. A third unused variant (`orc_jade.png`) is kept
there for a future orc variant.

### Fixed
- 🗡️ **Orc / Orc Shaman offhand items rendered in the wrong place.** Only the *right* hidden
  vanilla arm was ever hand-tuned; `left_arm` kept vanilla's `(5.0, 2.0)`, so an item in an Orc's
  offhand drew **1.5 units across and 2 up** from the actual left fist. Latent because the Orc equips
  an empty offhand by default — it would have appeared the moment a consumer gave one a shield.
  Fixed by the `translateToHand` refactor above, which derives both hands from the real geometry.
- 🧟 **Grave Zombie** — a dormant zombie came back from a chunk unload/reload **visible**, showing as
  a zombie head stuck in the floor rather than as a hidden grave. Being burrowed is two things — AI
  off and invisible — and only the first survived a save: `Mob` persists `NoAi`, but nothing at all
  persists the `Invisible` shared-flag bit (`Entity#saveWithoutId` writes `Glowing`, `Silent`,
  `NoGravity` and `Invulnerable`, and vanilla otherwise only ever gets invisibility from a potion
  effect, which is persisted in its own right). The head showed because `GraveZombieModel` sinks the
  rig 26 model units and deliberately stops short of burying it, on the assumption that a fully
  buried zombie is invisible anyway. `readAdditionalSaveData` now restores the flag alongside the
  phase it already restored, so the state can no longer come back half-applied. Nothing else changes:
  a zombie caught mid-reburrow still finishes sinking and sets the flag itself.
- 🧟 **Grave Zombie** — the buried pose now sinks the rig *fully* under the ground plane
  (`SINK_DEPTH` 26 → 34 model units). The humanoid rig spans model y -8 to 24, so 32 is the exact
  depth that drops the crown of the head to ground level and the rest is margin for the hat and armor
  layers. The old 26 was chosen deliberately, on the reasoning that a buried zombie is invisible and
  the sink only had to read as "emerging" mid-transition — so the invisibility flag was the only
  thing hiding the last ~5 units. It isn't any more. Visible effect while surfacing: the zombie now
  climbs half a block further out of the ground over the same telegraph.

- **Shrieker and Violet Fungus can no longer be pushed out of place.** Both are rooted plants, but `setNoAi(true)` and `MOVEMENT_SPEED 0` only stop them moving *themselves* — neither touches physics, so entity collision (`EntitySelector.pushableBy` → `Entity.isPushable`) let a player walking into one slide it across the floor. Both now override `isPushable()` to `false`, as vanilla's `ArmorStand` does for the same reason. Deliberately code rather than datapack: a pushable plant is a bug in any pack.
- Shrieker and Violet Fungus now ship `KNOCKBACK_RESISTANCE 1.0`, so a *hit* no longer slides them either — the same visual bug arriving by the other route, and the likelier one since they are monsters and get attacked. Unlike `isPushable` this stays a knob: `GMMMonster#applyConfigAttributes` overwrites it from a `mob_config`'s `knockbackResistance` when a pack sets one.

Both were found from Dungeons2, which grows these two as floor decoration and so is the first
consumer to have a lot of them standing about in one place. Dungeon Denizens has the same mobs and
had the same behaviour.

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
