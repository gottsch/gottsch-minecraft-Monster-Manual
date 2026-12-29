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
package mod.gottsch.forge.gmm.core.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Short teleports for mobs: finding somewhere safe to land, and going there with a puff at both ends.
 * A landing spot is always solid, free, dry, harmless ground that the mob can see.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public final class BlinkUtil {
    private static final int ESCAPE_TRIES = 24;
    /** Degrees off straight-behind to try, nearest first. */
    private static final int[] BEHIND_ANGLES = {0, 25, -25, 50, -50, 80, -80};

    private BlinkUtil() {
    }

    /** A spot within biting distance behind {@code target}, or null. */
    @Nullable
    public static Vec3 findSpotBehind(LivingEntity mob, LivingEntity target, double range) {
        double gap = (mob.getBbWidth() + target.getBbWidth()) / 2.0D + 0.4D;
        for (int angle : BEHIND_ANGLES) {
            float yaw = (target.getYRot() + 180.0F + angle) * Mth.DEG_TO_RAD;
            Vec3 spot = landingSpot(mob, target.getX() - Mth.sin(yaw) * gap, target.getY(), target.getZ() + Mth.cos(yaw) * gap, range);
            if (spot != null) {
                return spot;
            }
        }
        return null;
    }

    /** A spot at least {@code minGain} blocks farther from {@code threat} than the mob is now, or null. */
    @Nullable
    public static Vec3 findSpotAwayFrom(LivingEntity mob, Vec3 threat, double minGain, double range) {
        double distance = mob.position().distanceTo(threat);
        for (int i = 0; i < ESCAPE_TRIES; i++) {
            double angle = mob.getRandom().nextDouble() * Math.PI * 2.0D;
            double reach = range * (0.6D + mob.getRandom().nextDouble() * 0.4D);
            Vec3 spot = landingSpot(mob, mob.getX() + Math.cos(angle) * reach, mob.getY(), mob.getZ() + Math.sin(angle) * reach, range);
            if (spot != null && spot.distanceTo(threat) >= distance + minGain) {
                return spot;
            }
        }
        return null;
    }

    /** The ground at x, z within two blocks up or down of y, if the mob may land there. */
    @Nullable
    public static Vec3 landingSpot(LivingEntity mob, double x, double y, double z, double range) {
        Level level = mob.level();
        for (int dy : new int[] {0, 1, -1, 2, -2}) {
            BlockPos pos = BlockPos.containing(x, y + dy, z);
            if (!level.hasChunkAt(pos) || WalkNodeEvaluator.getBlockPathTypeStatic(level, pos.mutable()) != BlockPathTypes.WALKABLE) {
                continue;
            }
            Vec3 spot = new Vec3(x, WalkNodeEvaluator.getFloorLevel(level, pos), z);
            if (spot.distanceTo(mob.position()) <= range
                    && level.noCollision(mob, mob.getDimensions(mob.getPose()).makeBoundingBox(spot))
                    && canSee(mob, spot)) {
                return spot;
            }
        }
        return null;
    }

    private static boolean canSee(LivingEntity mob, Vec3 spot) {
        Vec3 eyes = spot.add(0.0D, mob.getEyeHeight(), 0.0D);
        return mob.level().clip(new ClipContext(mob.getEyePosition(), eyes, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, mob)).getType() == HitResult.Type.MISS;
    }

    /** Go there, unless another mod cancels the teleport. {@code rgb} colors the puffs. */
    public static boolean blink(LivingEntity mob, Vec3 spot, int rgb) {
        return blink(mob, spot, rgb, SoundEvents.ENDERMAN_TELEPORT, 0.5F, 1.7F);
    }

    public static boolean blink(LivingEntity mob, Vec3 spot, int rgb, SoundEvent sound, float volume, float pitch) {
        if (!(mob.level() instanceof ServerLevel level) || mob.isPassenger()) {
            return false;
        }
        EntityTeleportEvent event = ForgeEventFactory.onEnderTeleport(mob, spot.x, spot.y, spot.z);
        if (event.isCanceled()) {
            return false;
        }
        puff(level, mob, rgb);
        mob.teleportTo(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        mob.fallDistance = 0.0F;
        if (mob instanceof PathfinderMob walker) {
            walker.getNavigation().stop();
        }
        puff(level, mob, rgb);
        mob.playSound(sound, volume, pitch);
        return true;
    }

    private static void puff(ServerLevel level, LivingEntity mob, int rgb) {
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(rgb).toVector3f(), 1.2F), mob.getX(), mob.getY(0.5D), mob.getZ(),
                24, mob.getBbWidth() * 0.5D, mob.getBbHeight() * 0.4D, mob.getBbWidth() * 0.5D, 0.02D);
    }
}
