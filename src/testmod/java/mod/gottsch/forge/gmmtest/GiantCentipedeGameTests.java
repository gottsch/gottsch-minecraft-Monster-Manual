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

import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCentipede;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the giant centipede: its body, its climb and its bite.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class GiantCentipedeGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CENTER = new BlockPos(6, 2, 6);

    @GameTest(template = FLOOR)
    public static void centipedeStats(GameTestHelper helper) {
        GiantCentipede centipede = helper.spawn(GMMTest.GIANT_CENTIPEDE.get(), CENTER);
        helper.assertTrue(centipede.getMaxHealth() == 20.0F, "max health is " + centipede.getMaxHealth());
        helper.assertTrue(centipede.getAttributeValue(Attributes.ATTACK_DAMAGE) == 3.0D, "wrong bite");
        helper.assertTrue(centipede.getArmorValue() == 3, "armour is " + centipede.getArmorValue());
        helper.succeed();
    }

    /** Laid out straight behind the head at first, evenly spaced, with ids that lead back to each part. */
    @GameTest(template = FLOOR)
    public static void centipedeBodyLaidOut(GameTestHelper helper) {
        GiantCentipede centipede = helper.spawnWithNoFreeWill(GMMTest.GIANT_CENTIPEDE.get(), CENTER);
        helper.runAfterDelay(3, () -> {
            BodySegment[] segments = centipede.getSegments();
            helper.assertTrue(segments.length == 8, "segments: " + segments.length);
            for (int i = 0; i < segments.length; i++) {
                double distance = segments[i].getAnchor(1.0F).distanceTo(centipede.position());
                helper.assertTrue(Math.abs(distance - 0.45D * (i + 1)) < 0.05D, "segment " + i + " is " + distance + " away");
                helper.assertTrue(helper.getLevel().getEntityOrPart(centipede.getId() + i + 1) == segments[i], "segment " + i + " not found by id");
            }
            helper.succeed();
        });
    }

    /** A hit on any segment hurts the mob, and one blast that catches several counts once. */
    @GameTest(template = FLOOR)
    public static void centipedeSharesHealth(GameTestHelper helper) {
        GiantCentipede centipede = helper.spawnWithNoFreeWill(GMMTest.GIANT_CENTIPEDE.get(), CENTER);
        helper.runAfterDelay(3, () -> {
            for (BodySegment segment : centipede.getSegments()) {
                segment.hurt(helper.getLevel().damageSources().magic(), 4.0F);
            }
            helper.assertTrue(centipede.getHealth() == 16.0F, "health is " + centipede.getHealth());
            helper.succeed();
        });
    }

    /** Walk the head round a right angle: the body must go round it too, not across the inside. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void centipedeFollowsCorner(GameTestHelper helper) {
        Vec3 start = helper.absoluteVec(new Vec3(6.5D, 2.0D, 2.5D));
        // helper rotation can turn the structure, so work in the world's own axes from here
        GiantCentipede centipede = helper.spawnWithNoFreeWill(GMMTest.GIANT_CENTIPEDE.get(), new Vec3(6.5D, 2.0D, 2.5D));
        double step = 0.2D;
        int leg = 25; // 5 blocks south, then 2 east
        for (int i = 1; i <= leg + 10; i++) {
            Vec3 at = start.add(step * Math.max(0, i - leg), 0.0D, step * Math.min(i, leg));
            helper.runAtTickTime(i, () -> centipede.setPos(at));
        }
        Vec3 corner = start.add(0.0D, 0.0D, step * leg);
        helper.runAtTickTime(leg + 13, () -> {
            boolean before = false;
            boolean after = false;
            for (BodySegment segment : centipede.getSegments()) {
                Vec3 offset = segment.getAnchor(1.0F).subtract(corner);
                double off = Math.min(Math.abs(offset.x), Math.abs(offset.z));
                helper.assertTrue(off < 0.06D, "a segment cut the corner by " + off);
                before |= offset.z < -0.5D;
                after |= offset.x > 0.5D;
            }
            helper.assertTrue(before && after, "the body is not across the corner");
            helper.succeed();
        });
    }

    /** Partway up a wall the front is vertical, legs to the wall, while the back is still on the floor. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void centipedeBendsUpWall(GameTestHelper helper) {
        // right across the floor, or it may go round and climb the back
        for (int x = 0; x <= 12; x++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
            }
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 7, 11));
        GiantCentipede centipede = helper.spawn(GMMTest.GIANT_CENTIPEDE.get(), new BlockPos(6, 2, 4));
        Vec3 toWall = helper.absoluteVec(new Vec3(6.5D, 2.0D, 10.0D)).subtract(helper.absoluteVec(new Vec3(6.5D, 2.0D, 9.0D)));
        helper.onEachTick(() -> centipede.setTarget(golem));
        helper.succeedWhen(() -> {
            BodySegment[] segments = centipede.getSegments();
            BodySegment first = segments[0];
            BodySegment last = segments[segments.length - 1];
            helper.assertTrue(first.getForward(1.0F).y > 0.95D, "the front never turned vertical");
            helper.assertTrue(first.getUp(1.0F).dot(toWall) < -0.9D, "its legs are not to the wall");
            helper.assertTrue(last.getForward(1.0F).y < 0.1D && last.getUp(1.0F).y > 0.9D, "the back is not on the floor");
        });
    }

    /** Once it is properly on the wall it goes all the way up, with a way round to tempt it off. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void centipedeFinishesClimb(GameTestHelper helper) {
        for (int x = 3; x <= 9; x++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
            }
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 7, 11));
        GiantCentipede centipede = helper.spawn(GMMTest.GIANT_CENTIPEDE.get(), new BlockPos(6, 2, 4));
        double floor = helper.absolutePos(CENTER).getY();
        boolean[] climbed = new boolean[1];
        helper.onEachTick(() -> {
            centipede.setTarget(golem);
            double height = centipede.getY() - floor;
            climbed[0] |= height > 0.5D;
            helper.assertTrue(!climbed[0] || height > 0.4D, "it dropped off the wall");
        });
        helper.succeedWhen(() -> helper.assertTrue(centipede.getY() - floor >= 5.0D, "not on top"));
    }

    /** It gets over the top, and flattens out again there. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void centipedeClimbsOver(GameTestHelper helper) {
        for (int x = 2; x <= 10; x++) {
            for (int z = 7; z <= 11; z++) {
                for (int y = 2; y <= 4; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 5, 11));
        GiantCentipede centipede = helper.spawn(GMMTest.GIANT_CENTIPEDE.get(), new BlockPos(6, 2, 3));
        double top = helper.absolutePos(new BlockPos(6, 5, 6)).getY();
        helper.onEachTick(() -> centipede.setTarget(golem));
        helper.succeedWhen(() -> {
            helper.assertTrue(centipede.getY() >= top && centipede.getWall() == null, "not on top");
            helper.assertTrue(centipede.getHeadUp(1.0F).y > 0.95D && centipede.getSegments()[0].getUp(1.0F).y > 0.95D, "not flat on top");
        });
    }

    @GameTest(template = FLOOR)
    public static void centipedeBitePoisons(GameTestHelper helper) {
        GiantCentipede centipede = helper.spawnWithNoFreeWill(GMMTest.GIANT_CENTIPEDE.get(), CENTER);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        helper.assertTrue(centipede.doHurtTarget(golem), "the bite missed");
        MobEffectInstance poison = golem.getEffect(MobEffects.POISON);
        helper.assertTrue(golem.getHealth() == 97.0F, "health is " + golem.getHealth());
        helper.assertTrue(poison != null && poison.getDuration() == 140 && poison.getAmplifier() == 0, "wrong poison: " + poison);
        helper.assertTrue(!golem.hasEffect(GMMMobEffects.PARALYZED.get()), "a healthy target was paralysed");
        helper.succeed();
    }

    /** Poisoned down to its last heart: rooted and spared, then an ordinary bite again. */
    @GameTest(template = FLOOR)
    public static void centipedeBiteParalyzes(GameTestHelper helper) {
        GiantCentipede centipede = helper.spawnWithNoFreeWill(GMMTest.GIANT_CENTIPEDE.get(), CENTER);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        golem.setHealth(1.0F);
        golem.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
        helper.assertTrue(centipede.doHurtTarget(golem), "the bite missed");
        MobEffectInstance paralyzed = golem.getEffect(GMMMobEffects.PARALYZED.get());
        helper.assertTrue(paralyzed != null && paralyzed.getDuration() == 40, "wrong paralysis: " + paralyzed);
        helper.assertTrue(golem.getHealth() == 1.0F, "the paralysing bite did damage");
        centipede.doHurtTarget(golem);
        helper.assertTrue(golem.isDeadOrDying(), "a paralysed target could not be finished");
        helper.succeed();
    }
}
