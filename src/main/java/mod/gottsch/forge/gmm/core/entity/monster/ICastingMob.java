package mod.gottsch.forge.gmm.core.entity.monster;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Implemented by a GMM mob that wants a visible "channeling a spell" tell -- a pose swap in its
 * model -- while an AI goal is charging up a cast (e.g. Wight's Summon/Enthrall abilities). A
 * charge-then-execute goal (see {@code EnthrallGoal}, {@code SummonThrallGoal}) calls
 * {@link #setCasting(boolean)} at {@code start()}/{@code stop()} if the caster implements this;
 * a caster that doesn't (e.g. Beholder, which has its own established cast feel) is unaffected --
 * the check is always {@code mob instanceof ICastingMob}, never a hard cast.
 *
 * @author Mark Gottschling on 7/9/2026
 */
public interface ICastingMob {
    void setCasting(boolean casting);

    /** RGB of the spell being charged, or -1 if it has no color of its own. Ignored by default. */
    default void setCastColor(int rgb) {
    }

    /** True while it holds a spell already cast, such as a beam. It begins no other until it lets go. */
    default boolean isChanneling() {
        return false;
    }

    /** True while it can't begin a spell. One already charging is lost. Holding a spell counts. */
    default boolean isTooBusyToCast() {
        return isChanneling();
    }

    /** Called with a spell just cast that lasts for as long as this mob holds it. See {@link HeldSpell}. */
    default void channel(Entity spell) {
    }

    /** Where the spell gathers (a staff's tip, a raised hand), or null for around the body. */
    @Nullable
    default Vec3 getCastingPoint() {
        return null;
    }
}
