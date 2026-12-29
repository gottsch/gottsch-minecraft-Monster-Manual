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
import mod.gottsch.forge.gmm.core.client.model.PhylacteryModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Phylactery;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The phylactery, its soul shining out of the front.
 *
 * @author Mark Gottschling on 12/29/2026
 *
 * @param <T>
 */
public class PhylacteryRenderer<T extends Phylactery> extends MobRenderer<T, PhylacteryModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/phylactery.png");
    private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/phylactery_eyes.png");

    public PhylacteryRenderer(EntityRendererProvider.Context context) {
        super(context, new PhylacteryModel<>(context.bakeLayer(PhylacteryModel.LAYER_LOCATION)), 0.3F);
        this.addLayer(new GMMEyesLayer<>(this, EYES));
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEXTURE;
    }
}
