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

import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Lich;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Phylactery;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Mummy;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.MummyLord;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.GraspingWrapSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Headless checks of the mummy, the mummy lord and the lich: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/29/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class TombGameTests {
    private static final String FLOOR = "floor";

    // --- the mummy -----------------------------------------------------------------------------------

    /** One level, however often it hits, and half the healing. */
    @GameTest(template = FLOOR)
    public static void mummyRotHalvesHealing(GameTestHelper helper) {
        Mummy mummy = helper.spawnWithNoFreeWill(GMMTest.MUMMY.get(), new BlockPos(6, 2, 6));
        IronGolem golem = golem(helper, 8, 6);
        for (int i = 0; i < 3; i++) {
            golem.invulnerableTime = 0;
            helper.assertTrue(mummy.doHurtTarget(golem), "it did not hit");
        }
        helper.assertTrue(golem.getEffect(GMMMobEffects.MUMMY_ROT.get()).getAmplifier() == 0, "the rot built up");
        heals(helper, golem, 4.0F);
        golem.removeEffect(GMMMobEffects.MUMMY_ROT.get());
        heals(helper, golem, 8.0F);
        helper.succeed();
    }

    /** The lord's rot goes to two levels, at which nothing heals; a mummy's blow then does not lessen it. */
    @GameTest(template = FLOOR)
    public static void lordsRotStopsHealing(GameTestHelper helper) {
        MummyLord lord = helper.spawnWithNoFreeWill(GMMTest.MUMMY_LORD.get(), new BlockPos(6, 2, 6));
        Mummy mummy = helper.spawnWithNoFreeWill(GMMTest.MUMMY.get(), new BlockPos(9, 2, 6));
        IronGolem golem = golem(helper, 8, 6);
        for (Mob attacker : List.of(lord, lord, lord, mummy)) {
            golem.invulnerableTime = 0;
            attacker.doHurtTarget(golem);
        }
        helper.assertTrue(golem.getEffect(GMMMobEffects.MUMMY_ROT.get()).getAmplifier() == 1, "it is not at two levels");
        heals(helper, golem, 0.0F);
        helper.succeed();
    }

    /** Half as much again from fire, which clings; the burning itself must not keep it alight. */
    @GameTest(template = FLOOR, timeoutTicks = 260)
    public static void mummyBurnsAndGoesOut(GameTestHelper helper) {
        Mummy mummy = helper.spawnWithNoFreeWill(GMMTest.MUMMY.get(), new BlockPos(6, 2, 6));
        mummy.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        mummy.hurt(mummy.damageSources().inFire(), 4.0F);
        helper.assertTrue(mummy.getHealth() == mummy.getMaxHealth() - 6.0F, "it lost " + (mummy.getMaxHealth() - mummy.getHealth()));
        helper.runAfterDelay(20, () -> helper.assertTrue(mummy.isOnFire(), "it is not alight"));
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(mummy.isAlive() && !mummy.isOnFire(), "it is still burning");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void mummyReachesItsTarget(GameTestHelper helper) {
        Mummy mummy = helper.spawn(GMMTest.MUMMY.get(), new BlockPos(3, 2, 6));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 2, 6));
        mummy.setTarget(pig);
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.hasEffect(GMMMobEffects.MUMMY_ROT.get()) || !pig.isAlive(), "the pig is well");
            mummy.discard();
        });
    }

    // --- the mummy lord ------------------------------------------------------------------------------

    /** Not at once, and two of them, his own; they fall with him. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void lordRaisesMummiesThatFallWithHim(GameTestHelper helper) {
        MummyLord lord = helper.spawn(GMMTest.MUMMY_LORD.get(), new BlockPos(3, 2, 6));
        lord.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        lord.setTarget(golem(helper, 10, 6));
        helper.runAfterDelay(30, () -> helper.assertTrue(lord.isCasting() && lord.getServants().isEmpty(), "he gave no warning"));
        helper.runAfterDelay(70, () -> {
            List<Mob> servants = lord.getServants();
            helper.assertTrue(servants.size() == 2 && servants.stream().allMatch(mob -> mob instanceof Mummy && lord.isAlliedTo(mob)), "he raised " + servants);
            lord.kill();
        });
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(lord.getServants().isEmpty(), "they outlived him");
            helper.succeed();
        });
    }

    /** It hurts the pig and brings it to him, and stops short of whoever is out of reach. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void wrapDragsItsCatch(GameTestHelper helper) {
        MummyLord lord = helper.spawnWithNoFreeWill(GMMTest.MUMMY_LORD.get(), new BlockPos(2, 2, 6));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 2, 6));
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(40.0D);
        pig.setHealth(40.0F);
        double before = pig.distanceTo(lord);
        GMMHurtingProjectile.launch(new GraspingWrapSpell(GMMTest.GRASPING_WRAP.get(), helper.getLevel()), lord, pig);
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.getLastDamageSource() != null && pig.getLastDamageSource().is(GMMDamageTypes.GRASPING_WRAP), "it was not caught");
            helper.assertTrue(pig.distanceTo(lord) < before - 3.0D, "it came " + (before - pig.distanceTo(lord)));
            helper.assertTrue(lord.getHealth() == lord.getMaxHealth(), "it hurt him");
        });
    }

    // --- the lich ------------------------------------------------------------------------------------

    /** Struck down it is a heap that nothing can hurt; then it is up again beside its phylactery. */
    @GameTest(template = FLOOR, timeoutTicks = 500, batch = "gmmLich1")
    public static void lichReformsAtItsPhylactery(GameTestHelper helper) {
        clearTombs(helper);
        Phylactery phylactery = helper.spawn(GMMTest.PHYLACTERY.get(), new BlockPos(10, 2, 10));
        Lich lich = lich(helper, 3, 3);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lich.getPhylactery() == phylactery, "it did not take the one that was there");
            strikeDown(helper, lich);
            helper.assertTrue(lich.isCollapsed() && lich.isAlive(), "it died");
            lich.hurt(lich.damageSources().generic(), 1000.0F);
            helper.assertTrue(lich.isCollapsed() && lich.isAlive(), "the heap was hurt");
        });
        helper.runAfterDelay(200, () -> helper.assertTrue(lich.isCollapsed() && phylactery.isStirring(), "nothing is stirring"));
        helper.runAfterDelay(360, () -> {
            helper.assertTrue(!lich.isCollapsed() && !phylactery.isStirring(), "it is still down");
            helper.assertTrue(lich.getHealth() == lich.getMaxHealth() * 0.5F, "it has " + lich.getHealth());
            helper.assertTrue(lich.distanceTo(phylactery) < 3.5F, "it is " + lich.distanceTo(phylactery) + " away");
            helper.succeed();
        });
    }

    /** Broken while the lich is down, that is the end of it, and there is no second one. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich2")
    public static void breakingPhylacteryEndsFallenLich(GameTestHelper helper) {
        clearTombs(helper);
        Phylactery phylactery = helper.spawn(GMMTest.PHYLACTERY.get(), new BlockPos(10, 2, 10));
        Lich lich = lich(helper, 3, 3);
        helper.runAfterDelay(40, () -> {
            strikeDown(helper, lich);
            helper.assertTrue(lich.isCollapsed(), "it is not down");
            phylactery.hurt(phylactery.damageSources().generic(), 1000.0F);
            helper.assertTrue(!lich.isAlive(), "it lives");
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(lich.isRemoved() && phylacteries(helper).isEmpty(), "something is left");
            helper.succeed();
        });
    }

    /** Broken first, the lich fights on, and the next death is its last. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich3")
    public static void lichWithoutPhylacteryIsMortal(GameTestHelper helper) {
        clearTombs(helper);
        Phylactery phylactery = helper.spawn(GMMTest.PHYLACTERY.get(), new BlockPos(10, 2, 10));
        Lich lich = lich(helper, 3, 3);
        helper.runAfterDelay(40, () -> phylactery.hurt(phylactery.damageSources().generic(), 1000.0F));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(lich.isAlive() && !lich.isBound() && phylacteries(helper).isEmpty(), "it has another");
            strikeDown(helper, lich);
            helper.assertTrue(!lich.isAlive() && !lich.isCollapsed(), "it did not die");
            helper.succeed();
        });
    }

    /** With none about it hides one: behind the wall, out of its sight. /kill takes both. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich4")
    public static void lichHidesItsPhylactery(GameTestHelper helper) {
        clearTombs(helper);
        for (int z = 1; z <= 9; z++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(6, y, z), Blocks.STONE);
            }
        }
        Lich lich = lich(helper, 3, 3);
        helper.runAfterDelay(50, () -> {
            Phylactery phylactery = lich.getPhylactery();
            helper.assertTrue(phylactery != null, "it has none");
            helper.assertTrue(!lich.hasLineOfSight(phylactery), "it is in plain sight at " + helper.relativePos(phylactery.blockPosition()));
            lich.kill();
            helper.assertTrue(!lich.isAlive() && phylactery.isRemoved(), "one of them is left");
            helper.succeed();
        });
    }

    /** Saved, it knows its phylactery; a copy, as a structure makes, does not lay claim to it. */
    @GameTest(template = FLOOR, timeoutTicks = 100, batch = "gmmLich5")
    public static void lichIsSavedButNotCopied(GameTestHelper helper) {
        clearTombs(helper);
        helper.spawn(GMMTest.PHYLACTERY.get(), new BlockPos(10, 2, 10));
        Lich lich = lich(helper, 3, 3);
        helper.runAfterDelay(40, () -> {
            strikeDown(helper, lich);
            CompoundTag tag = lich.saveWithoutId(new CompoundTag());
            Lich loaded = GMMTest.LICH.get().create(helper.getLevel());
            loaded.load(tag);
            helper.assertTrue(loaded.isBound() && loaded.isCollapsed(), "it forgot");
            tag.remove(Entity.UUID_TAG);
            Lich copy = GMMTest.LICH.get().create(helper.getLevel());
            copy.load(tag);
            helper.assertTrue(!copy.isBound() && !copy.isCollapsed(), "the copy took it");
            helper.succeed();
        });
    }

    /** It raises more than one, and does not hold still to be hit. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich6")
    public static void lichRaisesTheDead(GameTestHelper helper) {
        clearTombs(helper);
        helper.spawn(GMMTest.PHYLACTERY.get(), new BlockPos(10, 2, 10));
        Lich lich = helper.spawn(GMMTest.LICH.get(), new BlockPos(3, 2, 6));
        lich.setTarget(golem(helper, 10, 6));
        helper.succeedWhen(() -> {
            helper.assertTrue(lich.getSummoned().size() >= 2, "it raised " + lich.getSummoned().size());
            lich.getSummoned().forEach(Entity::discard);
            lich.discard();
        });
    }

    // --- helpers -------------------------------------------------------------------------------------

    /** Two at its elbow are hurt and slowed by one burst. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich7")
    public static void lichThrowsBackACrowd(GameTestHelper helper) {
        clearTombs(helper);
        IronGolem one = golem(helper, 4, 6);
        IronGolem two = golem(helper, 8, 6);
        Lich lich = helper.spawn(GMMTest.LICH.get(), new BlockPos(6, 2, 6));
        one.setTarget(lich);
        two.setTarget(lich);
        lich.setTarget(one);
        helper.succeedWhen(() -> {
            for (IronGolem golem : List.of(one, two)) {
                helper.assertTrue(golem.getHealth() < golem.getMaxHealth() && golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "not both caught");
            }
        });
    }

    /** It leaves a far target for one that has got close. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich8")
    public static void lichTurnsOnWhoeverIsClose(GameTestHelper helper) {
        clearTombs(helper);
        IronGolem far = golem(helper, 11, 11);
        IronGolem near = golem(helper, 5, 3);
        Lich lich = helper.spawn(GMMTest.LICH.get(), new BlockPos(3, 2, 3));
        near.setTarget(lich);
        lich.setTarget(far);
        helper.succeedWhen(() -> helper.assertTrue(lich.getTarget() == near, "it ignores the one beside it"));
    }

    /** With only a servant to fight, far off, it goes for the one that raised it. */
    @GameTest(template = FLOOR, timeoutTicks = 200, batch = "gmmLich9")
    public static void lichGoesForTheSummoner(GameTestHelper helper) {
        clearTombs(helper);
        IronGolem summoner = golem(helper, 11, 11);
        Mob servant = helper.spawnWithNoFreeWill(GMMTest.MUMMY.get(), new BlockPos(11, 2, 5));
        Ownership.stampOwnership(servant, summoner, OwnershipType.SUMMONED, 0);
        Lich lich = helper.spawn(GMMTest.LICH.get(), new BlockPos(3, 2, 3));
        lich.setTarget(servant);
        helper.succeedWhen(() -> helper.assertTrue(lich.getTarget() == summoner, "it is still after the servant"));
    }

    private static void heals(GameTestHelper helper, IronGolem golem, float expected) {
        golem.setHealth(20.0F);
        golem.heal(8.0F);
        helper.assertTrue(golem.getHealth() == 20.0F + expected, "it healed " + (golem.getHealth() - 20.0F) + ", not " + expected);
    }

    private static void strikeDown(GameTestHelper helper, Lich lich) {
        lich.invulnerableTime = 0;
        lich.hurt(lich.damageSources().magic(), 1000.0F);
    }

    /** A lich takes any free phylactery within 32 blocks, so each of its tests runs alone, with nothing left over from the last. */
    private static void clearTombs(GameTestHelper helper) {
        helper.getLevel().getEntitiesOfClass(Mob.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(80.0D),
                mob -> mob instanceof Lich || mob instanceof Phylactery).forEach(Entity::discard);
    }

    private static Lich lich(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(GMMTest.LICH.get(), new BlockPos(x, 2, z));
    }

    private static List<Phylactery> phylacteries(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Phylactery.class, new AABB(helper.absolutePos(new BlockPos(6, 2, 6))).inflate(7.0D));
    }

    private static IronGolem golem(GameTestHelper helper, int x, int z) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 2, z));
        golem.setNoAi(true);
        return golem;
    }
}
