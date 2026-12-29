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
import mod.gottsch.forge.gmm.core.client.model.FlameskullModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.Flameskull;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The Flameskull. Its fire and eyes glow until it falls.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class FlameskullRenderer<T extends Flameskull> extends MobRenderer<T, FlameskullModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/flameskull.png");
    private static final ResourceLocation GLOW = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/flameskull_glow.png");

    public FlameskullRenderer(EntityRendererProvider.Context context) {
        super(context, new FlameskullModel<>(context.bakeLayer(FlameskullModel.LAYER_LOCATION)), 0.3F);
        this.addLayer(new GMMEyesLayer<>(this, GLOW) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T skull, float limbSwing,
                               float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (skull.getFallenPose(partialTick) < 0.5F && !skull.isInvisible()) {
                    super.render(poseStack, buffer, packedLight, skull, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(T skull) {
        return TEXTURE;
    }
}
