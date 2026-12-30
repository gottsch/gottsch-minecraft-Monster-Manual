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

import mod.gottsch.forge.gmm.core.entity.ai.goal.target.AllyAlertUtil;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;

/**
 * Run for help. While {@code needsHelp} says so and the mob has a target, it breaks off, runs to the
 * nearest ally that is not already with it, and sets that ally and any others there on the target.
 * It remembers the target while its back is turned, so it comes back with them.
 *
 * <p>An ally the target is closer to than the mob is no use: it would have to run past the target.
 * With nobody to run to, the goal does not start and whatever is below it in priority takes over.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FetchPackGoal extends Goal {
    /** Between looks around for someone, and after a run that did not find help enough. */
    private static final int LOOK_INTERVAL = 10;
    private static final int REST = 60;
    /** Longest run, so that an ally it can never quite reach does not keep it running. */
    private static final int MAX_RUN = 200;
    private static final double ARRIVED = 3.0D;

    private final PathfinderMob mob;
    private final TagKey<EntityType<?>> allyTag;
    private final double speedModifier;
    private final BooleanSupplier needsHelp;
    private final DoubleSupplier togetherRange;
    private final DoubleSupplier searchRange;

    private LivingEntity quarry;
    private Mob ally;
    private Path path;
    private int readyAt;
    private int giveUpAt;
    private int repathAt;

    /**
     * @param togetherRange an ally this close is already with the mob, and not worth running to
     * @param searchRange   how far off it knows of allies
     */
    public FetchPackGoal(PathfinderMob mob, TagKey<EntityType<?>> allyTag, double speedModifier, BooleanSupplier needsHelp,
                         DoubleSupplier togetherRange, DoubleSupplier searchRange) {
        this.mob = mob;
        this.allyTag = allyTag;
        this.speedModifier = speedModifier;
        this.needsHelp = needsHelp;
        this.togetherRange = togetherRange;
        this.searchRange = searchRange;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive() || this.mob.tickCount < this.readyAt || !this.needsHelp.getAsBoolean()) {
            return false;
        }
        this.readyAt = this.mob.tickCount + LOOK_INTERVAL;
        double together = this.togetherRange.getAsDouble();
        List<Mob> allies = this.mob.level().getEntitiesOfClass(Mob.class,
                this.mob.getBoundingBox().inflate(this.searchRange.getAsDouble()),
                other -> other != this.mob && other.isAlive() && other.getType().is(this.allyTag)
                        && this.mob.distanceToSqr(other) > together * together
                        && this.mob.distanceToSqr(other) < target.distanceToSqr(other));
        allies.sort(Comparator.comparingDouble(this.mob::distanceToSqr));
        // pathfinding is the dear part: the nearest few will do
        for (Mob other : allies.subList(0, Math.min(3, allies.size()))) {
            Path way = this.mob.getNavigation().createPath(other, 1);
            if (way != null && way.canReach()) {
                this.ally = other;
                this.path = way;
                this.quarry = target;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return this.quarry.isAlive() && this.ally.isAlive() && this.mob.tickCount < this.giveUpAt
                && this.needsHelp.getAsBoolean() && this.mob.distanceToSqr(this.ally) > ARRIVED * ARRIVED;
    }

    @Override
    public void start() {
        this.giveUpAt = this.mob.tickCount + MAX_RUN;
        this.repathAt = this.mob.tickCount + LOOK_INTERVAL;
        this.mob.getNavigation().moveTo(this.path, this.speedModifier);
    }

    @Override
    public void tick() {
        this.mob.getLookControl().setLookAt(this.ally);
        if (this.mob.tickCount >= this.repathAt) {
            this.repathAt = this.mob.tickCount + LOOK_INTERVAL;
            this.mob.getNavigation().moveTo(this.ally, this.speedModifier);
        }
    }

    @Override
    public void stop() {
        this.mob.getNavigation().stop();
        if (this.quarry.isAlive() && this.mob.canAttack(this.quarry)) {
            if (this.mob.getTarget() == null) {
                this.mob.setTarget(this.quarry);
            }
            double reached = Math.max(this.togetherRange.getAsDouble(), ARRIVED) + 2.0D;
            if (this.mob.distanceToSqr(this.ally) <= reached * reached) {
                AllyAlertUtil.alertNearby(this.mob, this.quarry, reached, this.allyTag);
            }
        }
        this.readyAt = this.mob.tickCount + REST;
        this.quarry = null;
        this.ally = null;
        this.path = null;
    }
}
