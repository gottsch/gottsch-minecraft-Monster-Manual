package mod.gottsch.forge.gmm.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.ShadowModel;
import mod.gottsch.forge.gmm.core.client.renderer.ShadowRenderTypes;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.ShadowEyeLayer;
import mod.gottsch.forge.gmm.core.entity.monster.Shadow;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a shadow, see-through and more so the darker it is, or nothing at all once it has gone into the dark.
 *
 * @author Mark Gottschling on Apr 12, 2022
 */
public class ShadowRenderer<T extends Shadow> extends MobRenderer<T, ShadowModel<T>> {
	private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/shadow.png");

	public ShadowRenderer(EntityRendererProvider.Context context) {
		super(context, new ShadowModel<>(context.bakeLayer(ShadowModel.LAYER_LOCATION)), 0F);
		this.addLayer(new Shade<>(this));
		this.addLayer(new ShadowEyeLayer<>(this));
	}

	/** The model itself writes only depth; {@link Shade} then colours it in. */
	@Nullable
	@Override
	protected RenderType getRenderType(T entity, boolean visible, boolean translucent, boolean glowing) {
		return visible ? ShadowRenderTypes.depth(TEXTURE) : super.getRenderType(entity, visible, translucent, glowing);
	}

	@Override
	public void render(T entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		if (entity.getFade(partialTick) > 0.0F) {
			super.render(entity, yaw, partialTick, poseStack, buffer, packedLight);
		}
	}

	@Override
	public ResourceLocation getTextureLocation(Shadow entity) {
		return TEXTURE;
	}

	private static class Shade<T extends Shadow> extends RenderLayer<T, ShadowModel<T>> {
		Shade(ShadowRenderer<T> renderer) {
			super(renderer);
		}

		@Override
		public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T entity, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
			if (!entity.isInvisible()) {
				this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(ShadowRenderTypes.color(TEXTURE)), packedLight,
						getOverlayCoords(entity, 0.0F), 1.0F, 1.0F, 1.0F, 1.0F);
			}
		}
	}
}
