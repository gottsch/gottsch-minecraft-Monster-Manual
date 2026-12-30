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
import mod.gottsch.forge.gmm.core.client.model.ParalysisModel;
import mod.gottsch.forge.gmm.core.entity.projectile.ParalysisSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Paralysis as a core with two rings turning about it, like a gyroscope.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class ParalysisRenderer extends SpellRenderer<ParalysisSpell> {
    private static final float INNER_RING = 0.72F;

    private final ParalysisModel model;

    public ParalysisRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/paralysis.png"));
        this.model = new ParalysisModel(context.bakeLayer(ParalysisModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(ParalysisSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        drawSolid(this.model.core(), poseStack, buffer);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 12.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(60.0F));
        drawSolid(this.model.ring(), poseStack, buffer);
        poseStack.popPose();

        poseStack.scale(INNER_RING, INNER_RING, INNER_RING);
        poseStack.mulPose(Axis.XP.rotationDegrees(age * -15.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(45.0F));
        drawSolid(this.model.ring(), poseStack, buffer);
    }
}
