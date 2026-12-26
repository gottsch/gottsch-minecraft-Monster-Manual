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
import mod.gottsch.forge.gmm.core.client.model.GiantCentipedeModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCentipede;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * The giant centipede, body and all.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantCentipedeRenderer<T extends GiantCentipede> extends SegmentedMobRenderer<T, GiantCentipedeModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/giant_centipede.png");
    private static final float SHADOW = 0.3F;

    private final ResourceLocation texture;

    public GiantCentipedeRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE);
    }

    public GiantCentipedeRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context, new GiantCentipedeModel<>(context.bakeLayer(GiantCentipedeModel.LAYER_LOCATION)), SHADOW);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return texture;
    }
}
