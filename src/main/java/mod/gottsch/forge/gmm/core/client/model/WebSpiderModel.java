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
import mod.gottsch.forge.gmm.core.entity.monster.spider.WebSpider;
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

/**
 * An orb weaver on thin, jointed legs. It tips its abdomen up over its back to spit.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WebSpiderModel<T extends WebSpider> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "web_spider"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart waist;
    private final ModelPart abdomen;
    private final SpiderLegs legs;

    public WebSpiderModel(ModelPart root) {
        this.root = root;
        ModelPart thorax = root.getChild("thorax");
        this.head = thorax.getChild("head");
        this.waist = thorax.getChild("waist");
        this.abdomen = this.waist.getChild("abdomen");
        this.legs = new SpiderLegs(thorax, 0.45F, 0.35F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition thorax = root.addOrReplaceChild("thorax", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 4.0F, 7.0F),
                PartPose.offset(0.0F, 14.8F, -2.0F));
        thorax.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(44, 19).addBox(-2.5F, -1.5F, -3.0F, 5.0F, 3.0F, 3.0F)
                .texOffs(60, 19).addBox(-2.0F, 1.0F, -3.2F, 1.0F, 3.0F, 1.0F)
                .texOffs(64, 19).addBox(1.0F, 1.0F, -3.2F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, -4.0F, 0.1F, 0.0F, 0.0F));
        PartDefinition waist = thorax.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(68, 19).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -0.5F, 3.0F, 0.35F, 0.0F, 0.0F));
        PartDefinition abdomen = waist.addOrReplaceChild("abdomen", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -5.0F, 1.0F, 10.0F, 9.0F, 10.0F)
                .texOffs(40, 0).addBox(-4.0F, -6.0F, 2.0F, 8.0F, 11.0F, 8.0F)
                .texOffs(72, 0).addBox(-6.0F, -3.5F, 3.0F, 12.0F, 6.0F, 6.0F)
                .texOffs(26, 19).addBox(-3.0F, -3.0F, 10.0F, 6.0F, 5.0F, 3.0F),
                PartPose.offset(0.0F, -1.0F, 1.5F));
        abdomen.addOrReplaceChild("spinner", CubeListBuilder.create()
                .texOffs(76, 19).addBox(-1.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F)
                .texOffs(84, 19).addBox(0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 12.5F, 0.5F, 0.0F, 0.0F));
        PartDefinition rightHip0 = thorax.addOrReplaceChild("right_hip_0", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 0.0F, -3.0F, 0.0F, -1.0F, 0.0F));
        PartDefinition rightLeg0 = rightHip0.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(92, 19).addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(22, 34).addBox(-15.0F, -0.5F, -0.5F, 15.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-8.4F, 0.0F, 0.0F, 0.0F, 0.0F, -2.05F));
        PartDefinition leftHip0 = thorax.addOrReplaceChild("left_hip_0", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 0.0F, -3.0F, 0.0F, 1.0F, 0.0F));
        PartDefinition leftLeg0 = leftHip0.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(0, 30).addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(54, 34).addBox(0.0F, -0.5F, -0.5F, 15.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(8.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.05F));
        PartDefinition rightHip1 = thorax.addOrReplaceChild("right_hip_1", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 0.0F, -1.0F, 0.0F, -0.4F, 0.0F));
        PartDefinition rightLeg1 = rightHip1.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(22, 30).addBox(-8.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(86, 34).addBox(-14.0F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-7.4F, 0.0F, 0.0F, 0.0F, 0.0F, -2.05F));
        PartDefinition leftHip1 = thorax.addOrReplaceChild("left_hip_1", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 0.0F, -1.0F, 0.0F, 0.4F, 0.0F));
        PartDefinition leftLeg1 = leftHip1.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(42, 30).addBox(0.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.7F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(0, 38).addBox(0.0F, -0.5F, -0.5F, 14.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(7.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.05F));
        PartDefinition rightHip2 = thorax.addOrReplaceChild("right_hip_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 0.0F, 1.0F, 0.0F, 0.3F, 0.0F));
        PartDefinition rightLeg2 = rightHip2.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(62, 30).addBox(-7.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.7F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(30, 38).addBox(-13.5F, -0.5F, -0.5F, 13.5F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-6.4F, 0.0F, 0.0F, 0.0F, 0.0F, -2.05F));
        PartDefinition leftHip2 = thorax.addOrReplaceChild("left_hip_2", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 0.0F, 1.0F, 0.0F, -0.3F, 0.0F));
        PartDefinition leftLeg2 = leftHip2.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(80, 30).addBox(0.0F, -1.0F, -1.0F, 7.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.7F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(58, 38).addBox(0.0F, -0.5F, -0.5F, 13.5F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(6.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.05F));
        PartDefinition rightHip3 = thorax.addOrReplaceChild("right_hip_3", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.5F, 0.0F, 2.5F, 0.0F, 0.85F, 0.0F));
        PartDefinition rightLeg3 = rightHip3.addOrReplaceChild("right_leg_3", CubeListBuilder.create()
                .texOffs(98, 30).addBox(-9.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.75F));
        rightLeg3.addOrReplaceChild("right_shin_3", CubeListBuilder.create()
                .texOffs(86, 38).addBox(-15.0F, -0.5F, -0.5F, 15.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(-8.4F, 0.0F, 0.0F, 0.0F, 0.0F, -2.05F));
        PartDefinition leftHip3 = thorax.addOrReplaceChild("left_hip_3", CubeListBuilder.create(), PartPose.offsetAndRotation(2.5F, 0.0F, 2.5F, 0.0F, -0.85F, 0.0F));
        PartDefinition leftLeg3 = leftHip3.addOrReplaceChild("left_leg_3", CubeListBuilder.create()
                .texOffs(0, 34).addBox(0.0F, -1.0F, -1.0F, 9.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.75F));
        leftLeg3.addOrReplaceChild("left_shin_3", CubeListBuilder.create()
                .texOffs(0, 40).addBox(0.0F, -0.5F, -0.5F, 15.0F, 1.0F, 1.0F, new CubeDeformation(0.05F)),
                PartPose.offsetAndRotation(8.4F, 0.0F, 0.0F, 0.0F, 0.0F, 2.05F));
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
        this.head.xRot += Mth.sin(this.attackTime * Mth.PI) * 0.5F;
        this.waist.xRot += entity.getSpitTilt(ageInTicks - entity.tickCount) * 0.9F;
        this.abdomen.xRot = Mth.sin(ageInTicks * 0.08F) * 0.04F;
    }
}
