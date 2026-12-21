package mod.gottsch.neo.gmm.core.client.renderer.entity.layer;

import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.ShadowlordModel;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * Generalized from Dungeon Denizens.
 *
 * @author Mark Gottschling on 7/1/2026
 *
 * @param <T>
 * @param <M>
 */
public class ShadowlordEyeLayer<M extends ShadowlordModel<?>> extends GMMEyesLayer<M> {
	private static final Identifier EYES = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/layer/shadowlord_eyes.png");

	public ShadowlordEyeLayer(RenderLayerParent<GMMRenderState, M> layer) {
		super(layer, EYES, GMMEyesLayer.FULL_BRIGHT, ARGB.colorFromFloat(1.0F, 0F, 0F, 1F));
	}
}
