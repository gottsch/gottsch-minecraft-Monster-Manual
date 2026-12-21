package mod.gottsch.neo.gmm.core.client.renderer.entity.layer;

import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.DeathTyrantModel;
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
public class DeathTyrantEyeLayer<M extends DeathTyrantModel<?>> extends GMMEyesLayer<M> {
	private static final Identifier EYES = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/layer/death_tyrant_eyes.png");

	public DeathTyrantEyeLayer(RenderLayerParent<GMMRenderState, M> layer) {
		super(layer, EYES, 7000000, ARGB.colorFromFloat(1F, 0.25F, 0.25F, 0.25F));
	}
}
