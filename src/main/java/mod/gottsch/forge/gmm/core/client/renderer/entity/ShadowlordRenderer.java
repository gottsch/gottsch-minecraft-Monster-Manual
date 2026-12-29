package mod.gottsch.forge.gmm.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.ShadowlordModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.Shadowlord;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Generalized from Dungeon Denizens.
 *
 * @author Mark Gottschling on 7/1/2026
 *
 * @param <T>
 */
public class ShadowlordRenderer<T extends Shadowlord> extends MobRenderer<T, ShadowlordModel<T>> {
	private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/shadowlord.png");
	private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/shadowlord_eyes.png");
	private static final ResourceLocation POOL = new ResourceLocation(GMM.MOD_ID, "textures/entity/shadow_pool.png");
	private static final float POOL_RADIUS = 1.4F;
	/** Clear of the floor, so that the two do not flicker. */
	private static final float POOL_LIFT = 0.03F;
	/** About 2.8 blocks to the top of the hood. */
	private static final float SCALE = 1.1F;
	/** Blocks he goes down, to be out of sight. */
	private static final float DEPTH = 3.0F;

	public ShadowlordRenderer(EntityRendererProvider.Context context) {
		super(context, new ShadowlordModel<>(context.bakeLayer(ShadowlordModel.LAYER_LOCATION)), 0F);
		this.addLayer(new GMMEyesLayer<>(this, EYES));
		this.addLayer(new ItemInHandLayer<>(this, context.getItemInHandRenderer()));
	}

	/** The pool first, then as much of him as is out of it. */
	@Override
	public void render(T shadowlord, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int packedLight) {
		float pool = shadowlord.getPool(partialTick);
		if (pool > 0.0F) {
			drawPool(pose, buffer, pool * (2.0F - pool) * POOL_RADIUS, shadowlord.tickCount + partialTick);
		}
		if (shadowlord.getSink(partialTick) < 1.0F) {
			super.render(shadowlord, yaw, partialTick, pose, buffer, packedLight);
		}
	}

	private static void drawPool(PoseStack pose, MultiBufferSource buffer, float radius, float age) {
		pose.pushPose();
		pose.translate(0.0F, POOL_LIFT, 0.0F);
		pose.mulPose(Axis.YP.rotationDegrees(age * 2.0F));
		PoseStack.Pose last = pose.last();
		VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(POOL));
		corner(vertices, last, -radius, -radius, 0.0F, 0.0F);
		corner(vertices, last, -radius, radius, 0.0F, 1.0F);
		corner(vertices, last, radius, radius, 1.0F, 1.0F);
		corner(vertices, last, radius, -radius, 1.0F, 0.0F);
		pose.popPose();
	}

	/** Full bright, or its rim could not be told from a dark floor. */
	private static void corner(VertexConsumer vertices, PoseStack.Pose pose, float x, float z, float u, float v) {
		vertices.vertex(pose.pose(), x, 0.0F, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
				.uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
	}

	@Override
	protected void scale(T shadowlord, PoseStack pose, float partialTick) {
		// down is positive here; the floor hides what is below it
		pose.translate(0.0F, shadowlord.getSink(partialTick) * DEPTH, 0.0F);
		pose.scale(SCALE, SCALE, SCALE);
	}

	@Override
	public ResourceLocation getTextureLocation(T entity) {
		return TEXTURE;
	}
}
