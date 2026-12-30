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

import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.Kobold;
import net.minecraft.client.model.ArmedModel;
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
import net.minecraft.world.entity.HumanoidArm;

/**
 * A stooped little lizard-man: snout, horns, tail, and legs that bend like a dog's.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class KoboldModel<T extends Kobold> extends HierarchicalModel<T> implements ArmedModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "kobold"), "main");

    private static final float ITEM_SCALE = 0.8F;
    private static final float WALK_SPEED = 0.9F;
    /** Radians either way at a full run; walking is about half of it. */
    private static final float ARM_SWING = 1.4F;
    /** A touch thinner than the upper arm, whose sides would otherwise share a plane with it and flicker at the elbow. */
    private static final CubeDeformation FOREARM_FIT = new CubeDeformation(-0.1F);
    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightForearm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart loincloth;
    private final ModelPart tail;
    private final ModelPart tailMid;
    private final ModelPart tailTip;

    public KoboldModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.body = root.getChild("body");
        this.rightArm = this.body.getChild("right_arm");
        this.leftArm = this.body.getChild("left_arm");
        this.rightForearm = this.rightArm.getChild("right_forearm");
        this.leftForearm = this.leftArm.getChild("left_forearm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.loincloth = root.getChild("loincloth");
        this.tail = root.getChild("tail");
        this.tailMid = this.tail.getChild("tail_mid");
        this.tailTip = this.tailMid.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -4.5F, -4.0F, 6.0F, 5.0F, 5.0F)
                .texOffs(22, 0).addBox(-2.0F, -2.0F, -8.0F, 4.0F, 2.0F, 4.0F), PartPose.offset(0.0F, 10.0F, -1.5F));
        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(38, 0).addBox(-1.5F, 0.0F, -4.0F, 3.0F, 1.0F, 4.0F), PartPose.offset(0.0F, 0.0F, -3.5F));
        PartDefinition right_horn = head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                .texOffs(22, 6).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-2.0F, -4.0F, -0.5F, 0.6F, -0.2F, 0.0F));
        PartDefinition left_horn = head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                .texOffs(22, 6).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.0F, -4.0F, -0.5F, 0.6F, 0.2F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-3.0F, -7.0F, -2.5F, 6.0F, 7.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 16.5F, 0.5F, 0.2F, 0.0F, 0.0F));
        PartDefinition right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(22, 12).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(-4.0F, -5.5F, -0.5F));
        PartDefinition right_forearm = right_arm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(30, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, FOREARM_FIT), PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(22, 12).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 5.0F, 2.0F), PartPose.offset(4.0F, -5.5F, -0.5F));
        PartDefinition left_forearm = left_arm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(30, 12).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, FOREARM_FIT), PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, -0.6F, 0.0F, 0.0F));

        PartDefinition loincloth = root.addOrReplaceChild("loincloth", CubeListBuilder.create()
                .texOffs(34, 22).addBox(-2.5F, 0.0F, -0.5F, 5.0F, 4.0F, 1.0F), PartPose.offset(0.0F, 15.8F, -2.3F));

        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(-1.8F, 15.6F, 0.8F, -0.6F, 0.0F, 0.0F));
        PartDefinition right_shank = right_leg.addOrReplaceChild("right_shank", CubeListBuilder.create()
                .texOffs(12, 22).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 1.3F, 0.0F, 0.0F));
        PartDefinition right_foot = right_shank.addOrReplaceChild("right_foot", CubeListBuilder.create()
                .texOffs(20, 22).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.7F, 0.0F, 0.0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 5.0F, 3.0F), PartPose.offsetAndRotation(1.8F, 15.6F, 0.8F, -0.6F, 0.0F, 0.0F));
        PartDefinition left_shank = left_leg.addOrReplaceChild("left_shank", CubeListBuilder.create()
                .texOffs(12, 22).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 1.3F, 0.0F, 0.0F));
        PartDefinition left_foot = left_shank.addOrReplaceChild("left_foot", CubeListBuilder.create()
                .texOffs(20, 22).addBox(-1.5F, 0.0F, -3.0F, 3.0F, 2.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, -0.7F, 0.0F, 0.0F));

        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 30).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 15.0F, 2.0F, -0.6F, 0.0F, 0.0F));
        PartDefinition tail_mid = tail.addOrReplaceChild("tail_mid", CubeListBuilder.create()
                .texOffs(16, 30).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F), PartPose.offsetAndRotation(0.0F, 0.2F, 4.5F, 0.25F, 0.0F, 0.0F));
        PartDefinition tail_tip = tail_mid.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                .texOffs(30, 30).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(0.0F, 0.2F, 4.5F, 0.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T kobold, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // every frame starts from the built pose, so everything below can add to it
        this.root.getAllParts().forEach(ModelPart::resetPose);

        this.head.yRot = netHeadYaw * DEG;
        this.head.xRot = Mth.clamp(headPitch, -40.0F, 35.0F) * DEG;
        this.jaw.xRot = 0.12F + 0.1F * Mth.sin(ageInTicks * 0.09F);

        float stride = Mth.cos(limbSwing * WALK_SPEED) * Math.min(limbSwingAmount, 1.0F);
        this.rightLeg.xRot += stride * 0.9F;
        this.leftLeg.xRot -= stride * 0.9F;
        this.loincloth.xRot = -Math.abs(stride) * 0.6F;
        this.rightArm.xRot -= stride * ARM_SWING;
        this.leftArm.xRot += stride * ARM_SWING;
        // the elbow folds as its arm comes forward
        this.rightForearm.xRot -= Math.max(stride, 0.0F) * 0.6F;
        this.leftForearm.xRot -= Math.max(-stride, 0.0F) * 0.6F;
        this.rightArm.zRot = 0.12F + Mth.cos(ageInTicks * 0.09F) * 0.04F;
        this.leftArm.zRot = -this.rightArm.zRot;

        float sway = Mth.sin(ageInTicks * 0.1F) * 0.12F + Mth.cos(limbSwing * WALK_SPEED) * 0.3F * Math.min(limbSwingAmount, 1.0F);
        this.tail.yRot = sway;
        this.tailMid.yRot = sway;
        this.tailTip.yRot = sway * 1.3F;

        if (this.attackTime > 0.0F) {
            // up over the shoulder, then down hard
            float swing = Mth.sin(Mth.sqrt(this.attackTime) * Mth.PI);
            this.rightArm.xRot -= swing * 2.2F;
            this.rightForearm.xRot += swing * 0.4F;
            this.body.yRot = swing * 0.25F;
        }
    }

    /** Down the real arm to the fist, then back by the vanilla arm's length that ItemInHandLayer goes on to add. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack pose) {
        boolean right = side == HumanoidArm.RIGHT;
        this.root.translateAndRotate(pose);
        this.body.translateAndRotate(pose);
        (right ? this.rightArm : this.leftArm).translateAndRotate(pose);
        (right ? this.rightForearm : this.leftForearm).translateAndRotate(pose);
        pose.translate(0.0F, 3.5F / 16.0F, 0.0F);
        pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        pose.translate((right ? 1.0F : -1.0F) / 16.0F, -10.0F / 16.0F, 0.0F);
    }
}
