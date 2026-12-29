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
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.CryptSpiderModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.spider.GMMSpider;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the crypt spider, and through {@link CryptSpiderlingRenderer} its young.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class CryptSpiderRenderer<T extends GMMSpider> extends MobRenderer<T, CryptSpiderModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/crypt_spider.png");
    private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/crypt_spider_eyes.png");

    private final float scale;

    public CryptSpiderRenderer(EntityRendererProvider.Context context) {
        this(context, 1.0F);
    }

    protected CryptSpiderRenderer(EntityRendererProvider.Context context, float scale) {
        super(context, new CryptSpiderModel<>(context.bakeLayer(CryptSpiderModel.LAYER_LOCATION)), 0.8F * scale);
        this.scale = scale;
        this.addLayer(new GMMEyesLayer<>(this, EYES));
    }

    @Override
    protected void scale(T spider, PoseStack poseStack, float partialTick) {
        poseStack.scale(this.scale, this.scale, this.scale);
    }

    /** Dead spiders land on their backs. */
    @Override
    protected float getFlipDegrees(T spider) {
        return 180.0F;
    }

    @Override
    public ResourceLocation getTextureLocation(T spider) {
        return TEXTURE;
    }
}
