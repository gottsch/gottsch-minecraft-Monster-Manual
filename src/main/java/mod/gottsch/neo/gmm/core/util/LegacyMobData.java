package mod.gottsch.neo.gmm.core.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.Dynamic;
import mod.gottsch.neo.gmm.core.GMM;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.EntityEquipment;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.level.storage.ValueInput;

import java.util.Optional;

/**
 * Upgrades the parts of a GMM mob saved by Minecraft 1.21.1 that 26.1 can no longer read.
 * <p>
 * Minecraft's data fixer only upgrades entity types it knows, so a mod's own mobs reach 26.1 with
 * 1.21.1 keys: {@code HandItems}/{@code ArmorItems} and their drop chances (now {@code equipment}
 * and {@code drop_chances}), and attribute ids with a {@code generic.} prefix. Read as they are,
 * the mob loses its gear and every attribute bonus. This hands those keys to the data fixer as if
 * they were a vanilla zombie's, then applies what comes back. The next save writes the 26.1 form,
 * so this runs once per mob.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class LegacyMobData {
    /** the data version of Minecraft 1.21.1 */
    private static final int MC_1_21_1 = 3955;
    private static final String[] KEYS = {"HandItems", "ArmorItems", "HandDropChances", "ArmorDropChances", "attributes"};

    private LegacyMobData() {}

    /** Call at the end of {@code readAdditionalSaveData}, after {@code super}. */
    public static void upgrade(Mob mob, ValueInput input) {
        CompoundTag legacy = new CompoundTag();
        for (String key : KEYS) {
            input.read(key, Codec.PASSTHROUGH).ifPresent(value -> legacy.put(key, (Tag) value.convert(NbtOps.INSTANCE).getValue()));
        }
        boolean oldEquipment = legacy.contains("HandItems") || legacy.contains("ArmorItems");
        boolean oldAttributes = legacy.get("attributes") != null
                && legacy.get("attributes").toString().contains("generic.");
        if (!oldEquipment && !oldAttributes) {
            return;
        }
        legacy.putString("id", "minecraft:zombie");
        CompoundTag fixed;
        try {
            fixed = (CompoundTag) DataFixers.getDataFixer().update(References.ENTITY, new Dynamic<>(NbtOps.INSTANCE, (Tag) legacy),
                    MC_1_21_1, SharedConstants.getCurrentVersion().dataVersion().version()).getValue();
        } catch (RuntimeException e) {
            GMM.LOGGER.warn("couldn't upgrade 1.21.1 data of {}", mob, e);
            return;
        }
        if (oldEquipment) {
            parse(EntityEquipment.CODEC, fixed.get("equipment")).ifPresent(equipment -> {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    if (!equipment.get(slot).isEmpty()) {
                        mob.setItemSlot(slot, equipment.get(slot));
                    }
                }
            });
            parse(DropChances.CODEC, fixed.get("drop_chances")).ifPresent(chances -> {
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    mob.setDropChance(slot, chances.byEquipment(slot));
                }
            });
        }
        if (oldAttributes) {
            parse(AttributeInstance.Packed.LIST_CODEC, fixed.get("attributes")).ifPresent(mob.getAttributes()::apply);
            // health was read, and clamped, before the bonuses that raise max health were back
            mob.setHealth(input.getFloatOr("Health", mob.getMaxHealth()));
        }
    }

    private static <T> Optional<T> parse(Codec<T> codec, Tag tag) {
        return tag == null ? Optional.empty() : codec.parse(NbtOps.INSTANCE, tag).resultOrPartial(GMM.LOGGER::warn);
    }
}
