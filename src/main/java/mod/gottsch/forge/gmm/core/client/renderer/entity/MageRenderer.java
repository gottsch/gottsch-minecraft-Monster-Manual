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
import mod.gottsch.forge.gmm.core.client.model.MageModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Mage;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders any mage with the shared rig, its own robe texture and its own full-bright eyes. While a
 * spell charges, its casting hand glows in that spell's color.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MageRenderer<T extends Mage> extends MobRenderer<T, MageModel<T>> {
    /** As vanilla draws players and villagers. */
    private static final float SCALE = 0.9375F;

    private final ResourceLocation texture;

    public MageRenderer(EntityRendererProvider.Context context, ResourceLocation texture, ResourceLocation eyesTexture) {
        super(context, new MageModel<>(context.bakeLayer(MageModel.LAYER_LOCATION)), 0.5F);
        this.texture = texture;
        this.addLayer(new GMMEyesLayer<>(this, eyesTexture));
        this.addLayer(new HandGlowLayer<>(this));
    }

    @Override
    protected void scale(T mage, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(T mage) {
        return this.texture;
    }

    private static class HandGlowLayer<T extends Mage> extends RenderLayer<T, MageModel<T>> {
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/mage_hand_glow.png"));

        HandGlowLayer(MageRenderer<T> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T mage, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            float glow = mage.getCastPose(partialTick);
            if (glow <= 0.0F || mage.isInvisible()) {
                return;
            }
            int color = mage.getCastColor();
            // the two arms share a texture, so draw only the one that casts
            this.getParentModel().rightArm.render(poseStack, buffer.getBuffer(GLOW), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                    (color >> 16 & 255) / 255.0F * glow, (color >> 8 & 255) / 255.0F * glow, (color & 255) / 255.0F * glow, 1.0F);
        }
    }
}
