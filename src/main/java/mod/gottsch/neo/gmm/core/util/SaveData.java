package mod.gottsch.neo.gmm.core.util;

import com.mojang.serialization.Codec;
import net.minecraft.world.level.storage.ValueInput;

/**
 * Save-data helpers for 26.1's {@link ValueInput}, which reads a value or a default but cannot say
 * whether a key is there at all, as {@code CompoundTag.contains} could.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class SaveData {
    private SaveData() {}

    /** Whether {@code input} holds anything under {@code key}. */
    public static boolean has(ValueInput input, String key) {
        return input.read(key, Codec.PASSTHROUGH).isPresent();
    }

    /** The value under {@code key} if it was saved as a string, without logging when it was saved as something else. */
    public static String stringIfString(ValueInput input, String key) {
        return input.read(key, Codec.PASSTHROUGH).flatMap(value -> value.asString().result()).orElse("");
    }

    /** The value under {@code key} if it was saved as a number, without logging when it was saved as something else. */
    public static java.util.Optional<Number> numberIfNumber(ValueInput input, String key) {
        return input.read(key, Codec.PASSTHROUGH).flatMap(value -> value.asNumber().result());
    }
}
