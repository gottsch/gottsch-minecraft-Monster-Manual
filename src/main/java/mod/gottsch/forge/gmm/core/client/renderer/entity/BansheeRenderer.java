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
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.model.BansheeModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.layer.GMMEyesLayer;
import mod.gottsch.forge.gmm.core.entity.monster.Banshee;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The Banshee, and her wail: rings that leave her mouth one after another and widen to the size of the
 * cone as they go. The first is where the wail has got to, so what you see is what hits you.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class BansheeRenderer<T extends Banshee> extends MobRenderer<T, BansheeModel<T>> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/banshee.png");
    private static final ResourceLocation EYES = new ResourceLocation(GMM.MOD_ID, "textures/entity/layer/banshee_eyes.png");
    private static final RenderType RING = RenderType.entityTranslucentEmissive(new ResourceLocation(GMM.MOD_ID, "textures/entity/wail.png"));

    /** Ticks from one ring to the next. */
    private static final float RING_INTERVAL = 4.0F;
    private static final int RING_SEGMENTS = 32;
    private static final float RING_ALPHA = 0.75F;
    /** Ticks over which the last rings fade when she runs out of breath. */
    private static final float FADE = 6.0F;
    /** The breath's default length; only the fade depends on it. */
    private static final float WAIL_TICKS = 40.0F;

    public BansheeRenderer(EntityRendererProvider.Context context) {
        super(context, new BansheeModel<>(context.bakeLayer(BansheeModel.LAYER_LOCATION)), 0.3F);
        this.addLayer(new GMMEyesLayer<>(this, EYES));
    }

    @Override
    public ResourceLocation getTextureLocation(T banshee) {
        return TEXTURE;
    }

    @Override
    public void render(T banshee, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        super.render(banshee, yaw, partialTick, poseStack, buffer, packedLight);
        float age = banshee.getWailAge(partialTick);
        if (age > 0.0F) {
            renderWail(banshee, age, poseStack, buffer.getBuffer(RING));
        }
    }

    private void renderWail(T banshee, float age, PoseStack poseStack, VertexConsumer buffer) {
        Vector3f aim = new Vector3f(banshee.getWailAim());
        Vector3f cone = banshee.getWailCone();
        float range = cone.x;
        float widening = (float) Math.tan(Math.min(cone.y, 80.0F) * Mth.DEG_TO_RAD);
        float speed = range / Math.max(1.0F, cone.z);
        // two directions across the aim
        Vector3f side = Math.abs(aim.y) > 0.99F ? new Vector3f(1.0F, 0.0F, 0.0F) : new Vector3f(aim).cross(0.0F, 1.0F, 0.0F).normalize();
        Vector3f up = new Vector3f(side).cross(aim).normalize();
        Vector3f mouth = new Vector3f(aim).mul(banshee.getBbWidth() * 0.6F).add(0.0F, banshee.getEyeHeight(), 0.0F);
        float ending = Mth.clamp((WAIL_TICKS - age) / FADE, 0.0F, 1.0F);

        for (float born = 0.0F; born <= age; born += RING_INTERVAL) {
            float distance = (age - born) * speed;
            if (distance > range) {
                continue;
            }
            float alpha = RING_ALPHA * ending * Mth.clamp((range - distance) / 1.5F, 0.0F, 1.0F);
            // the first ring is the one that hurts
            float strength = born == 0.0F ? 1.0F : 0.6F;
            ring(poseStack.last(), buffer, new Vector3f(aim).mul(distance).add(mouth), side, up,
                    0.12F + distance * widening, 0.1F + 0.05F * distance, alpha * strength);
        }
    }

    /** A flat ring, bright at its rim and fading inward. */
    private static void ring(PoseStack.Pose pose, VertexConsumer buffer, Vector3f center, Vector3f side, Vector3f up,
                             float radius, float width, float alpha) {
        float inner = Math.max(0.0F, radius - width);
        for (int i = 0; i < RING_SEGMENTS; i++) {
            float from = Mth.TWO_PI * i / RING_SEGMENTS;
            float to = Mth.TWO_PI * (i + 1) / RING_SEGMENTS;
            vertex(pose, buffer, center, side, up, from, inner, 0.0F);
            vertex(pose, buffer, center, side, up, from, radius, alpha);
            vertex(pose, buffer, center, side, up, to, radius, alpha);
            vertex(pose, buffer, center, side, up, to, inner, 0.0F);
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vector3f center, Vector3f side, Vector3f up,
                               float angle, float radius, float alpha) {
        float a = Mth.cos(angle) * radius;
        float b = Mth.sin(angle) * radius;
        buffer.vertex(pose.pose(), center.x + side.x * a + up.x * b, center.y + side.y * a + up.y * b, center.z + side.z * a + up.z * b)
                .color(0.82F, 1.0F, 0.96F, alpha).uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }
}
