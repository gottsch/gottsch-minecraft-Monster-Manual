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

import mod.gottsch.forge.gmm.core.entity.monster.Kobold;
import mod.gottsch.forge.gmm.core.entity.monster.canine.DireWolf;
import mod.gottsch.forge.gmm.core.entity.projectile.Rock;
import mod.gottsch.forge.gmm.core.entity.projectile.SlingStone;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the kobold: {@code gradlew runTestGameTestServer}. The enemy is a golem that
 * cannot move or hit back.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class KoboldGameTests {
    private static final String FLOOR = "floor";

    @GameTest(template = FLOOR)
    public static void koboldNeedsTwoFriendsToBeBrave(GameTestHelper helper) {
        Kobold kobold = still(helper, 6, 6);
        still(helper, 4, 6);
        helper.assertTrue(!kobold.isBrave(), "brave with one friend");
        still(helper, 8, 6);
        // its nerve is looked at twice a second
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(kobold.isBrave(), "not brave with two friends");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void koboldHitsHarderBesideAFriend(GameTestHelper helper) {
        IronGolem golem = golem(helper, 6, 6);
        Kobold kobold = still(helper, 5, 6);
        double alone = hit(kobold, golem);
        still(helper, 7, 6);
        double together = hit(kobold, golem);
        helper.assertTrue(Math.abs(alone - 1.0D) < 0.01D && Math.abs(together - 1.5D) < 0.01D, "did " + alone + " alone, " + together + " together");
        helper.assertTrue(kobold.getAttributeValue(Attributes.ATTACK_DAMAGE) == 1.0D, "the bonus stayed on");
        helper.succeed();
    }

    /** The canines share the kobold's Pack Tactics. */
    @GameTest(template = FLOOR)
    public static void wolfHitsHarderBesideAPackMate(GameTestHelper helper) {
        IronGolem golem = golem(helper, 6, 6);
        DireWolf wolf = helper.spawnWithNoFreeWill(GMMTest.DIRE_WOLF.get(), new BlockPos(4, 2, 6));
        double alone = hit(wolf, golem);
        helper.spawnWithNoFreeWill(GMMTest.DIRE_WOLF.get(), new BlockPos(8, 2, 6));
        double together = hit(wolf, golem);
        helper.assertTrue(Math.abs(together / alone - 1.25D) < 0.01D, "did " + alone + " alone, " + together + " together");
        helper.succeed();
    }

    /** Alone against an enemy, it leaves for the two in the far corner, and all three come back. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void loneKoboldFetchesItsFriends(GameTestHelper helper) {
        fence(helper);
        IronGolem golem = golem(helper, 1, 1);
        Kobold runner = armed(helper, 3, 2);
        Kobold first = armed(helper, 11, 10);
        Kobold second = armed(helper, 10, 11);
        BlockPos start = runner.blockPosition();
        runner.setTarget(golem);
        boolean[] ran = {false};
        helper.onEachTick(() -> ran[0] |= runner.blockPosition().distSqr(start) > 4.0D && first.getTarget() == null);
        helper.succeedWhen(() -> {
            helper.assertTrue(ran[0], "it never ran for help");
            helper.assertTrue(first.getTarget() == golem && second.getTarget() == golem, "its friends were not told");
            helper.assertTrue(golem.getLastDamageSource() != null && golem.getLastDamageSource().getDirectEntity() instanceof Kobold,
                    "nobody has come back and struck; the runner is at " + runner.position());
        });
    }

    /** With nobody to fetch it stays out of reach and slings, though it has a pick in its hand. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void loneKoboldSlingsFromAfar(GameTestHelper helper) {
        fence(helper);
        IronGolem golem = golem(helper, 2, 6);
        Kobold kobold = armed(helper, 10, 6);
        kobold.setTarget(golem);
        helper.onEachTick(() -> helper.assertTrue(kobold.distanceTo(golem) > 4.0F, "it closed in alone"));
        helper.succeedWhen(() -> helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 2.0F
                && golem.getLastDamageSource().getDirectEntity() instanceof SlingStone, "no stone has landed"));
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void slingersHangBackAmongFriends(GameTestHelper helper) {
        fence(helper);
        IronGolem golem = golem(helper, 2, 6);
        Kobold slinger = armed(helper, 10, 6);
        slinger.setSlinger(true);
        still(helper, 11, 4);
        still(helper, 11, 8);
        slinger.setTarget(golem);
        helper.onEachTick(() -> helper.assertTrue(slinger.distanceTo(golem) > 4.0F, "the slinger closed in"));
        helper.succeedWhen(() -> {
            helper.assertTrue(slinger.isBrave(), "it is not brave");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "no stone has landed");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void stonesPassThroughKobolds(GameTestHelper helper) {
        IronGolem golem = golem(helper, 10, 6);
        Kobold slinger = still(helper, 2, 6);
        Kobold friend = still(helper, 4, 6);
        SlingStone.sling(GMMTest.SLING_STONE.get(), slinger, golem, slinger.getX(), slinger.getY() + 0.9D, slinger.getZ());
        helper.succeedWhen(() -> {
            helper.assertTrue(friend.getHealth() == friend.getMaxHealth(), "it hit a friend");
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "it has not reached the golem");
        });
    }

    /** The test mod's orcs are all throwers; their rock is drawn with the kobold's stone. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void orcThrowsItsRock(GameTestHelper helper) {
        fence(helper);
        IronGolem golem = golem(helper, 2, 6);
        Mob orc = GMMTest.spawnNaturally(helper.getLevel(), GMMTest.ORC.get(), helper.absoluteVec(new Vec3(10.5D, 2.0D, 6.5D)));
        orc.setTarget(golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.getLastDamageSource() != null
                && golem.getLastDamageSource().getDirectEntity() instanceof Rock, "no rock has landed"));
    }

    @GameTest(template = FLOOR)
    public static void wildKoboldsComeInGroupsAndArmed(GameTestHelper helper) {
        for (int i = 0; i < 20; i++) {
            Kobold kobold = helper.spawnWithNoFreeWill(GMMTest.KOBOLD.get(), new BlockPos(6, 2, 6));
            kobold.finalizeSpawn(helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(kobold.blockPosition()),
                    MobSpawnType.SPAWN_EGG, null, null);
            helper.assertTrue(kobold.isSlinger() == kobold.getMainHandItem().isEmpty(), "wrong hands for slinger " + kobold.isSlinger());
            kobold.discard();
        }
        GMMTest.spawnNaturally(helper.getLevel(), GMMTest.KOBOLD.get(), helper.absoluteVec(new Vec3(6.5D, 2.0D, 6.5D)));
        int count = helper.getLevel().getEntitiesOfClass(Kobold.class, new AABB(helper.absolutePos(new BlockPos(6, 2, 6))).inflate(8.0D)).size();
        helper.assertTrue(count >= 2 && count <= 5, count + " came");
        helper.killAllEntities();
        helper.succeed();
    }

    private static double hit(Mob attacker, IronGolem golem) {
        golem.setHealth(golem.getMaxHealth());
        golem.invulnerableTime = 0;
        attacker.doHurtTarget(golem);
        return golem.getMaxHealth() - golem.getHealth();
    }

    private static IronGolem golem(GameTestHelper helper, int x, int z) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 2, z));
        golem.setNoAi(true);
        return golem;
    }

    private static Kobold still(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(GMMTest.KOBOLD.get(), new BlockPos(x, 2, z));
    }

    private static Kobold armed(GameTestHelper helper, int x, int z) {
        Kobold kobold = helper.spawn(GMMTest.KOBOLD.get(), new BlockPos(x, 2, z));
        kobold.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.WOODEN_PICKAXE));
        return kobold;
    }

    /** Nobody backs off the edge of the floor. */
    private static void fence(GameTestHelper helper) {
        for (int i = 0; i <= 12; i++) {
            for (int y = 2; y <= 3; y++) {
                helper.setBlock(new BlockPos(i, y, 0), Blocks.GLASS);
                helper.setBlock(new BlockPos(i, y, 12), Blocks.GLASS);
                helper.setBlock(new BlockPos(0, y, i), Blocks.GLASS);
                helper.setBlock(new BlockPos(12, y, i), Blocks.GLASS);
            }
        }
    }
}
