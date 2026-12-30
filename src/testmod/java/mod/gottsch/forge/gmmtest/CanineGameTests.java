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

import mod.gottsch.forge.gmm.core.entity.monster.canine.Hellhound;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the canine family: {@code gradlew runTestGameTestServer}. The targets are iron
 * golems with no AI, which survive long enough and neither move nor fight back.
 *
 * @author Mark Gottschling on 12/25/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class CanineGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CENTER = new BlockPos(6, 2, 6);

    @GameTest(template = FLOOR)
    public static void stats(GameTestHelper helper) {
        checkStats(helper, GMMTest.DIRE_WOLF.get(), 30.0D, 6.0D);
        checkStats(helper, GMMTest.HELLHOUND.get(), 40.0D, 7.0D);
        checkStats(helper, GMMTest.WINTER_WOLF.get(), 44.0D, 6.0D);
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void direWolfPack(GameTestHelper helper) {
        checkPack(helper, GMMTest.DIRE_WOLF.get());
    }

    @GameTest(template = FLOOR)
    public static void hellhoundPack(GameTestHelper helper) {
        checkPack(helper, GMMTest.HELLHOUND.get());
    }

    @GameTest(template = FLOOR)
    public static void winterWolfPack(GameTestHelper helper) {
        checkPack(helper, GMMTest.WINTER_WOLF.get());
    }

    /** Hurt one wolf: its howl must set the other on the attacker. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void howlAlertsPack(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(10, 2, 6));
        Mob hurt = helper.spawn(GMMTest.DIRE_WOLF.get(), new BlockPos(3, 2, 6));
        Mob mate = helper.spawn(GMMTest.DIRE_WOLF.get(), new BlockPos(3, 2, 9));
        // not on the spawn tick: a hurt at tickCount 0 matches HurtByTarget's initial timestamp and is ignored
        helper.runAfterDelay(10, () -> hurt.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F));
        helper.succeedWhen(() -> helper.assertTrue(mate.getTarget() == golem, "pack mate was not alerted"));
    }

    /** A goat's ram makes no other mob angry, but a hellhound hits back. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void hellhoundAnswersGoat(GameTestHelper helper) {
        Goat goat = helper.spawnWithNoFreeWill(EntityType.GOAT, new BlockPos(9, 2, 6));
        Mob hound = helper.spawn(GMMTest.HELLHOUND.get(), new BlockPos(4, 2, 6));
        helper.runAfterDelay(10, () -> hound.hurt(helper.getLevel().damageSources().noAggroMobAttack(goat), 2.0F));
        helper.succeedWhen(() -> helper.assertTrue(goat.getHealth() < goat.getMaxHealth()
                && goat.getLastHurtByMob() == hound, "the hellhound let the goat get away with it"));
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void fireBreathIgnites(GameTestHelper helper) {
        IronGolem golem = breathe(helper, GMMTest.HELLHOUND.get());
        helper.succeedWhen(() -> helper.assertTrue(golem.isOnFire(), "the breath did not ignite its target"));
    }

    /** Nobody burns before the flames have crossed the gap to them. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void fireBreathArrivesWithItsFlames(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 2, 10));
        Hellhound hound = helper.spawn(GMMTest.HELLHOUND.get(), CENTER);
        hound.setTarget(golem);
        int[] began = {-1};
        helper.onEachTick(() -> {
            if (began[0] < 0 && hound.isBreathing()) {
                began[0] = (int) helper.getTick();
            }
            if (golem.isOnFire()) {
                int ticks = (int) helper.getTick() - began[0];
                helper.assertTrue(began[0] >= 0 && ticks >= 6, "it burned " + ticks + " ticks into the breath");
                helper.succeed();
            }
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void frostBreathSlows(GameTestHelper helper) {
        IronGolem golem = breathe(helper, GMMTest.WINTER_WOLF.get());
        helper.succeedWhen(() -> helper.assertTrue(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                && golem.getTicksFrozen() > 0, "the breath did not chill its target"));
    }

    private static IronGolem breathe(GameTestHelper helper, EntityType<? extends Mob> type) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        helper.spawn(type, CENTER).setTarget(golem);
        return golem;
    }

    private static void checkStats(GameTestHelper helper, EntityType<? extends Mob> type, double health, double bite) {
        Mob mob = helper.spawn(type, CENTER);
        helper.assertTrue(mob.getMaxHealth() == health, type + " max health is " + mob.getMaxHealth());
        double damage = mob.getAttributeValue(Attributes.ATTACK_DAMAGE);
        helper.assertTrue(damage == bite, type + " bite is " + damage);
        mob.discard();
    }

    /** A natural spawn brings 1-2 companions, and companions bring none of their own. */
    private static void checkPack(GameTestHelper helper, EntityType<? extends Mob> type) {
        GMMTest.spawnNaturally(helper.getLevel(), type, Vec3.atBottomCenterOf(helper.absolutePos(CENTER)));
        int count = helper.getEntities(type, CENTER, 6.0D).size();
        helper.assertTrue(count == 2 || count == 3, "expected a pack of 2-3, found " + count);
        helper.succeed();
    }
}
