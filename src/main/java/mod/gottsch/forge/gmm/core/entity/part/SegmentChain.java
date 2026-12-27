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
package mod.gottsch.forge.gmm.core.entity.part;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A body that follows its head. The head leaves a trail of where it has been, and each
 * {@link BodySegment} sits a fixed distance back along that trail, so the body goes round the corner
 * the head went round, and up the wall it went up, rather than cutting across.
 *
 * <p>Each point of the trail remembers which way was "up" there, the normal of the surface the head
 * was on, so a segment can lie against a wall. Between two points it is blended, which is what bends
 * the body at the foot and the top of a climb.
 *
 * <p>Runs on both sides, each from its own copy of the head's position: nothing is synced. The
 * server's segments are the ones that are hit, the client's are the ones that are drawn and aimed at.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class SegmentChain {
    /**
     * The head must get this far from the last point before another is laid. Without it, a head
     * jostling on the spot would lay trail without going anywhere and reel its own body in.
     */
    private static final double POINT_SPACING = 0.25D;
    /** Up and back down within this, sideways, is a hop on the spot. */
    private static final double HOP_WIDTH = 0.35D;
    /** Trail kept past the tail, for the body to slide back along when a hop is taken back. */
    private static final double SLACK = 4.0D;
    /** Further than this in one tick is a teleport, not a step. */
    private static final double TELEPORT_DISTANCE = 4.0D;
    /** How much of the turn toward its new facing a segment makes each tick. */
    private static final double TURN_EASE = 0.5D;
    private static final double EPSILON = 1.0E-4D;

    private record Point(Vec3 pos, Vec3 up) {
    }

    private final BodySegment[] segments;
    private final double headGap;
    private final double spacing;
    private final double length;

    // newest first; the head's current position is not in it
    private final List<Point> trail = new ArrayList<>();
    private Point head;

    /**
     * @param headGap distance from the head's centre to the first segment's
     * @param spacing distance between one segment's centre and the next
     */
    public SegmentChain(Mob parent, int count, float width, float height, double headGap, double spacing) {
        this.segments = new BodySegment[count];
        for (int i = 0; i < count; i++) {
            this.segments[i] = new BodySegment(parent, width, height);
        }
        this.headGap = headGap;
        this.spacing = spacing;
        // half a spacing past the last segment, for its facing
        this.length = headGap + spacing * count;
    }

    public BodySegment[] getSegments() {
        return segments;
    }

    /** How far back along the body segment {@code index} is from the head. */
    public double getDistance(int index) {
        return headGap + spacing * index;
    }

    /** False until the first tick, when the segments have not been placed anywhere yet. */
    public boolean isPlaced() {
        return head != null;
    }

    /**
     * @param pos     the head's position
     * @param heading the way the head faces, horizontal; the body is laid out opposite it when there is
     *                no trail to follow
     * @param up      the normal of the surface the head is on
     */
    public void tick(Vec3 pos, Vec3 heading, Vec3 up) {
        boolean snap = head == null || head.pos.distanceToSqr(pos) > TELEPORT_DISTANCE * TELEPORT_DISTANCE;
        head = new Point(pos, up);
        if (snap) {
            trail.clear();
            trail.add(new Point(pos.subtract(heading.scale(length)), up));
        } else if (takeBackHop(pos)) {
            // nothing to lay: it is back where it was
        } else if (trail.get(0).pos.distanceToSqr(pos) >= POINT_SPACING * POINT_SPACING) {
            trail.add(0, head);
            trim();
        }

        for (int i = 0; i < segments.length; i++) {
            BodySegment segment = segments[i];
            double distance = getDistance(i);
            Point at = sample(distance);
            Vec3 ahead = sample(distance - spacing * 0.5D).pos;
            Vec3 behind = sample(distance + spacing * 0.5D).pos;

            Vec3 forward = unit(ahead.subtract(behind), snap ? heading : segment.getForward(1.0F));
            if (!snap) {
                forward = unit(segment.getForward(1.0F).lerp(forward, TURN_EASE), forward);
            }
            Vec3 segmentUp = perpendicular(at.up, forward);
            if (segmentUp == null) {
                // pointing straight along "up", as when dropping off a ledge: keep the back where it was
                segmentUp = perpendicular(segment.getUp(1.0F), forward);
            }
            if (segmentUp == null) {
                segmentUp = unit(perpendicular(heading, forward), at.up);
            }
            if (!snap) {
                segmentUp = unit(segment.getUp(1.0F).lerp(segmentUp, TURN_EASE), segmentUp);
            }
            segment.place(at.pos, forward, segmentUp, snap);
        }
    }

    /**
     * A head that goes up and comes down again in the same place has gone nowhere. Drop that part of the
     * trail, or every hop would reel in the body, until it is all in a heap under the head.
     */
    private boolean takeBackHop(Vec3 pos) {
        double back = 0.0D;
        for (int i = 1; i < trail.size() && back <= SLACK; i++) {
            Vec3 at = trail.get(i).pos;
            if (trail.get(i - 1).pos.subtract(pos).horizontalDistance() > HOP_WIDTH || at.subtract(pos).horizontalDistance() > HOP_WIDTH) {
                return false;
            }
            back += at.distanceTo(trail.get(i - 1).pos);
            if (at.distanceTo(pos) < POINT_SPACING && trail.get(0).pos.y - pos.y > POINT_SPACING * 0.5D) {
                trail.subList(0, i).clear();
                return true;
            }
        }
        return false;
    }

    /** The point {@code distance} back from the head, running straight on past the end of the trail. */
    private Point sample(double distance) {
        Point from = head;
        Vec3 direction = Vec3.ZERO;
        for (Point to : trail) {
            double step = from.pos.distanceTo(to.pos);
            if (step > EPSILON) {
                if (distance <= step) {
                    double t = distance / step;
                    return new Point(from.pos.lerp(to.pos, t), unit(from.up.lerp(to.up, t), to.up));
                }
                direction = to.pos.subtract(from.pos).scale(1.0D / step);
                distance -= step;
            }
            from = to;
        }
        return new Point(from.pos.add(direction.scale(distance)), from.up);
    }

    /** Drop the points beyond the first one the tail no longer reaches. */
    private void trim() {
        double total = 0.0D;
        Vec3 from = head.pos;
        for (int i = 0; i < trail.size(); i++) {
            total += from.distanceTo(trail.get(i).pos);
            from = trail.get(i).pos;
            if (total > length + SLACK) {
                trail.subList(i + 1, trail.size()).clear();
                return;
            }
        }
    }

    /** The part of {@code vector} at right angles to {@code axis}, or null if there is next to none. */
    private static Vec3 perpendicular(Vec3 vector, Vec3 axis) {
        Vec3 result = vector.subtract(axis.scale(vector.dot(axis)));
        return result.lengthSqr() < 0.01D ? null : result.normalize();
    }

    private static Vec3 unit(Vec3 vector, Vec3 fallback) {
        return vector == null || vector.lengthSqr() < EPSILON ? fallback : vector.normalize();
    }
}
