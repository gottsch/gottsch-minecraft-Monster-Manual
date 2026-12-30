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
package mod.gottsch.forge.gmm.core.entity.part;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A place on a victim's body where a small mob can hold on, in blocks from the feet of someone 1.8
 * tall: to the victim's right, up, and forward (negative is the back).
 *
 * <p>Used by both the server's per-tick snap and the renderer, so what is drawn and what can be hit
 * agree. Follows crouching (scaled to the victim's height) and swimming (the body pitches forward
 * about the hips, so its front faces down).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public record BodySocket(float right, float height, float forward) {

    public boolean onBack() {
        return this.forward < 0.0F;
    }

    /** Where the feet of a mob {@code mobHeight} tall go for its middle to be on this socket. */
    public Vec3 position(LivingEntity victim, float mobHeight, float partialTick) {
        float swim = victim.getSwimAmount(partialTick);
        float heightScale = Math.min(1.0F, victim.getBbHeight() / 1.8F);
        float at = Mth.lerp(swim, this.height * heightScale, this.height);

        // pitch the body frame about its middle as the victim goes horizontal
        float pitch = swim * Mth.HALF_PI;
        float along = at - 0.9F;
        float up = along * Mth.cos(pitch) - this.forward * Mth.sin(pitch);
        float ahead = this.forward * Mth.cos(pitch) + along * Mth.sin(pitch);
        float base = Mth.lerp(swim, 0.9F * heightScale, 0.3F);

        float yaw = Mth.rotLerp(partialTick, victim.yBodyRotO, victim.yBodyRot) * Mth.DEG_TO_RAD;
        // Minecraft yaw: forward is (-sin, cos); the victim's right is (-cos, -sin)
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
        double rx = -Mth.cos(yaw), rz = -Mth.sin(yaw);
        Vec3 feet = victim.getPosition(partialTick);
        return new Vec3(feet.x + fx * ahead + rx * this.right,
                feet.y + base + up - mobHeight / 2.0D,
                feet.z + fz * ahead + rz * this.right);
    }
}
