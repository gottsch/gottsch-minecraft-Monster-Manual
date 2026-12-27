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
import mod.gottsch.forge.gmm.core.client.model.GiantBeetleModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantBeetleRenderer<T extends GiantBeetle> extends MobRenderer<T, GiantBeetleModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/giant_beetle.png");

    private final ResourceLocation texture;

    public GiantBeetleRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE);
    }

    public GiantBeetleRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        this(context, new GiantBeetleModel<>(context.bakeLayer(GiantBeetleModel.LAYER_LOCATION)), texture, 0.7F);
    }

    /** For a beetle with a shape of its own. */
    protected GiantBeetleRenderer(EntityRendererProvider.Context context, GiantBeetleModel<T> model, ResourceLocation texture, float shadow) {
        super(context, model, shadow);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return this.texture;
    }
}
