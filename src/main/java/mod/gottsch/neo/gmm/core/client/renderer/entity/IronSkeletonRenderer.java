package mod.gottsch.neo.gmm.core.client.renderer.entity;

import net.minecraft.client.renderer.entity.ArmorModelSet;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.IronSkeletonModel;
import mod.gottsch.neo.gmm.core.entity.monster.skeleton.IronSkeleton;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;

/**
 * @author Mark Gottschling on Feb 3, 2024
 *
 * @param <T>
 */
public class IronSkeletonRenderer<T extends IronSkeleton> extends GMMHumanoidMobRenderer<T, IronSkeletonModel<T>> {
	private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "textures/entity/iron_skeleton.png");

	private final float scale;

	public IronSkeletonRenderer(EntityRendererProvider.Context context) {
		this(context,
				IronSkeletonModel.LAYER_LOCATION,
				ModelLayers.SKELETON_ARMOR);
	}

	public IronSkeletonRenderer(EntityRendererProvider.Context context,
                                ModelLayerLocation modelLocation, ArmorModelSet<ModelLayerLocation> armorSet) {

		super(context, new IronSkeletonModel<>(context.bakeLayer(modelLocation)), 0.6F);
		this.addLayer(
				new HumanoidArmorLayer<>(this, ArmorModelSet.bake(armorSet, context.getModelSet(), IronSkeletonModel::new), context.getEquipmentRenderer()));
		this.scale = 1.05F;
	}

	@Override
	protected void scale(IronSkeleton ironSkeleton, PoseStack pose, float scale) {
		pose.scale(this.scale, this.scale, this.scale);
	}

	@Override
	public Identifier getTextureLocation(IronSkeleton entity) {
		return TEXTURE;
	}
}
