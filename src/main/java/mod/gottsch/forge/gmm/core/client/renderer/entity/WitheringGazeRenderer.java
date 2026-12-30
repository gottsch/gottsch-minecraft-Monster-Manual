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
import mod.gottsch.forge.gmm.core.client.model.WitheringGazeModel;
import mod.gottsch.forge.gmm.core.entity.projectile.WitheringGazeSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Withering Gaze as a dead eye that never looks away from where it is going.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WitheringGazeRenderer extends SpellRenderer<WitheringGazeSpell> {
    private final WitheringGazeModel model;

    public WitheringGazeRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/withering_gaze.png"));
        this.model = new WitheringGazeModel(context.bakeLayer(WitheringGazeModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(WitheringGazeSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        pointAlong(poseStack, spell.getDeltaMovement());
        drawSolid(this.model.eye(), poseStack, buffer);
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 8.0F));
        drawTranslucent(this.model.shroud(), poseStack, buffer);
    }
}
