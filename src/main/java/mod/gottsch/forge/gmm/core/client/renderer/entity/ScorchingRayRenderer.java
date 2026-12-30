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
import mod.gottsch.forge.gmm.core.client.model.ScorchingRayModel;
import mod.gottsch.forge.gmm.core.entity.projectile.ScorchingRaySpell;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Scorching Ray at full brightness, pointing where it is going. One still in the hand is not drawn.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class ScorchingRayRenderer extends EntityRenderer<ScorchingRaySpell> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/scorching_ray.png");

    private final ScorchingRayModel model;

    public ScorchingRayRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new ScorchingRayModel(context.bakeLayer(ScorchingRayModel.LAYER_LOCATION));
    }

    @Override
    public void render(ScorchingRaySpell spell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (spell.isLaunched()) {
            Vec3 heading = spell.getHeading();
            poseStack.pushPose();
            poseStack.translate(0.0F, spell.getBbHeight() / 2.0F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Mth.atan2(heading.x, heading.z))));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(Mth.atan2(heading.y, heading.horizontalDistance()))));
            this.model.renderToBuffer(poseStack, buffer.getBuffer(this.model.renderType(TEXTURE)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        super.render(spell, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(ScorchingRaySpell spell, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(ScorchingRaySpell spell) {
        return TEXTURE;
    }
}
