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

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.MephitModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.Mephit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders any mephit with the shared rig, its own texture and the family's glowing eyes.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MephitRenderer<T extends Mephit> extends MobRenderer<T, MephitModel<T>> {
    private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/mephit_eyes.png");

    private final ResourceLocation texture;

    public MephitRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context, new MephitModel<>(context.bakeLayer(MephitModel.LAYER_LOCATION)), 0.3F);
        this.texture = texture;
        this.addLayer(new GMMEyesLayer<>(this, EYES));
    }

    @Override
    public ResourceLocation getTextureLocation(T mephit) {
        return this.texture;
    }
}
