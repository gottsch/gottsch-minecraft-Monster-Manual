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
package mod.gottsch.forge.gmmtest;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Mummy;
import net.minecraft.client.model.HierarchicalModel;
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
import net.minecraft.client.renderer.RenderType;

/**
 * The Mummy again, modelled half as big again for the detail, and drawn smaller. For comparing with {@link mod.gottsch.forge.gmm.core.client.model.MummyModel}; it moves the same.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class MummyTwoModel<T extends Mummy> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "mummy_two"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightForearm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MummyTwoModel(ModelPart root) {
        // each side of a loose sheet has its own picture, so the far side must not be drawn
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightForearm = this.rightArm.getChild("right_forearm");
        this.leftForearm = this.leftArm.getChild("left_forearm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 10.0F, 8.0F)
                .texOffs(44, 18).addBox(-5.0F, 10.0F, -3.0F, 10.0F, 8.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -12.0F, -2.15F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("turn_0", CubeListBuilder.create()
                .texOffs(44, 47).addBox(-6.0F, -1.5F, -4.0F, 12.0F, 3.0F, 8.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 3.0F, 0.0F, 0.0F, 0.0F, 0.1F));
        body.addOrReplaceChild("turn_1", CubeListBuilder.create()
                .texOffs(0, 60).addBox(-6.0F, -1.0F, -4.0F, 12.0F, 2.0F, 8.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 8.0F, 0.0F, 0.0F, 0.0F, -0.12F));
        body.addOrReplaceChild("turn_2", CubeListBuilder.create()
                .texOffs(0, 70).addBox(-5.0F, -1.5F, -3.0F, 10.0F, 3.0F, 6.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 13.5F, 0.0F, 0.0F, 0.0F, 0.09F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(32, 70).addBox(-2.5F, -2.5F, -2.5F, 5.0F, 4.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -0.5F, 0.1F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-4.5F, -10.0F, -4.5F, 9.0F, 8.0F, 8.0F)
                .texOffs(74, 0).addBox(-5.5F, -11.0F, -5.5F, 11.0F, 5.0F, 11.0F)
                .texOffs(40, 60).addBox(-5.5F, -6.0F, -2.5F, 11.0F, 2.0F, 8.0F)
                .texOffs(76, 18).addBox(-5.0F, -4.0F, -5.5F, 10.0F, 3.0F, 11.0F)
                .texOffs(84, 47).addBox(-4.0F, -1.0F, -5.0F, 8.0F, 2.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, -1.0F, -0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("brow", CubeListBuilder.create()
                .texOffs(36, 33).addBox(-5.5F, -1.0F, -5.5F, 11.0F, 2.0F, 11.0F, new CubeDeformation(0.4F)),
                PartPose.offsetAndRotation(0.0F, -7.4F, 0.0F, 0.0F, 0.0F, 0.07F));
        head.addOrReplaceChild("cheek", CubeListBuilder.create()
                .texOffs(80, 33).addBox(-5.0F, -1.0F, -5.5F, 10.0F, 2.0F, 11.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, -2.2F, 0.0F, 0.0F, 0.0F, -0.09F));
        head.addOrReplaceChild("head_strip", CubeListBuilder.create()
                .texOffs(32, 47).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 12.0F, 0.0F),
                PartPose.offsetAndRotation(3.3F, -5.0F, 6.1F, 0.25F, 0.0F, -0.1F));
        body.addOrReplaceChild("waist_strip", CubeListBuilder.create()
                .texOffs(78, 60).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 10.0F, 0.0F),
                PartPose.offsetAndRotation(-3.3F, 16.0F, -3.5F, -0.1F, 0.0F, 0.08F));
        body.addOrReplaceChild("hip_strip", CubeListBuilder.create()
                .texOffs(38, 47).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 12.0F, 0.0F),
                PartPose.offsetAndRotation(3.6F, 15.5F, 3.5F, 0.15F, 0.0F, -0.08F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 47).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(-8.0F, 2.0F, 0.0F, -0.25F, 0.0F, 0.08F));
        rightArm.addOrReplaceChild("right_shoulder_turn", CubeListBuilder.create()
                .texOffs(92, 70).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.0F, -0.14F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(84, 60).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 6.8F, 0.0F, -0.35F, 0.0F, 0.0F));
        rightForearm.addOrReplaceChild("right_wrist_turn", CubeListBuilder.create()
                .texOffs(38, 79).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offsetAndRotation(0.0F, 3.8F, 0.0F, 0.0F, 0.0F, 0.12F));
        rightForearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(108, 70).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, 5.9F, 0.0F));
        rightForearm.addOrReplaceChild("right_arm_strip", CubeListBuilder.create()
                .texOffs(100, 60).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 10.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 2.7F, 0.3F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.0F, 6.0F)
                .texOffs(0, 33).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 9.0F, 5.0F)
                .texOffs(70, 79).addBox(-2.0F, 16.0F, -4.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(-2.5F, 6.0F, 0.0F));
        rightLeg.addOrReplaceChild("right_knee_turn", CubeListBuilder.create()
                .texOffs(52, 70).addBox(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 6.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 4.5F, 0.0F, 0.0F, 0.0F, -0.13F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(16, 47).addBox(-2.0F, -2.0F, -2.0F, 4.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(8.0F, 2.0F, 0.0F, -0.25F, 0.0F, -0.08F));
        leftArm.addOrReplaceChild("left_shoulder_turn", CubeListBuilder.create()
                .texOffs(0, 79).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.0F, 0.14F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(106, 60).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, 6.8F, 0.0F, -0.35F, 0.0F, 0.0F));
        leftForearm.addOrReplaceChild("left_wrist_turn", CubeListBuilder.create()
                .texOffs(54, 79).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.45F)),
                PartPose.offsetAndRotation(0.0F, 3.8F, 0.0F, 0.0F, 0.0F, -0.12F));
        leftForearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(16, 79).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, 5.9F, 0.0F));
        leftForearm.addOrReplaceChild("left_arm_strip", CubeListBuilder.create()
                .texOffs(32, 79).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 7.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 4.0F, 2.7F, 0.3F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(22, 18).addBox(-2.5F, 0.0F, -3.0F, 5.0F, 9.0F, 6.0F)
                .texOffs(18, 33).addBox(-2.0F, 9.0F, -2.5F, 4.0F, 9.0F, 5.0F)
                .texOffs(82, 79).addBox(-2.0F, 16.0F, -4.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(2.5F, 6.0F, 0.0F));
        leftLeg.addOrReplaceChild("left_knee_turn", CubeListBuilder.create()
                .texOffs(74, 70).addBox(-2.0F, -1.5F, -2.5F, 4.0F, 3.0F, 5.0F, new CubeDeformation(0.35F)),
                PartPose.offsetAndRotation(0.0F, 11.5F, 0.0F, 0.0F, 0.0F, 0.12F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD;

        // the left leg only follows, stiff
        float amount = Math.min(1.0F, limbSwingAmount * 1.5F);
        float stride = Mth.cos(limbSwing * 0.6662F);
        this.rightLeg.xRot += stride * 0.8F * amount;
        this.leftLeg.xRot -= stride * 0.35F * amount;
        this.leftLeg.zRot -= 0.06F * amount;
        // it sways from the hips, not the shoulders
        this.body.zRot += stride * 0.05F * amount;
        this.body.x += Mth.sin(this.body.zRot) * 18.0F;

        float breath = Mth.cos(ageInTicks * 0.09F) * 0.04F + 0.04F;
        // held out before it, a little uneven, and higher once it is after someone
        float grope = Mth.sin(ageInTicks * 0.09F) * 0.06F;
        float raised = entity.isAggressive() ? 1.4F : 1.1F;
        this.rightArm.xRot = -raised + grope - stride * 0.25F * amount;
        this.leftArm.xRot = -raised + 0.15F - grope + stride * 0.25F * amount;
        this.rightForearm.xRot = this.leftForearm.xRot = -0.12F;
        this.rightArm.zRot += breath;
        this.leftArm.zRot -= breath;
        if (this.attackTime > 0.0F) {
            float blow = Mth.sin(this.attackTime * Mth.PI);
            this.body.yRot += Mth.sin(Mth.sqrt(this.attackTime) * Mth.TWO_PI) * 0.2F;
            this.rightArm.xRot -= blow * 0.9F;
            this.leftArm.xRot -= blow * 0.5F;
        }
        float flutter = Mth.sin(ageInTicks * 0.1F) * 0.06F;
        this.head.getChild("head_strip").xRot += flutter + amount * 0.35F;
        this.body.getChild("hip_strip").xRot += amount * 0.4F - flutter;
        this.body.getChild("waist_strip").xRot += flutter - Math.max(0.0F, stride) * 0.3F * amount;
        // they hang down, whatever the arm does
        this.rightForearm.getChild("right_arm_strip").xRot = -this.rightArm.xRot - this.rightForearm.xRot + flutter;
        this.leftForearm.getChild("left_arm_strip").xRot = -this.leftArm.xRot - this.leftForearm.xRot - flutter;
    }
}
