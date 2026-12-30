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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.FireBeetle;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * A small, flat beetle with a gland over each eye and one at its tail. 64x32,
 * {@code art/make_beetle_textures.py}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class FireBeetleModel<T extends FireBeetle> extends GiantBeetleModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "fire_beetle"), "main");

    private final ModelPart[] glands;
    private float glandSize = 1.0F;

    public FireBeetleModel(ModelPart root) {
        super(root);
        ModelPart head = this.body.getChild("head");
        this.glands = new ModelPart[] {head.getChild("right_gland"), head.getChild("left_gland"), this.body.getChild("tail_gland")};
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -1.0F, -3.0F, 6.0F, 2.0F, 9.0F)
                .texOffs(0, 11).addBox(-3.5F, -2.4F, -5.5F, 7.0F, 3.0F, 3.0F), PartPose.offset(0.0F, 20.0F, 0.0F));
        body.addOrReplaceChild("right_shell", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-4.0F, -1.6F, 0.0F, 4.0F, 2.0F, 9.0F), PartPose.offset(0.0F, -0.9F, -2.6F));
        body.addOrReplaceChild("left_shell", CubeListBuilder.create()
                .texOffs(30, 0).mirror().addBox(0.0F, -1.6F, 0.0F, 4.0F, 2.0F, 9.0F), PartPose.offset(0.0F, -0.9F, -2.6F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(20, 11).addBox(-2.0F, -1.5F, -3.0F, 4.0F, 3.0F, 3.0F), PartPose.offset(0.0F, -0.4F, -5.3F));
        body.addOrReplaceChild("tail_gland", CubeListBuilder.create()
                .texOffs(42, 11).addBox(-2.0F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.4F, 6.4F));
        head.addOrReplaceChild("right_gland", CubeListBuilder.create()
                .texOffs(34, 11).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(-1.6F, -1.3F, -1.2F));
        head.addOrReplaceChild("left_gland", CubeListBuilder.create()
                .texOffs(34, 11).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(1.6F, -1.3F, -1.2F));
        head.addOrReplaceChild("right_jaw", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(-1.2F, 0.9F, -2.8F, 0.0F, -0.3F, 0.0F));
        head.addOrReplaceChild("left_jaw", CubeListBuilder.create()
                .texOffs(0, 17).mirror().addBox(-0.5F, -0.5F, -2.0F, 1.0F, 1.0F, 2.0F), PartPose.offsetAndRotation(1.2F, 0.9F, -2.8F, 0.0F, 0.3F, 0.0F));
        head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(6, 17).addBox(-0.3F, -0.3F, -4.0F, 0.6F, 0.6F, 4.0F), PartPose.offsetAndRotation(-1.9F, 0.9F, -2.5F, -0.3F, 1.1F, 0.0F));
        head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(6, 17).mirror().addBox(-0.3F, -0.3F, -4.0F, 0.6F, 0.6F, 4.0F), PartPose.offsetAndRotation(1.9F, 0.9F, -2.5F, -0.3F, -1.1F, 0.0F));
        PartDefinition rightLeg0 = body.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(18, 17).mirror().addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-2.8F, 0.6F, -2.0F, 0.0F, -0.5F, 0.2F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(28, 17).mirror().addBox(-5.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(-2.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg0 = body.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(18, 17).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(2.8F, 0.6F, -2.0F, 0.0F, 0.5F, -0.2F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(28, 17).addBox(0.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(2.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg1 = body.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(18, 17).mirror().addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-2.8F, 0.6F, 1.0F, 0.0F, 0.1F, 0.2F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(28, 17).mirror().addBox(-5.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(-2.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg1 = body.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(18, 17).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(2.8F, 0.6F, 1.0F, 0.0F, -0.1F, -0.2F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(28, 17).addBox(0.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(2.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg2 = body.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(18, 17).mirror().addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(-2.8F, 0.6F, 4.0F, 0.0F, 0.6F, 0.2F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(28, 17).mirror().addBox(-5.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(-2.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg2 = body.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(18, 17).addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F), PartPose.offsetAndRotation(2.8F, 0.6F, 4.0F, 0.0F, -0.6F, -0.2F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(28, 17).addBox(0.0F, -0.45F, -0.45F, 5.0F, 0.9F, 0.9F), PartPose.offsetAndRotation(2.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        this.glandSize = entity.getGlandSize(partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        for (ModelPart gland : this.glands) {
            gland.xScale = gland.yScale = gland.zScale = this.glandSize;
        }
    }
}
