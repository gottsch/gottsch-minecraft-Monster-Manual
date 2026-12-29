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
import mod.gottsch.forge.gmm.core.effect.SkullfireEffect;
import mod.gottsch.forge.gmm.core.entity.monster.Flameskull;
import mod.gottsch.forge.gmm.core.entity.projectile.SkullfireSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Checks of the Flameskull: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class FlameskullGameTests {
    private static final String FLOOR = "floor";

    private static Flameskull skull(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(GMMTest.FLAMESKULL.get(), new BlockPos(x, 2, z));
    }

    /** Taken away when the test is over, or it would fly off into another. */
    private static void succeedAndRemove(GameTestHelper helper, Flameskull skull, Runnable checks) {
        helper.succeedWhen(() -> {
            checks.run();
            skull.discard();
        });
    }

    private static void kill(Flameskull skull) {
        skull.hurt(skull.damageSources().generic(), 100.0F);
        skull.invulnerableTime = 0;
    }

    /** From where a spawn egg puts it, it finds, spits at and burns its target. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void flameskullSpitsAtItsTarget(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        Flameskull skull = GMMTest.FLAMESKULL.get().spawn(helper.getLevel(), helper.absolutePos(new BlockPos(3, 2, 6)), MobSpawnType.SPAWN_EGG);
        skull.setTarget(golem);
        boolean[] cast = {false};
        double[] moved = {0.0D};
        Vec3 start = skull.position();
        helper.onEachTick(() -> {
            golem.setHealth(golem.getMaxHealth());
            cast[0] |= skull.isCasting();
            moved[0] = Math.max(moved[0], skull.position().distanceTo(start));
        });
        succeedAndRemove(helper, skull, () -> {
            helper.assertTrue(golem.getLastDamageSource() != null && golem.getLastDamageSource().is(GMMDamageTypes.SKULLFIRE_SPELL), "not hit by skullfire");
            helper.assertTrue(cast[0], "it gave no warning");
            helper.assertTrue(moved[0] > 1.0D, "it only moved " + moved[0]);
        });
    }

    /** It flares for a second, then hits hard. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void flameskullDashesIntoItsTarget(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        Flameskull skull = helper.spawn(GMMTest.FLAMESKULL.get(), new BlockPos(3, 2, 6));
        skull.setTarget(golem);
        int[] gathered = {0};
        helper.onEachTick(() -> {
            if (skull.isGathering()) {
                gathered[0]++;
            }
            if (!skull.isDashing()) {
                golem.setHealth(golem.getMaxHealth());
                golem.invulnerableTime = 0;
            }
        });
        succeedAndRemove(helper, skull, () -> {
            helper.assertTrue(golem.getLastDamageSource() != null && golem.getLastDamageSource().getDirectEntity() == skull, "it has not dashed into it");
            helper.assertTrue(gathered[0] >= 20, "only " + gathered[0] + " ticks of warning");
        });
    }

    /** A target that steps aside is missed; the wall behind it is not, and the skull drops, dazed, then gets up. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void flameskullDazedByWall(GameTestHelper helper) {
        for (int z = 1; z <= 11; z++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(11, y, z), Blocks.STONE);
                helper.setBlock(new BlockPos(1, y, z), Blocks.STONE);
            }
        }
        for (int x = 1; x <= 11; x++) {
            for (int y = 2; y <= 6; y++) {
                helper.setBlock(new BlockPos(x, y, 1), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
            }
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(8, 2, 6));
        Flameskull skull = helper.spawn(GMMTest.FLAMESKULL.get(), new BlockPos(3, 2, 6));
        skull.setTarget(golem);
        boolean[] seen = {false, false};
        helper.onEachTick(() -> {
            golem.setHealth(golem.getMaxHealth());
            if (skull.isDashing() && !seen[0]) {
                // out of the way, whichever way it came
                Vec3 side = skull.getDeltaMovement().cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize().scale(2.5D);
                golem.teleportTo(golem.getX() + side.x, golem.getY(), golem.getZ() + side.z);
                seen[0] = true;
            }
            seen[1] |= skull.isDazed() && skull.onGround();
        });
        succeedAndRemove(helper, skull, () -> {
            helper.assertTrue(seen[1], "it was not dazed on the floor");
            helper.assertTrue(!skull.isDazed() && !skull.onGround(), "it has not got up");
        });
    }

    /** Struck, it turns on whoever struck it, and keeps moving round it. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void flameskullFightsBack(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        Flameskull skull = helper.spawn(GMMTest.FLAMESKULL.get(), new BlockPos(4, 3, 6));
        double[] moved = {0.0D};
        Vec3 start = skull.position();
        helper.onEachTick(() -> {
            golem.setHealth(golem.getMaxHealth());
            moved[0] = Math.max(moved[0], skull.position().distanceTo(start));
        });
        helper.runAfterDelay(20, () -> skull.hurt(skull.damageSources().mobAttack(golem), 1.0F));
        helper.runAfterDelay(30, () -> helper.assertTrue(skull.getTarget() == golem, "its target is " + skull.getTarget()));
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(skull.getTarget() == golem, "it lost interest");
            helper.assertTrue(moved[0] > 1.5D, "it hangs still");
            skull.discard();
            helper.succeed();
        });
    }

    /** It falls instead of dying, lies there, and lights itself again. */
    @GameTest(template = FLOOR, timeoutTicks = 260)
    public static void flameskullRekindles(GameTestHelper helper) {
        Flameskull skull = helper.spawn(GMMTest.FLAMESKULL.get(), new BlockPos(6, 4, 6));
        helper.runAfterDelay(2, () -> {
            kill(skull);
            helper.assertTrue(skull.isAlive() && skull.isFallen() && skull.getHealth() == 6.0F, "it did not fall");
        });
        helper.runAfterDelay(60, () -> helper.assertTrue(skull.isFallen() && skull.onGround(), "it is not lying on the floor"));
        helper.runAfterDelay(150, () -> helper.assertTrue(skull.isFallen(), "it lit itself too soon"));
        helper.runAfterDelay(170, () -> {
            helper.assertTrue(skull.isAlive() && !skull.isFallen(), "it did not light itself");
            helper.assertTrue(skull.getHealth() == 12.0F, "it has " + skull.getHealth());
            skull.discard();
            helper.succeed();
        });
    }

    /** Break the bare skull and it stays dead, and only then pays out. */
    @GameTest(template = FLOOR, timeoutTicks = 260)
    public static void brokenSkullStaysDead(GameTestHelper helper) {
        Flameskull skull = skull(helper, 6, 6);
        kill(skull);
        helper.runAfterDelay(15, () -> {
            helper.assertTrue(skull.isFallen(), "it did not fall");
            kill(skull);
            helper.assertTrue(skull.isDeadOrDying(), "it survived");
        });
        helper.runAfterDelay(220, () -> {
            helper.assertEntityNotPresent(GMMTest.FLAMESKULL.get());
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void waterDousesFallenSkull(GameTestHelper helper) {
        Flameskull inWater = skull(helper, 3, 3);
        Flameskull snowballed = skull(helper, 3, 9);
        Flameskull splashed = skull(helper, 9, 3);
        Flameskull dry = skull(helper, 9, 9);
        for (Flameskull skull : new Flameskull[]{inWater, snowballed, splashed, dry}) {
            kill(skull);
        }
        helper.runAfterDelay(15, () -> {
            helper.setBlock(new BlockPos(3, 2, 3), Blocks.WATER);
            Snowball snowball = new Snowball(helper.getLevel(), snowballed.getX(), snowballed.getY() + 2.0D, snowballed.getZ());
            snowball.setDeltaMovement(0.0D, -0.5D, 0.0D);
            helper.getLevel().addFreshEntity(snowball);
            ThrownPotion potion = new ThrownPotion(helper.getLevel(), splashed.getX(), splashed.getY() + 2.0D, splashed.getZ());
            potion.setItem(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.WATER));
            potion.setDeltaMovement(0.0D, -0.5D, 0.0D);
            helper.getLevel().addFreshEntity(potion);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(inWater.isDeadOrDying(), "a bucket of water did not douse it");
            helper.assertTrue(snowballed.isDeadOrDying(), "a snowball did not douse it");
            helper.assertTrue(splashed.isDeadOrDying(), "a splash water bottle did not douse it");
            helper.assertTrue(dry.isAlive() && dry.isFallen(), "the dry one went too");
            helper.succeed();
        });
    }

    /** /kill and the void leave nothing to light again. */
    @GameTest(template = FLOOR)
    public static void killCommandEndsFlameskull(GameTestHelper helper) {
        Flameskull skull = skull(helper, 6, 6);
        skull.kill();
        helper.assertTrue(skull.isDeadOrDying(), "it got up from /kill");
        helper.succeed();
    }

    /** One bolt does 4 and sets its target alight. */
    @GameTest(template = FLOOR)
    public static void skullfireIsFire(GameTestHelper helper) {
        Flameskull skull = skull(helper, 3, 6);
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        SkullfireSpell.launch(GMMTest.SKULLFIRE.get().create(helper.getLevel()), skull, golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 4.0F, "it did " + (golem.getMaxHealth() - golem.getHealth()));
            helper.assertTrue(SkullfireEffect.isBurning(golem) && !golem.isOnFire(), "it did not set it alight in green");
        });
    }

    /** Green fire does half of what fire does, and stops when it should. */
    @GameTest(template = FLOOR, timeoutTicks = 150)
    public static void skullfireBurnsHalfAsMuch(GameTestHelper helper) {
        IronGolem green = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        IronGolem orange = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 9));
        IronGolem resistant = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 9));
        Flameskull skull = skull(helper, 9, 3);
        resistant.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200));
        SkullfireEffect.ignite(green, 4.0D, 0.5D, null);
        SkullfireEffect.ignite(resistant, 4.0D, 0.5D, null);
        SkullfireEffect.ignite(skull, 4.0D, 0.5D, null);
        orange.setSecondsOnFire(4);
        helper.assertTrue(!SkullfireEffect.isBurning(skull), "a Flameskull caught fire");
        helper.runAfterDelay(100, () -> {
            float hurt = green.getMaxHealth() - green.getHealth();
            float usual = orange.getMaxHealth() - orange.getHealth();
            helper.assertTrue(usual > 0.0F && hurt == usual / 2.0F, "green did " + hurt + ", orange " + usual);
            helper.assertTrue(resistant.getHealth() == resistant.getMaxHealth(), "Fire Resistance did not stop it");
            helper.assertTrue(!SkullfireEffect.isBurning(green), "it is still burning");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void waterPutsOutSkullfire(GameTestHelper helper) {
        IronGolem wet = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 3));
        IronGolem splashed = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 9));
        IronGolem dry = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(3, 2, 9));
        for (IronGolem golem : new IronGolem[]{wet, splashed, dry}) {
            SkullfireEffect.ignite(golem, 20.0D, 0.5D, null);
        }
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.WATER);
        ThrownPotion potion = new ThrownPotion(helper.getLevel(), splashed.getX(), splashed.getY() + 4.0D, splashed.getZ());
        potion.setItem(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.WATER));
        potion.setDeltaMovement(0.0D, -0.5D, 0.0D);
        helper.getLevel().addFreshEntity(potion);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(!SkullfireEffect.isBurning(wet), "water did not put it out");
            helper.assertTrue(!SkullfireEffect.isBurning(splashed), "a splash water bottle did not put it out");
            helper.assertTrue(SkullfireEffect.isBurning(dry), "the dry one went out");
            helper.succeed();
        });
    }
}
