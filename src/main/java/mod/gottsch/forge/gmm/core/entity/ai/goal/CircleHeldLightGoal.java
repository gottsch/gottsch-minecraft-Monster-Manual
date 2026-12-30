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
package mod.gottsch.forge.gmm.core.entity.ai.goal;

import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * Keeps a mob out of the light its target is holding, and sends it round to the holder's back, where the
 * light does not reach. Put it above the melee goal: while this runs the mob does not attack, and once it
 * is behind the holder this lets go and the melee goal takes it in.
 *
 * <p>The light is an item in either hand from the given tag, because a held torch lights nothing in
 * vanilla. Only the holder's front half is covered. With its back to a wall, a holder keeps the mob off
 * for good.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class CircleHeldLightGoal extends Goal {
    private static final int REPATH_TICKS = 8;
    private static final float STEP_DEGREES = 45.0F;
    private static final float FRONT_DEGREES = 90.0F;
    /** It goes a little past the edge of the light before it turns in. */
    private static final float DONE_DEGREES = 100.0F;
    private static final double MARGIN = 0.75D;

    private final PathfinderMob mob;
    private final TagKey<Item> lights;
    private final DoubleSupplier range;
    private final BooleanSupplier afraid;
    private final double speed;
    private int repath;

    public CircleHeldLightGoal(PathfinderMob mob, TagKey<Item> lights, DoubleSupplier range, BooleanSupplier afraid, double speed) {
        this.mob = mob;
        this.lights = lights;
        this.range = range;
        this.afraid = afraid;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return holds(this.range.getAsDouble(), FRONT_DEGREES);
    }

    @Override
    public boolean canContinueToUse() {
        return holds(this.range.getAsDouble() + 2.0D * MARGIN, DONE_DEGREES);
    }

    private boolean holds(double reach, float degrees) {
        LivingEntity holder = this.mob.getTarget();
        return holder != null && holder.isAlive() && this.afraid.getAsBoolean()
                && (holder.getMainHandItem().is(this.lights) || holder.getOffhandItem().is(this.lights))
                && this.mob.distanceToSqr(holder) < reach * reach
                && Math.abs(bearing(holder)) < degrees;
    }

    /** Degrees from where the holder is looking round to the mob. */
    private float bearing(LivingEntity holder) {
        Vec3 out = this.mob.position().subtract(holder.position());
        float yaw = (float) (Mth.atan2(out.z, out.x) * Mth.RAD_TO_DEG) - 90.0F;
        return Mth.wrapDegrees(yaw - holder.getYHeadRot());
    }

    @Override
    public void start() {
        this.repath = 0;
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity holder = this.mob.getTarget();
        if (holder == null) {
            return;
        }
        this.mob.getLookControl().setLookAt(holder, 30.0F, 30.0F);
        if (--this.repath > 0) {
            return;
        }
        this.repath = REPATH_TICKS;
        double reach = this.range.getAsDouble();
        // well inside the light: out first, round after
        if (this.mob.distanceToSqr(holder) < reach * reach * 0.4D && backOff(holder)) {
            return;
        }
        float bearing = bearing(holder);
        // dead ahead, half of a swarm goes each way
        float side = Math.abs(bearing) > 5.0F ? Math.signum(bearing) : (this.mob.getId() & 1) == 0 ? 1.0F : -1.0F;
        Vec3 way = Vec3.directionFromRotation(0.0F, holder.getYHeadRot() + bearing + side * STEP_DEGREES);
        Vec3 next = holder.position().add(way.scale(reach + MARGIN));
        if (!this.mob.getNavigation().moveTo(next.x, next.y, next.z, this.speed) && !backOff(holder)) {
            this.mob.getNavigation().stop();
        }
    }

    private boolean backOff(LivingEntity holder) {
        Vec3 away = DefaultRandomPos.getPosAway(this.mob, 6, 3, holder.position());
        return away != null && away.distanceToSqr(holder.position()) > this.mob.distanceToSqr(holder)
                && this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.speed);
    }
}
