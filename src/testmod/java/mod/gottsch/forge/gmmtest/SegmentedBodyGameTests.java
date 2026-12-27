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
package mod.gottsch.forge.gmmtest;

import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks that a segmented mob goes round its own body, and is not trapped by it.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class SegmentedBodyGameTests {
    private static final String FLOOR = "floor";

    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void crawlerTurnsRoundItself(GameTestHelper helper) {
        turnsRoundItself(helper, GMMTest.CARRION_CRAWLER.get());
    }

    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void centipedeTurnsRoundItself(GameTestHelper helper) {
        turnsRoundItself(helper, GMMTest.GIANT_CENTIPEDE.get());
    }

    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void crawlerLeavesDeadEnd(GameTestHelper helper) {
        leavesDeadEnd(helper, GMMTest.CARRION_CRAWLER.get());
    }

    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void centipedeLeavesDeadEnd(GameTestHelper helper) {
        leavesDeadEnd(helper, GMMTest.GIANT_CENTIPEDE.get());
    }

    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void crawlerStaysAtTarget(GameTestHelper helper) {
        staysAtTarget(helper, GMMTest.CARRION_CRAWLER.get(), 3.2D);
    }

    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void centipedeStaysAtTarget(GameTestHelper helper) {
        staysAtTarget(helper, GMMTest.GIANT_CENTIPEDE.get(), 2.2D);
    }

    /** Once it has reached its target it keeps at it, rather than going off round its own body. */
    private static void staysAtTarget(GameTestHelper helper, EntityType<? extends SegmentedMonster> type, double near) {
        Husk husk = husk(helper, new BlockPos(6, 2, 10));
        husk.setInvulnerable(true);
        SegmentedMonster mob = helper.spawn(type, new BlockPos(5, 2, 6));
        int[] arrived = {-1};
        helper.onEachTick(() -> {
            mob.setTarget(husk);
            int now = (int) helper.getTick();
            double distance = mob.distanceTo(husk);
            if (arrived[0] < 0) {
                arrived[0] = distance < near * 0.8D ? now : -1;
                return;
            }
            helper.assertTrue(distance < near, "it went off to " + distance + " away, " + (now - arrived[0]) + " ticks after it arrived");
            if (now - arrived[0] >= 150) {
                helper.succeed();
            }
        });
    }

    /** Its target is straight behind its tail: it must come round, never through its own body. */
    private static void turnsRoundItself(GameTestHelper helper, EntityType<? extends SegmentedMonster> type) {
        Husk husk = husk(helper, new BlockPos(6, 2, 1));
        SegmentedMonster mob = helper.spawn(type, new BlockPos(6, 2, 9));
        helper.onEachTick(() -> {
            mob.setTarget(husk);
            if (!mob.isBodyPlaced()) {
                return;
            }
            BodySegment[] segments = mob.getSegments();
            // the first two follow the head so closely that they are always near it
            for (int i = 2; i < segments.length; i++) {
                Vec3 offset = segments[i].getAnchor(1.0F).subtract(mob.position());
                if (Math.abs(offset.y) < mob.getBbHeight() * 0.5F) {
                    helper.assertTrue(offset.horizontalDistance() > mob.getBbWidth() * 0.75D,
                            "tick " + helper.getTick() + ": its head is " + offset.horizontalDistance() + " from segment " + i);
                }
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is " + mob.distanceTo(husk) + " away"));
    }

    /** Head first in a dead end one block wide and high, with its target behind it. */
    private static void leavesDeadEnd(GameTestHelper helper, EntityType<? extends SegmentedMonster> type) {
        for (int x = 5; x <= 7; x++) {
            for (int z = 3; z <= 12; z++) {
                helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
                if (x != 6 || z >= 11) {
                    helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
                }
            }
        }
        Husk husk = husk(helper, new BlockPos(6, 2, 1));
        SegmentedMonster mob = helper.spawn(type, new BlockPos(6, 2, 10));
        helper.onEachTick(() -> mob.setTarget(husk));
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is " + mob.distanceTo(husk) + " away"));
    }

    /** Hopping on the spot goes nowhere, so it must not reel the body in. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void hoppingLeavesBodyAlone(GameTestHelper helper) {
        SegmentedMonster mob = helper.spawn(GMMTest.CARRION_CRAWLER.get(), new BlockPos(6, 2, 9));
        mob.goalSelector.removeAllGoals(goal -> true);
        BodySegment tail = mob.getSegments()[mob.getSegments().length - 1];
        helper.onEachTick(() -> {
            if (mob.onGround() && helper.getTick() > 5) {
                mob.setDeltaMovement(0.0D, 0.42D, 0.0D);
            }
        });
        helper.runAfterDelay(150, () -> {
            double length = tail.getAnchor(1.0F).subtract(mob.position()).horizontalDistance();
            helper.assertTrue(length > mob.getSegmentDistance(mob.getSegments().length - 1) - 1.5D, "its tail has been pulled to " + length);
            helper.succeed();
        });
    }

    /** Walled in with its target behind it, and the only way round itself up onto a block. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void crawlerClimbsOutOfNook(GameTestHelper helper) {
        for (int z = 1; z <= 12; z++) {
            for (int y = 2; y <= 4; y++) {
                helper.setBlock(new BlockPos(5, y, z), Blocks.STONE);
                if (z >= 11) {
                    helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
                }
            }
            for (int x = 7; x <= 9; x++) {
                helper.setBlock(new BlockPos(x, 2, z), Blocks.DIRT);
            }
        }
        Husk husk = husk(helper, new BlockPos(6, 2, 1));
        SegmentedMonster mob = helper.spawn(GMMTest.CARRION_CRAWLER.get(), new BlockPos(6, 2, 10));
        helper.onEachTick(() -> {
            mob.setTarget(husk);
            if (mob.isBodyPlaced()) {
                helper.assertTrue(countFolds(mob) < 3, "it has folded up at tick " + helper.getTick());
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is " + mob.distanceTo(husk) + " away"));
    }

    /** Segments much closer to the next than they should be. A few are in any sharp turn; many are a heap. */
    private static int countFolds(SegmentedMonster mob) {
        BodySegment[] segments = mob.getSegments();
        double spacing = mob.getSegmentDistance(1) - mob.getSegmentDistance(0);
        int folds = 0;
        for (int i = 1; i < segments.length; i++) {
            if (segments[i].getAnchor(1.0F).distanceTo(segments[i - 1].getAnchor(1.0F)) < spacing * 0.6D) {
                folds++;
            }
        }
        return folds;
    }

    private static Husk husk(GameTestHelper helper, BlockPos pos) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, pos);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        return husk;
    }

    /** Standing still with someone walking circles round it, its head stays on its neck. */
    @GameTest(template = "floor", timeoutTicks = 160)
    public static void centipedeHeadStaysOnItsNeck(GameTestHelper helper) {
        headStaysOnItsNeck(helper, GMMTest.GIANT_CENTIPEDE.get());
    }

    @GameTest(template = "floor", timeoutTicks = 160)
    public static void crawlerHeadStaysOnItsNeck(GameTestHelper helper) {
        headStaysOnItsNeck(helper, GMMTest.CARRION_CRAWLER.get());
    }

    private static void headStaysOnItsNeck(GameTestHelper helper, EntityType<? extends SegmentedMonster> type) {
        SegmentedMonster mob = helper.spawnWithNoFreeWill(type, new BlockPos(6, 2, 6));
        double[] worst = new double[1];
        helper.onEachTick(() -> {
            if (!mob.isBodyPlaced()) {
                return;
            }
            double angle = helper.getTick() * 0.08D;
            mob.getLookControl().setLookAt(mob.getX() + Math.sin(angle) * 4.0D, mob.getEyeY(), mob.getZ() + Math.cos(angle) * 4.0D, 30.0F, 30.0F);
            // what is drawn: the head's own facing, and how far the skull is turned on top of that
            Vec3 neck = mob.getSegments()[0].getForward(1.0F);
            worst[0] = Math.max(worst[0], Math.toDegrees(Math.acos(Math.min(1.0D, mob.getHeadForward(1.0F).dot(neck)))));
            worst[0] = Math.max(worst[0], Mth.degreesDifferenceAbs(mob.yHeadRot,
                    (float) Math.toDegrees(Math.atan2(neck.z, neck.x)) - 90.0F));
        });
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(worst[0] > 30.0D, "it never looked round, " + worst[0]);
            helper.assertTrue(worst[0] < 65.0D, "its head turned " + worst[0] + " degrees from its neck");
            helper.succeed();
        });
    }

    /** Someone beside its tail: it comes round to face them, and only then bites. */
    @GameTest(template = "floor", timeoutTicks = 400)
    public static void centipedeTurnsToBite(GameTestHelper helper) {
        turnsToAttack(helper, GMMTest.GIANT_CENTIPEDE.get());
    }

    @GameTest(template = "floor", timeoutTicks = 400)
    public static void crawlerTurnsToAttack(GameTestHelper helper) {
        turnsToAttack(helper, GMMTest.CARRION_CRAWLER.get());
    }

    private static void turnsToAttack(GameTestHelper helper, EntityType<? extends SegmentedMonster> type) {
        SegmentedMonster mob = helper.spawn(type, new BlockPos(6, 2, 7));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 2, 5));
        helper.onEachTick(() -> {
            mob.setTarget(husk);
            if (husk.getHealth() < husk.getMaxHealth()) {
                Vec3 neck = mob.getSegments()[0].getForward(1.0F).multiply(1.0D, 0.0D, 1.0D).normalize();
                Vec3 toward = husk.position().subtract(mob.position()).multiply(1.0D, 0.0D, 1.0D).normalize();
                double off = Math.toDegrees(Math.acos(Math.max(-1.0D, Math.min(1.0D, neck.dot(toward)))));
                helper.assertTrue(off < 100.0D, "it attacked " + off + " degrees off its front");
                helper.succeed();
            }
        });
    }
}
