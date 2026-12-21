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
import mod.gottsch.neo.gmm.core.client.model.BloaterArmModel;
import mod.gottsch.neo.gmm.core.entity.projectile.BloaterArm;

/**
 * Renders a {@link BloaterArm} as a tumbling severed limb: oriented roughly along its flight and
 * spun on its long axis while airborne, frozen once it sticks — same tumble idiom as
 * {@link BoneShardRenderer}, but a single fixed zombie-arm shape textured from the Bloater's own
 * skin rather than a bone-splinter shape.
 *
 * @author Mark Gottschling on 7/14/2026
 */
public class BloaterArmRenderer extends EntityRenderer<BloaterArm, TumblingRenderState> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/bloater.png");
	private final BloaterArmModel model;

	public BloaterArmRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.model = new BloaterArmModel(context.bakeLayer(BloaterArmModel.LAYER_LOCATION));
	}

	@Override
	public TumblingRenderState createRenderState() {
		return new TumblingRenderState();
	}

	@Override
	public void extractRenderState(BloaterArm entity, TumblingRenderState state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		state.yRot = Mth.lerp(partialTick, entity.yRotO, entity.getYRot());
		state.xRot = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
		// tumble on the long axis, frozen once the piece sticks or stops (spinTicks stops advancing)
		state.spin = (entity.getSpinTicks() + (entity.isStuck() ? 0.0F : partialTick)) * 40.0F;
	}

	@Override
	public void submit(TumblingRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		poseStack.pushPose();
		// orient toward motion
		poseStack.mulPose(Axis.YP.rotationDegrees(state.yRot - 90.0F));
		poseStack.mulPose(Axis.ZP.rotationDegrees(state.xRot));
		poseStack.mulPose(Axis.XP.rotationDegrees(state.spin));
		collector.submitModel(this.model, state, poseStack, this.model.renderType(TEXTURE), state.lightCoords,
				OverlayTexture.NO_OVERLAY, state.outlineColor, null);
		poseStack.popPose();
		super.submit(state, poseStack, collector, camera);
	}
}
