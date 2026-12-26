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
import mod.gottsch.forge.gmm.core.entity.monster.mephit.Mephit;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.EnumSet;

/**
 * The mephits' shared rig: a pot-bellied imp with horns, big ears, bat wings and a clubbed tail,
 * always in the air. One rig, one texture per mephit (64x64, {@code art/make_mephit_texture.py}).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MephitModel<T extends Mephit> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "mephit"), "main");

    private final ModelPart root;
    private final ModelPart mephit;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart tailTip;

    public MephitModel(ModelPart root) {
        this.root = root;
        this.mephit = root.getChild("mephit");
        this.head = this.mephit.getChild("head");
        this.jaw = this.head.getChild("jaw");
        this.rightArm = this.mephit.getChild("right_arm");
        this.leftArm = this.mephit.getChild("left_arm");
        this.rightLeg = this.mephit.getChild("right_leg");
        this.leftLeg = this.mephit.getChild("left_leg");
        this.rightWing = this.mephit.getChild("right_wing");
        this.leftWing = this.mephit.getChild("left_wing");
        this.tail = this.mephit.getChild("tail");
        this.tailTip = this.tail.getChild("tail_tip");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition mephit = root.addOrReplaceChild("mephit", CubeListBuilder.create(), PartPose.offset(0.0F, 14.0F, 0.0F));

        PartDefinition head = mephit.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 5.0F)
                .texOffs(22, 0).addBox(-1.0F, -2.8F, -4.5F, 2.0F, 2.0F, 2.0F), PartPose.ZERO);
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-2.0F, -0.4F, -3.4F, 4.0F, 1.0F, 4.0F), PartPose.ZERO);
        head.addOrReplaceChild("right_horn", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(-1.8F, -4.6F, -1.0F, -0.4F, 0.0F, -0.35F));
        head.addOrReplaceChild("left_horn", CubeListBuilder.create()
                .texOffs(46, 0).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(1.8F, -4.6F, -1.0F, -0.4F, 0.0F, 0.35F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(50, 0).addBox(-4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(-2.8F, -2.8F, 0.0F, 0.0F, 0.5F, 0.3F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                .texOffs(50, 0).addBox(0.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F), PartPose.offsetAndRotation(2.8F, -2.8F, 0.0F, 0.0F, -0.5F, -0.3F));

        mephit.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 11).addBox(-2.0F, 0.0F, -1.5F, 4.0F, 2.0F, 3.0F)
                .texOffs(14, 11).addBox(-2.5F, 1.8F, -2.2F, 5.0F, 4.0F, 4.0F), PartPose.ZERO);

        mephit.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 11).addBox(-1.6F, -0.5F, -0.7F, 1.6F, 5.0F, 1.6F)
                .texOffs(40, 11).addBox(-2.1F, 4.3F, -1.2F, 2.6F, 2.0F, 2.6F), PartPose.offset(-1.9F, 0.8F, 0.0F));
        mephit.addOrReplaceChild("left_arm", CubeListBuilder.create().mirror()
                .texOffs(32, 11).addBox(0.0F, -0.5F, -0.7F, 1.6F, 5.0F, 1.6F)
                .texOffs(40, 11).addBox(-0.5F, 4.3F, -1.2F, 2.6F, 2.0F, 2.6F), PartPose.offset(1.9F, 0.8F, 0.0F));

        mephit.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(8, 20).addBox(-1.2F, 2.8F, -2.2F, 2.4F, 1.0F, 3.4F), PartPose.offset(-1.4F, 5.4F, 0.0F));
        mephit.addOrReplaceChild("left_leg", CubeListBuilder.create().mirror()
                .texOffs(0, 20).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(8, 20).addBox(-1.2F, 2.8F, -2.2F, 2.4F, 1.0F, 3.4F), PartPose.offset(1.4F, 5.4F, 0.0F));

        // flat, and one face only: seen from both sides, where two would share a plane and shimmer
        mephit.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(0, 28).addBox(-10.0F, -5.0F, 0.0F, 10.0F, 9.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.offset(-0.8F, 1.0F, 1.6F));
        mephit.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                .texOffs(0, 28).addBox(0.0F, -5.0F, 0.0F, 10.0F, 9.0F, 0.0F, EnumSet.of(Direction.NORTH)), PartPose.offset(0.8F, 1.0F, 1.6F));

        PartDefinition tail = mephit.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(22, 20).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 5.0F), PartPose.offset(0.0F, 5.0F, 1.5F));
        tail.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                .texOffs(34, 20).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 2.0F), PartPose.offset(0.0F, 0.0F, 4.6F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // back to the rest pose every frame, so nothing below accumulates
        this.root.getAllParts().forEach(ModelPart::resetPose);

        float beat = Mth.sin(ageInTicks * 0.9F);
        float sway = Mth.sin(ageInTicks * 0.12F);
        float speed = Math.min(1.0F, limbSwingAmount * 2.0F);
        boolean breathing = entity.isBreathing();

        this.mephit.y += -beat * 0.5F + sway * 0.6F;
        this.mephit.xRot = speed * 0.45F;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD - this.mephit.xRot + (breathing ? -0.25F : 0.0F);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.jaw.xRot = breathing ? 0.7F : 0.12F;

        this.rightWing.yRot = 0.5F + beat * 0.55F;
        this.leftWing.yRot = -this.rightWing.yRot;
        this.rightWing.zRot = 0.15F + beat * 0.12F;
        this.leftWing.zRot = -this.rightWing.zRot;

        this.rightLeg.xRot = 0.35F + sway * 0.12F + speed * 0.4F;
        this.leftLeg.xRot = 0.35F - sway * 0.12F + speed * 0.4F;
        this.tail.xRot = -0.5F + sway * 0.15F;
        this.tail.yRot = Mth.sin(ageInTicks * 0.17F) * 0.35F;
        this.tailTip.xRot = 0.4F;

        // claws held out ready; a swipe throws both forward
        float swipe = Mth.sin(this.attackTime * Mth.PI);
        this.rightArm.xRot = -0.7F - swipe * 1.3F + sway * 0.08F;
        this.leftArm.xRot = -0.7F - swipe * 1.3F - sway * 0.08F;
        this.rightArm.zRot = 0.35F;
        this.leftArm.zRot = -0.35F;
    }
}
