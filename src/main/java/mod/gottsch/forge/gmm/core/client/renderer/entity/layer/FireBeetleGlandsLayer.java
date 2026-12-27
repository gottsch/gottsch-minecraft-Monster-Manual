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
package mod.gottsch.forge.gmm.core.client.renderer.entity.layer;

import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.GiantBeetleModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.FireBeetle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * The fire beetle's glands at full brightness: amber, with white added on top while it flares, and nothing
 * at all once they are spent.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class FireBeetleGlandsLayer<T extends FireBeetle> extends RenderLayer<T, GiantBeetleModel<T>> {
    private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/fire_beetle_glands.png"));
    private static final RenderType HOT = RenderType.eyes(new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/fire_beetle_glands_hot.png"));

    public FireBeetleGlandsLayer(RenderLayerParent<T, GiantBeetleModel<T>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T beetle, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (beetle.isSpent()) {
            return;
        }
        this.getParentModel().renderToBuffer(pose, buffers.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        float heat = beetle.getFlareHeat(partialTick);
        if (heat > 0.0F) {
            this.getParentModel().renderToBuffer(pose, buffers.getBuffer(HOT), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, heat, heat, heat, 1.0F);
        }
    }
}
