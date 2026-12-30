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
import mod.gottsch.forge.gmm.core.client.model.StirgeModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.Stirge;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hangs a roosting stirge upside down and puts an attached one on its victim, beak in. It turns red as it
 * fills.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class StirgeRenderer<T extends Stirge> extends MobRenderer<T, StirgeModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/stirge.png");
    public static final ResourceLocation FED_TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/stirge_fed.png");
    private static final float SHADOW = 0.2F;

    private final ResourceLocation texture;
    private final ResourceLocation fedTexture;

    public StirgeRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE, FED_TEXTURE);
    }

    public StirgeRenderer(EntityRendererProvider.Context context, ResourceLocation texture, ResourceLocation fedTexture) {
        super(context, new StirgeModel<>(context.bakeLayer(StirgeModel.LAYER_LOCATION)), SHADOW);
        this.texture = texture;
        this.fedTexture = fedTexture;
    }

    @Override
    public void render(T stirge, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        // read after render()
        this.shadowRadius = stirge.isAttached() ? 0.0F : SHADOW;
        super.render(stirge, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected void setupRotations(T stirge, PoseStack pose, float bob, float bodyYaw, float partialTick) {
        LivingEntity victim = stirge.isAttached() ? stirge.getVictim() : null;
        if (victim != null) {
            SocketPose.apply(pose, stirge, victim, stirge.bodySocket(), partialTick);
            // out of the body is -z, and it faces in, tail hanging a little
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.mulPose(Axis.XP.rotationDegrees(20.0F));
            pose.translate(0.0F, -StirgeModel.CENTRE_HEIGHT, 0.0F);
            return;
        }
        super.setupRotations(stirge, pose, bob, bodyYaw, partialTick);
        if (stirge.isRoosting()) {
            pose.translate(0.0F, stirge.getBbHeight(), 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T stirge) {
        return stirge.getFullness() >= 0.5F ? this.fedTexture : this.texture;
    }
}
