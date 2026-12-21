package mod.gottsch.neo.gmm.core.client.renderer.entity.layer;

import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.StoneColossusModel;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.resources.Identifier;
import mod.gottsch.neo.gmm.core.entity.monster.IDormantMob;

/**
 * The colossus's chest and belt gems, lit full-bright.
 *
 * <h2>Why this is gated and the other eye layers are not</h2>
 * <p>Every other {@link EyesLayer} in GMM draws unconditionally, because those mobs are always
 * awake. This one is <strong>the tell for dormancy</strong>: the whole point of a statue is that a
 * player should be able to look across a room and know whether the stone figure in the corner is
 * scenery or a boss that has already noticed them. Dark gems say scenery; the gems coming alight
 * as the thing stands up is the warning. Drawing them while dormant would give the ambush away,
 * and drawing them <em>only</em> while dormant would be backwards.
 *
 * <p>So: nothing is drawn while {@link IDormantMob#isDormant()}, and the gems are lit from the
 * first tick of the rise onward. It deliberately does not fade in with the wake blend &mdash;
 * {@link RenderType#eyes} has no alpha to animate, and a hard light-up on the tick the mob comes
 * round reads as the eyes opening rather than as a pop.
 *
 * @author Mark Gottschling on 9/14/2026
 */
public class StoneColossusGemLayer<M extends StoneColossusModel<?>> extends GMMEyesLayer<M> {
	private static final Identifier EYES = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/layer/stone_colossus_gems.png");

	public StoneColossusGemLayer(RenderLayerParent<GMMRenderState, M> layer) {
		super(layer, EYES, GMMEyesLayer.FULL_BRIGHT, -1);
	}

	/** A dormant colossus is stone: its gems are dark. */
	@Override
	protected boolean hidden(GMMRenderState state) {
		return state.entity instanceof IDormantMob dormant && dormant.isDormant();
	}
}
