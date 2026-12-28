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
import mod.gottsch.forge.gmm.core.client.model.DisarmModel;
import mod.gottsch.forge.gmm.core.entity.projectile.DisarmSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Disarm as a gold horseshoe magnet, open end first and spinning as it goes.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class DisarmRenderer extends SpellRenderer<DisarmSpell> {
    private final DisarmModel model;

    public DisarmRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/disarm.png"));
        this.model = new DisarmModel(context.bakeLayer(DisarmModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(DisarmSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        pointAlong(poseStack, spell.getDeltaMovement());
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 24.0F));
        drawSolid(this.model.magnet(), poseStack, buffer);
        if (((int) age & 2) == 0) {
            drawTranslucent(this.model.spark(), poseStack, buffer);
        }
    }
}
