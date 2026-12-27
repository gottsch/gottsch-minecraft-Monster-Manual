/*
 * This file is part of gottsch's Monster Manual.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * gottsch's Monster Manual is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * gottsch's Monster Manual is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with gottsch's Monster Manual.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.gmm.core.client.model;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.canine.Hellhound;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The hellhound's own rig: a lean mastiff, not a wolf. Deep chest, tucked waist, long legs with heavy
 * shoulders and haunches, a short square muzzle, upright pointed ears and a whip of a tail.
 *
 * <p>It keeps {@link CanineModel}'s part names, so the trot, tail and breath animations are inherited.
 * Its one addition is a jaw, which drops open while it breathes fire.
 *
 * <p>The texture is 64x64, drawn by {@code art/make_hellhound_texture.py}; keep its box list in step
 * with this one. The teeth use the pixels it calls {@code fang}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class HellhoundModel<T extends Hellhound> extends CanineModel<T> {
	public static final String MODEL_NAME = "hellhound";
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, MODEL_NAME), "main");

	private static final float JAW_REST = 0.08F;
	private static final float JAW_OPEN = 0.75F;
	/** Longer legs than the wolf's swing less far, or they go out flat at a run. */
	private static final float STRIDE = 0.65F;

	private final ModelPart jaw;

	public HellhoundModel(ModelPart root) {
		super(root);
		this.jaw = root.getChild("head").getChild("real_head").getChild("jaw");
	}

	public static LayerDefinition createBodyLayer() {
		return LayerDefinition.create(createHoundMesh(), 64, 64);
	}

	/** The hound's shape, for other hounds to start from (see {@link BlinkDogModel}). */
	static MeshDefinition createHoundMesh() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0.0F, 7.0F, -8.0F));
		PartDefinition realHead = head.addOrReplaceChild("real_head", CubeListBuilder.create()
				.texOffs(0, 17).addBox(-3.5F, -3.0F, -4.0F, 7.0F, 5.0F, 5.0F)      // skull
				.texOffs(46, 17).addBox(-2.5F, -1.5F, -7.0F, 5.0F, 3.0F, 3.0F), PartPose.ZERO);     // muzzle
		// teeth: flat squares turned on their corners, a large pair down the sides of the muzzle and a small pair in front
		CubeListBuilder tooth = CubeListBuilder.create()
				.texOffs(56, 10).addBox(0.0F, -1.0F, -1.0F, 0.0F, 2.0F, 2.0F);
		realHead.addOrReplaceChild("right_tooth", tooth, PartPose.offsetAndRotation(-2.25F, 1.3F, -5.5F, -0.7854F, 0.0F, 0.0F));
		realHead.addOrReplaceChild("left_tooth", tooth, PartPose.offsetAndRotation(2.25F, 1.3F, -5.5F, -0.7854F, 0.0F, 0.0F));
		CubeListBuilder smallTooth = CubeListBuilder.create()
				.texOffs(57, 13).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 0.0F);
		realHead.addOrReplaceChild("right_small_tooth", smallTooth, PartPose.offsetAndRotation(-1.5F, 1.5F, -6.75F, 0.0F, 0.0F, 0.7854F));
		realHead.addOrReplaceChild("left_small_tooth", smallTooth, PartPose.offsetAndRotation(1.5F, 1.5F, -6.75F, 0.0F, 0.0F, 0.7854F));
		realHead.addOrReplaceChild("jaw", CubeListBuilder.create()
				.texOffs(46, 24).addBox(-2.0F, 0.0F, -2.7F, 4.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(0.0F, 1.4F, -4.0F, JAW_REST, 0.0F, 0.0F));
		// cropped ears: upright, a broad base and a narrow tip, turned out a little
		CubeListBuilder ear = CubeListBuilder.create()
				.texOffs(0, 28).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F)
				.texOffs(0, 32).addBox(-0.5F, -4.0F, -0.5F, 1.0F, 2.0F, 1.0F);
		realHead.addOrReplaceChild("right_ear", ear, PartPose.offsetAndRotation(-2.3F, -2.7F, -0.5F, -0.1F, 0.2F, -0.15F));
		realHead.addOrReplaceChild("left_ear", ear, PartPose.offsetAndRotation(2.3F, -2.7F, -0.5F, -0.1F, -0.2F, 0.15F));

		root.addOrReplaceChild("neck", CubeListBuilder.create()
				.texOffs(24, 17).addBox(-2.5F, -2.5F, -5.0F, 5.0F, 5.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 10.5F, -4.0F, -0.6F, 0.0F, 0.0F));
		root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4.0F, -4.5F, -4.0F, 8.0F, 9.0F, 8.0F), PartPose.offset(0.0F, 12.0F, -1.0F));
		root.addOrReplaceChild("loin", CubeListBuilder.create()
				.texOffs(32, 0).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 5.0F, 7.0F), PartPose.offset(0.0F, 8.5F, 2.5F));

		// legs sit 0.1 off the round numbers, or their faces share a plane with the body and loin and flicker
		CubeListBuilder frontLeg = CubeListBuilder.create()
				.texOffs(8, 28).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 5.0F, 4.0F)      // shoulder
				.texOffs(36, 28).addBox(-1.0F, 3.0F, -1.0F, 2.0F, 7.0F, 2.0F)
				.texOffs(44, 29).addBox(-1.5F, 10.0F, -2.0F, 3.0F, 1.0F, 3.0F);    // paw
		root.addOrReplaceChild("right_front_leg", frontLeg, PartPose.offset(-3.1F, 13.0F, -2.5F));
		root.addOrReplaceChild("left_front_leg", frontLeg, PartPose.offset(3.1F, 13.0F, -2.5F));

		// the shin sits behind the thigh, for a dog's hock
		CubeListBuilder hindLeg = CubeListBuilder.create()
				.texOffs(22, 28).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 7.0F, 4.0F)     // haunch
				.texOffs(36, 28).addBox(-1.0F, 4.0F, 0.5F, 2.0F, 7.0F, 2.0F)
				.texOffs(44, 29).addBox(-1.5F, 11.0F, -0.5F, 3.0F, 1.0F, 3.0F);
		root.addOrReplaceChild("right_hind_leg", hindLeg, PartPose.offset(-2.0F, 12.0F, 7.6F));
		root.addOrReplaceChild("left_hind_leg", hindLeg, PartPose.offset(2.0F, 12.0F, 7.6F));

		PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 9.2F, 9.2F));
		tail.addOrReplaceChild("real_tail", CubeListBuilder.create()
				.texOffs(56, 0).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 10.0F, 1.0F), PartPose.ZERO);

		return mesh;
	}

	@Override
	public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
		super.prepareMobModel(entity, limbSwing, limbSwingAmount * STRIDE, partialTick);
	}

	@Override
	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
		// a slow pant, or wide open for the breath
		this.jaw.xRot = entity.isBreathing() ? JAW_OPEN : JAW_REST + (1.0F + Mth.sin(ageInTicks * 0.25F)) * 0.05F;
	}
}
