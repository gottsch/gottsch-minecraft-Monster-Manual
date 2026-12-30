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
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.client.renderer.TendrilRenderer;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Draws Enervation as a square beam from the caster's hand to where it ends: a bright core in a see-through
 * sheath that throbs as it drains. Needs no model layer.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class EnervationRenderer extends SpellRenderer<EnervationSpell> {
    /** Model units to a block: what {@link TendrilRenderer} takes. */
    private static final float UNITS = 16.0F;

    private final ResourceLocation texture = new ResourceLocation(GMM.MOD_ID, "textures/entity/enervation.png");

    public EnervationRenderer(EntityRendererProvider.Context context) {
        super(context, new ResourceLocation(GMM.MOD_ID, "textures/entity/enervation.png"));
    }

    /** The beam can cross the screen while the hand it comes from is off it. */
    @Override
    public boolean shouldRender(EnervationSpell spell, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    protected void draw(EnervationSpell spell, float age, PoseStack poseStack, MultiBufferSource buffer) {
        Vector3f to = spell.getEnd(age - spell.tickCount).subtract(0.0D, spell.getBbHeight() / 2.0D, 0.0D).toVector3f().mul(UNITS);
        float throb = 1.0F + 0.25F * Mth.sin(age * 0.6F);
        TendrilRenderer.render(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(this.texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F,
                new Vector3f(), to, 0.0F, 0.6F, 0.9F, 1, 4, 0.0F, 0.0F, 0.5F, 1.0F);
        TendrilRenderer.render(poseStack, buffer.getBuffer(RenderType.entityTranslucent(this.texture)),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F,
                new Vector3f(), to, 0.0F, 1.3F * throb, 2.2F * throb, 1, 4, 0.5F, 0.0F, 1.0F, 1.0F);
    }
}
