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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.CarrionCrawler;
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
 * A head with eight tentacles round its maw, and one fat segment drawn along the body. Everything but the
 * tentacles stays inside a block, legs tucked under, so nothing shows through the walls of a corridor.
 * 128x64.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class CarrionCrawlerModel<T extends CarrionCrawler> extends EntityModel<T> implements ISegmentModel {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "carrion_crawler"), "main");

    private static final int TENTACLES = 8;
    private static final float STRIDE = 0.6F;
    private static final float LIFT = 0.45F;
    /** Its walk is slow, and the swing goes by speed: this brings an ordinary walk up to a full stride. */
    private static final float PACE = 2.8F;
    // angles from level: the thigh rises, the shin drops. folded, both feet stay within a block's width
    private static final float THIGH_RISE = 0.35F;
    private static final float THIGH_RISE_FOLDED = 0.64F;
    private static final float SHIN_DROP = 1.0F;
    private static final float SHIN_DROP_FOLDED = 1.55F;
    private static final float STEP_SPEED = 1.65F;
    /** How far each segment's step is behind the one in front. */
    private static final float WAVE = 1.8F;
    private static final float SWAY = 0.04F;
    // the last few segments narrow toward the tail
    private static final int TAPER_SEGMENTS = 4;
    private static final float TAPER = 0.11F;
    /** How much longer the tentacles get at full stretch, to cover the lash's reach. */
    private static final float STRETCH = 1.7F;

    private final ModelPart head;
    private final ModelPart rightMandible;
    private final ModelPart leftMandible;
    private final ModelPart[] tentacles = new ModelPart[TENTACLES];
    private final ModelPart[] tips = new ModelPart[TENTACLES];
    private final ModelPart segment;
    private final ModelPart[] legs = new ModelPart[4];
    private final ModelPart[] shins = new ModelPart[4];
    private final ModelPart tail;
    /** By segment: 1 with the legs splayed, 0 with them folded in. Set by setupAnim, which always runs first. */
    private final float[] legSpread = new float[CarrionCrawler.SEGMENTS];

    public CarrionCrawlerModel(ModelPart root) {
        this.head = root.getChild("head");
        this.rightMandible = this.head.getChild("right_mandible");
        this.leftMandible = this.head.getChild("left_mandible");
        for (int i = 0; i < TENTACLES; i++) {
            this.tentacles[i] = this.head.getChild("tentacle_" + i);
            this.tips[i] = this.tentacles[i].getChild("tentacle_" + i + "_tip");
        }
        this.segment = root.getChild("segment");
        String[] names = {"right_front_leg", "left_front_leg", "right_hind_leg", "left_hind_leg"};
        for (int i = 0; i < names.length; i++) {
            this.legs[i] = this.segment.getChild(names[i]);
            this.shins[i] = this.legs[i].getChild(names[i] + "_shin");
        }
        this.tail = this.segment.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -4.0F, -7.0F, 10.0F, 8.0F, 7.0F)
                .texOffs(0, 16).addBox(-4.5F, -3.0F, -0.5F, 9.0F, 6.0F, 8.0F)
                .texOffs(36, 0).addBox(-2.5F, -1.0F, -8.0F, 5.0F, 4.0F, 2.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        // big and dark, on the sides of the head
        head.addOrReplaceChild("right_eye", CubeListBuilder.create()
                .texOffs(52, 0).addBox(-0.6F, -1.5F, -1.5F, 1.2F, 3.0F, 3.0F), PartPose.offset(-5.0F, -1.4F, -4.2F));
        head.addOrReplaceChild("left_eye", CubeListBuilder.create()
                .texOffs(52, 0).mirror().addBox(-0.6F, -1.5F, -1.5F, 1.2F, 3.0F, 3.0F), PartPose.offset(5.0F, -1.4F, -4.2F));
        head.addOrReplaceChild("right_mandible", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(-2.0F, 1.2F, -7.6F, 0.0F, -0.4F, 0.0F));
        head.addOrReplaceChild("left_mandible", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F), PartPose.offsetAndRotation(2.0F, 1.2F, -7.6F, 0.0F, 0.4F, 0.0F));
        PartDefinition tentacle0 = head.addOrReplaceChild("tentacle_0", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-3.8F, -1.5F, -6.8F, 0.25F, 0.28F, 0.0F));
        tentacle0.addOrReplaceChild("tentacle_0_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle1 = head.addOrReplaceChild("tentacle_1", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(3.8F, -1.5F, -6.8F, 0.25F, -0.28F, 0.0F));
        tentacle1.addOrReplaceChild("tentacle_1_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle2 = head.addOrReplaceChild("tentacle_2", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-4.0F, 1.0F, -6.8F, 0.6F, 0.3F, 0.0F));
        tentacle2.addOrReplaceChild("tentacle_2_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle3 = head.addOrReplaceChild("tentacle_3", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(4.0F, 1.0F, -6.8F, 0.6F, -0.3F, 0.0F));
        tentacle3.addOrReplaceChild("tentacle_3_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle4 = head.addOrReplaceChild("tentacle_4", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-2.6F, 2.8F, -6.8F, 0.95F, 0.18F, 0.0F));
        tentacle4.addOrReplaceChild("tentacle_4_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle5 = head.addOrReplaceChild("tentacle_5", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(2.6F, 2.8F, -6.8F, 0.95F, -0.18F, 0.0F));
        tentacle5.addOrReplaceChild("tentacle_5_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle6 = head.addOrReplaceChild("tentacle_6", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(-0.9F, 3.2F, -6.8F, 1.15F, 0.06F, 0.0F));
        tentacle6.addOrReplaceChild("tentacle_6_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));
        PartDefinition tentacle7 = head.addOrReplaceChild("tentacle_7", CubeListBuilder.create()
                .texOffs(100, 0).addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F), PartPose.offsetAndRotation(0.9F, 3.2F, -6.8F, 1.15F, -0.06F, 0.0F));
        tentacle7.addOrReplaceChild("tentacle_7_tip", CubeListBuilder.create()
                .texOffs(100, 8).addBox(-0.4F, -0.4F, -6.0F, 0.8F, 0.8F, 6.0F), PartPose.offsetAndRotation(0.0F, 0.0F, -5.8F, -0.5F, 0.0F, 0.0F));

        // a fat roll: swollen round the middle, humped on top
        PartDefinition segment = root.addOrReplaceChild("segment", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-6.0F, -3.5F, -5.5F, 12.0F, 7.0F, 11.0F)
                .texOffs(88, 32).addBox(-6.5F, -2.8F, -3.5F, 13.0F, 5.0F, 7.0F)
                .texOffs(48, 32).addBox(-5.0F, -4.7F, -4.2F, 10.0F, 2.0F, 8.0F)
                .texOffs(48, 44).addBox(-4.5F, 2.5F, -5.0F, 9.0F, 2.0F, 10.0F), PartPose.offset(0.0F, 17.0F, 0.0F));
        // the thigh out and a little up, the shin down to the ground, as on the Centipede
        PartDefinition rightFrontLeg = segment.addOrReplaceChild("right_front_leg", CubeListBuilder.create()
                .texOffs(80, 8).mirror().addBox(-3.0F, -0.7F, -0.7F, 3.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(-4.7F, 2.6F, -3.0F, 0.0F, 0.0F, 0.35F));
        rightFrontLeg.addOrReplaceChild("right_front_leg_shin", CubeListBuilder.create()
                .texOffs(80, 12).mirror().addBox(-6.0F, -0.6F, -0.6F, 6.0F, 1.2F, 1.2F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.35F));
        PartDefinition leftFrontLeg = segment.addOrReplaceChild("left_front_leg", CubeListBuilder.create()
                .texOffs(80, 8).addBox(0.0F, -0.7F, -0.7F, 3.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(4.7F, 2.6F, -3.0F, 0.0F, 0.0F, -0.35F));
        leftFrontLeg.addOrReplaceChild("left_front_leg_shin", CubeListBuilder.create()
                .texOffs(80, 12).addBox(0.0F, -0.6F, -0.6F, 6.0F, 1.2F, 1.2F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F));
        PartDefinition rightHindLeg = segment.addOrReplaceChild("right_hind_leg", CubeListBuilder.create()
                .texOffs(80, 8).mirror().addBox(-3.0F, -0.7F, -0.7F, 3.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(-4.7F, 2.6F, 2.6F, 0.0F, 0.0F, 0.35F));
        rightHindLeg.addOrReplaceChild("right_hind_leg_shin", CubeListBuilder.create()
                .texOffs(80, 12).mirror().addBox(-6.0F, -0.6F, -0.6F, 6.0F, 1.2F, 1.2F), PartPose.offsetAndRotation(-3.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.35F));
        PartDefinition leftHindLeg = segment.addOrReplaceChild("left_hind_leg", CubeListBuilder.create()
                .texOffs(80, 8).addBox(0.0F, -0.7F, -0.7F, 3.0F, 1.4F, 1.4F), PartPose.offsetAndRotation(4.7F, 2.6F, 2.6F, 0.0F, 0.0F, -0.35F));
        leftHindLeg.addOrReplaceChild("left_hind_leg_shin", CubeListBuilder.create()
                .texOffs(80, 12).addBox(0.0F, -0.6F, -0.6F, 6.0F, 1.2F, 1.2F), PartPose.offsetAndRotation(3.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F));
        // drawn on the last segment only
        PartDefinition tail = segment.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 1.0F, 5.0F));
        tail.addOrReplaceChild("right_prong", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(-2.5F, 0.0F, 0.0F, 0.2F, -0.25F, 0.0F));
        tail.addOrReplaceChild("left_prong", CubeListBuilder.create()
                .texOffs(88, 0).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F), PartPose.offsetAndRotation(2.5F, 0.0F, 0.0F, 0.2F, 0.25F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        // back to the rest pose every frame, so nothing below accumulates
        this.head.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - entity.tickCount;
        float rear = entity.getRear(partialTick);
        float strike = entity.getStrike(partialTick);
        // nothing to the sides in a narrow corridor, or the tentacles would go through its walls
        float spread = entity.getSpread(partialTick);
        for (int i = 0; i < this.legSpread.length; i++) {
            this.legSpread[i] = entity.getLegSpread(i, partialTick);
        }
        float look = Mth.clamp((float) entity.getHeadUp(1.0F).y, 0.0F, 1.0F) * Mth.DEG_TO_RAD * (1.0F - rear);
        this.head.yRot = Mth.clamp(netHeadYaw, -20.0F, 20.0F) * look * spread;
        this.head.xRot = Mth.clamp(headPitch, -25.0F, 20.0F) * look + (strike - rear * 0.6F) * 0.35F;

        for (int i = 0; i < TENTACLES; i++) {
            ModelPart tentacle = this.tentacles[i];
            float side = (i & 1) == 0 ? 1.0F : -1.0F;
            float feel = Mth.sin(ageInTicks * 0.14F + i * 1.9F);
            float ready = rear * (1.0F - strike);
            // ready: fanned out and shaking. striking: straight ahead and stretched
            tentacle.xRot = Mth.lerp(strike, tentacle.xRot - ready * 0.7F + feel * 0.12F, 0.12F * (i - 3));
            tentacle.yRot = Mth.lerp(strike, tentacle.yRot + side * ready * 0.35F * spread + ready * Mth.sin(ageInTicks * 1.6F + i) * 0.08F, tentacle.yRot * 0.4F);
            tentacle.zScale = 1.0F + strike * STRETCH;
            this.tips[i].xRot = (this.tips[i].xRot - ready * 0.5F + Mth.sin(ageInTicks * 0.14F + i * 1.9F - 1.0F) * 0.25F) * (1.0F - strike);
        }
        // apart, then snapped shut
        float bite = Mth.sin(this.attackTime * Mth.PI) * 0.6F;
        this.rightMandible.yRot += bite;
        this.leftMandible.yRot -= bite;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green, float blue, float alpha) {
        this.head.render(pose, buffer, light, overlay, red, green, blue, alpha);
    }

    @Override
    public void renderSegment(int index, int count, float limbSwing, float limbSwingAmount, float ageInTicks,
                              PoseStack pose, VertexConsumer buffer, int light, int overlay, float alpha) {
        float phase = limbSwing * STEP_SPEED - index * WAVE;
        float stride = Math.min(1.0F, limbSwingAmount * PACE);
        for (int i = 0; i < this.legs.length; i++) {
            // the two sides are out of step, and the hind pair half a segment behind: a ripple down the body
            float step = phase + ((i & 1) == 0 ? 0.0F : Mth.PI) - (i >= 2 ? WAVE * 0.5F : 0.0F);
            poseLeg(this.legs[i], this.shins[i], step, stride,
                    (i & 1) == 0 ? 1.0F : -1.0F, this.legSpread[index]);
        }
        this.segment.yRot = Mth.sin(phase * 0.5F) * SWAY * limbSwingAmount;
        this.tail.visible = index == count - 1;

        int fromTail = count - 1 - index;
        float scale = 1.0F - Math.max(0, TAPER_SEGMENTS - fromTail) * TAPER;
        // neighbours overlap a little; never exactly the same size, or their faces would flicker
        float width = (index & 1) == 0 ? scale : scale * 0.96F;
        pose.pushPose();
        // shrink toward the ground, so the feet stay on it
        pose.translate(0.0F, 1.5F, 0.0F);
        pose.scale(width, width, 1.0F);
        pose.translate(0.0F, -1.5F, 0.0F);
        this.segment.render(pose, buffer, light, overlay, 1.0F, 1.0F, 1.0F, alpha);
        pose.popPose();
    }

    private static void poseLeg(ModelPart leg, ModelPart shin, float phase, float amount, float side, float spread) {
        leg.yRot = Mth.sin(phase) * STRIDE * amount * side;
        // lifted while it swings forward
        float lift = Math.max(0.0F, -Mth.cos(phase)) * LIFT * amount;
        float rise = Mth.lerp(spread, THIGH_RISE_FOLDED, THIGH_RISE);
        float drop = Mth.lerp(spread, SHIN_DROP_FOLDED, SHIN_DROP);
        leg.zRot = (rise + lift) * side;
        // folded, the shin stays upright through the step, or it would swing out into the wall
        shin.zRot = -(rise + drop + lift * (1.0F - spread)) * side;
    }
}
