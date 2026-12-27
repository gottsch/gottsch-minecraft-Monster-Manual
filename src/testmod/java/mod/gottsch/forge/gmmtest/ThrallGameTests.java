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

import mod.gottsch.forge.gmm.core.entity.ai.goal.target.ThrallAttackOrderGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.thrall.ThrallFollowOwnerGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.thrall.ThrallGuardGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.thrall.ThrallStayGoal;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.ownership.ThrallOrder;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Husk;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Headless checks that a thrall is still one after its chunk or world has been reloaded. A Hellhound keeps
 * its ownership in its own save data, a Pig in the capability, and a Pig never runs off to fight a mob of
 * the test next door.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class ThrallGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CENTER = new BlockPos(6, 2, 6);
    private static final BlockPos POST = new BlockPos(2, 2, 3);

    @GameTest(template = FLOOR)
    public static void gmmThrallSurvivesReload(GameTestHelper helper) {
        survivesReload(helper, GMMTest.HELLHOUND.get());
    }

    @GameTest(template = FLOOR)
    public static void vanillaThrallSurvivesReload(GameTestHelper helper) {
        survivesReload(helper, EntityType.PIG);
    }

    private static void survivesReload(GameTestHelper helper, EntityType<? extends Mob> type) {
        Husk owner = owner(helper, CENTER);
        for (ThrallOrder order : new ThrallOrder[]{ThrallOrder.FOLLOW, ThrallOrder.STAY, ThrallOrder.GUARD}) {
            Mob thrall = helper.spawn(type, CENTER);
            Ownership.enthrall(thrall, owner);
            BlockPos post = helper.absolutePos(POST);
            if (order == ThrallOrder.GUARD) {
                Ownership.issueGuardOrder(thrall, post);
            } else {
                Ownership.issueOrder(thrall, order);
            }
            // twice: what the first reload put back must not be doubled by the second
            Mob reloaded = reload(helper, reload(helper, thrall));
            assertGoals(helper, reloaded, 1);
            helper.assertTrue(Ownership.of(reloaded).getOwnershipType() == OwnershipType.THRALL && Ownership.isOwnedBy(reloaded, owner), "no longer its owner's thrall");
            helper.assertTrue(Ownership.of(reloaded).getThrallOrder() == order, order + " became " + Ownership.of(reloaded).getThrallOrder());
            helper.assertTrue(order != ThrallOrder.GUARD || post.equals(Ownership.of(reloaded).getGuardPos()), "it guards " + Ownership.of(reloaded).getGuardPos());
            reloaded.discard();
        }
        helper.succeed();
    }

    /** Not only the goals: it goes back to its owner. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void reloadedThrallFollows(GameTestHelper helper) {
        Husk owner = owner(helper, new BlockPos(1, 2, 1));
        Mob thrall = helper.spawn(EntityType.PIG, new BlockPos(11, 2, 11));
        Ownership.enthrall(thrall, owner);
        Mob reloaded = reload(helper, thrall);
        helper.succeedWhen(() -> helper.assertTrue(reloaded.distanceTo(owner) < 5.0F, "it is " + reloaded.distanceTo(owner) + " away"));
    }

    /** Targets are not saved, so an order to attack has nothing left to attack, and must not leave it idle for good. */
    @GameTest(template = FLOOR)
    public static void attackOrderEndsOnReload(GameTestHelper helper) {
        Husk owner = owner(helper, CENTER);
        Mob thrall = helper.spawn(EntityType.PIG, CENTER);
        Ownership.enthrall(thrall, owner);
        Ownership.issueAttackOrder(thrall, helper.spawnWithNoFreeWill(EntityType.PIG, POST));
        Mob reloaded = reload(helper, thrall);
        helper.assertTrue(Ownership.of(reloaded).getThrallOrder() == ThrallOrder.FOLLOW, "its order is " + Ownership.of(reloaded).getThrallOrder());
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void enthrallingTwiceAddsGoalsOnce(GameTestHelper helper) {
        Husk owner = owner(helper, CENTER);
        for (EntityType<? extends Mob> type : List.of(GMMTest.HELLHOUND.get(), EntityType.PIG)) {
            Mob thrall = helper.spawn(type, CENTER);
            Ownership.enthrall(thrall, owner);
            Ownership.enthrall(thrall, owner(helper, POST));
            assertGoals(helper, thrall, 1);

            // enthralled before it is added to the level, as a structure or group spawn may do
            Mob early = type.create(helper.getLevel());
            early.moveTo(thrall.position());
            Ownership.enthrall(early, owner);
            helper.getLevel().addFreshEntity(early);
            assertGoals(helper, early, 1);
            thrall.discard();
            early.discard();
        }
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void othersGainNoThrallGoals(GameTestHelper helper) {
        Husk owner = owner(helper, CENTER);
        for (EntityType<? extends Mob> type : List.of(GMMTest.HELLHOUND.get(), EntityType.PIG)) {
            Mob wild = reload(helper, helper.spawn(type, CENTER));
            assertGoals(helper, wild, 0);
            wild.discard();
            Mob summoned = helper.spawn(type, CENTER);
            Ownership.stampOwnership(summoned, owner, OwnershipType.SUMMONED, 600);
            summoned = reload(helper, summoned);
            assertGoals(helper, summoned, 0);
            summoned.discard();
        }
        helper.succeed();
    }

    /** What unloading its chunk and loading it again does to a mob. */
    private static Mob reload(GameTestHelper helper, Mob mob) {
        CompoundTag tag = new CompoundTag();
        helper.assertTrue(mob.save(tag), "it would not save");
        mob.discard();
        return (Mob) EntityType.loadEntityRecursive(tag, helper.getLevel(), entity -> {
            helper.assertTrue(helper.getLevel().addFreshEntity(entity), "it would not load");
            return entity;
        });
    }

    private static void assertGoals(GameTestHelper helper, Mob mob, int expected) {
        assertGoal(helper, mob.goalSelector, ThrallStayGoal.class, expected);
        assertGoal(helper, mob.goalSelector, ThrallGuardGoal.class, expected);
        assertGoal(helper, mob.goalSelector, ThrallFollowOwnerGoal.class, expected);
        assertGoal(helper, mob.targetSelector, ThrallAttackOrderGoal.class, expected);
    }

    private static void assertGoal(GameTestHelper helper, GoalSelector selector, Class<? extends Goal> type, int expected) {
        long count = selector.getAvailableGoals().stream().filter(goal -> type.isInstance(goal.getGoal())).count();
        helper.assertTrue(count == expected, count + " of " + type.getSimpleName() + ", not " + expected);
    }

    private static Husk owner(GameTestHelper helper, BlockPos at) {
        Husk owner = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        owner.setNoAi(true);
        return owner;
    }
}
