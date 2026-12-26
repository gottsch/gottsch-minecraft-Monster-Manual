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
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.animal.BlinkDog;
import net.minecraft.client.model.EntityModel;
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
 * The Blink Dog: the {@link HellhoundModel}'s body with tall, pointed ears. The fangs are still in the
 * mesh, but the texture leaves them clear. It has its own animations, since it is a wolf underneath
 * and not a {@code GMMCanine}, and because it can sit.
 *
 * <p>The texture is 64x64, drawn by {@code art/make_blink_dog_texture.py}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BlinkDogModel<T extends BlinkDog> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "blink_dog"), "main");

    private static final float STRIDE = 0.9F;
    /** How far the back tips up when it sits, about the shoulders. */
    private static final float SIT_ANGLE = -0.7F;
    private static final float SHOULDER_Y = 13.0F;
    private static final float SHOULDER_Z = -2.5F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart realHead;
    private final ModelPart jaw;
    private final ModelPart body;
    private final ModelPart loin;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart tail;

    public BlinkDogModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.realHead = this.head.getChild("real_head");
        this.jaw = this.realHead.getChild("jaw");
        this.body = root.getChild("body");
        this.loin = root.getChild("loin");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = HellhoundModel.createHoundMesh();
        PartDefinition realHead = mesh.getRoot().getChild("head").getChild("real_head");
        // taller and broader than the hellhound's, in three narrowing steps
        CubeListBuilder ear = CubeListBuilder.create()
                .texOffs(0, 40).addBox(-1.5F, -2.0F, -0.5F, 3.0F, 2.0F, 1.0F)
                .texOffs(0, 44).addBox(-1.0F, -4.0F, -0.5F, 2.0F, 2.0F, 1.0F)
                .texOffs(0, 48).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 1.0F, 1.0F);
        realHead.addOrReplaceChild("right_ear", ear, PartPose.offsetAndRotation(-2.2F, -2.7F, -0.5F, -0.1F, 0.25F, -0.25F));
        realHead.addOrReplaceChild("left_ear", ear, PartPose.offsetAndRotation(2.2F, -2.7F, -0.5F, -0.1F, -0.25F, 0.25F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void prepareMobModel(T dog, float limbSwing, float limbSwingAmount, float partialTick) {
        // back to the rest pose every frame, so nothing below accumulates
        this.root.getAllParts().forEach(ModelPart::resetPose);

        if (dog.isInSittingPose()) {
            sit(this.body);
            sit(this.loin);
            sit(this.tail);
            for (ModelPart leg : new ModelPart[] {this.rightHindLeg, this.leftHindLeg}) {
                // folded forward along the ground, outside the front paws
                leg.x *= 1.8F;
                leg.y = 21.5F;
                leg.z = 6.0F;
                leg.xRot = -Mth.HALF_PI;
                leg.yRot = leg == this.rightHindLeg ? 0.2F : -0.2F;
            }
        } else {
            float swing = limbSwing * 0.6662F;
            float reach = STRIDE * limbSwingAmount;
            this.rightHindLeg.xRot = Mth.cos(swing) * reach;
            this.leftHindLeg.xRot = -Mth.cos(swing) * reach;
            this.rightFrontLeg.xRot = -Mth.cos(swing) * reach;
            this.leftFrontLeg.xRot = Mth.cos(swing) * reach;
            this.tail.yRot = dog.isAngry() ? 0.0F : Mth.cos(swing) * reach;
        }
        this.realHead.zRot = dog.getHeadRollAngle(partialTick) + dog.getBodyRollAngle(partialTick, 0.0F);
        this.body.zRot = dog.getBodyRollAngle(partialTick, -0.08F);
        this.loin.zRot = dog.getBodyRollAngle(partialTick, -0.16F);
    }

    /** Swing a part of the back about the shoulders, rump down. */
    private static void sit(ModelPart part) {
        float dy = part.y - SHOULDER_Y;
        float dz = part.z - SHOULDER_Z;
        float sin = Mth.sin(SIT_ANGLE);
        float cos = Mth.cos(SIT_ANGLE);
        part.y = SHOULDER_Y + dy * cos - dz * sin;
        part.z = SHOULDER_Z + dy * sin + dz * cos;
        part.xRot = SIT_ANGLE;
    }

    @Override
    public void setupAnim(T dog, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.xRot = headPitch * Mth.DEG_TO_RAD;
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.jaw.xRot = 0.08F + (1.0F + Mth.sin(ageInTicks * 0.25F)) * 0.05F;
        if (dog.isInSittingPose()) {
            this.tail.xRot = 1.2F;
            this.tail.yRot = Mth.sin(ageInTicks * 0.35F) * 0.4F;      // a slow wag
        } else {
            this.tail.xRot = dog.getTailAngle();
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int light, int overlay, float r, float g, float b, float a) {
        this.root.render(poseStack, buffer, light, overlay, r, g, b, a);
    }
}
