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
import mod.gottsch.forge.gmm.core.client.model.SkullfireModel;
import mod.gottsch.forge.gmm.core.entity.projectile.SkullfireSpell;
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
 * Draws the Flameskull's green fire at full brightness, tumbling along the way it is going.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class SkullfireRenderer extends EntityRenderer<SkullfireSpell> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/skullfire.png");

    private final SkullfireModel model;

    public SkullfireRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SkullfireModel(context.bakeLayer(SkullfireModel.LAYER_LOCATION));
    }

    @Override
    public void render(SkullfireSpell spell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (spell.isLaunched()) {
            Vec3 heading = spell.getHeading();
            poseStack.pushPose();
            poseStack.translate(0.0F, spell.getBbHeight() / 2.0F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees((float) Math.toDegrees(Mth.atan2(heading.x, heading.z))));
            poseStack.mulPose(Axis.XP.rotationDegrees((float) -Math.toDegrees(Mth.atan2(heading.y, heading.horizontalDistance()))));
            this.model.setupAnim(spell, 0.0F, 0.0F, spell.tickCount + partialTick, 0.0F, 0.0F);
            this.model.renderToBuffer(poseStack, buffer.getBuffer(this.model.renderType(TEXTURE)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            poseStack.popPose();
        }
        super.render(spell, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(SkullfireSpell spell, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(SkullfireSpell spell) {
        return TEXTURE;
    }
}
