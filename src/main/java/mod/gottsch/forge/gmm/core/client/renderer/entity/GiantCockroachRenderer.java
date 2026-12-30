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
import mod.gottsch.forge.gmm.core.client.model.GiantCockroachModel;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCockroach;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantCockroachRenderer<T extends GiantCockroach> extends MobRenderer<T, GiantCockroachModel<T>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/giant_cockroach.png");
    private static final float HALF_LENGTH = 0.4F;

    private final ResourceLocation texture;

    public GiantCockroachRenderer(EntityRendererProvider.Context context) {
        this(context, TEXTURE);
    }

    public GiantCockroachRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context, new GiantCockroachModel<>(context.bakeLayer(GiantCockroachModel.LAYER_LOCATION)), 0.3F);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        return this.texture;
    }

    /** On a wall it stands on its tail: nose up, feet to the wall. */
    @Override
    protected void setupRotations(T mob, PoseStack pose, float ageInTicks, float bodyYaw, float partialTick) {
        float tilt = mob.getClimbTilt(partialTick);
        super.setupRotations(mob, pose, ageInTicks, Mth.rotLerp(tilt, bodyYaw, mob.getWallYaw()), partialTick);
        if (tilt > 0.0F) {
            // in here -z is forward: out to the wall, up by half its length, then tip back
            pose.translate(0.0F, HALF_LENGTH * tilt, -mob.getBbWidth() * 0.5F * tilt);
            pose.mulPose(Axis.XP.rotationDegrees(90.0F * tilt));
        }
    }
}
