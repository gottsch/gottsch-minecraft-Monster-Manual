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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.BombardierBeetle;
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
 * A long, narrow-necked beetle whose abdomen sticks out behind its wing cases and lifts to spray. 128x32,
 * {@code art/make_beetle_textures.py}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BombardierBeetleModel<T extends BombardierBeetle> extends GiantBeetleModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "bombardier_beetle"), "main");
    private static final float TAIL_RAISE = 0.55F;

    private final ModelPart tail;
    private float tailLift;
    private boolean spraying;

    public BombardierBeetleModel(ModelPart root) {
        super(root);
        this.tail = this.body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -1.0F, -4.0F, 8.0F, 3.0F, 9.0F)
                .texOffs(0, 12).addBox(-3.0F, -2.6F, -7.0F, 6.0F, 4.0F, 4.0F), PartPose.offset(0.0F, 18.0F, 0.0F));
        body.addOrReplaceChild("right_shell", CubeListBuilder.create()
                .texOffs(34, 0).addBox(-5.0F, -2.6F, 0.0F, 5.0F, 4.0F, 9.0F)
                .texOffs(62, 0).addBox(-3.8F, -3.6F, 1.0F, 3.8F, 2.0F, 7.0F), PartPose.offset(0.0F, -1.0F, -3.4F));
        body.addOrReplaceChild("left_shell", CubeListBuilder.create()
                .texOffs(34, 0).mirror().addBox(0.0F, -2.6F, 0.0F, 5.0F, 4.0F, 9.0F)
                .texOffs(62, 0).mirror().addBox(0.0F, -3.6F, 1.0F, 3.8F, 2.0F, 7.0F), PartPose.offset(0.0F, -1.0F, -3.4F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(84, 0).addBox(-3.4F, -1.5F, 0.0F, 6.8F, 3.0F, 4.0F)
                .texOffs(84, 7).addBox(-1.5F, -1.1F, 3.5F, 3.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.3F, 4.4F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(20, 12).addBox(-2.5F, -2.0F, -4.0F, 5.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -0.3F, -6.8F));
        head.addOrReplaceChild("right_jaw", CubeListBuilder.create()
                .texOffs(38, 13).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-1.6F, 1.2F, -3.8F, 0.0F, -0.3F, 0.0F));
        head.addOrReplaceChild("left_jaw", CubeListBuilder.create()
                .texOffs(38, 13).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(1.6F, 1.2F, -3.8F, 0.0F, 0.3F, 0.0F));
        head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(46, 13).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(-1.8F, -1.9F, -3.3F, -0.5F, 0.7F, 0.0F));
        head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(46, 13).mirror().addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(1.8F, -1.9F, -3.3F, -0.5F, -0.7F, 0.0F));
        PartDefinition rightLeg0 = body.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(60, 13).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-3.8F, 1.3F, -3.0F, 0.0F, -0.5F, 0.2F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(72, 13).mirror().addBox(-6.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg0 = body.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(60, 13).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(3.8F, 1.3F, -3.0F, 0.0F, 0.5F, -0.2F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(72, 13).addBox(0.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg1 = body.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(60, 13).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-3.8F, 1.3F, 0.5F, 0.0F, 0.1F, 0.2F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(72, 13).mirror().addBox(-6.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg1 = body.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(60, 13).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(3.8F, 1.3F, 0.5F, 0.0F, -0.1F, -0.2F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(72, 13).addBox(0.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg2 = body.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(60, 13).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-3.8F, 1.3F, 4.0F, 0.0F, 0.6F, 0.2F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(72, 13).mirror().addBox(-6.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg2 = body.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(60, 13).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(3.8F, 1.3F, 4.0F, 0.0F, -0.6F, -0.2F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(72, 13).addBox(0.0F, -0.7F, -0.7F, 6.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));

        return LayerDefinition.create(mesh, 128, 32);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        super.prepareMobModel(entity, limbSwing, limbSwingAmount, partialTick);
        this.tailLift = entity.getTailLift(partialTick);
        this.spraying = entity.isBreathing();
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        float shake = this.spraying ? Mth.sin(ageInTicks * 2.5F) * 0.08F : 0.0F;
        this.tail.xRot = this.tailLift * TAIL_RAISE + shake;
    }
}
