package mod.gottsch.neo.gmm.core.client.renderer.entity;

import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

/**
 * A gmm mob renderer on 26.1's render states. It keeps the mob in the {@link GMMRenderState} and
 * keeps 1.21.1's per-mob hooks: the texture and the scale are still picked from the mob.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class GMMMobRenderer<T extends Mob, M extends EntityModel<GMMRenderState>>
        extends MobRenderer<T, GMMRenderState, M> {

    protected GMMMobRenderer(EntityRendererProvider.Context context, M model, float shadow) {
        super(context, model, shadow);
    }

    @Override
    public GMMRenderState createRenderState() {
        return new GMMRenderState();
    }

    @Override
    public void extractRenderState(T entity, GMMRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entity = entity;
        // held items, for the mobs that draw them with an ItemInHandLayer
        ArmedEntityRenderState.extractArmedEntityRenderState(entity, state, this.itemModelResolver, partialTicks);
    }

    @Override
    public final Identifier getTextureLocation(GMMRenderState state) {
        return getTextureLocation(state.<T>entity());
    }

    /** The texture for this mob. */
    public abstract Identifier getTextureLocation(T entity);

    @Override
    protected final void scale(GMMRenderState state, PoseStack poseStack) {
        scale(state.<T>entity(), poseStack, state.partialTick);
    }

    @Override
    protected float getShadowRadius(GMMRenderState state) {
        return shadowRadius(state.<T>entity());
    }

    /** The shadow's radius for this mob; the constructor's by default. */
    protected float shadowRadius(T entity) {
        return this.shadowRadius;
    }

    /** 1.21.1's scale hook; draws at normal size unless overridden. */
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
    }

    /** The state being drawn, while {@link #setupRotations(GMMRenderState, PoseStack, float, float)} runs. */
    private GMMRenderState rotating;

    @Override
    protected final void setupRotations(GMMRenderState state, PoseStack poseStack, float bodyRot, float entityScale) {
        this.rotating = state;
        try {
            setupRotations(state.<T>entity(), poseStack, state.ageInTicks, bodyRot, state.partialTick, entityScale);
        } finally {
            this.rotating = null;
        }
    }

    /** 1.21.1's rotation hook; turns the body, and topples it on death, as vanilla does. */
    protected void setupRotations(T entity, PoseStack poseStack, float ageInTicks, float bodyRot, float partialTick, float entityScale) {
        super.setupRotations(this.rotating, poseStack, bodyRot, entityScale);
    }
}
