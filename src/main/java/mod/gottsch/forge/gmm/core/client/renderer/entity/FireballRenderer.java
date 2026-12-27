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
import mod.gottsch.forge.gmm.core.client.model.FireballModel;
import mod.gottsch.forge.gmm.core.entity.projectile.FireballSpell;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a Fireball at full brightness, its core and shell turning against each other so that it churns.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FireballRenderer extends EntityRenderer<FireballSpell> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/fireball.png");

    private static final float SCALE = 0.85F;

    private final FireballModel model;

    public FireballRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FireballModel(context.bakeLayer(FireballModel.LAYER_LOCATION));
    }

    @Override
    public void render(FireballSpell spell, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float age = spell.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.0F, spell.getBbHeight() / 2.0F, 0.0F);
        poseStack.scale(SCALE, SCALE, SCALE);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 14.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 9.0F));
        this.model.core().render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();

        poseStack.mulPose(Axis.YP.rotationDegrees(age * -10.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(age * -7.0F));
        this.model.shell().render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(TEXTURE)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
        super.render(spell, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(FireballSpell spell, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(FireballSpell spell) {
        return TEXTURE;
    }
}
