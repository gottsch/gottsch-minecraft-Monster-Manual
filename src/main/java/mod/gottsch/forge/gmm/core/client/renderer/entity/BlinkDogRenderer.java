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
import mod.gottsch.forge.gmm.core.client.model.BlinkDogModel;
import mod.gottsch.forge.gmm.core.entity.animal.BlinkDog;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The Blink Dog, with a faint blue nimbus that swells and fades, pale glowing eyes, and a dyeable
 * collar once it is someone's friend.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BlinkDogRenderer<T extends BlinkDog> extends MobRenderer<T, BlinkDogModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/blink_dog.png");
    public static final float SCALE = 0.85F;

    public BlinkDogRenderer(EntityRendererProvider.Context context) {
        super(context, new BlinkDogModel<>(context.bakeLayer(BlinkDogModel.LAYER_LOCATION)), 0.5F * SCALE);
        this.addLayer(new CollarLayer<>(this));
        this.addLayer(new NimbusLayer<>(this));
    }

    @Override
    protected void scale(T dog, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(T dog) {
        return TEXTURE;
    }

    private static class CollarLayer<T extends BlinkDog> extends RenderLayer<T, BlinkDogModel<T>> {
        private static final ResourceLocation COLLAR = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/blink_dog_collar.png");

        CollarLayer(BlinkDogRenderer<T> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T dog, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (dog.isTame() && !dog.isInvisible()) {
                float[] color = dog.getCollarColor().getTextureDiffuseColors();
                renderColoredCutoutModel(this.getParentModel(), COLLAR, poseStack, buffer, packedLight, dog, color[0], color[1], color[2]);
            }
        }
    }

    private static class NimbusLayer<T extends BlinkDog> extends RenderLayer<T, BlinkDogModel<T>> {
        private static final RenderType GLOW = RenderType.eyes(new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/blink_dog_glow.png"));

        NimbusLayer(BlinkDogRenderer<T> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T dog, float limbSwing,
                           float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (!dog.isInvisible()) {
                float glow = 0.7F + 0.3F * Mth.sin(ageInTicks * 0.08F);
                this.getParentModel().renderToBuffer(poseStack, buffer.getBuffer(GLOW), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, glow, glow, glow, 1.0F);
            }
        }
    }
}
