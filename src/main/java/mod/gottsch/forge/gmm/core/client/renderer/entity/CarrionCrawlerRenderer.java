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
import mod.gottsch.forge.gmm.core.client.model.CarrionCrawlerModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.CarrionCrawler;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * Raises the front of the carrion crawler's body when it rears.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class CarrionCrawlerRenderer<T extends CarrionCrawler> extends SegmentedMobRenderer<T, CarrionCrawlerModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/carrion_crawler.png");

    private final ResourceLocation texture;

    public CarrionCrawlerRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE);
    }

    public CarrionCrawlerRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context, new CarrionCrawlerModel<>(context.bakeLayer(CarrionCrawlerModel.LAYER_LOCATION)), 0.45F);
        this.texture = texture;
    }

    @Override
    protected float getLift(T crawler, float partialTick) {
        return crawler.getLift(partialTick);
    }

    @Override
    protected float getRollHeight() {
        return 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(T crawler) {
        return this.texture;
    }
}
