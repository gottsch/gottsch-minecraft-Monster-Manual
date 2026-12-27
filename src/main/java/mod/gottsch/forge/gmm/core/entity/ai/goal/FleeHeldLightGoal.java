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
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * Sends an idle mob scurrying from anyone who comes near with a light from the given item tag in either
 * hand, whichever way they are looking, a player in Creative included. Only while it has no target: a mob
 * on the hunt is {@link CircleHeldLightGoal}'s business.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class FleeHeldLightGoal extends Goal {
    private static final int LOOK_TICKS = 5;
    /** It runs this much further than the light reaches, so it does not stop right on the edge. */
    private static final double MARGIN = 2.0D;

    private final PathfinderMob mob;
    private final TagKey<Item> lights;
    private final DoubleSupplier range;
    private final BooleanSupplier afraid;
    private final double speed;
    @Nullable
    private LivingEntity holder;
    private int nextLook;

    public FleeHeldLightGoal(PathfinderMob mob, TagKey<Item> lights, DoubleSupplier range, BooleanSupplier afraid, double speed) {
        this.mob = mob;
        this.lights = lights;
        this.range = range;
        this.afraid = afraid;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.mob.getTarget() != null || this.mob.tickCount < this.nextLook) {
            return false;
        }
        this.nextLook = this.mob.tickCount + LOOK_TICKS;
        if (!this.afraid.getAsBoolean()) {
            return false;
        }
        double reach = this.range.getAsDouble();
        this.holder = this.mob.level().getNearestEntity(
                this.mob.level().getEntitiesOfClass(LivingEntity.class, this.mob.getBoundingBox().inflate(reach),
                        entity -> entity != this.mob && EntitySelector.NO_SPECTATORS.test(entity) && holdsLight(entity)
                                && this.mob.distanceToSqr(entity) < reach * reach),
                TargetingConditions.forNonCombat().ignoreLineOfSight().ignoreInvisibilityTesting(),
                this.mob, this.mob.getX(), this.mob.getY(), this.mob.getZ());
        return this.holder != null && run();
    }

    @Override
    public boolean canContinueToUse() {
        double reach = this.range.getAsDouble() + MARGIN;
        return this.holder != null && this.holder.isAlive() && this.mob.getTarget() == null && holdsLight(this.holder)
                && this.mob.distanceToSqr(this.holder) < reach * reach
                && (!this.mob.getNavigation().isDone() || run());
    }

    @Override
    public void stop() {
        this.holder = null;
        this.mob.getNavigation().stop();
    }

    private boolean holdsLight(LivingEntity entity) {
        return entity.getMainHandItem().is(this.lights) || entity.getOffhandItem().is(this.lights);
    }

    private boolean run() {
        Vec3 away = DefaultRandomPos.getPosAway(this.mob, 10, 4, this.holder.position());
        return away != null && away.distanceToSqr(this.holder.position()) > this.mob.distanceToSqr(this.holder)
                && this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.speed);
    }
}
