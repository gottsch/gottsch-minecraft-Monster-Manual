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
import mod.gottsch.forge.gmm.core.entity.projectile.FirewallColumnSpell;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/**
 * Draws a Firewall column as the vanilla fire block, stretched to the height that burns. The flames are
 * exactly where the danger is, which a trail of particles would not be.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FirewallColumnRenderer extends EntityRenderer<FirewallColumnSpell> {
    /** How tall the fire block's flames are, in blocks. */
    private static final float FLAME_HEIGHT = 1.4F;

    private final BlockRenderDispatcher blocks;

    public FirewallColumnRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(FirewallColumnSpell column, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        poseStack.scale(1.0F, (float) column.getColumnHeight() / FLAME_HEIGHT, 1.0F);
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        this.blocks.renderSingleBlock(Blocks.FIRE.defaultBlockState(), poseStack, buffer, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(column, yaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected int getBlockLightLevel(FirewallColumnSpell column, BlockPos pos) {
        return 15;
    }

    @Override
    public ResourceLocation getTextureLocation(FirewallColumnSpell column) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
