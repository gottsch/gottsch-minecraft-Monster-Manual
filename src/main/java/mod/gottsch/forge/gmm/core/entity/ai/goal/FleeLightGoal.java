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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.Predicate;

/**
 * Sends a mob scurrying from the nearest entity that counts as a light, whichever way that is facing: one
 * that is holding a light ({@link #holding}), a player in Creative included, or one that is a light itself.
 *
 * <p>{@code afraid} says when it applies. Leave a mob on the hunt to {@link CircleHeldLightGoal} by having
 * it say no while there is a target.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class FleeLightGoal extends Goal {
    private static final int LOOK_TICKS = 5;
    private static final int TRIES = 3;
    /** It runs this much further than the light reaches, so it does not stop right on the edge. */
    private static final double MARGIN = 2.0D;

    private final PathfinderMob mob;
    private final Predicate<Entity> isLight;
    private final DoubleSupplier range;
    private final BooleanSupplier afraid;
    private final double speed;
    @Nullable
    private Entity light;
    private int nextLook;

    public FleeLightGoal(PathfinderMob mob, Predicate<Entity> isLight, DoubleSupplier range, BooleanSupplier afraid, double speed) {
        this.mob = mob;
        this.isLight = isLight;
        this.range = range;
        this.afraid = afraid;
        this.speed = speed;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    /** Anyone with an item from the tag in either hand. */
    public static Predicate<Entity> holding(TagKey<Item> lights) {
        return entity -> entity instanceof LivingEntity holder
                && (holder.getMainHandItem().is(lights) || holder.getOffhandItem().is(lights));
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextLook) {
            return false;
        }
        this.nextLook = this.mob.tickCount + LOOK_TICKS;
        if (!this.afraid.getAsBoolean()) {
            return false;
        }
        double reach = this.range.getAsDouble();
        this.light = this.mob.level().getEntities(this.mob, this.mob.getBoundingBox().inflate(reach),
                        entity -> entity.isAlive() && EntitySelector.NO_SPECTATORS.test(entity) && this.isLight.test(entity)
                                && this.mob.distanceToSqr(entity) < reach * reach)
                .stream().min(Comparator.comparingDouble(this.mob::distanceToSqr)).orElse(null);
        return this.light != null && run();
    }

    @Override
    public boolean canContinueToUse() {
        double reach = this.range.getAsDouble() + MARGIN;
        return this.light != null && this.light.isAlive() && this.afraid.getAsBoolean() && this.isLight.test(this.light)
                && this.mob.distanceToSqr(this.light) < reach * reach
                && (!this.mob.getNavigation().isDone() || run());
    }

    @Override
    public void stop() {
        this.light = null;
        this.mob.getNavigation().stop();
    }

    private boolean run() {
        for (int i = 0; i < TRIES; i++) {
            Vec3 away = DefaultRandomPos.getPosAway(this.mob, 10, 4, this.light.position());
            if (away != null && away.distanceToSqr(this.light.position()) > this.mob.distanceToSqr(this.light)
                    && this.mob.getNavigation().moveTo(away.x, away.y, away.z, this.speed)) {
                return true;
            }
        }
        return false;
    }
}
