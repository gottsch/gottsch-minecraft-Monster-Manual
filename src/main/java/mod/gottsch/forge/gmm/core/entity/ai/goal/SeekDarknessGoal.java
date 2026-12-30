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

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

/**
 * Sends a mob running for a darker place. With a target it prefers a spot on another side of that target
 * than the one it is on, by a way that does not lead past it, and moves on to a new spot now and then for as long
 * as {@code wants} says so. The darker the spot the better.
 *
 * <p>Light is what the level says, blocks and sky together. A held torch does not count, as it lights
 * nothing in vanilla: see {@link FleeLightGoal} and {@link CircleHeldLightGoal}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class SeekDarknessGoal extends Goal {
    private static final int LOOK_TICKS = 5;
    /** How far it looks: this many steps, over at most this many places to stand. */
    private static final int STEPS = 15;
    private static final int PLACES = 500;
    /** Paths are the dear part, so only the best few spots get one. */
    private static final int PATHS = 6;
    /** A path can fail for a passing mob, so one miss proves nothing. */
    private static final int MISSES = 2;
    private static final double BERTH = 3.0D;

    private final PathfinderMob mob;
    private final BooleanSupplier wants;
    private final IntSupplier tooBright;
    private final DoubleSupplier speed;
    private final Runnable arrived;
    private final Runnable nowhere;
    private int nextLook;
    private int wait;
    private int misses;
    private boolean running;

    /**
     * @param wants     whether it should be off somewhere dark
     * @param tooBright the light level from which a spot is no use
     * @param arrived   told each time it gets to a spot
     * @param nowhere   told when several searches in a row find no spot it can get to
     */
    public SeekDarknessGoal(PathfinderMob mob, BooleanSupplier wants, IntSupplier tooBright, DoubleSupplier speed,
                            Runnable arrived, Runnable nowhere) {
        this.mob = mob;
        this.wants = wants;
        this.tooBright = tooBright;
        this.speed = speed;
        this.arrived = arrived;
        this.nowhere = nowhere;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    public static int lightAt(Level level, BlockPos pos) {
        return level.getMaxLocalRawBrightness(pos);
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextLook || !this.wants.getAsBoolean()) {
            return false;
        }
        this.nextLook = this.mob.tickCount + LOOK_TICKS;
        return run();
    }

    @Override
    public boolean canContinueToUse() {
        return this.running || this.wants.getAsBoolean();
    }

    @Override
    public void start() {
        this.running = true;
    }

    @Override
    public void stop() {
        this.running = false;
        this.mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (this.running) {
            if (!this.mob.getNavigation().isDone()) {
                return;
            }
            this.running = false;
            if (lightAt(this.mob.level(), this.mob.blockPosition()) < this.tooBright.getAsInt()) {
                this.wait = this.adjustedTickDelay(20 + this.mob.getRandom().nextInt(40));
                this.arrived.run();
            } else {
                this.wait = 0;
            }
        } else if (--this.wait <= 0) {
            this.wait = this.adjustedTickDelay(LOOK_TICKS);
            this.running = run();
        }
    }

    private boolean run() {
        for (BlockPos spot : spots()) {
            Path path = this.mob.getNavigation().createPath(spot, 0);
            if (path != null && path.canReach() && !passesTarget(path)
                    && this.mob.getNavigation().moveTo(path, this.speed.getAsDouble())) {
                this.misses = 0;
                return true;
            }
        }
        if (++this.misses >= MISSES) {
            this.misses = 0;
            this.nowhere.run();
        }
        return false;
    }

    private List<BlockPos> spots() {
        Level level = this.mob.level();
        LivingEntity target = this.mob.getTarget();
        BlockPos home = this.mob.blockPosition();
        record Spot(BlockPos pos, double score) {}
        List<Spot> spots = new ArrayList<>();
        for (BlockPos pos : walkable(level, home)) {
            if (pos.closerThan(home, 2.0D) || !this.mob.isWithinRestriction(pos)) {
                continue;
            }
            int light = lightAt(level, pos);
            if (light >= this.tooBright.getAsInt()) {
                continue;
            }
            // a little chance, so it does not always choose the same one
            double score = this.mob.getRandom().nextDouble() * 2.0D - light - Math.sqrt(pos.distSqr(home)) * (target == null ? 0.6D : 0.25D);
            if (target != null) {
                Vec3 there = Vec3.atBottomCenterOf(pos).subtract(target.position());
                if (there.lengthSqr() < 5.0D * 5.0D) {
                    continue;
                }
                Vec3 here = this.mob.position().subtract(target.position());
                score -= 4.0D * there.multiply(1, 0, 1).normalize().dot(here.multiply(1, 0, 1).normalize());
            }
            spots.add(new Spot(pos, score));
        }
        return spots.stream().sorted(Comparator.comparingDouble(Spot::score).reversed()).limit(PATHS).map(Spot::pos).toList();
    }

    /** Whether it leads closer to the target than the mob already is, and too close. */
    private boolean passesTarget(Path path) {
        LivingEntity target = this.mob.getTarget();
        if (target == null) {
            return false;
        }
        double berth = Math.min(BERTH, this.mob.distanceTo(target) - 0.5D);
        for (int i = 0; berth > 0.0D && i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            if (target.distanceToSqr(node.x + 0.5D, node.y, node.z + 0.5D) < berth * berth) {
                return true;
            }
        }
        return false;
    }

    /**
     * Everywhere it could walk to from here, nearest first. Spots picked at random will not do: in a
     * tunnel nearly all of them are rock, and it would think itself trapped.
     */
    private static Collection<BlockPos> walkable(Level level, BlockPos home) {
        Set<BlockPos> found = new LinkedHashSet<>();
        found.add(home);
        List<BlockPos> edge = List.of(home);
        for (int step = 0; step < STEPS && !edge.isEmpty() && found.size() < PLACES; step++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos from : edge) {
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    BlockPos to = floor(level, from.relative(way));
                    if (to != null && found.add(to)) {
                        next.add(to);
                    }
                }
            }
            edge = next;
        }
        return found;
    }

    /** Somewhere to stand one step on: level, a block up, or a short drop. */
    @Nullable
    private static BlockPos floor(Level level, BlockPos to) {
        if (!open(level, to)) {
            BlockPos up = to.above();
            return open(level, up) && open(level, up.above()) ? up : null;
        }
        if (!open(level, to.above())) {
            return null;
        }
        for (int drop = 0; drop <= 3; drop++) {
            BlockPos pos = to.below(drop);
            if (!open(level, pos)) {
                return null;
            }
            BlockPos under = pos.below();
            if (!level.getBlockState(under).getCollisionShape(level, under).isEmpty()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean open(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty();
    }
}
