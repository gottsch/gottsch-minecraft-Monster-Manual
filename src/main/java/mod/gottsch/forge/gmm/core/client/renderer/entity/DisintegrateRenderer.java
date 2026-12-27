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
import mod.gottsch.forge.gmm.core.client.model.DisintegrateModel;
import mod.gottsch.forge.gmm.core.entity.projectile.DisintegrateSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Disintegrate as a green lance pointing where it is going, its sleeve spinning about it.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class DisintegrateRenderer extends SpellRenderer<DisintegrateSpell> {
    private final DisintegrateModel model;

    public DisintegrateRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/disintegrate.png"));
        this.model = new DisintegrateModel(context.bakeLayer(DisintegrateModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(DisintegrateSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        pointAlong(poseStack, spell.getDeltaMovement());
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 30.0F));
        drawSolid(this.model.lance(), poseStack, buffer);
        drawTranslucent(this.model.sleeve(), poseStack, buffer);
    }
}
