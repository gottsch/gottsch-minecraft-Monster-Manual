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
import com.mojang.math.Axis;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.SlingStoneModel;
import mod.gottsch.forge.gmm.core.entity.projectile.Rock;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a {@link Rock} as a tumbling 3D stone instead of its flat item icon, so no in-flight item is
 * needed. Lit by the world, unlike a spell. Needs {@link SlingStoneModel}'s layer registered.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class RockRenderer extends EntityRenderer<Rock> {
    /** A quarter of a block across, for something an orc throws by hand. */
    private static final float DEFAULT_SCALE = 1.35F;

    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/sling_stone.png");

    private final SlingStoneModel model;
    private final float scale;
    private final ResourceLocation texture;

    public RockRenderer(EntityRendererProvider.Context context) {
        this(context, DEFAULT_SCALE);
    }

    /** @param scale 1 is a stone three pixels across */
    public RockRenderer(EntityRendererProvider.Context context, float scale) {
        this(context, scale, TEXTURE);
    }

    protected RockRenderer(EntityRendererProvider.Context context, float scale, ResourceLocation texture) {
        super(context);
        this.texture = texture;
        this.scale = scale;
        this.model = new SlingStoneModel(context.bakeLayer(SlingStoneModel.LAYER_LOCATION));
    }

    @Override
    public void render(Rock stone, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = stone.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.0F, stone.getBbHeight() / 2.0F, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 21.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 34.0F));
        poseStack.scale(this.scale, this.scale, this.scale);
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(this.texture)), packedLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(stone, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(Rock stone) {
        return this.texture;
    }
}
