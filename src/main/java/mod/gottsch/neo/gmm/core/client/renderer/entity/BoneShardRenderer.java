package mod.gottsch.neo.gmm.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.renderer.state.TumblingRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import mod.gottsch.neo.gmm.core.client.model.BoneShardModel;
import mod.gottsch.neo.gmm.core.entity.projectile.BoneShard;

/**
 * Renders a {@link BoneShard} as a tumbling bone splinter: oriented roughly along its flight and
 * spun on its long axis while airborne. The spin is driven by the shard's own spin counter (which
 * freezes on contact), so a stuck/landed shard holds still instead of spinning forever. Picks the
 * model matching the shard's shape variant.
 *
 * @author Mark Gottschling on 7/3/2026
 */
public class BoneShardRenderer extends EntityRenderer<BoneShard, TumblingRenderState> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/bone_shard.png");
	private final BoneShardModel[] models;

	public BoneShardRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.models = new BoneShardModel[BoneShardModel.LAYERS.length];
		for (int i = 0; i < this.models.length; i++) {
			this.models[i] = new BoneShardModel(context.bakeLayer(BoneShardModel.LAYERS[i]));
		}
	}

	@Override
	public TumblingRenderState createRenderState() {
		return new TumblingRenderState();
	}

	@Override
	public void extractRenderState(BoneShard entity, TumblingRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
		state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
		// tumble on the long axis, frozen once the piece sticks or stops (spinTicks stops advancing)
		state.spin = (entity.getSpinTicks() + (entity.isStuck() ? 0.0F : partialTick)) * 40.0F;
		// caller-supplied chunkiness (default 1.0); lets Bloody Bones throw bigger limb pieces
		state.scale = entity.getScale();
		state.variant = entity.getVariant();
	}

	@Override
	public void submit(TumblingRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// orient toward motion
		poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));
		poseStack.mulPose(Axis.XP.rotationDegrees(state.spin));
		if (state.scale != 1.0F) {
			poseStack.scale(state.scale, state.scale, state.scale);
		}
		BoneShardModel model = this.models[Math.floorMod(state.variant, this.models.length)];
		collector.submitModel(model, state, poseStack, model.renderType(TEXTURE), state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
