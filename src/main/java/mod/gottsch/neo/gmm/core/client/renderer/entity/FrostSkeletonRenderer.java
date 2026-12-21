package mod.gottsch.neo.gmm.core.client.renderer.entity;

import net.minecraft.client.renderer.entity.ArmorModelSet;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.FrostSkeletonModel;
import mod.gottsch.neo.gmm.core.client.model.SkeletonWarriorModel;
import mod.gottsch.neo.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.neo.gmm.core.entity.monster.skeleton.FrostSkeleton;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;

/**
 * Renders the Frost Skeleton with the ice-augmented {@link FrostSkeletonModel} rig (frost recolor
 * texture) and full-brightness pale-blue eyes via the reusable {@link GMMEyesLayer}. Armor layers
 * reuse the shared {@link SkeletonWarriorModel} (vanilla skeleton armor).
 *
 * @author Mark Gottschling on 7/2/2026
 */
public class FrostSkeletonRenderer<T extends FrostSkeleton> extends GMMHumanoidMobRenderer<T, FrostSkeletonModel<T>> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/frost_skeleton.png");
	private static final Identifier EYES = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/layer/frost_skeleton_eyes.png");

	public FrostSkeletonRenderer(EntityRendererProvider.Context context) {
		super(context, new FrostSkeletonModel<>(context.bakeLayer(FrostSkeletonModel.LAYER_LOCATION)), 0.8F);
		this.addLayer(
				new HumanoidArmorLayer<>(this, ArmorModelSet.bake(ModelLayers.SKELETON_ARMOR, context.getModelSet(), SkeletonWarriorModel::new), context.getEquipmentRenderer()));
		this.addLayer(new GMMEyesLayer<>(this, EYES));
	}

	@Override
	public Identifier getTextureLocation(T entity) {
		return TEXTURE;
	}
}
