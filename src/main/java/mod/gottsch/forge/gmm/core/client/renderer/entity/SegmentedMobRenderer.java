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
package mod.gottsch.forge.gmm.core.client.renderer.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import mod.gottsch.forge.gmm.core.client.model.ISegmentModel;
import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * Draws a {@link SegmentedMonster}: the head as an ordinary mob, then each segment of the body where its
 * part is. Head and segments are turned by a forward and an up direction rather than by yaw, so they can
 * lie against a wall.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public abstract class SegmentedMobRenderer<T extends SegmentedMonster, M extends EntityModel<T> & ISegmentModel> extends MobRenderer<T, M> {
    private static final float ROLL_HEIGHT = 0.22F;
    /** How far back along the body a raised head lifts it. */
    private static final double REAR_LENGTH = 2.6D;

    protected SegmentedMobRenderer(EntityRendererProvider.Context context, M model, float shadowRadius) {
        super(context, model, shadowRadius);
    }

    @Override
    public void render(T mob, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partialTick, pose, buffers, light);
        if (!mob.isBodyPlaced()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        boolean visible = this.isBodyVisible(mob);
        boolean ghost = !visible && !mob.isInvisibleTo(minecraft.player);
        RenderType renderType = this.getRenderType(mob, visible, ghost, minecraft.shouldEntityAppearGlowing(mob));
        if (renderType == null) {
            return;
        }
        VertexConsumer buffer = buffers.getBuffer(renderType);
        int overlay = getOverlayCoords(mob, this.getWhiteOverlayProgress(mob, partialTick));
        float limbSwing = mob.walkAnimation.position(partialTick);
        float limbSwingAmount = mob.isAlive() ? Math.min(1.0F, mob.walkAnimation.speed(partialTick)) : 0.0F;
        Vec3 origin = mob.getPosition(partialTick);

        BodySegment[] segments = mob.getSegments();
        for (int i = 0; i < segments.length; i++) {
            Vec3 at = segments[i].getAnchor(partialTick);
            Vec3 up = segments[i].getUp(partialTick);
            Vec3 offset = at.subtract(origin);
            // each segment by its own light: they can be in different blocks
            int segmentLight = mob.isOnFire() ? light
                    : LevelRenderer.getLightColor(mob.level(), BlockPos.containing(at.add(up.scale(0.25D))));

            pose.pushPose();
            pose.translate(offset.x, offset.y, offset.z);
            this.orient(mob, pose, segments[i].getForward(partialTick), up, mob.getSegmentDistance(i), partialTick);
            pose.scale(-1.0F, -1.0F, 1.0F);
            pose.translate(0.0F, -1.501F, 0.0F);
            this.model.renderSegment(i, segments.length, limbSwing, limbSwingAmount, mob.tickCount + partialTick,
                    pose, buffer, segmentLight, overlay, ghost ? 0.15F : 1.0F);
            pose.popPose();
        }
    }

    /** The head, in place of vanilla's turn about the vertical. */
    @Override
    protected void setupRotations(T mob, PoseStack pose, float bob, float bodyYaw, float partialTick) {
        this.orient(mob, pose, mob.getHeadForward(partialTick), mob.getHeadUp(partialTick), 0.0D, partialTick);
    }

    /** How far it has raised its head off the ground, in blocks. The front of the body curves up to it. */
    protected float getLift(T mob, float partialTick) {
        return 0.0F;
    }

    /** Height of the middle of the body, about which it rolls over when it dies. */
    protected float getRollHeight() {
        return ROLL_HEIGHT;
    }

    private void orient(T mob, PoseStack pose, Vec3 forward, Vec3 up, double distance, float partialTick) {
        // the trail runs down the middle of the hitbox; on a wall that is half its width off the surface
        double reach = mob.getBbWidth() * 0.5D;
        pose.translate(-up.x * reach, 0.0D, -up.z * reach);
        pose.mulPose(rotation(forward, up));
        float lift = this.getLift(mob, partialTick);
        if (lift > 0.0F && distance < REAR_LENGTH) {
            // level at the head and at the floor, steepest between
            double t = distance / REAR_LENGTH;
            // the curve is longer than the floor under it: draw the front back by the difference, or gaps open
            double back = 18.0D * lift * lift / REAR_LENGTH * (1.0D / 30.0D - t * t * t * (1.0D / 3.0D - t * 0.5D + t * t * 0.2D));
            pose.translate(0.0D, lift * (1.0D - t) * (1.0D - t) * (1.0D + 2.0D * t), back);
            pose.mulPose(Axis.XP.rotation((float) Math.atan(lift * 6.0D * t * (1.0D - t) / REAR_LENGTH)));
        }

        if (mob.deathTime > 0) {
            float roll = Math.min(1.0F, Mth.sqrt((mob.deathTime + partialTick - 1.0F) / 20.0F * 1.6F));
            pose.translate(0.0F, this.getRollHeight(), 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(roll * this.getFlipDegrees(mob)));
            pose.translate(0.0F, -this.getRollHeight(), 0.0F);
        }
    }

    /** The turn that takes a model facing -z with its back to +y to the given facing. */
    private static Quaternionf rotation(Vec3 forward, Vec3 up) {
        Vec3 back = forward.scale(-1.0D).normalize();
        Vec3 side = up.cross(back);
        if (side.lengthSqr() < 1.0E-6D) {
            side = new Vec3(1.0D, 0.0D, 0.0D).cross(back).lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 0.0D, 1.0D) : new Vec3(1.0D, 0.0D, 0.0D);
        }
        side = side.normalize();
        Vec3 top = back.cross(side);
        return new Quaternionf().setFromNormalized(new Matrix3f(
                (float) side.x, (float) side.y, (float) side.z,
                (float) top.x, (float) top.y, (float) top.z,
                (float) back.x, (float) back.y, (float) back.z));
    }

    /** Onto its back. */
    @Override
    protected float getFlipDegrees(T mob) {
        return 180.0F;
    }
}
