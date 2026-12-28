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
import mod.gottsch.forge.gmm.core.client.model.FingerOfDeathModel;
import mod.gottsch.forge.gmm.core.entity.projectile.FingerOfDeathSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Finger of Death as a bony finger pointing where it is going, its glow turning about it.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FingerOfDeathRenderer extends SpellRenderer<FingerOfDeathSpell> {
    private final FingerOfDeathModel model;

    public FingerOfDeathRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/finger_of_death.png"));
        this.model = new FingerOfDeathModel(context.bakeLayer(FingerOfDeathModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(FingerOfDeathSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        pointAlong(poseStack, spell.getHeading());
        drawSolid(this.model.finger(), poseStack, buffer);
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * 25.0F));
        drawTranslucent(this.model.glow(), poseStack, buffer);
    }
}
