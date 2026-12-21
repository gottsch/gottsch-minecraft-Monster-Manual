package mod.gottsch.neo.gmm.core.client.renderer.entity.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Reusable full-brightness eye overlay for any GMM mob whose emissive detail lives in a separate
 * {@code layer/<name>_eyes.png} texture (transparent except the glowing pixels). Unlike the per-mob
 * eye layers (e.g. {@link GazerEyeLayer}), the texture is supplied per instance, so a variant's
 * renderer wires glowing eyes in one line — {@code addLayer(new GMMEyesLayer<>(this, EYES))} — with
 * no bespoke subclass. Rendering uses vanilla {@link EyesLayer}'s full-bright pass.
 *
 * @author Mark Gottschling on 7/3/2026
 */
public class GMMEyesLayer<M extends EntityModel<GMMRenderState>> extends RenderLayer<GMMRenderState, M> {
	/** Full brightness, as 1.21.1's eye layers passed. */
	public static final int FULL_BRIGHT = 15728640;

	private final RenderType renderType;
	private final int light;
	private final int color;

	public GMMEyesLayer(RenderLayerParent<GMMRenderState, M> parent, Identifier eyesTexture) {
		this(parent, eyesTexture, FULL_BRIGHT, -1);
	}

	public GMMEyesLayer(RenderLayerParent<GMMRenderState, M> parent, Identifier eyesTexture, int light, int color) {
		super(parent);
		this.renderType = RenderTypes.eyes(eyesTexture);
		this.light = light;
		this.color = color;
	}

	@Override
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, GMMRenderState state, float yRot, float xRot) {
		if (hidden(state)) {
			return;
		}
		collector.order(1).submitModel(this.getParentModel(), state, poseStack, this.renderType, this.light,
				OverlayTexture.NO_OVERLAY, this.color, null, state.outlineColor, null);
	}

	/** Whether to leave the glow off this frame. */
	protected boolean hidden(GMMRenderState state) {
		return false;
	}
}
