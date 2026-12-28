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
import mod.gottsch.forge.gmm.core.client.model.FleshGolemModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.construct.FleshGolem;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * The Flesh Golem, whose eyes burn while it is berserk.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class FleshGolemRenderer<T extends FleshGolem> extends MobRenderer<T, FleshGolemModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/flesh_golem.png");
    private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/flesh_golem_eyes.png");
    /** One block across, to fit a doorway. */
    private static final float SCALE = 0.9F;

    public FleshGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new FleshGolemModel<>(context.bakeLayer(FleshGolemModel.LAYER_LOCATION)), 0.6F);
        this.addLayer(new GMMEyesLayer<>(this, EYES) {
            @Override
            public void render(PoseStack poseStack, MultiBufferSource buffer, int packedLight, T golem, float limbSwing, float limbSwingAmount,
                               float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
                if (golem.isBerserk()) {
                    super.render(poseStack, buffer, packedLight, golem, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
                }
            }
        });
    }

    @Override
    protected void scale(T golem, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(T golem) {
        return TEXTURE;
    }
}
