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
import mod.gottsch.forge.gmm.core.client.renderer.TendrilRenderer;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import mod.gottsch.forge.gmm.core.entity.projectile.GraspingWrapSpell;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A twist of bandage from the caster's hand to wherever its end has got to, and a knot at the end.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class GraspingWrapRenderer extends SpellRenderer<GraspingWrapSpell> {
    /** Model units to a block: what {@link TendrilRenderer} takes. */
    private static final float UNITS = 16.0F;
    private static final ResourceLocation TEXTURE = new ResourceLocation(GMM.MOD_ID, "textures/entity/grasping_wrap.png");

    public GraspingWrapRenderer(EntityRendererProvider.Context context) {
        super(context, TEXTURE);
    }

    /** The bandage can cross the screen while its end is off it. */
    @Override
    public boolean shouldRender(GraspingWrapSpell spell, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    protected void draw(GraspingWrapSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        VertexConsumer vertices = buffer.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float partialTick = age - spell.tickCount;
        if (spell.getOwner() instanceof LivingEntity owner) {
            Vec3 middle = spell.getPosition(partialTick).add(0.0D, spell.getBbHeight() / 2.0D, 0.0D);
            Vec3 hand = owner instanceof ICastingMob caster && caster.getCastingPoint() != null ? caster.getCastingPoint() : owner.getEyePosition();
            Vector3f to = hand.subtract(middle).toVector3f().mul(UNITS);
            float length = to.length() / UNITS;
            tube(poseStack, vertices, new Vector3f(), to, Mth.sin(age * 1.3F) * 2.0F, 1.0F, 0.7F, 8, length);
        }
        Vector3f nose = spell.getHeading().toVector3f().mul(3.0F);
        tube(poseStack, vertices, new Vector3f(nose).negate(), nose, 0.0F, 2.2F, 1.2F, 1, 0.5F);
    }

    private static void tube(PoseStack poseStack, VertexConsumer vertices, Vector3f from, Vector3f to, float sag,
                             float startRadius, float endRadius, int segments, float repeats) {
        TendrilRenderer.render(poseStack, vertices, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.9F, 0.9F, 0.9F, 1.0F,
                from, to, sag, startRadius, endRadius, segments, 4, 0.0F, 0.0F, 1.0F, Math.max(0.5F, repeats));
    }
}
