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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCockroach;
import net.minecraft.client.model.HierarchicalModel;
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
 * A flat, wide insect: a shield over the head, two wing cases, long feelers and {@link InsectLegs}. 64x32,
 * {@code art/make_vermin_textures.py}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantCockroachModel<T extends GiantCockroach> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "giant_cockroach"), "main");
    private static final float STEP_SPEED = 1.6F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final InsectLegs legs;

    public GiantCockroachModel(ModelPart root) {
        this.root = root;
        ModelPart body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightAntenna = this.head.getChild("right_antenna");
        this.leftAntenna = this.head.getChild("left_antenna");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.legs = new InsectLegs(body, 0.5F, 0.3F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(24, 0).addBox(-2.5F, -0.9F, -2.3F, 5.0F, 2.0F, 8.0F)
                .texOffs(0, 10).addBox(-3.1F, -1.6F, -5.0F, 6.2F, 2.0F, 3.0F), PartPose.offset(0.0F, 21.5F, 0.0F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(18, 10).addBox(-1.5F, -0.7F, -2.0F, 3.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, -4.4F));
        head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(28, 10).addBox(-0.25F, -0.25F, -8.0F, 0.5F, 0.5F, 8.0F), PartPose.offsetAndRotation(-1.0F, -0.4F, -1.8F, -0.35F, 0.45F, 0.0F));
        head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(28, 10).mirror().addBox(-0.25F, -0.25F, -8.0F, 0.5F, 0.5F, 8.0F), PartPose.offsetAndRotation(1.0F, -0.4F, -1.8F, -0.35F, -0.45F, 0.0F));

        // hinged at the front, so they swing open to flutter
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -0.4F, 0.0F, 3.0F, 1.0F, 9.0F), PartPose.offset(0.0F, -1.0F, -2.1F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(0, 0).mirror().addBox(0.0F, -0.4F, 0.0F, 3.0F, 1.0F, 9.0F), PartPose.offset(0.0F, -1.0F, -2.1F));

        PartDefinition rightLeg0 = body.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-3.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(-2.2F, 0.5F, -2.5F, 0.0F, -0.6F, 0.2F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(8, 16).mirror().addBox(-4.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(-2.8F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8F));
        PartDefinition leftLeg0 = body.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(0, 16).addBox(0.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.2F, 0.5F, -2.5F, 0.0F, 0.6F, -0.2F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(8, 16).addBox(0.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(2.8F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8F));
        PartDefinition rightLeg1 = body.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-3.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(-2.2F, 0.5F, 0.0F, 0.0F, 0.15F, 0.2F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(8, 16).mirror().addBox(-4.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(-2.8F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8F));
        PartDefinition leftLeg1 = body.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(0, 16).addBox(0.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.2F, 0.5F, 0.0F, 0.0F, -0.15F, -0.2F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(8, 16).addBox(0.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(2.8F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8F));
        PartDefinition rightLeg2 = body.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(0, 16).mirror().addBox(-3.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(-2.2F, 0.5F, 2.5F, 0.0F, 0.7F, 0.2F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(8, 16).mirror().addBox(-4.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(-2.8F, 0.0F, 0.0F, 0.0F, 0.0F, -0.8F));
        PartDefinition leftLeg2 = body.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(0, 16).addBox(0.0F, -0.4F, -0.4F, 3.0F, 0.8F, 0.8F), PartPose.offsetAndRotation(2.2F, 0.5F, 2.5F, 0.0F, -0.7F, -0.2F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(8, 16).addBox(0.0F, -0.35000000000000003F, -0.35000000000000003F, 4.0F, 0.7F, 0.7F), PartPose.offsetAndRotation(2.8F, 0.0F, 0.0F, 0.0F, 0.0F, 0.8F));

        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.legs.animate(limbSwing * STEP_SPEED, Math.min(1.0F, limbSwingAmount));

        // on a wall yaw means nothing, so it looks straight ahead
        float look = 1.0F - entity.getClimbTilt(ageInTicks - entity.tickCount);
        this.head.yRot = Mth.clamp(netHeadYaw, -35.0F, 35.0F) * Mth.DEG_TO_RAD * look;
        this.head.xRot = Mth.sin(this.attackTime * Mth.PI) * 0.5F;

        this.rightAntenna.yRot += Mth.sin(ageInTicks * 0.23F) * 0.25F;
        this.leftAntenna.yRot += Mth.sin(ageInTicks * 0.31F + 1.0F) * 0.25F;
        this.rightAntenna.xRot += Mth.sin(ageInTicks * 0.27F + 2.0F) * 0.15F;
        this.leftAntenna.xRot += Mth.sin(ageInTicks * 0.19F) * 0.15F;

        if (entity.isFluttering()) {
            float beat = Mth.sin(ageInTicks * 2.5F) * 0.25F;
            this.rightWing.yRot = -0.8F;
            this.leftWing.yRot = 0.8F;
            this.rightWing.xRot = 0.35F + beat;
            this.leftWing.xRot = 0.35F + beat;
        }
    }
}
