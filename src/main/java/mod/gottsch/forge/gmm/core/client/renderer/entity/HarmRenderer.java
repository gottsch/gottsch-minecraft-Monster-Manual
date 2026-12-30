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
import mod.gottsch.forge.gmm.core.client.model.HarmModel;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws Harm as a tumbling burr of thorns.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class HarmRenderer extends SpellRenderer<HarmSpell> {
    private static final float SCALE = 0.7F;

    private final HarmModel model;

    public HarmRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/harm.png"));
        this.model = new HarmModel(context.bakeLayer(HarmModel.LAYER_LOCATION));
    }

    @Override
    protected void draw(HarmSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        poseStack.scale(SCALE, SCALE, SCALE);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 18.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 13.0F));
        drawSolid(this.model.burr(), poseStack, buffer);
    }
}
