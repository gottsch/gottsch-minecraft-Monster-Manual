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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantBeetle;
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
 * A domed, horned beetle on {@link InsectLegs}. The dome is two stepped halves. 128x32,
 * {@code art/make_vermin_textures.py}. The other beetles animate the same parts with meshes of their own.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantBeetleModel<T extends GiantBeetle> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "giant_beetle"), "main");
    private static final float STEP_SPEED = 1.4F;
    private static final float JAW_REST = 0.3F;

    private final ModelPart root;
    protected final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightJaw;
    private final ModelPart leftJaw;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final InsectLegs legs;

    public GiantBeetleModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.rightJaw = this.head.getChild("right_jaw");
        this.leftJaw = this.head.getChild("left_jaw");
        this.rightAntenna = this.head.getChild("right_antenna");
        this.leftAntenna = this.head.getChild("left_antenna");
        this.legs = new InsectLegs(this.body, 0.4F, 0.25F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -1.0F, -5.0F, 10.0F, 4.0F, 14.0F)
                .texOffs(0, 18).addBox(-6.0F, -4.6F, -8.0F, 12.0F, 5.0F, 5.0F), PartPose.offset(0.0F, 16.0F, 0.0F));

        body.addOrReplaceChild("right_shell", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-7.0F, -3.0F, 0.0F, 7.0F, 4.0F, 14.0F)
                .texOffs(90, 0).addBox(-5.2F, -5.8F, 1.2F, 5.2F, 3.0F, 11.0F), PartPose.offset(0.0F, -1.2F, -3.6F));
        body.addOrReplaceChild("left_shell", CubeListBuilder.create()
                .texOffs(48, 0).mirror().addBox(0.0F, -3.0F, 0.0F, 7.0F, 4.0F, 14.0F)
                .texOffs(90, 0).mirror().addBox(0.0F, -5.8F, 1.2F, 5.2F, 3.0F, 11.0F), PartPose.offset(0.0F, -1.2F, -3.6F));

        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(34, 18).addBox(-3.0F, -2.0F, -4.0F, 6.0F, 4.0F, 4.0F), PartPose.offset(0.0F, -0.5F, -7.8F));
        head.addOrReplaceChild("horn", CubeListBuilder.create()
                .texOffs(54, 18).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F), PartPose.offsetAndRotation(0.0F, -1.4F, -2.6F, 0.7F, 0.0F, 0.0F));
        head.addOrReplaceChild("right_jaw", CubeListBuilder.create()
                .texOffs(62, 18).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.0F, 1.2F, -3.8F, 0.0F, -0.3F, 0.0F));
        head.addOrReplaceChild("left_jaw", CubeListBuilder.create()
                .texOffs(62, 18).mirror().addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.0F, 1.2F, -3.8F, 0.0F, 0.3F, 0.0F));
        head.addOrReplaceChild("right_antenna", CubeListBuilder.create()
                .texOffs(70, 18).addBox(-0.4F, -0.4F, -5.0F, 0.8F, 0.8F, 5.0F), PartPose.offsetAndRotation(-2.1F, -1.9F, -3.2F, -0.55F, 0.8F, 0.0F));
        head.addOrReplaceChild("left_antenna", CubeListBuilder.create()
                .texOffs(70, 18).mirror().addBox(-0.4F, -0.4F, -5.0F, 0.8F, 0.8F, 5.0F), PartPose.offsetAndRotation(2.1F, -1.9F, -3.2F, -0.55F, -0.8F, 0.0F));

        PartDefinition rightLeg0 = body.addOrReplaceChild("right_leg_0", CubeListBuilder.create()
                .texOffs(82, 18).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-4.6F, 2.0F, -4.0F, 0.0F, -0.5F, 0.2F));
        rightLeg0.addOrReplaceChild("right_shin_0", CubeListBuilder.create()
                .texOffs(94, 18).mirror().addBox(-7.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg0 = body.addOrReplaceChild("left_leg_0", CubeListBuilder.create()
                .texOffs(82, 18).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(4.6F, 2.0F, -4.0F, 0.0F, 0.5F, -0.2F));
        leftLeg0.addOrReplaceChild("left_shin_0", CubeListBuilder.create()
                .texOffs(94, 18).addBox(0.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg1 = body.addOrReplaceChild("right_leg_1", CubeListBuilder.create()
                .texOffs(82, 18).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-4.6F, 2.0F, 1.0F, 0.0F, 0.1F, 0.2F));
        rightLeg1.addOrReplaceChild("right_shin_1", CubeListBuilder.create()
                .texOffs(94, 18).mirror().addBox(-7.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg1 = body.addOrReplaceChild("left_leg_1", CubeListBuilder.create()
                .texOffs(82, 18).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(4.6F, 2.0F, 1.0F, 0.0F, -0.1F, -0.2F));
        leftLeg1.addOrReplaceChild("left_shin_1", CubeListBuilder.create()
                .texOffs(94, 18).addBox(0.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));
        PartDefinition rightLeg2 = body.addOrReplaceChild("right_leg_2", CubeListBuilder.create()
                .texOffs(82, 18).mirror().addBox(-4.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(-4.6F, 2.0F, 6.0F, 0.0F, 0.6F, 0.2F));
        rightLeg2.addOrReplaceChild("right_shin_2", CubeListBuilder.create()
                .texOffs(94, 18).mirror().addBox(-7.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(-3.6F, 0.0F, 0.0F, 0.0F, 0.0F, -1.2F));
        PartDefinition leftLeg2 = body.addOrReplaceChild("left_leg_2", CubeListBuilder.create()
                .texOffs(82, 18).addBox(0.0F, -0.8F, -0.8F, 4.0F, 1.6F, 1.6F), PartPose.offsetAndRotation(4.6F, 2.0F, 6.0F, 0.0F, -0.6F, -0.2F));
        leftLeg2.addOrReplaceChild("left_shin_2", CubeListBuilder.create()
                .texOffs(94, 18).addBox(0.0F, -0.75F, -0.75F, 7.0F, 1.5F, 1.5F), PartPose.offsetAndRotation(3.6F, 0.0F, 0.0F, 0.0F, 0.0F, 1.2F));

        return LayerDefinition.create(mesh, 128, 32);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float amount = Math.min(1.0F, limbSwingAmount * 1.6F);
        this.legs.animate(limbSwing * STEP_SPEED, amount);
        this.body.zRot = Mth.sin(limbSwing * STEP_SPEED) * 0.04F * amount;

        // a bite: head down, then up under the target, jaws snapping shut
        float bite = Mth.sin(this.attackTime * Mth.PI);
        this.head.yRot = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.7F;
        this.head.xRot = Mth.clamp(headPitch, -20.0F, 15.0F) * Mth.DEG_TO_RAD - Mth.sin(this.attackTime * Mth.TWO_PI) * 0.4F;
        this.rightJaw.yRot = -JAW_REST + bite * 0.5F;
        this.leftJaw.yRot = JAW_REST - bite * 0.5F;

        this.rightAntenna.yRot += Mth.sin(ageInTicks * 0.11F) * 0.15F;
        this.leftAntenna.yRot += Mth.sin(ageInTicks * 0.13F + 1.0F) * 0.15F;
    }
}
