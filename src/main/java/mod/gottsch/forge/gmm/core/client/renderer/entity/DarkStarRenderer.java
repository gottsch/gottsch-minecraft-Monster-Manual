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
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.DarkStarModel;
import mod.gottsch.forge.gmm.core.entity.projectile.DarkStarSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a Dark Star: small in flight, swelling and spreading its disc as it opens, and falling in on
 * itself at the end.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class DarkStarRenderer extends SpellRenderer<DarkStarSpell> {
    /** Ring and all, about as big across as {@link HarmRenderer}'s ball. It grows only once it opens. */
    private static final float FLYING_SCALE = 0.45F;
    private static final float OPEN_SCALE = 1.4F;
    private static final float SWELL_TICKS = 10.0F;
    /** A second hoop at an eighth of a turn makes the ring rounder; a shade smaller, or the two would flicker. */
    private static final float INNER_RING = 0.96F;

    private final DarkStarModel model;

    public DarkStarRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/dark_star.png"));
        this.model = new DarkStarModel(context.bakeLayer(DarkStarModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(DarkStarSpell star, float age, PoseStack poseStack, MultiBufferSource buffer) {
        float swell = 0.0F;
        float left = 1.0F;
        if (star.isOpen()) {
            float open = star.getOpenTicks() + (age - star.tickCount);
            swell = Mth.clamp(open / SWELL_TICKS, 0.0F, 1.0F);
            left = Mth.clamp((star.getPullTicks() - open) / DarkStarSpell.COLLAPSE_TICKS, 0.05F, 1.0F);
        }
        float scale = Mth.lerp(swell, FLYING_SCALE, OPEN_SCALE) * left;
        poseStack.scale(scale, scale, scale);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 3.0F));
        drawSolid(this.model.heart(), poseStack, buffer);
        poseStack.popPose();

        poseStack.mulPose(Axis.ZP.rotationDegrees(18.0F));
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 12.0F));
        drawSolid(this.model.ring(), poseStack, buffer);
        poseStack.scale(INNER_RING, INNER_RING, INNER_RING);
        poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
        drawSolid(this.model.ring(), poseStack, buffer);
        poseStack.popPose();

        if (swell > 0.0F) {
            poseStack.scale(swell, 1.0F, swell);
            poseStack.mulPose(Axis.YP.rotationDegrees(age * 20.0F));
            drawTranslucent(this.model.disc(), poseStack, buffer);
        }
    }
}
