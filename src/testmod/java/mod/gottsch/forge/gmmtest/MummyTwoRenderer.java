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
package mod.gottsch.forge.gmmtest;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Mummy;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The second mummy model, drawn down to the size of the first.
 *
 * @author Mark Gottschling on 12/29/2026
 *
 * @param <T>
 */
public class MummyTwoRenderer<T extends Mummy> extends MobRenderer<T, MummyTwoModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMMTest.MOD_ID, "textures/entity/mummy_two.png");
    private static final ResourceLocation EYES = new ResourceLocation(GMMTest.MOD_ID, "textures/entity/layer/mummy_two_eyes.png");

    private static final float SCALE = 0.65F;

    public MummyTwoRenderer(EntityRendererProvider.Context context) {
        super(context, new MummyTwoModel<>(context.bakeLayer(MummyTwoModel.LAYER_LOCATION)), 0.5F);
        this.addLayer(new GMMEyesLayer<>(this, EYES));
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
