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
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a spell in flight as a 3D model at full brightness, centered on the entity.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public abstract class SpellRenderer<T extends Entity> extends EntityRenderer<T> {
    private final ResourceLocation texture;

    protected SpellRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context);
        this.texture = texture;
    }

    /** {@code age} is in ticks, for turning things by. The origin is the middle of the spell. */
    protected abstract void draw(T spell, float age, PoseStack poseStack, MultiBufferSource buffer);

    @Override
    public void render(T spell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.translate(0.0F, spell.getBbHeight() / 2.0F, 0.0F);
        draw(spell, spell.tickCount + partialTick, poseStack, buffer);
        poseStack.popPose();
        super.render(spell, yaw, partialTick, poseStack, buffer, packedLight);
    }

    protected void drawSolid(ModelPart part, PoseStack poseStack, MultiBufferSource buffer) {
        draw(part, poseStack, buffer, RenderType.entityCutoutNoCull(this.texture));
    }

    protected void drawTranslucent(ModelPart part, PoseStack poseStack, MultiBufferSource buffer) {
        draw(part, poseStack, buffer, RenderType.entityTranslucent(this.texture));
    }

    private static void draw(ModelPart part, PoseStack poseStack, MultiBufferSource buffer, RenderType type) {
        part.render(poseStack, buffer.getBuffer(type), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
    }

    /** Turn +Z to where the spell is going. Not by its rotation, which is in vanilla's fireball convention. */
    protected static void pointAlong(PoseStack poseStack, Vec3 heading) {
        if (heading.lengthSqr() > 1.0E-6D) {
            poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Mth.atan2(heading.x, heading.z))));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(Mth.atan2(heading.y, heading.horizontalDistance()))));
        }
    }

    @Override
    protected int getBlockLightLevel(T spell, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(T spell) {
        return this.texture;
    }
}
