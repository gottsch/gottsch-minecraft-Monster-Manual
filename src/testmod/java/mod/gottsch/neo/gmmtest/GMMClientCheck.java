package mod.gottsch.neo.gmmtest;

import mod.gottsch.neo.gmm.core.effect.GMMMobEffects;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import mod.gottsch.neo.gmm.core.entity.monster.StoneColossus;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Checks gmm in a dev client, by eye and by log: with {@code -Pclientcheck=true} it makes a flat world,
 * shows every gmmtest mob in turn and takes a screenshot of each, then fights the mobs whose behaviour
 * the 1.21.1 port changed and logs a {@code [clientcheck] PASS} or {@code FAIL} line for each, and quits.
 * The pictures go to {@code run/screenshots}, the lines to {@code run/logs/latest.log}.
 * <p>
 * The player fights in survival with Resistance V, so no hit hurts, but every hit is still counted:
 * {@link LivingIncomingDamageEvent} fires before resistance is applied.
 *
 * @author Mark Gottschling on 12/15/2026
 */
@EventBusSubscriber(modid = GMMTest.MOD_ID, value = Dist.CLIENT)
public final class GMMClientCheck {
    private static final boolean ON = Boolean.getBoolean("gmm.clientcheck");
    private static final String WORLD = "gmmcheck";
    private static final int SETTLE = 15;
    /** the flat world's surface: the player stands at y -60 */
    private static final int Y = -60;

    /** what hit the player, by the attacking entity type and by the direct one (a projectile) */
    private static final Map<String, Integer> HITS = new ConcurrentHashMap<>();
    /** effects given to the player */
    private static final Set<String> EFFECTS = ConcurrentHashMap.newKeySet();

    private static final List<Step> STEPS = new ArrayList<>();
    private static boolean worldStarted;
    private static int ticks;
    private static int start = -1;
    private static int next = 60;
    private static int index;
    private static float wightHealth;

    /** an action, and how many server ticks to wait after it before the next step */
    private record Step(int delay, Consumer<Minecraft> action) { }

    private GMMClientCheck() { }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ON) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!worldStarted) {
            if (mc.screen instanceof TitleScreen) {
                worldStarted = true;
                // a single-player server pauses with the pause menu, which opens whenever the window loses focus
                mc.options.pauseOnLostFocus = false;
                mc.getWindow().setWindowed(1600, 900);
                plan();
                createWorld(mc);
            }
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        // the server's ticks, not the client's: after the world loads the client runs extra ticks to
        // catch up, and a wait counted in client ticks then passes in a fraction of the time
        ticks = mc.getSingleplayerServer().getTickCount();
        if (start < 0) {
            start = ticks;
        }
        if (ticks - start < next) {
            return;
        }
        if (index >= STEPS.size()) {
            GMMTest.LOGGER.info("[clientcheck] done");
            mc.stop();
            return;
        }
        Step step = STEPS.get(index++);
        next = ticks - start + step.delay();
        step.action().accept(mc);
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!ON || !(event.getEntity() instanceof ServerPlayer)) {
            return;
        }
        Entity attacker = event.getSource().getEntity();
        Entity direct = event.getSource().getDirectEntity();
        if (attacker != null) {
            HITS.merge(id(attacker.getType()), 1, Integer::sum);
        }
        if (direct != null && direct != attacker) {
            HITS.merge(id(direct.getType()), 1, Integer::sum);
        }
    }

    /** server ticks at which a Stone Colossus started a slam, for the slam check */
    private static final List<Integer> SLAMS = new CopyOnWriteArrayList<>();
    private static volatile boolean wasSlamming;

    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (ON && event.getEntity() instanceof StoneColossus colossus && !colossus.level().isClientSide()) {
            boolean slamming = colossus.isSlamming();
            if (slamming && !wasSlamming) {
                SLAMS.add(colossus.level().getServer().getTickCount());
            }
            wasSlamming = slamming;
        }
    }

    @SubscribeEvent
    public static void onEffectAdded(MobEffectEvent.Added event) {
        if (ON && event.getEntity() instanceof ServerPlayer) {
            EFFECTS.add(event.getEffectInstance().getEffect().getRegisteredName());
        }
    }

    /* ---------------------------------------------------------------- the plan */

    /** {@code -Dgmm.clientcheck.only=<mob>} runs only that mob's fight */
    private static final String ONLY = System.getProperty("gmm.clientcheck.only", "");

    private static void plan() {
        if (!ONLY.isEmpty()) {
            step(SETTLE, mc -> {
                mc.options.hideGui = true;
                command(mc, "gamerule spawn_mobs false");
                command(mc, "gamerule advance_time false");
            });
            if (ONLY.equals("wake")) {
                wake();
            } else if (ONLY.equals("slam")) {
                slam();
            } else {
                fight(ONLY, 3, "only", hitBy(ONLY));
            }
            return;
        }
        step(SETTLE, mc -> {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            command(mc, "gamerule spawn_mobs false");
            command(mc, "gamerule advance_time false");
            command(mc, "gamerule advance_weather false");
            command(mc, "gamerule fire_spread_radius_around_player 0");
            command(mc, "difficulty normal");
        });

        // every mob, standing still, facing the camera
        for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
            EntityType<?> type = mob.type().get();
            float size = Math.max(type.getWidth(), type.getHeight());
            int distance = Math.round(3 + size * 1.3F);
            step(SETTLE, mc -> {
                reset(mc, GameType.CREATIVE);
                night(mc);
                spawn(mc, mob.name(), 0.5, Y, distance + 0.5, 160F, true);
            });
            step(SETTLE, mc -> {
                shoot(mc, "look_" + mob.name());
                // a mob that turned away from the camera after spawning shows up here
                onServer(mc, player -> near(player, mob.name()).forEach(e -> GMMTest.LOGGER.info(
                        "[clientcheck] facing {} yRot={} body={} head={}", mob.name(), e.getYRot(), e.yBodyRot, e.getYHeadRot())));
            });
        }
        // a vanilla mob, lit and placed the same way: the control for shadows and lighting
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            night(mc);
            command(mc, "summon minecraft:zombie 0.5 " + Y + " 5.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[160f,0f]}");
        });
        step(SETTLE, mc -> shoot(mc, "look_vanilla_zombie"));
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            night(mc);
            command(mc, "summon minecraft:skeleton 0.5 " + Y + " 5.5 {NoAI:1b,PersistenceRequired:1b,Rotation:[160f,0f],"
                    + "equipment:{mainhand:{id:\"minecraft:bow\",count:1}}}");
        });
        step(SETTLE, mc -> shoot(mc, "look_vanilla_skeleton"));

        // melee reach on the large mobs, and the Black Pudding's lash and tendril
        fight("minotaur", 5, "melee reach", hitBy("minotaur"));
        fight("stone_colossus", 6, "melee reach", hitBy("stone_colossus"));
        fight("orc_warlord", 5, "melee reach", hitBy("orc_warlord"));
        fight("black_pudding", 4, "lash reach", hitBy("black_pudding"));
        fight("gelatinous_cube", 4, "engulf paralyzes", () -> effect(GMMMobEffects.PARALYZED.getId().toString()));
        fight("shrieker", 3, "shriek darkens", () -> effect(GMMMobEffects.SHRIEKER_DARKNESS.getId().toString()));
        fight("beholder", 9, "spells hit", GMMClientCheck::spellHits);
        fight("bodak", 6, "withering gaze hits", hitBy("bodak"));
        fight("animated_armor", 3, "wakes and hits", hitBy("animated_armor"));
        wake();
        fight("animated_weapon", 4, "hits", hitBy("animated_weapon"));
        fight("grave_zombie", 5, "digs up and hits", hitBy("grave_zombie"));

        // Bodak: in the sun it panics and runs faster
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            command(mc, "time set noon");
            spawn(mc, "bodak", 0.5, Y, 6.5, 180F, false);
        });
        step(60, mc -> { });
        step(SETTLE, mc -> onServer(mc, player -> {
            List<String> problems = new ArrayList<>();
            List<LivingEntity> bodaks = near(player, "bodak");
            if (bodaks.isEmpty()) {
                problems.add("no bodak");
            } else {
                var speed = bodaks.get(0).getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed.getValue() <= speed.getBaseValue()) {
                    problems.add("speed " + speed.getValue() + " is not above its base " + speed.getBaseValue());
                }
            }
            report("bodak sun panic", problems);
        }));

        // Bloater: bursts into a cloud of its own green when killed
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            night(mc);
            spawn(mc, "bloater", 0.5, Y, 5.5, 160F, true);
        });
        step(5, mc -> command(mc, "kill @e[type=gmmtest:bloater]"));
        step(SETTLE, mc -> {
            shoot(mc, "bloater_cloud");
            onServer(mc, player -> {
                List<String> problems = new ArrayList<>();
                List<AreaEffectCloud> clouds = player.level().getEntitiesOfClass(AreaEffectCloud.class, player.getBoundingBox().inflate(16));
                if (clouds.isEmpty()) {
                    problems.add("no cloud");
                } else if (clouds.get(0).getParticle() instanceof ColorParticleOption colour) {
                    int rgb = Math.round(colour.getRed() * 255) << 16 | Math.round(colour.getGreen() * 255) << 8 | Math.round(colour.getBlue() * 255);
                    if (rgb != 0x6C8A2C) {
                        problems.add(String.format("cloud colour %06X, expected 6C8A2C", rgb));
                    }
                } else {
                    problems.add("cloud particle " + clouds.get(0).getParticle().getType() + " has no colour");
                }
                report("bloater cloud", problems);
            });
        });

        // Frost Skeleton: freezes the water around it
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            command(mc, "fill -3 " + (Y - 1) + " 3 4 " + (Y - 1) + " 10 water");
            command(mc, "setblock 0 " + (Y - 1) + " 6 stone");
            night(mc);
            // with NoAI a mob never sets onGround, and it only freezes water while on the ground
            command(mc, "summon gmmtest:frost_skeleton 0.5 " + Y + " 6.5 {PersistenceRequired:1b,Rotation:[160f,0f],"
                    + "active_effects:[{id:\"minecraft:slowness\",amplifier:9b,duration:-1}]}");
        });
        step(40, mc -> { });
        step(SETTLE, mc -> {
            shoot(mc, "frost_skeleton_ice");
            onServer(mc, player -> {
                int ice = 0;
                for (BlockPos pos : BlockPos.betweenClosed(-3, Y - 1, 3, 4, Y - 1, 10)) {
                    if (player.level().getBlockState(pos).is(Blocks.FROSTED_ICE)) {
                        ice++;
                    }
                }
                report("frost skeleton ice", ice > 0 ? List.of() : List.of("no frosted ice around it"));
            });
        });
        step(SETTLE, mc -> command(mc, "fill -3 " + (Y - 1) + " 3 4 " + (Y - 1) + " 10 grass_block"));

        // undead: Instant Health hurts a Wight, Smite does more to it, and the Wither leaves the undead alone
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            night(mc);
            spawn(mc, "wight", 0.5, Y, 5.5, 160F, true);
        });
        step(5, mc -> onServer(mc, player -> {
            wightHealth = near(player, "wight").stream().findFirst().map(LivingEntity::getHealth).orElse(-1F);
            command(mc, "effect give @e[type=gmmtest:wight] instant_health 1 0");
        }));
        step(SETTLE, mc -> onServer(mc, player -> {
            float after = near(player, "wight").stream().findFirst().map(LivingEntity::getHealth).orElse(-1F);
            report("healing hurts the wight", after >= 0 && after < wightHealth ? List.of()
                    : List.of("health " + wightHealth + " -> " + after));
            report("smite", smite(player));
            report("wither ignores the undead", witherFriends(player.level()));
        }));

        // the glowing particles: Burning Aura, Electric Spark, Oculus Orb, with other mobs behind them
        step(SETTLE, mc -> {
            reset(mc, GameType.CREATIVE);
            night(mc);
            spawn(mc, "burning_skeleton", -1.5, Y, 4.5, 160F, true);
            spawn(mc, "electric_skeleton", 2.5, Y, 4.5, 160F, true);
            spawn(mc, "beholder", 0.5, Y + 1, 9.5, 160F, true);
            spawn(mc, "orc", -3.5, Y, 8.5, 160F, true);
            spawn(mc, "wight", 4.5, Y, 8.5, 160F, true);
        });
        step(40, mc -> shoot(mc, "particles_1"));
        step(SETTLE, mc -> shoot(mc, "particles_2"));
    }

    /**
     * six suits of Animated Armor around a survival player must all wake. One suit is not enough: a
     * wake-up check that only works for even entity ids passes or fails by the id it happens to get.
     */
    private static void wake() {
        // a step's delay is the wait after it: 100 ticks for the suits to notice the player
        step(100, mc -> {
            reset(mc, GameType.SURVIVAL);
            night(mc);
            command(mc, "effect give @s resistance infinite 4 true");
            // the first suits to wake would otherwise knock the player out of the others' range
            command(mc, "attribute @s minecraft:knockback_resistance base set 1");
            for (int i = 0; i < 6; i++) {
                double angle = i * Math.PI / 3;
                spawn(mc, "animated_armor", 0.5 + Math.sin(angle) * 3, Y, 0.5 + Math.cos(angle) * 3, 0F, false);
            }
        });
        step(SETTLE, mc -> onServer(mc, player -> {
            List<LivingEntity> suits = near(player, "animated_armor");
            List<String> problems = new ArrayList<>();
            if (suits.size() != 6) {
                problems.add(suits.size() + " suits, expected 6");
            }
            int odd = 0;
            for (LivingEntity suit : suits) {
                if (suit.getId() % 2 != 0) {
                    odd++;
                }
                if (!((mod.gottsch.neo.gmm.core.entity.monster.construct.AnimatedArmor) suit).isActive()) {
                    problems.add("id " + suit.getId() + " asleep after " + suit.tickCount + " ticks at "
                            + String.format("%.2f", suit.distanceTo(player)));
                }
            }
            GMMTest.LOGGER.info("[clientcheck] wake: {} suits, {} with odd ids", suits.size(), odd);
            report("every animated armor wakes", problems);
        }));
    }

    /**
     * The Stone Colossus's slam must come round on its cooldown (140 ticks, plus 40 of wind-up and
     * recovery), not twice that. Before 2026-12-17 the cooldown counted down in canUse(), which the
     * goal selector only calls every other tick. -Pclientcheck=true -PclientcheckOnly=slam
     */
    private static void slam() {
        step(SETTLE, mc -> {
            reset(mc, GameType.SURVIVAL);
            night(mc);
            command(mc, "effect give @s resistance infinite 4 true");
            command(mc, "effect give @s saturation infinite 0 true");
            command(mc, "effect give @s regeneration infinite 4 true");
            // its fist would otherwise throw the player out of slam range
            command(mc, "attribute @s minecraft:knockback_resistance base set 1");
            SLAMS.clear();
            wasSlamming = false;
            spawn(mc, "stone_colossus", 0.5, Y, 3.5, 180F, false);
        });
        // 40 ticks to rise, then 30 seconds of fighting
        step(640, mc -> shoot(mc, "slam_stone_colossus"));
        step(SETTLE, mc -> {
            List<Integer> gaps = new ArrayList<>();
            for (int i = 1; i < SLAMS.size(); i++) {
                gaps.add(SLAMS.get(i) - SLAMS.get(i - 1));
            }
            GMMTest.LOGGER.info("[clientcheck] slam: {} slams, gaps {}", SLAMS.size(), gaps);
            List<String> problems = new ArrayList<>();
            if (SLAMS.size() < 3) {
                problems.add(SLAMS.size() + " slams in 30 seconds, expected at least 3; gaps " + gaps);
            }
            gaps.stream().filter(g -> g > 220).forEach(g -> problems.add("a gap of " + g + " ticks between slams"));
            report("stone colossus slams on its cooldown", problems);
        });
    }

    /** a fight: the mob comes at a survival player; screenshots part way, then the check */
    private static void fight(String name, int distance, String check, Supplier<List<String>> result) {
        step(SETTLE, mc -> {
            reset(mc, GameType.SURVIVAL);
            night(mc);
            command(mc, "effect give @s resistance infinite 4 true");
            command(mc, "effect give @s saturation infinite 0 true");
            HITS.clear();
            EFFECTS.clear();
            if (name.equals("grave_zombie")) {
                // it only digs up through dirt
                command(mc, "fill -8 " + (Y - 1) + " -4 8 " + (Y - 1) + " 12 dirt");
            }
            spawn(mc, name, 0.5, Y, distance + 0.5, 180F, false);
        });
        step(60, mc -> shoot(mc, "fight_" + name + "_1"));
        step(40, mc -> shoot(mc, "fight_" + name + "_2"));
        step(100, mc -> {
            shoot(mc, "fight_" + name + "_3");
            onServer(mc, player -> near(player, name).forEach(mob -> state(player, mob)));
        });
        step(SETTLE, mc -> report(name + " " + check, result.get()));
    }

    private static Supplier<List<String>> hitBy(String name) {
        return () -> HITS.containsKey("gmmtest:" + name) ? List.of() : List.of("no hit from " + name + "; hits: " + HITS);
    }

    private static List<String> effect(String id) {
        return EFFECTS.contains(id) ? List.of() : List.of("no " + id + "; effects: " + EFFECTS + ", hits: " + HITS);
    }

    private static List<String> spellHits() {
        Set<String> spells = Set.of("gmmtest:slow", "gmmtest:harm", "gmmtest:disintegrate", "gmmtest:disarm");
        boolean spell = HITS.keySet().stream().anyMatch(spells::contains);
        return spell ? List.of() : List.of("no spell hit the player; hits: " + HITS);
    }

    /** Smite must add damage against a Wight and not against an Orc */
    private static List<String> smite(ServerPlayer player) {
        ServerLevel level = player.level();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SMITE), 5);
        Entity wight = GMMTestEntities.WIGHT.get().create(level, EntitySpawnReason.COMMAND);
        Entity orc = GMMTestEntities.ORC.get().create(level, EntitySpawnReason.COMMAND);
        float onWight = EnchantmentHelper.modifyDamage(level, sword, wight, player.damageSources().playerAttack(player), 6F);
        float onOrc = EnchantmentHelper.modifyDamage(level, sword, orc, player.damageSources().playerAttack(player), 6F);
        wight.discard();
        orc.discard();
        return onWight > 6F && onOrc == 6F ? List.of() : List.of("damage on wight " + onWight + ", on orc " + onOrc + " (base 6)");
    }

    /** every undead type must be a wither friend, or the Wither attacks it */
    private static List<String> witherFriends(ServerLevel level) {
        List<String> problems = new ArrayList<>();
        int undead = 0;
        for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
            EntityType<?> type = mob.type().get();
            if (type.builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) {
                undead++;
                if (!type.builtInRegistryHolder().is(EntityTypeTags.WITHER_FRIENDS)) {
                    problems.add(mob.name());
                }
            }
        }
        if (undead == 0) {
            problems.add("no gmmtest type is undead");
        } else {
            GMMTest.LOGGER.info("[clientcheck] {} undead types checked against #minecraft:wither_friends", undead);
        }
        return problems;
    }

    /* ---------------------------------------------------------------- helpers */

    private static void step(int delay, Consumer<Minecraft> action) {
        STEPS.add(new Step(delay, action));
    }

    /**
     * clears the mobs and puts the player back at the start, looking down the +z axis. The mobs are
     * discarded, not killed, so no drops or dying bodies show in the next picture.
     */
    private static void reset(Minecraft mc, GameType mode) {
        onServer(mc, player -> {
            List<Entity> others = new ArrayList<>();
            player.level().getAllEntities().forEach(entity -> {
                if (!(entity instanceof ServerPlayer)) {
                    others.add(entity);
                }
            });
            others.forEach(Entity::discard);
        });
        command(mc, "fill -12 " + Y + " -4 12 " + (Y + 3) + " 20 air replace fire");
        command(mc, "fill -8 " + (Y - 1) + " -4 8 " + (Y - 1) + " 12 grass_block replace dirt");
        command(mc, "effect clear @s");
        command(mc, "attribute @s minecraft:knockback_resistance base set 0");
        command(mc, "gamemode " + mode.getName());
        command(mc, "tp @s 0.5 " + Y + " 0.5 0 12");
    }

    /**
     * spawns a mob as a spawn egg does, so its spawn setup runs: {@code /summon} skips
     * {@code finalizeSpawn} whenever it is given NBT, which leaves Animated Armor with no armour
     */
    private static void spawn(Minecraft mc, String name, double x, double y, double z, float yaw, boolean still) {
        onServer(mc, player -> {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(GMMTest.MOD_ID, name));
            // place and turn the mob before it joins the world: type.spawn() gives it a random yaw, and a
            // client that first sees it facing that way turns its body over ~25 ticks, so look shots
            // caught some mobs (the Death Tyrant) side-on
            Entity entity = type.spawn(player.level(), e -> {
                e.snapTo(x, y, z, yaw, 0F);
                if (e instanceof Mob mob) {
                    mob.setYHeadRot(yaw);
                    mob.setYBodyRot(yaw);
                    mob.setPersistenceRequired();
                    mob.setNoAi(still);
                }
            }, BlockPos.containing(x, y, z), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
            if (!(entity instanceof Mob)) {
                GMMTest.LOGGER.error("[clientcheck] FAIL spawn {}", name);
            }
        });
    }

    /** what a mob in a fight is doing, for a FAIL that needs explaining */
    private static void state(ServerPlayer player, LivingEntity entity) {
        if (entity instanceof Mob mob) {
            GMMTest.LOGGER.info("[clientcheck] state {} id={} active={}: target={} distance={} noAi={} speed={} damage={} goals={} pos={}",
                    id(mob.getType()), mob.getId(),
                    mob instanceof mod.gottsch.neo.gmm.core.entity.monster.construct.AnimatedArmor armor ? armor.isActive() : "-",
                    mob.getTarget() == null ? null : mob.getTarget().getName().getString(),
                    String.format("%.2f", mob.distanceTo(player)), mob.isNoAi(),
                    mob.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED) ? mob.getAttributeValue(Attributes.MOVEMENT_SPEED) : -1,
                    mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) ? mob.getAttributeValue(Attributes.ATTACK_DAMAGE) : -1,
                    mob.goalSelector.getAvailableGoals().stream().filter(g -> g.isRunning())
                            .map(g -> g.getGoal().getClass().getSimpleName()).toList(),
                    mob.position());
        }
    }

    /** midnight, so the undead don't burn, with Night Vision so the pictures are still bright */
    private static void night(Minecraft mc) {
        command(mc, "time set midnight");
        command(mc, "effect give @s night_vision infinite 0 true");
    }

    private static List<LivingEntity> near(ServerPlayer player, String name) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(GMMTest.MOD_ID, name));
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.blockPosition()).inflate(24),
                entity -> entity.getType() == type);
    }

    private static String id(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    private static void onServer(Minecraft mc, Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().get(0)));
    }

    private static void command(Minecraft mc, String command) {
        onServer(mc, player -> {
            var commands = mc.getSingleplayerServer().getCommands();
            var source = player.createCommandSourceStack().withSuppressedOutput();
            // output is suppressed, so a command that doesn't parse (a renamed game rule) would fail unseen
            var parse = commands.getDispatcher().parse(command, source);
            if (parse.getReader().canRead() || !parse.getExceptions().isEmpty()) {
                GMMTest.LOGGER.error("[clientcheck] FAIL command doesn't parse: {}", command);
            }
            commands.performPrefixedCommand(source, command);
        });
    }

    /** a line in the log for each check: PASS, or FAIL with what is wrong */
    private static void report(String check, List<String> problems) {
        if (problems.isEmpty()) {
            GMMTest.LOGGER.info("[clientcheck] PASS {}", check);
        } else {
            GMMTest.LOGGER.error("[clientcheck] FAIL {}: {}", check, problems);
        }
    }

    static void shoot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "gmm_" + name + ".png", mc.getMainRenderTarget(), 1,
                message -> GMMTest.LOGGER.info("[clientcheck] {}", message.getString()));
    }

    private static void createWorld(Minecraft mc) {
        Path old = mc.getLevelSource().getBaseDir().resolve(WORLD);
        if (Files.exists(old)) {
            try (Stream<Path> files = Files.walk(old)) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            } catch (IOException e) {
                GMMTest.LOGGER.warn("[clientcheck] can't delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, SelectWorldScreen.TEST_OPTIONS,
                WorldPresets::createFlatWorldDimensions, mc.screen);
    }
}
