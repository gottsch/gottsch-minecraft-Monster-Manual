package mod.gottsch.neo.gmmtest;

import mod.gottsch.neo.gmm.core.entity.monster.IGMMMonster;
import mod.gottsch.neo.gmm.core.entity.ownership.IOwnable;
import mod.gottsch.neo.gmm.core.entity.ownership.Ownership;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Opens a copy of a 1.21.1 world in a dev client and reports which GMM mobs came through: with
 * {@code -Pworldcheck=<folder in run/saves>} it opens the world (answering the upgrade prompts), counts
 * every gmm and gmmtest mob near the player (and any mob a GMM mob owns), logs each one's health, gear,
 * owner, ownership and thralls, takes screenshots
 * in four directions, then leaves (which saves the world in 26.1.2's form) and quits. Run it twice to
 * read back what 26.1.2 saved.
 *
 * @author Mark Gottschling on 12/18/2026
 */
@EventBusSubscriber(modid = GMMTest.MOD_ID, value = Dist.CLIENT)
public final class GMMWorldCheck {
    private static final String WORLD = System.getProperty("gmm.worldcheck", "");
    private static final int SETTLE = 20;
    /** Blocks around the player to search for mobs, each way. */
    private static final int REACH = 112;

    private static boolean opened;
    private static int ticks;
    private static int step;

    private GMMWorldCheck() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (WORLD.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!opened) {
            if (mc.screen instanceof TitleScreen) {
                opened = true;
                mc.getWindow().setWindowed(1600, 900);
                GMMTest.LOGGER.info("[worldcheck] opening {}", WORLD);
                mc.createWorldOpenFlows().openWorld(WORLD,
                        () -> GMMTest.LOGGER.error("[worldcheck] FAIL could not open {}", WORLD));
            }
            return;
        }
        if (mc.screen instanceof BackupConfirmScreen screen) {
            // a world from an older version asks for a backup first: it is a copy, so skip it
            skipBackup(screen);
            return;
        }
        if (mc.screen instanceof ConfirmScreen screen) {
            GMMTest.LOGGER.info("[worldcheck] answering yes to: {}", screen.getTitle().getString());
            confirm(screen);
            return;
        }
        if (step == 10) {
            // out of the world by now, so this runs before the in-world check below
            step++;
            mc.stop();
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        if (ticks == 1) {
            // keep the undead from burning while the check waits: it's a copy, so the time can change
            mc.getSingleplayerServer().execute(() -> {
                MinecraftServer server = mc.getSingleplayerServer();
                ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), "gamerule advance_time false");
                server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withSuppressedOutput(), "time set midnight");
            });
        }
        // long enough for the chunks and entities around the player to load
        if (ticks < 200 || ticks % SETTLE != 0) {
            return;
        }
        MinecraftServer server = mc.getSingleplayerServer();
        switch (step++) {
            case 0 -> server.execute(() -> count(server.getPlayerList().getPlayers().getFirst()));
            case 1, 3, 5, 7 -> {
                float yaw = (step - 2) / 2 * 90F;
                server.execute(() -> {
                    ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
                    server.getCommands().performPrefixedCommand(
                            player.createCommandSourceStack().withSuppressedOutput(),
                            String.format("tp @s ~ ~ ~ %.0f 10", yaw));
                });
            }
            case 2, 4, 6, 8 -> GMMClientCheck.shoot(mc, "world_" + (step - 3) / 2);
            case 9 -> mc.disconnectFromWorld(Component.literal("world check done"));
            default -> { }
        }
    }

    /** Logs a count of each GMM mob near the player, then one line per mob. */
    private static void count(ServerPlayer player) {
        ServerLevel level = player.level();
        Map<String, Integer> counts = new TreeMap<>();
        List<String> lines = new ArrayList<>();
        AABB box = new AABB(player.blockPosition()).inflate(REACH);
        for (Entity entity : level.getEntities((Entity) null, box, e -> true)) {
            Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
            String ns = id.getNamespace();
            if (!ns.equals("gmm") && !ns.equals(GMMTest.MOD_ID) && Ownership.of(entity).getOwnerId() == null) {
                continue;
            }
            counts.merge(id.toString(), 1, Integer::sum);
            lines.add(describe(id, entity));
        }
        GMMTest.LOGGER.info("[worldcheck] around {}: {} kinds, {}",
                player.blockPosition().toShortString(), counts.size(), counts);
        lines.forEach(line -> GMMTest.LOGGER.info("[worldcheck] {}", line));
        GMMTest.LOGGER.info("[worldcheck] done");
    }

    private static String describe(Identifier id, Entity entity) {
        StringBuilder line = new StringBuilder(id.getPath())
                .append(" at ").append(entity.blockPosition().toShortString());
        if (entity instanceof LivingEntity living) {
            line.append(String.format(" hp %.1f/%.1f", living.getHealth(), living.getMaxHealth()));
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = living.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    line.append(' ').append(slot.getName()).append('=')
                            .append(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
                }
            }
        }
        if (entity instanceof Mob mob) {
            line.append(mob.isPersistenceRequired() ? " persistent" : "");
            line.append(mob.isNoAi() ? " noAi" : "");
        }
        IOwnable ownable = Ownership.of(entity);
        if (ownable.getOwnerId() != null) {
            line.append(" owner=").append(ownable.getOwnerId().toString(), 0, 8)
                    .append(' ').append(ownable.getOwnershipType())
                    .append(" order=").append(ownable.getThrallOrder());
            if (ownable.getRemainingLifespan() >= 0) {
                line.append(" lifespan=").append(ownable.getRemainingLifespan());
            }
            if (ownable.getGuardPos() != null) {
                line.append(" guard=").append(ownable.getGuardPos().toShortString());
            }
        }
        if (entity instanceof IGMMMonster monster && !monster.getThralls().isEmpty()) {
            line.append(" thralls=").append(monster.getThralls().size());
        }
        line.append(" uuid=").append(entity.getUUID().toString(), 0, 8);
        return line.toString();
    }

    private static void confirm(ConfirmScreen screen) {
        try {
            Field field = ConfirmScreen.class.getDeclaredField("callback");
            field.setAccessible(true);
            ((it.unimi.dsi.fastutil.booleans.BooleanConsumer) field.get(screen)).accept(true);
        } catch (ReflectiveOperationException e) {
            GMMTest.LOGGER.error("[worldcheck] FAIL could not answer the confirm screen", e);
        }
    }

    private static void skipBackup(BackupConfirmScreen screen) {
        try {
            Field field = BackupConfirmScreen.class.getDeclaredField("onProceed");
            field.setAccessible(true);
            ((BackupConfirmScreen.Listener) field.get(screen)).proceed(false, false);
        } catch (ReflectiveOperationException e) {
            GMMTest.LOGGER.error("[worldcheck] FAIL could not skip the backup screen", e);
        }
    }
}
