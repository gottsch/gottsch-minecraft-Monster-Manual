package mod.gottsch.neo.gmm.core.client.renderer.entity.layer;

import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.ShadowModel;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.Identifier;

/**
 * @author Mark Gottschling on Jan 14, 2024
 *
 * @param <T>
 * @param <M>
 */
public class ShadowEyeLayer<M extends ShadowModel<?>> extends GMMEyesLayer<M> {
	private static final Identifier EYES = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/layer/shadow_eyes.png");

	public ShadowEyeLayer(RenderLayerParent<GMMRenderState, M> layer) {
		super(layer, EYES, GMMEyesLayer.FULL_BRIGHT, -1);
	}
}
