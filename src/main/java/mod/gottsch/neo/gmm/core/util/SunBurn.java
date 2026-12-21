package mod.gottsch.neo.gmm.core.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Mob;

/**
 * Whether a mob should catch fire in daylight this tick. 26.1 made vanilla's {@code Mob#isSunBurnTick}
 * private (vanilla now burns mobs whose type is in {@code burn_in_daylight}), while many GMM mobs
 * decide for themselves when to burn; this is the same test, for them to call.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class SunBurn {
    private SunBurn() {}

    public static boolean isSunBurnTick(Mob mob) {
        if (mob.level().isClientSide()
                || !mob.level().environmentAttributes().getValue(EnvironmentAttributes.MONSTERS_BURN, mob.position())) {
            return false;
        }
        float brightness = mob.getLightLevelDependentMagicValue();
        BlockPos eyes = BlockPos.containing(mob.getX(), mob.getEyeY(), mob.getZ());
        boolean shielded = mob.isInWaterOrRain() || mob.isInPowderSnow || mob.wasInPowderSnow;
        return brightness > 0.5F
                && mob.getRandom().nextFloat() * 30.0F < (brightness - 0.4F) * 2.0F
                && !shielded
                && mob.level().canSeeSky(eyes);
    }
}
