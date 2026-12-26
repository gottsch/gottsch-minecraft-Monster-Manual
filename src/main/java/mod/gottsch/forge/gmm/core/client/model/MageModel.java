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
import mod.gottsch.forge.gmm.core.entity.monster.mage.Mage;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The mage family's shared rig: a robed figure with wide sleeves, a pointed hat and empty
 * hands. To cast, it turns its right shoulder forward and points at its target, off hand drawn back.
 * One rig, one texture per mage (64x128).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MageModel<T extends Mage> extends HumanoidModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "mage"), "main");

    /** The robe hides the legs, so they take short steps. */
    private static final float STRIDE = 0.45F;
    /** How far the torso turns to cast, right shoulder first (40 degrees). */
    private static final float TORSO_TURN = -0.7F;
    private static final float SHOULDER = 5.0F;

    public MageModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F), PartPose.ZERO);
        PartDefinition hat = root.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-6.0F, -7.5F, -6.0F, 12.0F, 1.0F, 12.0F), PartPose.ZERO);
        // each tier leans back a little further, so the point droops
        PartDefinition crown = hat.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-3.5F, -3.0F, -3.5F, 7.0F, 3.0F, 7.0F, new CubeDeformation(0.6F)), PartPose.offset(0.0F, -7.5F, 0.0F));
        PartDefinition cone = crown.addOrReplaceChild("cone", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-2.5F, -3.0F, -2.5F, 5.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, -0.15F, 0.0F, 0.05F));
        PartDefinition peak = cone.addOrReplaceChild("peak", CubeListBuilder.create()
                .texOffs(20, 29).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F), PartPose.offsetAndRotation(0.0F, -2.7F, 0.0F, -0.3F, 0.0F, 0.1F));
        peak.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(32, 29).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(0.0F, -2.7F, 0.0F, -0.6F, 0.0F, 0.1F));

        root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                .texOffs(0, 53).addBox(-4.5F, 11.0F, -2.5F, 9.0F, 5.0F, 5.0F)
                .texOffs(28, 53).addBox(-5.5F, 16.0F, -3.5F, 11.0F, 7.0F, 7.0F), PartPose.ZERO);

        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(24, 37).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(40, 37).addBox(-3.5F, 4.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(-5.0F, 2.0F, 0.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(24, 37).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F)
                .texOffs(40, 37).addBox(-1.5F, 4.0F, -2.5F, 5.0F, 4.0F, 5.0F), PartPose.offset(5.0F, 2.0F, 0.0F));

        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-1.9F, 12.0F, 0.0F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(0, 67).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(1.9F, 12.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 128);
    }

    @Override
    public void setupAnim(T mage, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(mage, limbSwing, limbSwingAmount * STRIDE, ageInTicks, netHeadYaw, headPitch);
        float cast = mage.getCastPose(ageInTicks - mage.tickCount);
        // blends from the absolute values super just set, so nothing accumulates
        float shoulderX = Mth.cos(TORSO_TURN) * SHOULDER;
        float shoulderZ = Mth.sin(TORSO_TURN) * SHOULDER;
        this.body.yRot = Mth.lerp(cast, this.body.yRot, TORSO_TURN);

        turnWithBody(this.rightLeg);
        turnWithBody(this.leftLeg);

        // the right arm follows the eyes, whatever the torso does
        this.rightArm.x = Mth.lerp(cast, this.rightArm.x, -shoulderX);
        this.rightArm.z = Mth.lerp(cast, this.rightArm.z, shoulderZ);
        this.rightArm.xRot = Mth.lerp(cast, this.rightArm.xRot, this.head.xRot - Mth.HALF_PI + Mth.sin(ageInTicks * 0.3F) * 0.04F);
        this.rightArm.yRot = Mth.lerp(cast, this.rightArm.yRot, this.head.yRot);
        this.rightArm.zRot = Mth.lerp(cast, this.rightArm.zRot, 0.0F);

        this.leftArm.x = Mth.lerp(cast, this.leftArm.x, shoulderX);
        this.leftArm.z = Mth.lerp(cast, this.leftArm.z, -shoulderZ);
        this.leftArm.xRot = Mth.lerp(cast, this.leftArm.xRot, 0.35F);
        this.leftArm.yRot = Mth.lerp(cast, this.leftArm.yRot, TORSO_TURN);
        this.leftArm.zRot = Mth.lerp(cast, this.leftArm.zRot, -0.3F);
    }

    /** Keep a leg under the robe when the torso turns, or it pokes through the hem. */
    private void turnWithBody(ModelPart leg) {
        float x = leg.getInitialPose().x;
        leg.x = Mth.cos(this.body.yRot) * x;
        leg.z = -Mth.sin(this.body.yRot) * x;
        leg.yRot = this.body.yRot;
    }
}
