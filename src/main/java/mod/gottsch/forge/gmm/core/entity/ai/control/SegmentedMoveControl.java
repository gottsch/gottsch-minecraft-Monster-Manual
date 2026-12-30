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
package mod.gottsch.forge.gmm.core.entity.ai.control;

import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Keeps the head of a segmented mob from walking through its own body: when its body is in the way it
 * turns aside, to the nearest direction that is clear, and follows the body round.
 *
 * <p>Somewhere too narrow to turn round, such as a dead end one block wide, no direction is clear. It
 * hesitates, then squeezes back past itself, or it would never get out.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class SegmentedMoveControl extends MoveControl {
    /** How far ahead it looks, in blocks. */
    private static final double PROBE = 0.6D;
    private static final double UNDERNEATH = 0.6D;
    private static final int TURN_STEP = 15;
    private static final int MAX_TURN = 165;
    /** Ticks with nowhere to go before it squeezes past itself. */
    private static final int PATIENCE = 10;
    private static final int MAX_HOP_TICKS = 30;
    /** It will not turn aside over a drop deeper than this. */
    private static final double MAX_DROP = 3.0D;

    private final SegmentedMonster segmented;
    /** Which way it is going round: 1, -1, or 0 when nothing is in the way. */
    private int side;
    private int trapped;
    /** Where it is climbing onto a block to get round itself, or null. It sees this through once started. */
    @Nullable
    private Vec3 hop;
    private int hopTicks;

    public SegmentedMoveControl(SegmentedMonster mob) {
        super(mob);
        this.segmented = mob;
    }

    @Override
    public void tick() {
        if (this.hop != null && hop()) {
            return;
        }
        // in the air it can no longer turn aside, only spoil its jump
        boolean footing = this.mob.onGround() || this.mob.onClimbable() || this.mob.isInWater();
        if (this.operation == Operation.MOVE_TO && footing && this.segmented.isBodyPlaced() && !steer()) {
            // hesitating
            this.operation = Operation.WAIT;
        }
        super.tick();
    }

    /** Walk up against the block, then jump: from any further off it would come down where it started. */
    private boolean hop() {
        boolean up = this.mob.getY() > this.hop.y - 0.1D;
        if (this.mob.onGround() && up || ++this.hopTicks > MAX_HOP_TICKS) {
            this.hop = null;
            return false;
        }
        this.setWantedPosition(this.hop.x, this.mob.getY(), this.hop.z, this.speedModifier);
        super.tick();
        if (this.mob.onGround() && this.mob.horizontalCollision) {
            this.mob.getJumpControl().jump();
        }
        return true;
    }

    /** Move the wanted position aside if the body is in the way. False to stay put this tick. */
    private boolean steer() {
        Vec3 wanted = new Vec3(this.wantedX - this.mob.getX(), 0.0D, this.wantedZ - this.mob.getZ());
        double distance = wanted.length();
        if (distance < 1.0E-3D) {
            return true;
        }
        if (distance < UNDERNEATH && this.wantedY - this.mob.getY() > 1.25D && !this.mob.onClimbable()) {
            // straight overhead and out of reach, as on the floor above: circling under it only winds up the body
            return false;
        }
        Vec3 direction = wanted.scale(1.0D / distance);
        if (!isBodyAhead(direction, Mth.clamp(distance, 0.2D, PROBE))) {
            this.side = 0;
            this.trapped = Math.max(0, this.trapped - 1);
            return true;
        }
        Path path = this.mob.getNavigation().getPath();
        if (distance < 1.0D && path != null && !path.isDone()) {
            // a step of the path it is as good as at already, such as the middle of the block it is in: not
            // worth going all the way round for
            path.advance();
            return false;
        }
        Vec3 aside = findWayRound(direction);
        if (aside != null) {
            this.trapped = Math.max(0, this.trapped - 1);
            this.wantedX = this.mob.getX() + aside.x;
            this.wantedZ = this.mob.getZ() + aside.z;
            this.wantedY = this.mob.getY();
            if (aside.y > 0.0D) {
                this.hop = new Vec3(this.wantedX, this.mob.getY() + aside.y, this.wantedZ);
                this.hopTicks = 0;
            }
            return true;
        }
        // stays high until it is out, so it does not hesitate at every segment
        this.trapped = Math.min(this.trapped + 1, PATIENCE * 3);
        return this.trapped > PATIENCE;
    }

    /** The clear direction nearest to the wanted one, y being 1 for a block to jump onto. Null if there is none. */
    @Nullable
    private Vec3 findWayRound(Vec3 direction) {
        Vec3 level = findWayRound(direction, false);
        Vec3 found = level != null ? level : findWayRound(direction, true);
        if (found == null) {
            // blocked on that side: start afresh next tick
            this.side = 0;
        }
        return found;
    }

    @Nullable
    private Vec3 findWayRound(Vec3 direction, boolean up) {
        for (int turn = TURN_STEP; turn <= MAX_TURN; turn += TURN_STEP) {
            // once it has started round one side it sticks to that, or it would dither
            for (int way : this.side == 0 ? new int[]{1, -1} : new int[]{this.side}) {
                Vec3 found = tryDirection(direction, turn * way, up);
                if (found != null) {
                    this.side = way;
                    return found;
                }
            }
        }
        return null;
    }

    @Nullable
    private Vec3 tryDirection(Vec3 direction, int degrees, boolean up) {
        Vec3 turned = direction.yRot(degrees * Mth.DEG_TO_RAD);
        if (isBodyAhead(turned, PROBE)) {
            return null;
        }
        AABB there = this.mob.getBoundingBox().deflate(0.02D).move(turned.scale(PROBE));
        if (this.mob.level().noCollision(this.mob, there.move(0.0D, this.mob.getStepHeight(), 0.0D))) {
            return up || this.mob.level().noCollision(this.mob, there.expandTowards(0.0D, -MAX_DROP, 0.0D)) ? null : turned;
        }
        return up && this.mob.level().noCollision(this.mob, there.move(0.0D, 1.0D, 0.0D)) ? turned.add(0.0D, 1.0D, 0.0D) : null;
    }

    /** Going closer to a part of its body it would overlap. Its neck is always close, but behind it. */
    private boolean isBodyAhead(Vec3 direction, double distance) {
        Vec3 here = this.mob.position();
        return this.segmented.isOnBody(here.add(direction.scale(distance)), here);
    }
}
