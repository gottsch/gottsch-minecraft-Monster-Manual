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
package mod.gottsch.forge.gmm.core.entity.monster.vermin;

import mod.gottsch.forge.gmm.core.entity.ai.control.SegmentedNodeEvaluator;
import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;

/**
 * Works out which wall a climbing mob is on, for mobs that turn up it rather than just rising as the
 * vanilla spider does. Server side. The mob syncs what {@link #update} returns, so the client can draw it.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class WallClimb {
    /** Not on a wall. Otherwise the 2D index of the direction the wall is in. */
    public static final byte NO_WALL = -1;
    // a wall is kept this long after losing contact, so it does not flicker
    private static final int HOLD_TICKS = 4;

    private final Mob mob;
    private boolean climbing;
    private int hold;

    public WallClimb(Mob mob) {
        this.mob = mob;
    }

    /** Call once a tick, before {@code super.tick()}; the collision it reads is last tick's. */
    public byte update(byte current) {
        Direction wall = this.mob.horizontalCollision ? this.findWall() : null;
        this.climbing = wall != null;
        if (wall != null) {
            this.hold = HOLD_TICKS;
            return (byte) wall.get2DDataValue();
        }
        return this.mob.onGround() || --this.hold <= 0 ? NO_WALL : current;
    }

    /** Pressed against a wall right now, which is what lifts it. */
    public boolean isClimbing() {
        return this.climbing;
    }

    @Nullable
    public static Direction toDirection(byte wall) {
        return wall == NO_WALL ? null : Direction.from2DDataValue(wall);
    }

    /** The wall it is pressed against; in a corner, the one it is facing. */
    @Nullable
    private Direction findWall() {
        Vec3 heading = Vec3.directionFromRotation(0.0F, this.mob.getYRot());
        Direction best = null;
        double bestDot = -2.0D;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            Vec3 toward = Vec3.atLowerCornerOf(direction.getNormal());
            double dot = toward.dot(heading);
            if (dot > bestDot && !this.mob.level().noCollision(this.mob, this.mob.getBoundingBox().move(toward.scale(0.1D)))) {
                best = direction;
                bestDot = dot;
            }
        }
        return best;
    }

    /**
     * The spider's navigation, but it finishes a climb it has started. The melee goal asks for a new path
     * every few ticks, and on a wall that is usually a walk round the foot of it, so a spider keeps
     * dropping off. Only while it is rising: stopped under an overhang, it may go and look elsewhere.
     */
    public static class Navigation extends WallClimberNavigation {
        private static final double CENTERED = 0.05D;

        private final BooleanSupplier climbing;

        /** Built inside the mob's constructor, so {@code climbing} must not be read until later. */
        public Navigation(Mob mob, Level level, BooleanSupplier climbing) {
            super(mob, level);
            this.climbing = climbing;
        }

        @Override
        protected PathFinder createPathFinder(int maxVisitedNodes) {
            if (!(this.mob instanceof SegmentedMonster)) {
                return super.createPathFinder(maxVisitedNodes);
            }
            this.nodeEvaluator = new SegmentedNodeEvaluator();
            this.nodeEvaluator.setCanPassDoors(true);
            return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
        }

        /**
         * Counts a step as taken once it stands in the middle of it. For a mob between 0.75 and 1 wide, vanilla's
         * own check there comes down to rounding, and at 0.95 it fails: the mob has arrived, so it stops, and its
         * path never moves on. A spawn egg puts a mob in just that place.
         */
        @Override
        protected void followThePath() {
            Vec3 step = this.path.getNextEntityPos(this.mob);
            if (Math.abs(step.x - this.mob.getX()) < CENTERED && Math.abs(step.z - this.mob.getZ()) < CENTERED
                    && Math.abs(step.y - this.mob.getY()) < 1.0D) {
                this.path.advance();
                if (this.path.isDone()) {
                    return;
                }
            }
            super.followThePath();
        }

        @Override
        public boolean moveTo(@Nullable Path path, double speed) {
            // with no path in hand, the climber's tick heads straight for the target, up the wall
            if (this.isDone() && this.climbing.getAsBoolean() && this.mob.getY() > this.mob.yo) {
                return true;
            }
            return super.moveTo(path, speed);
        }
    }
}
