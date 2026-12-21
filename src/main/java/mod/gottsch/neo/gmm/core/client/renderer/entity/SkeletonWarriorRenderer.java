package mod.gottsch.neo.gmm.core.client.renderer.entity;

import net.minecraft.client.renderer.entity.ArmorModelSet;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.SkeletonWarriorModel;
import mod.gottsch.neo.gmm.core.entity.monster.skeleton.SkeletonWarrior;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;

/**
 * @author Mark Gottschling on Jan 19, 2024
 */
public class SkeletonWarriorRenderer<T extends SkeletonWarrior> extends GMMHumanoidMobRenderer<T, SkeletonWarriorModel<T>> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/skeleton_warrior.png");

	public SkeletonWarriorRenderer(EntityRendererProvider.Context context) {
		this(context,
				SkeletonWarriorModel.LAYER_LOCATION,
				ModelLayers.SKELETON_ARMOR);
	}

	public SkeletonWarriorRenderer(EntityRendererProvider.Context context,
								   ModelLayerLocation modelLocation, ArmorModelSet<ModelLayerLocation> armorSet) {
		super(context, new SkeletonWarriorModel<>(context.bakeLayer(modelLocation)), 0.8F);
		this.addLayer(
				new HumanoidArmorLayer<>(this, ArmorModelSet.bake(armorSet, context.getModelSet(), SkeletonWarriorModel::new), context.getEquipmentRenderer()));
	}

	@Override
	public Identifier getTextureLocation(SkeletonWarrior entity) {
		return TEXTURE;
	}
}
