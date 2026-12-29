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
package mod.gottsch.forge.gmm.core.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.effect.SkullfireEffect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/**
 * Draws {@link SkullfireEffect}: the flames vanilla puts on anything burning, and those it puts across the
 * screen of a burning player, in green. They are soul fire's own sprites, tinted, so they animate and follow
 * the player's resource pack.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@Mod.EventBusSubscriber(modid = GMM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class SkullfireOverlay {
    private static final ResourceLocation FIRE_0 = new ResourceLocation("block/soul_fire_0");
    private static final ResourceLocation FIRE_1 = new ResourceLocation("block/soul_fire_1");
    private static final float RED = 0.65F;
    private static final float GREEN = 1.0F;
    private static final float BLUE = 0.12F;

    /** As {@code EntityRenderDispatcher#renderFlame}. */
    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Minecraft minecraft = Minecraft.getInstance();
        if (!SkullfireEffect.isBurning(entity) || entity.isSpectator() || minecraft.getEntityRenderDispatcher().camera == null) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        float scale = entity.getBbWidth() * 1.4F;
        float left = entity.getBbHeight() / scale;
        pose.pushPose();
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(-minecraft.getEntityRenderDispatcher().camera.getYRot()));
        pose.translate(0.0F, 0.0F, -0.3F + (int) left * 0.02F);
        VertexConsumer buffer = event.getMultiBufferSource().getBuffer(Sheets.cutoutBlockSheet());
        float half = 0.5F;
        float y = 0.0F;
        float z = 0.0F;
        for (int i = 0; left > 0.0F; i++) {
            TextureAtlasSprite sprite = sprite(i % 2 == 0 ? FIRE_0 : FIRE_1);
            boolean flip = i / 2 % 2 == 0;
            float u0 = flip ? sprite.getU1() : sprite.getU0();
            float u1 = flip ? sprite.getU0() : sprite.getU1();
            vertex(buffer, pose.last(), half, y, z, u1, sprite.getV1());
            vertex(buffer, pose.last(), -half, y, z, u0, sprite.getV1());
            vertex(buffer, pose.last(), -half, y + 1.4F, z, u0, sprite.getV0());
            vertex(buffer, pose.last(), half, y + 1.4F, z, u1, sprite.getV0());
            left -= 0.45F;
            y += 0.45F;
            half *= 0.9F;
            z += 0.03F;
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        buffer.vertex(pose.pose(), x, y, z).color(RED, GREEN, BLUE, 1.0F).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }

    /**
     * As {@code ScreenEffectRenderer#renderFire}, through the same lens as the player's hand. Forge has an event
     * there only for a player who is on fire already, so this comes just after, before anything of the HUD.
     */
    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || !minecraft.options.getCameraType().isFirstPerson() || player.isSpectator() || player.isSleeping()
                || !SkullfireEffect.isBurning(player)) {
            return;
        }
        float aspect = (float) minecraft.getWindow().getWidth() / minecraft.getWindow().getHeight();
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setPerspective(70.0F * Mth.DEG_TO_RAD, aspect, 0.05F, 10.0F), VertexSorting.DISTANCE_TO_ORIGIN);
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        modelView.setIdentity();
        RenderSystem.applyModelViewMatrix();

        TextureAtlasSprite sprite = sprite(FIRE_1);
        RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
        RenderSystem.setShaderTexture(0, sprite.atlasLocation());
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        // vanilla draws in a little from the sprite's edges, so its neighbours in the atlas never show
        float shrink = sprite.uvShrinkRatio();
        float midU = (sprite.getU0() + sprite.getU1()) / 2.0F;
        float midV = (sprite.getV0() + sprite.getV1()) / 2.0F;
        float u0 = Mth.lerp(shrink, sprite.getU0(), midU);
        float u1 = Mth.lerp(shrink, sprite.getU1(), midU);
        float v0 = Mth.lerp(shrink, sprite.getV0(), midV);
        float v1 = Mth.lerp(shrink, sprite.getV1(), midV);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        for (int side = -1; side <= 1; side += 2) {
            Matrix4f matrix = new Matrix4f().translate(-side * 0.24F, -0.3F, 0.0F).rotateY(side * 10.0F * Mth.DEG_TO_RAD);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
            buffer.vertex(matrix, -0.5F, -0.5F, -0.5F).color(RED, GREEN, BLUE, 0.9F).uv(u1, v1).endVertex();
            buffer.vertex(matrix, 0.5F, -0.5F, -0.5F).color(RED, GREEN, BLUE, 0.9F).uv(u0, v1).endVertex();
            buffer.vertex(matrix, 0.5F, 0.5F, -0.5F).color(RED, GREEN, BLUE, 0.9F).uv(u0, v0).endVertex();
            buffer.vertex(matrix, -0.5F, 0.5F, -0.5F).color(RED, GREEN, BLUE, 0.9F).uv(u1, v0).endVertex();
            BufferUploader.drawWithShader(buffer.end());
        }
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();

        modelView.popPose();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.restoreProjectionMatrix();
    }

    private static TextureAtlasSprite sprite(ResourceLocation location) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(location);
    }
}
