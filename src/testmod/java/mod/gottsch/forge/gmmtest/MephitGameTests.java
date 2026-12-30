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
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MudMephit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Headless checks of the mud mephit and of a mage summoning one:
 * {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class MephitGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos NEAR = new BlockPos(3, 2, 6);
    private static final BlockPos FAR = new BlockPos(9, 2, 6);

    /** Its breath slows whoever it catches (Slowness III) and does no damage at all. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void mudBreathSlowsWithoutHurting(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 6));
        MudMephit mephit = helper.spawn(GMMTest.MUD_MEPHIT.get(), NEAR);
        mephit.setTarget(husk);
        helper.succeedWhen(() -> {
            helper.assertTrue(slowness(husk) == 2, "slowness is " + slowness(husk));
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the breath did damage");
        });
    }

    /** It gets up to something no walker could reach, and claws it. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void mephitFliesToItsTarget(GameTestHelper helper) {
        for (int y = 2; y <= 4; y++) {
            helper.setBlock(new BlockPos(9, y, 6), Blocks.STONE);
        }
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(9, 5, 6));
        MudMephit mephit = helper.spawn(GMMTest.MUD_MEPHIT.get(), NEAR);
        mephit.setTarget(husk);
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(),
                "it has not clawed its target: at " + mephit.position() + ", target " + mephit.getTarget() + ", husk at " + husk.position()));
    }

    @GameTest(template = FLOOR)
    public static void deathBurstSlowsOthersOnly(GameTestHelper helper) {
        MudMephit mephit = helper.spawnWithNoFreeWill(GMMTest.MUD_MEPHIT.get(), new BlockPos(6, 2, 6));
        MudMephit friend = helper.spawnWithNoFreeWill(GMMTest.MUD_MEPHIT.get(), new BlockPos(5, 2, 6));
        Husk near = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(7, 2, 6));
        Husk far = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(11, 2, 6));
        mephit.hurt(helper.getLevel().damageSources().mobAttack(near), 1000.0F);
        helper.assertTrue(slowness(near) == 1, "the burst missed: slowness " + slowness(near));
        helper.assertTrue(slowness(friend) < 0, "it slowed another mephit");
        helper.assertTrue(slowness(far) < 0, "it reached too far");
        helper.succeed();
    }

    /** The first cast of a fight summons one mephit, which takes up the fight; the next is a spell. */
    @GameTest(template = FLOOR, timeoutTicks = 320)
    public static void mageSummonsOneMephit(GameTestHelper helper) {
        BrownMage mage = rootedMage(helper);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FAR);
        mage.setTarget(golem);
        boolean[] missile = {false};
        helper.onEachTick(() -> {
            missile[0] |= !helper.getLevel().getEntities(GMMTest.MAGIC_MISSILE.get(), dart -> dart.getOwner() == mage).isEmpty();
            helper.assertTrue(mage.getSummoned().size() <= 1, "it has more than one");
        });
        helper.succeedWhen(() -> {
            List<Mob> summoned = mage.getSummoned();
            helper.assertTrue(summoned.size() == 1, "nothing summoned: " + state(mage));
            helper.assertTrue(summoned.get(0) instanceof MudMephit mephit && mephit.getTarget() == golem, "it is not in the fight");
            helper.assertTrue(!mage.canAttack(summoned.get(0)) && !summoned.get(0).canAttack(mage), "they may turn on each other");
            helper.assertTrue(missile[0], "the mage has not gone back to its spells: " + state(mage));
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void mephitGoesWithItsMage(GameTestHelper helper) {
        BrownMage mage = rootedMage(helper);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FAR);
        mage.setTarget(golem);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(mage.getSummoned().size() == 1, "nothing summoned: " + state(mage));
            Mob mephit = mage.getSummoned().get(0);
            mage.hurt(helper.getLevel().damageSources().mobAttack(golem), 1000.0F);
            helper.assertTrue(mephit.isRemoved(), "it outlived its mage");
            helper.succeed();
        });
    }

    /** Killing the mephit at once does not get the mage a new one, not even by reloading the world. */
    @GameTest(template = FLOOR, timeoutTicks = 420)
    public static void mageWaitsToSummonAgain(GameTestHelper helper) {
        BrownMage mage = rootedMage(helper);
        mage.setTarget(helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, FAR));
        int[] summons = {0};
        helper.onEachTick(() -> mage.getSummoned().forEach(mephit -> {
            summons[0]++;
            mephit.kill();
        }));
        helper.runAfterDelay(400, () -> {
            helper.assertTrue(summons[0] == 1, "it summoned " + summons[0] + " times");
            int left = mage.saveWithoutId(new CompoundTag()).getInt("SummonCooldown");
            helper.assertTrue(left > 2000 && left < 2400, "the saved wait is " + left);
            helper.succeed();
        });
    }

    private static String state(BrownMage mage) {
        return "age " + mage.tickCount + ", health " + mage.getHealth() + ", target " + mage.getTarget() + ", casting " + mage.isCasting()
                + ", hurt by " + mage.getLastHurtByMob() + ", sees " + (mage.getTarget() != null && mage.hasLineOfSight(mage.getTarget()))
                + ", at " + mage.position() + ", goals " + mage.goalSelector.getRunningGoals().map(goal -> goal.getGoal().getClass().getSimpleName()).toList();
    }

    /** -1 when not slowed, else the effect's amplifier. */
    private static int slowness(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return effect == null ? -1 : effect.getAmplifier();
    }

    /** Rooted to the spot: left to back off, it can end up off the floor with no sight of its target. */
    private static BrownMage rootedMage(GameTestHelper helper) {
        BrownMage mage = helper.spawn(GMMTest.BROWN_MAGE.get(), NEAR);
        mage.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        return mage;
    }
}
