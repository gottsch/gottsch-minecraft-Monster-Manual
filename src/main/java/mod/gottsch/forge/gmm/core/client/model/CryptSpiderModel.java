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
import mod.gottsch.forge.gmm.core.entity.monster.spider.GMMSpider;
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
 * A heavy tomb spider, plated in bone. Its young wear the same model, scaled down.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class CryptSpiderModel<T extends GMMSpider> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "crypt_spider"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart abdomen;
    private final ModelPart rightJaw;
    private final ModelPart leftJaw;
    private final SpiderLegs legs;

    public CryptSpiderModel(ModelPart root) {
        this.root = root;
        ModelPart thorax = root.getChild("thorax");
        this.head = thorax.getChild("head");
        this.abdomen = thorax.getChild("abdomen");
        this.rightJaw = this.head.getChild("jaw_right");
        this.leftJaw = this.head.getChild("jaw_left");
        this.legs = new SpiderLegs(thorax, 0.45F, 0.35F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition thorax = root.addOrReplaceChild("thorax", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-5.0F, -3.0F, -5.0F, 10.0F, 5.0F, 9.0F)
                .texOffs(0, 21).addBox(-4.0F, -4.0F, -4.0F, 8.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 15.0F, -2.0F));
        PartDefinition head = thorax.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(30, 21).addBox(-4.0F, -2.5F, -4.0F, 8.0F, 5.0F, 4.0F)
                .texOffs(48, 36).addBox(-3.0F, -3.2F, -3.5F, 6.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -5.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition jawRight = head.addOrReplaceChild("jaw_right", CubeListBuilder.create()
                .texOffs(54, 21).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(-2.0F, 1.5F, -3.5F, -0.35F, 0.0F, 0.0F));
        jawRight.addOrReplaceChild("fang_right", CubeListBuilder.create()
                .texOffs(78, 21).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.5F, -1.0F, 0.6F, 0.0F, 0.12F));
        PartDefinition jawLeft = head.addOrReplaceChild("jaw_left", CubeListBuilder.create()
                .texOffs(66, 21).addBox(-1.5F, -1.0F, -2.0F, 3.0F, 4.0F, 3.0F),
                PartPose.offsetAndRotation(2.0F, 1.5F, -3.5F, -0.35F, 0.0F, 0.0F));
        jawLeft.addOrReplaceChild("fang_left", CubeListBuilder.create()
                .texOffs(82, 21).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 5.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.5F, -1.0F, 0.6F, 0.0F, -0.12F));
        thorax.addOrReplaceChild("abdomen", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7.0F, -5.0F, 1.0F, 14.0F, 9.0F, 12.0F)
                .texOffs(90, 0).addBox(-5.0F, -4.0F, 12.0F, 10.0F, 7.0F, 3.0F)
                .texOffs(86, 21).addBox(-2.0F, -3.0F, 0.0F, 4.0F, 4.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.0F, -0.12F, 0.0F, 0.0F));
        PartDefinition rightHip0 = thorax.addOrReplaceChild("right_hip_0", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, -0.5F, -4.0F, 0.0F, -1.05F, 0.0F));
        PartDefinition rightLeg0 = rightHip0.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(98, 21).addBox(-9.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.95F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(66, 36).addBox(-14.0F, -1.0F, -1.0F, 14.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-8.4F, 0.0F, 0.0F, 0.0F, 0.0F, -2.0F));
        PartDefinition leftHip0 = thorax.addOrReplaceChild("left_hip_0", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, -0.5F, -4.0F, 0.0F, 1.05F, 0.0F));
        PartDefinition leftLeg0 = leftHip0.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(0, 30).addBox(0.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.95F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(0, 42).addBox(0.0F, -1.0F, -1.0F, 14.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(8.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.0F));
        PartDefinition rightHip1 = thorax.addOrReplaceChild("right_hip_1", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, -0.5F, -1.5F, 0.0F, -0.4F, 0.0F));
        PartDefinition rightLeg1 = rightHip1.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(24, 30).addBox(-8.0F, -1.5F, -1.5F, 8.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(32, 42).addBox(-13.0F, -1.0F, -1.0F, 13.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-7.4F, 0.0F, 0.0F, 0.0F, 0.0F, -1.9F));
        PartDefinition leftHip1 = thorax.addOrReplaceChild("left_hip_1", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, -0.5F, -1.5F, 0.0F, 0.4F, 0.0F));
        PartDefinition leftLeg1 = leftHip1.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(46, 30).addBox(0.0F, -1.5F, -1.5F, 8.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(62, 42).addBox(0.0F, -1.0F, -1.0F, 13.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(7.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.9F));
        PartDefinition rightHip2 = thorax.addOrReplaceChild("right_hip_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, -0.5F, 1.0F, 0.0F, 0.25F, 0.0F));
        PartDefinition rightLeg2 = rightHip2.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(68, 30).addBox(-8.0F, -1.5F, -1.5F, 8.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.55F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(92, 42).addBox(-12.5F, -1.0F, -1.0F, 12.5F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-7.4F, 0.0F, 0.0F, 0.0F, 0.0F, -1.85F));
        PartDefinition leftHip2 = thorax.addOrReplaceChild("left_hip_2", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, -0.5F, 1.0F, 0.0F, -0.25F, 0.0F));
        PartDefinition leftLeg2 = leftHip2.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(90, 30).addBox(0.0F, -1.5F, -1.5F, 8.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.55F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(0, 46).addBox(0.0F, -1.0F, -1.0F, 12.5F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(7.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.85F));
        PartDefinition rightHip3 = thorax.addOrReplaceChild("right_hip_3", CubeListBuilder.create(), PartPose.offsetAndRotation(-4.5F, -0.5F, 3.0F, 0.0F, 0.85F, 0.0F));
        PartDefinition rightLeg3 = rightHip3.addOrReplaceChild("right_leg_3", CubeListBuilder.create()
                .texOffs(0, 36).addBox(-9.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.6F));
        rightLeg3.addOrReplaceChild("right_shin_3", CubeListBuilder.create()
                .texOffs(28, 46).addBox(-13.5F, -1.0F, -1.0F, 13.5F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-8.4F, 0.0F, 0.0F, 0.0F, 0.0F, -1.85F));
        PartDefinition leftHip3 = thorax.addOrReplaceChild("left_hip_3", CubeListBuilder.create(), PartPose.offsetAndRotation(4.5F, -0.5F, 3.0F, 0.0F, -0.85F, 0.0F));
        PartDefinition leftLeg3 = leftHip3.addOrReplaceChild("left_leg_3", CubeListBuilder.create()
                .texOffs(24, 36).addBox(0.0F, -1.5F, -1.5F, 9.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.6F));
        leftLeg3.addOrReplaceChild("left_shin_3", CubeListBuilder.create()
                .texOffs(58, 46).addBox(0.0F, -1.0F, -1.0F, 13.5F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(8.4F, 0.0F, 0.0F, 0.0F, 0.0F, 1.85F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.legs.animate(limbSwing * 1.2F, Math.min(1.0F, limbSwingAmount));
        this.head.yRot = Mth.clamp(netHeadYaw, -30.0F, 30.0F) * Mth.DEG_TO_RAD;
        this.head.xRot += Mth.clamp(headPitch, -20.0F, 20.0F) * Mth.DEG_TO_RAD;
        // rears its fangs, then drives them down
        float bite = Mth.sin(this.attackTime * Mth.PI);
        this.head.xRot -= bite * 0.5F;
        this.rightJaw.xRot -= bite * 0.9F;
        this.leftJaw.xRot -= bite * 0.9F;
        this.abdomen.xRot += Mth.sin(ageInTicks * 0.06F) * 0.03F;
    }
}
