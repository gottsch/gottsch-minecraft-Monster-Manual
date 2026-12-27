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
package mod.gottsch.forge.gmm.core.entity.monster;

import mod.gottsch.forge.gmm.core.entity.ai.control.SegmentedMoveControl;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import mod.gottsch.forge.gmm.core.entity.part.SegmentChain;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

import javax.annotation.Nullable;

/**
 * Base for a long mob whose body trails after its head: a centipede, and later a snake or a worm. The
 * entity itself is the head, and does all the moving and thinking; the rest is a {@link SegmentChain}
 * of parts that can be hit but share the head's health.
 *
 * <p>The head goes round its own body rather than through it, see {@link SegmentedMoveControl}.
 *
 * <p>A subclass that can cling to something other than the floor overrides {@link #getSurfaceUp()}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public abstract class SegmentedMonster extends GMMMonster {
    protected static final Vec3 FLOOR_UP = new Vec3(0.0D, 1.0D, 0.0D);
    /** How much of the turn toward its new facing the head makes each tick. */
    private static final double HEAD_EASE = 0.35D;

    private final SegmentChain chain;

    private Vec3 headForward = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 headForwardO = headForward;
    private Vec3 headUp = FLOOR_UP;
    private Vec3 headUpO = FLOOR_UP;

    protected SegmentedMonster(EntityType<? extends Monster> entityType, Level level,
                               int count, float width, float height, double headGap, double spacing) {
        super(entityType, level);
        this.chain = new SegmentChain(this, count, width, height, headGap, spacing);
        this.moveControl = new SegmentedMoveControl(this);
        // the parts' ids must follow the head's, on both sides, or a hit on a segment finds nothing
        this.setId(ENTITY_COUNTER.getAndAdd(count + 1) + 1);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        BodySegment[] segments = this.chain.getSegments();
        for (int i = 0; i < segments.length; i++) {
            segments[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return this.chain.getSegments();
    }

    public BodySegment[] getSegments() {
        return this.chain.getSegments();
    }

    /** How far back along the body segment {@code index} is from the head. */
    public double getSegmentDistance(int index) {
        return this.chain.getDistance(index);
    }

    /** False until the first tick, when the body has not been laid out yet. */
    public boolean isBodyPlaced() {
        return this.chain.isPlaced();
    }

    /**
     * Whether the head would overlap the body with its feet at {@code at}.
     *
     * @param from if given, only counts the parts that {@code at} is closer to than {@code from} is
     */
    public boolean isOnBody(Vec3 at, @Nullable Vec3 from) {
        double reach = this.getBbWidth() * this.getBbWidth();
        for (BodySegment segment : this.chain.getSegments()) {
            Vec3 part = segment.getAnchor(1.0F);
            double distance = part.subtract(at).horizontalDistanceSqr();
            if (distance < reach && Math.abs(part.y - at.y) < segment.getBbHeight()
                    && (from == null || distance < part.subtract(from).horizontalDistanceSqr())) {
                return true;
            }
        }
        return false;
    }

    /** The outward normal of the surface the head is on. Not straight up means it is on a wall. */
    protected Vec3 getSurfaceUp() {
        return FLOOR_UP;
    }

    @Override
    public void tick() {
        super.tick();
        boolean first = !this.chain.isPlaced();
        Vec3 heading = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        Vec3 up = this.getSurfaceUp();
        // on a wall it only ever climbs, so the head points up it
        Vec3 forward = Math.abs(up.y) < 0.5D ? FLOOR_UP : heading;

        this.headForwardO = first ? forward : this.headForward;
        this.headUpO = first ? up : this.headUp;
        this.headForward = first ? forward : ease(this.headForward, forward);
        this.headUp = first ? up : ease(this.headUp, up);

        this.chain.tick(this.position(), heading, up);
    }

    private static Vec3 ease(Vec3 from, Vec3 to) {
        Vec3 result = from.lerp(to, HEAD_EASE);
        return result.lengthSqr() < 1.0E-4D ? to : result.normalize();
    }

    public Vec3 getHeadForward(float partialTick) {
        return this.headForwardO.lerp(this.headForward, partialTick);
    }

    public Vec3 getHeadUp(float partialTick) {
        return this.headUpO.lerp(this.headUp, partialTick);
    }

    /** The whole body, so it is still drawn when only the tail is on screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        if (this.chain.isPlaced()) {
            for (BodySegment segment : this.chain.getSegments()) {
                box = box.minmax(segment.getBoundingBox());
            }
        }
        return box;
    }

    /** Vanilla goes by the size of the hitbox, which here is only the head. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double range = 64.0D * getViewScale();
        return distance < range * range;
    }
}
