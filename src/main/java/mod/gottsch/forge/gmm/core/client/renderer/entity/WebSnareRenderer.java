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
import mod.gottsch.forge.gmm.core.client.model.WebSnareModel;
import mod.gottsch.forge.gmm.core.entity.projectile.WebSnare;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a web on the floor, each turned its own way. It spreads out as it lands.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WebSnareRenderer extends EntityRenderer<WebSnare> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/web_snare.png");
    /** The model is one block across. */
    private static final float SCALE = WebSnare.WIDTH;
    private static final float SPREAD_TICKS = 5.0F;
    /** Webs that overlap lie at one of this many heights, this far apart, so that they do not flicker. */
    private static final int LAYERS = 5;
    private static final float LAYER = 0.006F;

    private final WebSnareModel model;

    public WebSnareRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new WebSnareModel(context.bakeLayer(WebSnareModel.LAYER_LOCATION));
    }

    @Override
    public void render(WebSnare web, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float spread = Math.min(1.0F, (web.tickCount + partialTick) / SPREAD_TICKS);
        poseStack.pushPose();
        poseStack.translate(0.0F, web.getId() % LAYERS * LAYER, 0.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees((web.getId() * 37) % 90));
        poseStack.scale(-SCALE * spread, -SCALE, SCALE * spread);
        poseStack.translate(0.0F, -1.501F, 0.0F);
        // culled: each sheet has two faces in one place, and with both drawn they flicker through each other
        this.model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutout(TEXTURE)), packedLight,
                OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(web, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(WebSnare web) {
        return TEXTURE;
    }
}
