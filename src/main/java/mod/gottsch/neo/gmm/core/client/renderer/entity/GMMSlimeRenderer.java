package mod.gottsch.neo.gmm.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.slime.SlimeModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.SlimeRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * A gmm mob drawn with the slime's model: an inner body, and a translucent outer shell in the mob's
 * own texture. 26.1's slime outer layer always uses the green slime's texture, so gmm has its own.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public abstract class GMMSlimeRenderer<T extends Mob> extends MobRenderer<T, GMMSlimeRenderer.State, SlimeModel> {

    /** The slime's render state, carrying the mob. */
    public static class State extends SlimeRenderState {
        public LivingEntity entity;
    }

    protected GMMSlimeRenderer(EntityRendererProvider.Context context, float shadow) {
        super(context, new SlimeModel(context.bakeLayer(ModelLayers.SLIME)), shadow);
        this.addLayer(new OuterLayer(this, new SlimeModel(context.bakeLayer(ModelLayers.SLIME_OUTER))));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entity = entity;
        state.size = 1;
        state.squish = 0.0F;
    }

    @Override
    @SuppressWarnings("unchecked")
    public final Identifier getTextureLocation(State state) {
        return getTextureLocation((T) state.entity);
    }

    /** The texture for this mob, inner body and outer shell. */
    public abstract Identifier getTextureLocation(T entity);

    @Override
    @SuppressWarnings("unchecked")
    protected final void scale(State state, PoseStack poseStack) {
        scale((T) state.entity, poseStack, state.partialTick);
    }

    /** 1.21.1's scale hook. */
    protected void scale(T entity, PoseStack poseStack, float partialTick) {
    }

    @Override
    @SuppressWarnings("unchecked")
    protected float getShadowRadius(State state) {
        return shadowRadius((T) state.entity);
    }

    /** The shadow's radius for this mob; the constructor's by default. */
    protected float shadowRadius(T entity) {
        return this.shadowRadius;
    }

    /** The translucent outer shell, in the mob's own texture. */
    private class OuterLayer extends RenderLayer<State, SlimeModel> {
        private final SlimeModel model;

        OuterLayer(RenderLayerParent<State, SlimeModel> parent, SlimeModel model) {
            super(parent);
            this.model = model;
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, State state, float yRot, float xRot) {
            boolean glowingInvisible = state.appearsGlowing() && state.isInvisible;
            if (state.isInvisible && !glowingInvisible) {
                return;
            }
            Identifier texture = GMMSlimeRenderer.this.getTextureLocation(state);
            int overlay = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
            collector.order(1).submitModel(this.model, state, poseStack,
                    glowingInvisible ? RenderTypes.outline(texture) : RenderTypes.entityTranslucent(texture),
                    lightCoords, overlay, state.outlineColor, null);
        }
    }
}
