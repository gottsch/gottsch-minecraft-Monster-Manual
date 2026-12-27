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

import mod.gottsch.forge.gmm.core.entity.monster.mage.BrownMage;
import mod.gottsch.forge.gmm.core.entity.projectile.MagicMissileSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the mage family and its spells: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class MageGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos MAGE = new BlockPos(3, 2, 6);
    private static final BlockPos TARGET = new BlockPos(9, 2, 6);
    /** Half way through the Brown Mage's 80-tick charge. */
    private static final int MID_CHARGE = 40;

    @GameTest(template = FLOOR)
    public static void brownMageStats(GameTestHelper helper) {
        BrownMage mage = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), MAGE);
        helper.assertTrue(mage.getMaxHealth() == 16.0F, "max health is " + mage.getMaxHealth());
        helper.assertTrue(mage.getAttributeValue(Attributes.ATTACK_DAMAGE) == 2.0D, "wrong strike damage");
        helper.succeed();
    }

    /** One cast lands all three darts, 2 damage each, though two of them leave 30 degrees off line. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void magicMissileLandsEveryDart(GameTestHelper helper) {
        IronGolem golem = target(helper);
        BrownMage mage = castingMage(helper, golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 6.0F,
                "the volley has done " + (golem.getMaxHealth() - golem.getHealth()) + "; mage at " + mage.position()
                        + ", casting " + mage.isCasting() + ", target " + mage.getTarget() + ", hurt by " + mage.getLastHurtByMob()
                        + "; golem at " + golem.position() + ", hurt by " + golem.getLastDamageSource()));
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void coverStopsMagicMissile(GameTestHelper helper) {
        IronGolem golem = target(helper);
        golem.setNoAi(true);     // jostled into the wall it would suffocate, which is not a dart
        for (int y = 2; y <= 6; y++) {
            for (int z = 2; z <= 10; z++) {
                helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
            }
        }
        BrownMage mage = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), MAGE);
        MagicMissileSpell.cast(GMMTest.MAGIC_MISSILE.get(), mage, golem);
        helper.assertEntityPresent(GMMTest.MAGIC_MISSILE.get());
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth(), "a dart got past the wall, or something else did it: " + golem.getLastDamageSource() + " by "
                    + (golem.getLastDamageSource() == null ? null : golem.getLastDamageSource().getEntity()) + ", my mage is " + mage);
            helper.assertEntityNotPresent(GMMTest.MAGIC_MISSILE.get());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void meleeHitBreaksSpell(GameTestHelper helper) {
        IronGolem golem = target(helper);
        BrownMage mage = castingMage(helper, golem);
        helper.runAfterDelay(MID_CHARGE, () -> {
            helper.assertTrue(mage.isCasting(), "the mage was not charging");
            mage.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
            helper.assertTrue(!mage.isCasting(), "the blow did not break the spell");
        });
        // unbroken, the volley would have landed by now; broken, the next is not cast before 160
        helper.runAfterDelay(140, () -> {
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth(), "the broken spell was cast anyway");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void arrowDoesNotBreakSpell(GameTestHelper helper) {
        IronGolem golem = target(helper);
        BrownMage mage = castingMage(helper, golem);
        helper.runAfterDelay(MID_CHARGE, () -> {
            helper.assertTrue(mage.isCasting(), "the mage was not charging");
            DamageSource arrow = helper.getLevel().damageSources().arrow(new Arrow(helper.getLevel(), golem), golem);
            helper.assertTrue(mage.hurt(arrow, 1.0F), "the arrow did no damage");
            helper.assertTrue(mage.isCasting(), "an arrow broke the spell");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void magesSpareEachOther(GameTestHelper helper) {
        BrownMage caster = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), MAGE);
        BrownMage friend = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), TARGET);
        helper.assertTrue(!caster.canAttack(friend), "a mage may target another");
        MagicMissileSpell.cast(GMMTest.MAGIC_MISSILE.get(), caster, friend);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(friend.getHealth() == friend.getMaxHealth(), "a dart hit a fellow mage");
            helper.succeed();
        });
    }

    private static IronGolem target(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, TARGET);
    }

    /** Penned in on three sides: free to back away, it would walk off the floor and lose its target. */
    private static BrownMage castingMage(GameTestHelper helper, LivingEntity target) {
        for (int y = 2; y <= 3; y++) {
            helper.setBlock(new BlockPos(MAGE.getX() - 1, y, MAGE.getZ()), Blocks.STONE);
            helper.setBlock(new BlockPos(MAGE.getX(), y, MAGE.getZ() - 1), Blocks.STONE);
            helper.setBlock(new BlockPos(MAGE.getX(), y, MAGE.getZ() + 1), Blocks.STONE);
        }
        BrownMage mage = helper.spawn(GMMTest.BROWN_MAGE.get(), MAGE);
        mage.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);     // the pen has an open side
        mage.delaySummon(10000);     // these tests are about the spell
        mage.setTarget(target);
        return mage;
    }
}
