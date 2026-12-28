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
import mod.gottsch.forge.gmm.core.entity.monster.construct.FleshGolem;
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
 * A man sewn together from several: a long, narrow head, a broad chest on a thin waist, and one arm longer
 * than the other. Drawn at 0.9 scale it is one block across.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class FleshGolemModel<T extends FleshGolem> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "flesh_golem"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public FleshGolemModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.0F, -10.0F, -4.0F, 6.0F, 10.0F, 7.0F), PartPose.offset(0.0F, 0.5F, -1.5F));
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(26, 0).addBox(-5.0F, -13.0F, -3.0F, 10.0F, 7.0F, 6.0F), PartPose.offsetAndRotation(0.0F, 12.0F, 0.5F, 0.12F, 0.0F, 0.0F));
        body.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(26, 13).addBox(-4.0F, -6.0F, -2.0F, 8.0F, 6.0F, 4.0F), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 17).addBox(-4.0F, -1.5F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-5.0F, 1.0F, -1.0F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(16, 23).addBox(0.0F, -1.5F, -2.0F, 4.0F, 16.0F, 4.0F), PartPose.offset(5.0F, 1.0F, -1.0F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(32, 23).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(-2.1F, 12.0F, 0.5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(48, 23).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F), PartPose.offset(2.1F, 12.0F, 0.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(T golem, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root().getAllParts().forEach(ModelPart::resetPose);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;

        // a lurch: the left leg drags
        float stride = Mth.cos(limbSwing * 0.55F);
        this.rightLeg.xRot = stride * 1.1F * limbSwingAmount;
        this.leftLeg.xRot = -stride * 0.7F * limbSwingAmount;
        this.root.zRot = stride * 0.08F * limbSwingAmount;

        float breath = Mth.sin(ageInTicks * 0.07F) * 0.04F;
        this.rightArm.xRot = -0.15F - stride * 0.7F * limbSwingAmount + breath;
        this.leftArm.xRot = -0.1F + stride * 0.6F * limbSwingAmount - breath;
        this.rightArm.zRot = 0.03F;
        this.leftArm.zRot = -0.03F;

        // dormant: head on its chest, arms hanging dead
        float slump = golem.getSlump(ageInTicks - golem.tickCount);
        this.head.xRot = Mth.lerp(slump, this.head.xRot, 0.65F);
        this.head.yRot *= 1.0F - slump;
        this.head.zRot = 0.18F * slump;
        this.rightArm.xRot = Mth.lerp(slump, this.rightArm.xRot, 0.0F);
        this.leftArm.xRot = Mth.lerp(slump, this.leftArm.xRot, 0.0F);

        if (golem.isBerserk()) {
            // both fists up and shaking
            this.rightArm.xRot = -2.0F + Mth.sin(ageInTicks * 0.9F) * 0.3F;
            this.leftArm.xRot = -2.0F + Mth.cos(ageInTicks * 0.8F) * 0.3F;
            this.head.zRot = Mth.sin(ageInTicks * 1.1F) * 0.12F;
        }
        if (this.attackTime > 0.0F) {
            // raised overhead, then brought down together
            float slam = this.attackTime < 0.4F ? Mth.lerp(this.attackTime / 0.4F, -1.0F, -2.6F) : Mth.lerp((this.attackTime - 0.4F) / 0.6F, -2.6F, -0.3F);
            this.rightArm.xRot = slam;
            this.leftArm.xRot = slam;
            this.body.xRot += 0.2F * Mth.sin(this.attackTime * Mth.PI);
        }
    }

    @Override
    public ModelPart root() {
        return this.root;
    }
}
