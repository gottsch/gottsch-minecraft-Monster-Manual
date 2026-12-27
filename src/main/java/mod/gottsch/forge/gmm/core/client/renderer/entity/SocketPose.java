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
import mod.gottsch.forge.gmm.core.entity.part.BodySocket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a mob where it holds on to its victim. It goes by the victim's interpolated position: the two
 * tick in arbitrary order, so its own would lag a frame behind.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public final class SocketPose {
    private SocketPose() {}

    /**
     * For {@code setupRotations}, in place of the vanilla turn. Leaves the pose at the middle of the
     * mob's box, with -z the victim's forward, or its backward when the socket is on the back: out of the
     * body either way.
     */
    public static void apply(PoseStack pose, LivingEntity mob, LivingEntity victim, BodySocket socket, float partialTick) {
        Vec3 at = socket.position(victim, mob.getBbHeight(), partialTick);
        pose.translate(at.x - Mth.lerp(partialTick, mob.xo, mob.getX()),
                at.y - Mth.lerp(partialTick, mob.yo, mob.getY()) + mob.getBbHeight() / 2.0D,
                at.z - Mth.lerp(partialTick, mob.zo, mob.getZ()));
        float bodyYaw = Mth.rotLerp(partialTick, victim.yBodyRotO, victim.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        // as the victim swims, the body frame tips forward (up toward -z, the victim's forward)
        pose.mulPose(Axis.XP.rotationDegrees(-90.0F * victim.getSwimAmount(partialTick)));
        if (socket.onBack()) {
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        }
    }
}
