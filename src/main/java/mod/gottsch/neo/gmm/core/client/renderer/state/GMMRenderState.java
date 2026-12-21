package mod.gottsch.neo.gmm.core.client.renderer.state;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;

/**
 * The render state every gmm mob is drawn from. 26.1 draws a mob from a render state filled in
 * {@code extractRenderState}, not from the mob itself. gmm's models were written against the mob (its
 * attack timers, flags and synched data), so the state carries the mob too, and the models keep
 * reading it in {@code setupAnim}. It extends {@link HumanoidRenderState} so that one state serves
 * both the humanoid models (armour, held items) and the others.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class GMMRenderState extends HumanoidRenderState {
    /** The mob being drawn this frame. */
    public LivingEntity entity;

    /** The mob, as the caller's type. */
    @SuppressWarnings("unchecked")
    public <E extends LivingEntity> E entity() {
        return (E) this.entity;
    }
}
