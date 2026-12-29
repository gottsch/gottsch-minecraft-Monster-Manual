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
import mod.gottsch.forge.gmm.core.entity.monster.zombie.MummyLord;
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
 * A buried king: gold and lapis over the wrappings, a cobra on his brow, and the rags of a cape. He casts with his right hand.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class MummyLordModel<T extends MummyLord> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "mummy_lord"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart belt;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightForearm;
    private final ModelPart leftForearm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MummyLordModel(ModelPart root) {
        // each side of a loose sheet has its own picture, so the far side must not be drawn
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.belt = this.body.getChild("belt");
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
                .texOffs(0, 42).addBox(-6.5F, 0.0F, -3.5F, 13.0F, 12.0F, 7.0F)
                .texOffs(156, 42).addBox(-4.5F, 12.0F, -3.0F, 9.0F, 11.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -31.0F, -1.1F, 0.05F, 0.0F, 0.0F));
        body.addOrReplaceChild("turn_0", CubeListBuilder.create()
                .texOffs(46, 75).addBox(-6.5F, -1.5F, -3.5F, 13.0F, 3.0F, 7.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 9.0F, 0.0F, 0.0F, 0.0F, 0.1F));
        body.addOrReplaceChild("turn_1", CubeListBuilder.create()
                .texOffs(142, 75).addBox(-4.5F, -1.0F, -3.0F, 9.0F, 2.0F, 6.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 14.5F, 0.0F, 0.0F, 0.0F, -0.12F));
        body.addOrReplaceChild("turn_2", CubeListBuilder.create()
                .texOffs(172, 75).addBox(-4.5F, -1.0F, -3.0F, 9.0F, 2.0F, 6.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 18.0F, 0.0F, 0.0F, 0.0F, 0.1F));
        body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(70, 61).addBox(-7.0F, 0.0F, -5.0F, 14.0F, 3.0F, 10.0F, new CubeDeformation(0.1F))
                .texOffs(0, 61).addBox(-8.0F, 3.0F, -5.5F, 16.0F, 3.0F, 11.0F, new CubeDeformation(0.1F)),
                PartPose.offset(0.0F, -0.9F, 0.0F));
        PartDefinition belt = body.addOrReplaceChild("belt", CubeListBuilder.create()
                .texOffs(162, 61).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 4.0F, 8.0F),
                PartPose.offset(0.0F, 19.3F, 0.0F));
        belt.addOrReplaceChild("scarab", CubeListBuilder.create()
                .texOffs(112, 86).addBox(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 1.0F)
                .texOffs(146, 86).addBox(-1.5F, -1.5F, -1.2F, 3.0F, 3.0F, 1.0F),
                PartPose.offset(0.0F, 2.0F, -4.3F));
        belt.addOrReplaceChild("front_cloth", CubeListBuilder.create()
                .texOffs(186, 42).addBox(-3.5F, 0.0F, 0.0F, 7.0F, 17.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 3.6F, -4.2F, -0.06F, 0.0F, 0.0F));
        belt.addOrReplaceChild("right_skirt", CubeListBuilder.create()
                .texOffs(202, 61).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 12.0F, 0.0F),
                PartPose.offsetAndRotation(-4.0F, 3.6F, -4.05F, -0.05F, 0.0F, 0.05F));
        belt.addOrReplaceChild("left_skirt", CubeListBuilder.create()
                .texOffs(214, 61).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 12.0F, 0.0F),
                PartPose.offsetAndRotation(4.0F, 3.6F, -4.05F, -0.05F, 0.0F, -0.05F));
        belt.addOrReplaceChild("rear_cloth", CubeListBuilder.create()
                .texOffs(224, 42).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 15.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 3.6F, 4.05F, 0.08F, 0.0F, 0.0F));
        belt.addOrReplaceChild("right_cloth", CubeListBuilder.create()
                .texOffs(82, 0).addBox(0.0F, 0.0F, -4.0F, 0.0F, 13.0F, 8.0F),
                PartPose.offsetAndRotation(-6.1F, 3.6F, 0.0F, 0.0F, 0.0F, 0.08F));
        belt.addOrReplaceChild("left_cloth", CubeListBuilder.create()
                .texOffs(98, 0).addBox(0.0F, 0.0F, -4.0F, 0.0F, 13.0F, 8.0F),
                PartPose.offsetAndRotation(6.1F, 3.6F, 0.0F, 0.0F, 0.0F, -0.08F));
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, 0.0F, 0.0F, 16.0F, 42.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 4.5F, 5.7F, 0.12F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(84, 42).addBox(-5.0F, -12.0F, -5.0F, 10.0F, 8.0F, 10.0F)
                .texOffs(118, 61).addBox(-3.5F, -4.0F, -5.0F, 7.0F, 4.0F, 9.0F)
                .texOffs(194, 86).addBox(-5.0F, -9.0F, -5.8F, 10.0F, 1.0F, 1.0F)
                .texOffs(216, 86).addBox(-5.0F, -6.0F, -5.5F, 3.0F, 1.0F, 1.0F)
                .texOffs(224, 86).addBox(2.0F, -6.0F, -5.5F, 3.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -0.6F, -0.8F, -0.03F, 0.0F, 0.0F));
        PartDefinition crown = head.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-6.5F, 0.0F, -6.0F, 13.0F, 10.0F, 12.0F),
                PartPose.offset(0.0F, -13.2F, 0.0F));
        crown.addOrReplaceChild("lining", CubeListBuilder.create()
                .texOffs(0, 75).addBox(-6.0F, 0.4F, -5.8F, 12.0F, 0.0F, 11.0F)
                .texOffs(186, 0).addBox(-6.2F, 0.2F, -5.8F, 0.0F, 9.0F, 11.0F)
                .texOffs(208, 0).addBox(6.2F, 0.2F, -5.8F, 0.0F, 9.0F, 11.0F)
                .texOffs(86, 75).addBox(-6.0F, 0.2F, 5.6F, 12.0F, 9.0F, 0.0F),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_flap", CubeListBuilder.create()
                .texOffs(40, 42).addBox(-1.0F, 0.0F, -4.5F, 2.0F, 10.0F, 9.0F),
                PartPose.offsetAndRotation(-6.2F, -10.0F, 0.0F, 0.0F, 0.0F, 0.2F));
        head.addOrReplaceChild("right_lappet", CubeListBuilder.create()
                .texOffs(54, 61).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 14.0F, 0.0F),
                PartPose.offsetAndRotation(-5.0F, -3.8F, -5.9F, -0.08F, 0.0F, 0.05F));
        head.addOrReplaceChild("left_flap", CubeListBuilder.create()
                .texOffs(62, 42).addBox(-1.0F, 0.0F, -4.5F, 2.0F, 10.0F, 9.0F),
                PartPose.offsetAndRotation(6.2F, -10.0F, 0.0F, 0.0F, 0.0F, -0.2F));
        head.addOrReplaceChild("left_lappet", CubeListBuilder.create()
                .texOffs(62, 61).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 14.0F, 0.0F),
                PartPose.offsetAndRotation(5.0F, -3.8F, -5.9F, -0.08F, 0.0F, -0.05F));
        PartDefinition cobra = crown.addOrReplaceChild("cobra", CubeListBuilder.create()
                .texOffs(188, 86).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(154, 86).addBox(-2.0F, -5.0F, -0.5F, 4.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, 2.2F, -6.4F, -0.12F, 0.0F, 0.0F));
        cobra.addOrReplaceChild("cobra_head", CubeListBuilder.create()
                .texOffs(124, 86).addBox(-1.0F, -2.0F, -2.0F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(226, 61).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 12.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 6.1F, 0.12F, 0.0F, 0.0F));
        head.addOrReplaceChild("beard", CubeListBuilder.create()
                .texOffs(40, 86).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F)
                .texOffs(134, 86).addBox(-1.5F, 5.0F, -1.5F, 3.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -0.3F, -4.0F, -0.15F, 0.0F, 0.0F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(124, 42).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offsetAndRotation(-9.0F, 2.2F, 0.0F, -0.12F, 0.0F, 0.1F));
        rightArm.addOrReplaceChild("right_band", CubeListBuilder.create()
                .texOffs(202, 75).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(200, 42).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, 12.5F, 0.0F, -0.4F, 0.0F, -0.08F));
        rightForearm.addOrReplaceChild("right_cuff", CubeListBuilder.create()
                .texOffs(110, 75).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 7.6F, 0.0F));
        rightForearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(48, 86).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 12.8F, 0.0F));
        rightForearm.addOrReplaceChild("right_arm_strip", CubeListBuilder.create()
                .texOffs(150, 61).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 13.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 1.9F, 0.25F, 0.0F, 0.0F));
        PartDefinition rightLeg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(114, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 16.0F, 5.0F)
                .texOffs(134, 0).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 17.0F, 4.0F)
                .texOffs(164, 86).addBox(-2.0F, 31.0F, -4.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(-2.45F, -9.0F, 0.0F));
        rightLeg.addOrReplaceChild("right_shin_turn", CubeListBuilder.create()
                .texOffs(64, 86).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 19.0F, 0.0F, 0.0F, 0.0F, -0.14F));
        rightLeg.addOrReplaceChild("right_anklet", CubeListBuilder.create()
                .texOffs(222, 75).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 27.5F, 0.0F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(140, 42).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 14.0F, 4.0F),
                PartPose.offsetAndRotation(9.0F, 2.2F, 0.0F, -0.12F, 0.0F, -0.1F));
        leftArm.addOrReplaceChild("left_band", CubeListBuilder.create()
                .texOffs(0, 86).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(0.05F)),
                PartPose.offset(0.0F, 5.5F, 0.0F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(212, 42).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 13.0F, 3.0F, new CubeDeformation(0.1F)),
                PartPose.offsetAndRotation(0.0F, 12.5F, 0.0F, -0.4F, 0.0F, 0.08F));
        leftForearm.addOrReplaceChild("left_cuff", CubeListBuilder.create()
                .texOffs(126, 75).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(0.15F)),
                PartPose.offset(0.0F, 7.6F, 0.0F));
        leftForearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(80, 86).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F)),
                PartPose.offset(0.0F, 12.8F, 0.0F));
        leftForearm.addOrReplaceChild("left_arm_strip", CubeListBuilder.create()
                .texOffs(156, 61).addBox(-1.5F, 0.0F, 0.0F, 3.0F, 13.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 3.0F, 1.9F, 0.25F, 0.0F, 0.0F));
        PartDefinition leftLeg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(150, 0).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 16.0F, 5.0F)
                .texOffs(170, 0).addBox(-2.0F, 16.0F, -2.0F, 4.0F, 17.0F, 4.0F)
                .texOffs(176, 86).addBox(-2.0F, 31.0F, -4.0F, 4.0F, 2.0F, 2.0F),
                PartPose.offset(2.45F, -9.0F, 0.0F));
        leftLeg.addOrReplaceChild("left_shin_turn", CubeListBuilder.create()
                .texOffs(96, 86).addBox(-2.0F, -1.5F, -2.0F, 4.0F, 3.0F, 4.0F, new CubeDeformation(0.3F)),
                PartPose.offsetAndRotation(0.0F, 23.0F, 0.0F, 0.0F, 0.0F, 0.14F));
        leftLeg.addOrReplaceChild("left_anklet", CubeListBuilder.create()
                .texOffs(20, 86).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 27.5F, 0.0F));
        return LayerDefinition.create(mesh, 256, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;

        float amount = Math.min(1.0F, limbSwingAmount * 1.5F);
        float stride = Mth.cos(limbSwing * 0.5F);
        this.rightLeg.xRot += stride * 0.6F * amount;
        this.leftLeg.xRot -= stride * 0.6F * amount;
        float breath = Mth.cos(ageInTicks * 0.09F) * 0.04F + 0.04F;
        if (entity.isAggressive()) {
            // he reaches for whoever he is after
            this.rightArm.xRot = -1.05F;
            this.leftArm.xRot = -0.85F;
            this.rightArm.xRot -= stride * 0.25F * amount;
            this.leftArm.xRot += stride * 0.25F * amount;
        } else {
            this.rightArm.xRot -= stride * 0.75F * amount;
            this.leftArm.xRot += stride * 0.75F * amount;
        }
        this.rightArm.zRot += breath;
        this.leftArm.zRot -= breath;

        // the kilt gives way to whichever leg is forward
        float step = Math.abs(stride) * 0.5F * amount;
        float flutter = Mth.sin(ageInTicks * 0.07F) * 0.03F;
        this.belt.getChild("front_cloth").xRot -= step - flutter;
        this.belt.getChild("right_skirt").xRot -= Math.max(0.0F, -stride) * 0.6F * amount;
        this.belt.getChild("left_skirt").xRot -= Math.max(0.0F, stride) * 0.6F * amount;
        this.belt.getChild("rear_cloth").xRot += step + flutter;
        this.body.getChild("cape").xRot += flutter + amount * 0.25F;

        float cast = entity.getCastPose(ageInTicks - entity.tickCount);
        if (cast > 0.0F) {
            this.body.yRot -= 0.35F * cast;
            this.head.yRot += 0.35F * cast;
            // straight out along the line of sight
            this.rightArm.xRot = Mth.lerp(cast, this.rightArm.xRot, headPitch * Mth.DEG_TO_RAD - this.body.xRot - Mth.HALF_PI + Mth.sin(ageInTicks * 0.3F) * 0.03F);
            this.rightArm.yRot = Mth.lerp(cast, this.rightArm.yRot, this.head.yRot);
            this.rightArm.zRot = Mth.lerp(cast, this.rightArm.zRot, 0.0F);
            this.rightForearm.xRot = Mth.lerp(cast, this.rightForearm.xRot, 0.0F);
            this.rightForearm.zRot = Mth.lerp(cast, this.rightForearm.zRot, 0.0F);
        }
        if (this.attackTime > 0.0F) {
            this.body.yRot += Mth.sin(Mth.sqrt(this.attackTime) * Mth.TWO_PI) * 0.25F;
            this.rightArm.xRot -= Mth.sin(this.attackTime * Mth.PI) * 1.9F;
        }
        this.rightForearm.getChild("right_arm_strip").xRot = -this.rightArm.xRot - this.rightForearm.xRot + flutter;
        this.leftForearm.getChild("left_arm_strip").xRot = -this.leftArm.xRot - this.leftForearm.xRot - flutter;
    }
}
