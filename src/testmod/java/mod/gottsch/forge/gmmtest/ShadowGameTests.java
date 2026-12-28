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

import mod.gottsch.forge.gmm.core.entity.ai.goal.SeekDarknessGoal;
import mod.gottsch.forge.gmm.core.entity.monster.Shadow;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the shadow in light and dark: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class ShadowGameTests {
    private static final String FLOOR = "floor";
    /** Long enough for the light to settle once the room is shut. */
    private static final int SETTLE = 20;

    /** Gone in the dark, there in dim light, gone again. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void shadowVanishesInTheDark(GameTestHelper helper) {
        room(helper, false);
        BlockPos at = new BlockPos(6, 2, 6);
        helper.runAfterDelay(SETTLE, () -> {
            Shadow shadow = helper.spawnWithNoFreeWill(GMMTest.SHADOW.get(), at);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(shadow.isVanished(), "it can be seen in light " + light(helper, shadow));
                helper.setBlock(new BlockPos(6, 2, 8), Blocks.REDSTONE_TORCH);
            });
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(!shadow.isVanished(), "it cannot be seen in light " + light(helper, shadow));
                helper.setBlock(new BlockPos(6, 2, 8), Blocks.AIR);
            });
            helper.runAfterDelay(45, () -> {
                helper.assertTrue(shadow.isVanished(), "it did not vanish again");
                helper.succeed();
            });
        });
    }

    /** In the pitch dark it still shows itself half a second before the blow, then makes off and vanishes. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void shadowShowsItselfThenStrikesAndGoes(GameTestHelper helper) {
        room(helper, false);
        Mob[] mobs = new Mob[2];
        int[] shown = {0};
        boolean[] was = {false, false};
        // now and not later: the helper trips over a lot of these added from inside a delayed step
        helper.onEachTick(() -> {
            if (mobs[1] instanceof Shadow shadow) {
                was[0] |= shadow.isVanished();
                if (!was[1] && mobs[0].getHealth() < mobs[0].getMaxHealth()) {
                    was[1] = true;
                    helper.assertTrue(was[0] && shown[0] >= 9, "it had shown itself for " + shown[0] + " ticks");
                }
                shown[0] = shadow.isVanished() ? 0 : shown[0] + 1;
            }
        });
        helper.runAfterDelay(SETTLE, () -> {
            Mob golem = still(helper, EntityType.IRON_GOLEM, new BlockPos(9, 2, 9));
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(2, 2, 2));
            shadow.setTarget(golem);
            mobs[0] = golem;
            mobs[1] = shadow;
            helper.succeedWhen(() -> helper.assertTrue(was[1] && shadow.isVanished() && shadow.distanceTo(golem) > 4.0F,
                    "hit " + was[1] + ", vanished " + shadow.isVanished() + ", " + shadow.distanceTo(golem) + " away"));
        });
    }

    /** Out of the torchlight and through the gap into the dark half. */
    @GameTest(template = FLOOR, timeoutTicks = 250)
    public static void shadowFleesTheLight(GameTestHelper helper) {
        room(helper, true);
        helper.setBlock(new BlockPos(2, 2, 10), Blocks.TORCH);
        helper.runAfterDelay(SETTLE, () -> {
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(3, 2, 8));
            helper.assertTrue(light(helper, shadow) >= 8, "the test is dark, " + light(helper, shadow));
            helper.succeedWhen(() -> helper.assertTrue(light(helper, shadow) < 8 && !shadow.isCornered(), "it is in light " + light(helper, shadow)));
        });
    }

    /** It dashes into the light for its target, but not for long: soon it is back in the dark. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void shadowBravesTheLightForAWhile(GameTestHelper helper) {
        room(helper, true);
        helper.setBlock(new BlockPos(2, 2, 7), Blocks.TORCH);
        helper.runAfterDelay(SETTLE, () -> {
            Mob husk = still(helper, EntityType.HUSK, new BlockPos(3, 2, 5));
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(9, 2, 2));
            shadow.setTarget(husk);
            helper.succeedWhen(() -> {
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it has not dared to attack");
                helper.assertTrue(light(helper, shadow) < 8 && shadow.distanceTo(husk) > 4.0F, "it stayed in light " + light(helper, shadow));
                helper.assertTrue(shadow.getTarget() == husk, "it gave up the hunt");
            });
        });
    }

    /** In a tunnel one block wide it still finds the dark end, and does not take itself for cornered. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void shadowFindsTheDarkInATunnel(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                for (int y = 2; y <= 5; y++) {
                    if (x != 6 || z == 0 || z == 12 || y > 3) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        helper.setBlock(new BlockPos(6, 2, 1), Blocks.TORCH);
        helper.runAfterDelay(SETTLE, () -> {
            Mob husk = still(helper, EntityType.HUSK, new BlockPos(6, 2, 2));
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(6, 2, 5));
            shadow.setTarget(husk);
            helper.succeedWhen(() -> {
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it has not attacked");
                helper.assertTrue(light(helper, shadow) < 8, "it is in light " + light(helper, shadow));
                helper.assertTrue(!shadow.isCornered(), "it thinks it is cornered");
            });
        });
    }

    /** In a dim dead end, struck again and again from out of its reach, torch and all, it comes out fighting. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void struckShadowInADeadEndFights(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                for (int y = 2; y <= 5; y++) {
                    if (x != 6 || z < 4 || z > 9 || y > 3) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        helper.runAfterDelay(SETTLE, () -> {
            Mob husk = still(helper, EntityType.HUSK, new BlockPos(6, 2, 5));
            husk.setItemInHand(InteractionHand.MAIN_HAND, Items.TORCH.getDefaultInstance());
            husk.setYRot(0.0F);
            husk.setYHeadRot(0.0F); // toward it
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(6, 2, 8));
            shadow.setTarget(husk);
            for (int i = 1; i <= 12; i++) {
                helper.runAfterDelay(i * 12, () -> shadow.hurt(shadow.damageSources().mobAttack(husk), 0.5F));
            }
            helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it just stands there"));
        });
    }

    /** Lit from end to end, there is nothing for it but to fight. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void corneredShadowFights(GameTestHelper helper) {
        room(helper, false);
        lamps(helper);
        helper.runAfterDelay(SETTLE, () -> {
            Mob golem = still(helper, EntityType.IRON_GOLEM, new BlockPos(8, 2, 8));
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(3, 2, 3));
            shadow.setTarget(golem);
            helper.succeedWhen(() -> {
                helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "it has not attacked");
                helper.assertTrue(shadow.isCornered() && !shadow.isVanished(), "it is not cornered");
            });
        });
    }

    /** In the dark, with room to move, it comes round behind a torch in the hand. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void shadowGoesRoundHeldLight(GameTestHelper helper) {
        room(helper, false);
        helper.runAfterDelay(SETTLE, () -> {
            Mob husk = still(helper, EntityType.HUSK, new BlockPos(6, 2, 6));
            husk.setItemInHand(InteractionHand.MAIN_HAND, Items.TORCH.getDefaultInstance());
            husk.setYRot(0.0F);
            husk.setYHeadRot(0.0F); // toward higher z
            Shadow shadow = helper.spawn(GMMTest.SHADOW.get(), new BlockPos(6, 2, 10));
            shadow.setTarget(husk);
            helper.succeedWhen(() -> {
                helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it has not attacked");
                Vec3 way = shadow.position().subtract(husk.position());
                float off = Mth.degreesDifferenceAbs((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, husk.getYHeadRot());
                helper.assertTrue(off > 75.0F, "it struck from the front, " + off);
            });
        });
    }

    /** A torch in the hand lights nothing, but it gives a shadow away. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void heldLightShowsShadow(GameTestHelper helper) {
        room(helper, false);
        helper.runAfterDelay(SETTLE, () -> {
            Mob husk = still(helper, EntityType.HUSK, new BlockPos(3, 2, 6));
            Shadow shadow = helper.spawnWithNoFreeWill(GMMTest.SHADOW.get(), new BlockPos(7, 2, 6));
            shadow.setTarget(husk);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(shadow.isVanished(), "it can be seen without a light");
                husk.setItemInHand(InteractionHand.MAIN_HAND, Items.TORCH.getDefaultInstance());
            });
            helper.runAfterDelay(10, () -> {
                helper.assertTrue(!shadow.isVanished(), "the torch does not show it");
                helper.succeed();
            });
        });
    }

    /** The rules it always had: gold hurts it, good metal does not, and a golden helmet keeps the blindness off. */
    @GameTest(template = FLOOR)
    public static void shadowKeepsItsOldRules(GameTestHelper helper) {
        Shadow shadow = helper.spawnWithNoFreeWill(GMMTest.SHADOW.get(), new BlockPos(6, 2, 6));
        Player player = helper.makeMockPlayer();
        assertBlow(helper, shadow, player, Items.GOLDEN_SWORD, 7.0F);
        assertBlow(helper, shadow, player, Items.IRON_SWORD, 4.0F);
        assertBlow(helper, shadow, player, Items.DIAMOND_SWORD, 3.0F);
        assertBlow(helper, shadow, player, Items.NETHERITE_SWORD, 2.0F);
        player.setItemSlot(EquipmentSlot.HEAD, Items.GOLDEN_HELMET.getDefaultInstance());
        strike(shadow, player, 40);
        helper.assertTrue(!player.hasEffect(MobEffects.BLINDNESS), "it blinded a golden helmet");
        helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "it did not weaken the player");
        player.setItemSlot(EquipmentSlot.HEAD, Items.AIR.getDefaultInstance());
        strike(shadow, player, 40);
        helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "it did not blind the player");
        helper.succeed();
    }

    private static void assertBlow(GameTestHelper helper, Shadow shadow, Player player, Item weapon, float expected) {
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon.getDefaultInstance());
        shadow.setHealth(shadow.getMaxHealth());
        shadow.invulnerableTime = 0;
        shadow.hurt(shadow.damageSources().playerAttack(player), 5.0F);
        float done = shadow.getMaxHealth() - shadow.getHealth();
        helper.assertTrue(Math.abs(done - expected) < 0.01F, weapon + " did " + done);
    }

    private static void strike(Shadow shadow, Player player, int times) {
        for (int i = 0; i < times; i++) {
            player.setHealth(player.getMaxHealth());
            player.invulnerableTime = 0;
            shadow.doHurtTarget(player);
        }
    }

    private static int light(GameTestHelper helper, LivingEntity entity) {
        return SeekDarknessGoal.lightAt(helper.getLevel(), entity.blockPosition());
    }

    private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, BlockPos at) {
        T mob = helper.spawnWithNoFreeWill(type, at);
        mob.setNoAi(true);
        return mob;
    }

    /** In the ceiling: no dark corner left. */
    private static void lamps(GameTestHelper helper) {
        for (int x = 3; x <= 9; x += 3) {
            for (int z = 3; z <= 9; z += 3) {
                helper.setBlock(new BlockPos(x, 5, z), Blocks.GLOWSTONE);
            }
        }
    }

    /** Shut in with stone; {@code divided}, with a wall across the middle and a gap at one end of it. */
    private static void room(GameTestHelper helper, boolean divided) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                boolean wall = x == 0 || z == 0 || x == 12 || z == 12 || divided && x == 6 && z > 2;
                for (int y = wall ? 2 : 5; y <= 5; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
    }
}
