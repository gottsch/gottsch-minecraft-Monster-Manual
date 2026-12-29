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
import mod.gottsch.forge.gmm.core.entity.monster.Shadowlord;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;

/**
 * A hooded lord in armour of shadow, with a face that is only two eyes. The hands close round what he carries.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class ShadowlordModel<T extends Shadowlord> extends HierarchicalModel<T> implements ArmedModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "shadowlord"), "main");

    private static final int FINGERS = 3;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart belt;
    private final ModelPart cape;
    private final ModelPart innerCape;
    private final Arm right;
    private final Arm left;

    public ShadowlordModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = this.body.getChild("head");
        this.belt = this.body.getChild("belt");
        this.cape = this.body.getChild("cape");
        this.innerCape = this.body.getChild("inner_cape");
        this.right = new Arm(this.body, "right_", -1.0F);
        this.left = new Arm(this.body, "left_", 1.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-6.0F, 0.0F, -3.0F, 12.0F, 8.0F, 6.0F)
                .texOffs(0, 40).addBox(-4.0F, 8.0F, -2.0F, 8.0F, 8.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -5.0F, 0.0F, 0.12F, 0.0F, 0.0F));
        PartDefinition belt = body.addOrReplaceChild("belt", CubeListBuilder.create()
                .texOffs(14, 52).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 3.0F, 6.0F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        belt.addOrReplaceChild("front_cloth", CubeListBuilder.create()
                .texOffs(56, 26).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 13.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, -3.1F, -0.06F, 0.0F, 0.0F));
        belt.addOrReplaceChild("rear_cloth", CubeListBuilder.create()
                .texOffs(36, 26).addBox(-5.0F, 0.0F, 0.0F, 10.0F, 14.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 2.0F, 3.1F, 0.12F, 0.0F, 0.0F));
        belt.addOrReplaceChild("right_cloth", CubeListBuilder.create()
                .texOffs(94, 0).addBox(0.0F, 0.0F, -3.0F, 0.0F, 13.0F, 6.0F),
                PartPose.offsetAndRotation(-5.1F, 2.0F, 0.0F, 0.0F, 0.0F, 0.1F));
        belt.addOrReplaceChild("left_cloth", CubeListBuilder.create()
                .texOffs(106, 0).addBox(0.0F, 0.0F, -3.0F, 0.0F, 13.0F, 6.0F),
                PartPose.offsetAndRotation(5.1F, 2.0F, 0.0F, 0.0F, 0.0F, -0.1F));
        belt.addOrReplaceChild("core", CubeListBuilder.create()
                .texOffs(76, 26).addBox(-3.5F, 0.0F, -2.0F, 7.0F, 9.0F, 4.0F),
                PartPose.offset(0.0F, 2.0F, 0.0F));
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8.0F, 0.0F, 0.0F, 16.0F, 26.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 3.3F, 0.16F, 0.0F, 0.0F));
        body.addOrReplaceChild("inner_cape", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 22.0F, 0.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 4.0F, 0.26F, 0.0F, 0.0F));
        PartDefinition rightPauldron = body.addOrReplaceChild("right_pauldron", CubeListBuilder.create()
                .texOffs(24, 40).addBox(-5.0F, -3.0F, -4.0F, 6.0F, 4.0F, 8.0F),
                PartPose.offsetAndRotation(-6.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.15F));
        PartDefinition rightLongSpike = rightPauldron.addOrReplaceChild("right_long_spike", CubeListBuilder.create()
                .texOffs(116, 52).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(-3.8F, -2.5F, 0.0F, 0.0F, 0.0F, -0.45F));
        rightLongSpike.addOrReplaceChild("right_long_spike_tip", CubeListBuilder.create()
                .texOffs(8, 62).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, 0.0F, 0.0F, 0.0F, 0.27F));
        PartDefinition rightShortSpike = rightPauldron.addOrReplaceChild("right_short_spike", CubeListBuilder.create()
                .texOffs(12, 62).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-1.2F, -2.5F, 1.0F, -0.1F, 0.0F, -0.2F));
        rightShortSpike.addOrReplaceChild("right_short_spike_tip", CubeListBuilder.create()
                .texOffs(64, 62).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, 0.0F, -0.06F, 0.0F, 0.12F));
        PartDefinition rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(52, 40).addBox(-2.0F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(-7.5F, 1.0F, 0.0F, -0.15F, 0.0F, 0.12F));
        PartDefinition rightForearm = rightArm.addOrReplaceChild("right_forearm", CubeListBuilder.create()
                .texOffs(64, 40).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(-0.5F, 9.0F, 0.0F, -0.45F, 0.0F, -0.1F));
        PartDefinition rightHand = rightForearm.addOrReplaceChild("right_hand", CubeListBuilder.create()
                .texOffs(92, 52).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 8.8F, 0.0F, 0.1F, 0.0F, -0.1F));
        rightHand.addOrReplaceChild("right_finger_0", CubeListBuilder.create()
                .texOffs(20, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.2F, 2.7F, -1.5F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_finger_1", CubeListBuilder.create()
                .texOffs(24, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.2F, 2.7F, 0.0F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_finger_2", CubeListBuilder.create()
                .texOffs(28, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.2F, 2.7F, 1.5F, 0.0F, 0.0F, -0.85F));
        rightHand.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                .texOffs(32, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(0.3F, 0.8F, -2.3F, -0.45F, 0.0F, -0.6F));
        PartDefinition leftPauldron = body.addOrReplaceChild("left_pauldron", CubeListBuilder.create()
                .texOffs(76, 40).addBox(-1.0F, -3.0F, -4.0F, 6.0F, 4.0F, 8.0F),
                PartPose.offsetAndRotation(6.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.15F));
        PartDefinition leftLongSpike = leftPauldron.addOrReplaceChild("left_long_spike", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-1.0F, -3.0F, -1.0F, 2.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(3.8F, -2.5F, 0.0F, 0.0F, 0.0F, 0.45F));
        leftLongSpike.addOrReplaceChild("left_long_spike_tip", CubeListBuilder.create()
                .texOffs(36, 62).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -2.7F, 0.0F, 0.0F, 0.0F, -0.27F));
        PartDefinition leftShortSpike = leftPauldron.addOrReplaceChild("left_short_spike", CubeListBuilder.create()
                .texOffs(40, 62).addBox(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(1.2F, -2.5F, 1.0F, -0.1F, 0.0F, 0.2F));
        leftShortSpike.addOrReplaceChild("left_short_spike_tip", CubeListBuilder.create()
                .texOffs(68, 62).addBox(-0.5F, -2.0F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.0F, -1.7F, 0.0F, -0.06F, 0.0F, -0.12F));
        PartDefinition leftArm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(104, 40).addBox(-1.0F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F),
                PartPose.offsetAndRotation(7.5F, 1.0F, 0.0F, -0.15F, 0.0F, -0.12F));
        PartDefinition leftForearm = leftArm.addOrReplaceChild("left_forearm", CubeListBuilder.create()
                .texOffs(116, 40).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 9.0F, 3.0F, new CubeDeformation(0.15F)),
                PartPose.offsetAndRotation(0.5F, 9.0F, 0.0F, -0.45F, 0.0F, 0.1F));
        PartDefinition leftHand = leftForearm.addOrReplaceChild("left_hand", CubeListBuilder.create()
                .texOffs(104, 52).addBox(-1.0F, 0.0F, -2.0F, 2.0F, 3.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 8.8F, 0.0F, 0.1F, 0.0F, 0.1F));
        leftHand.addOrReplaceChild("left_finger_0", CubeListBuilder.create()
                .texOffs(48, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-0.2F, 2.7F, -1.5F, 0.0F, 0.0F, 0.85F));
        leftHand.addOrReplaceChild("left_finger_1", CubeListBuilder.create()
                .texOffs(52, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-0.2F, 2.7F, 0.0F, 0.0F, 0.0F, 0.85F));
        leftHand.addOrReplaceChild("left_finger_2", CubeListBuilder.create()
                .texOffs(56, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-0.2F, 2.7F, 1.5F, 0.0F, 0.0F, 0.85F));
        leftHand.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                .texOffs(60, 62).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(0.02F)),
                PartPose.offsetAndRotation(-0.3F, 0.8F, -2.3F, -0.45F, 0.0F, 0.6F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(98, 26).addBox(-3.0F, -8.0F, -3.5F, 6.0F, 8.0F, 5.0F)
                .texOffs(56, 0).addBox(-5.0F, -10.0F, -5.0F, 10.0F, 11.0F, 9.0F)
                .texOffs(46, 52).addBox(-3.0F, -12.0F, -2.0F, 6.0F, 2.0F, 7.0F)
                .texOffs(0, 52).addBox(-2.0F, -9.0F, 4.0F, 4.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, -1.0F, -0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("hood_peak", CubeListBuilder.create()
                .texOffs(72, 52).addBox(-2.0F, -1.5F, -3.0F, 4.0F, 3.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -10.0F, 4.0F, -0.35F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        float pace = Math.min(1.0F, limbSwingAmount * 2.0F);
        this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        this.head.xRot += headPitch * Mth.DEG_TO_RAD;

        // he glides: the cloth streams behind instead of legs stepping
        this.body.xRot += pace * 0.08F;
        this.body.y += Mth.sin(ageInTicks * 0.06F) * 0.4F;
        sway(this.belt.getChild("front_cloth"), ageInTicks, 0.0F, pace * 0.12F);
        sway(this.belt.getChild("rear_cloth"), ageInTicks, 2.0F, pace * 0.15F);
        sway(this.cape, ageInTicks, 3.0F, pace * 0.16F);
        sway(this.innerCape, ageInTicks, 4.0F, pace * 0.13F);
        this.belt.getChild("right_cloth").zRot += Mth.sin(ageInTicks * 0.07F) * 0.04F;
        this.belt.getChild("left_cloth").zRot -= Mth.sin(ageInTicks * 0.07F + 1.0F) * 0.04F;

        float swing = Mth.cos(limbSwing * 0.25F) * 0.5F * limbSwingAmount;
        this.right.pose(swing, ageInTicks, !entity.getItemInHand(hand(entity, HumanoidArm.RIGHT)).isEmpty());
        this.left.pose(-swing, ageInTicks, !entity.getItemInHand(hand(entity, HumanoidArm.LEFT)).isEmpty());
        float cast = entity.getCastPose(ageInTicks - entity.tickCount);
        if (cast > 0.0F) {
            this.left.reach(cast, headPitch * Mth.DEG_TO_RAD - this.body.xRot, this.head.yRot, ageInTicks);
        }
        if (this.attackTime > 0.0F) {
            float blow = Mth.sin(this.attackTime * Mth.PI);
            float follow = 1.0F - this.attackTime;
            this.body.yRot += Mth.sin(Mth.sqrt(this.attackTime) * Mth.TWO_PI) * 0.2F;
            this.right.arm.xRot -= Mth.sin((1.0F - follow * follow * follow) * Mth.PI) * 1.3F + blow * 0.5F;
        }
    }

    private static void sway(ModelPart cloth, float age, float phase, float stream) {
        cloth.xRot += Mth.sin(age * 0.07F + phase) * 0.04F + stream;
    }

    private static InteractionHand hand(Mob entity, HumanoidArm arm) {
        return entity.getMainArm() == arm ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
    }

    /** To the palm, less the length of the vanilla arm that the item layer allows for. */
    @Override
    public void translateToHand(HumanoidArm side, PoseStack poseStack) {
        Arm arm = side == HumanoidArm.RIGHT ? this.right : this.left;
        this.root.translateAndRotate(poseStack);
        this.body.translateAndRotate(poseStack);
        arm.arm.translateAndRotate(poseStack);
        arm.forearm.translateAndRotate(poseStack);
        arm.hand.translateAndRotate(poseStack);
        poseStack.translate(0.0F, -7.0F / 16.0F, 0.0F);
    }

    /** One arm, down to its fingers. */
    private static class Arm {
        private final ModelPart arm;
        private final ModelPart forearm;
        private final ModelPart hand;
        private final ModelPart thumb;
        private final ModelPart[] fingers = new ModelPart[FINGERS];
        private final float side;

        Arm(ModelPart body, String prefix, float side) {
            this.arm = body.getChild(prefix + "arm");
            this.forearm = this.arm.getChild(prefix + "forearm");
            this.hand = this.forearm.getChild(prefix + "hand");
            this.thumb = this.hand.getChild(prefix + "thumb");
            for (int i = 0; i < FINGERS; i++) {
                this.fingers[i] = this.hand.getChild(prefix + "finger_" + i);
            }
            this.side = side;
        }

        void pose(float swing, float age, boolean holding) {
            this.arm.xRot += swing;
            this.arm.zRot -= (Mth.cos(age * 0.09F) * 0.04F + 0.04F) * this.side;
            for (int i = 0; i < FINGERS; i++) {
                this.fingers[i].zRot += (holding ? 0.85F : Mth.sin(age * 0.08F + i * 0.7F) * 0.08F) * this.side;
            }
            if (holding) {
                this.thumb.zRot += 0.5F * this.side;
            }
        }

        /** Straight out along the line of sight, the fingers and thumb spread wide. */
        void reach(float amount, float pitch, float yaw, float age) {
            turn(this.arm, amount, pitch - Mth.HALF_PI + Mth.sin(age * 0.3F) * 0.03F, yaw, 0.0F);
            turn(this.forearm, amount, 0.0F, 0.0F, 0.0F);
            turn(this.hand, amount, 0.0F, 0.0F, 0.0F);
            for (int i = 0; i < FINGERS; i++) {
                turn(this.fingers[i], amount, (i - (FINGERS - 1) / 2.0F) * 0.42F, 0.0F, -0.12F * this.side);
            }
            turn(this.thumb, amount, -1.05F, 0.0F, 0.1F * this.side);
        }

        private static void turn(ModelPart part, float amount, float x, float y, float z) {
            part.xRot = Mth.lerp(amount, part.xRot, x);
            part.yRot = Mth.lerp(amount, part.yRot, y);
            part.zRot = Mth.lerp(amount, part.zRot, z);
        }
    }
}
