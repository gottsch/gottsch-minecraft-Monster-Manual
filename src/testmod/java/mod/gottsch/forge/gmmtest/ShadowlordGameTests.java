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

import mod.gottsch.forge.gmm.core.entity.monster.Shadow;
import mod.gottsch.forge.gmm.core.entity.monster.Shadowlord;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Checks of the Shadowlord and the dark: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class ShadowlordGameTests {
    private static final String FLOOR = "floor";
    /** Long enough for the light to settle once the room is shut. */
    private static final int SETTLE = 20;
    private static final BlockPos LORD = new BlockPos(2, 2, 6);
    private static final BlockPos FAR = new BlockPos(9, 2, 6);

    /** Half of a blow in the dark, all of it by lamplight, and gold does not care. */
    @GameTest(template = FLOOR, timeoutTicks = 120)
    public static void darkShieldsShadowlord(GameTestHelper helper) {
        room(helper);
        Shadowlord lord = helper.spawnWithNoFreeWill(GMMTest.SHADOWLORD.get(), new BlockPos(6, 2, 6));
        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, Items.GOLDEN_SWORD.getDefaultInstance());
        float[] gold = {0.0F};
        helper.runAfterDelay(SETTLE, () -> {
            lose(helper, lord, lord.damageSources().generic(), 2.0F);
            gold[0] = taken(lord, lord.damageSources().playerAttack(player));
            lamps(helper);
        });
        helper.runAfterDelay(SETTLE * 2, () -> {
            lose(helper, lord, lord.damageSources().generic(), 4.0F);
            float lit = taken(lord, lord.damageSources().playerAttack(player));
            helper.assertTrue(Math.abs(lit - gold[0]) < 0.01F, "gold did " + gold[0] + " in the dark and " + lit + " in the light");
            helper.succeed();
        });
    }

    /** The lesser weapon: a point more than it does, and half as much lost to the dark. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void falchionCutsHalfTheCloak(GameTestHelper helper) {
        room(helper);
        Shadowlord lord = helper.spawnWithNoFreeWill(GMMTest.SHADOWLORD.get(), new BlockPos(6, 2, 6));
        lord.getAttribute(Attributes.ARMOR).setBaseValue(0.0D);
        lord.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(0.0D);
        Player player = helper.makeMockPlayer();
        helper.runAfterDelay(SETTLE, () -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, GMMTest.MINOR_BANE.get().getDefaultInstance());
            lose(helper, lord, lord.damageSources().playerAttack(player), 3.75F); // (4 + 1) x 0.75
            player.setItemInHand(InteractionHand.MAIN_HAND, Items.IRON_SWORD.getDefaultInstance());
            lose(helper, lord, lord.damageSources().playerAttack(player), 1.5F); // (4 - 1) x 0.5
            player.setItemInHand(InteractionHand.MAIN_HAND, Items.GOLDEN_SWORD.getDefaultInstance());
            lose(helper, lord, lord.damageSources().playerAttack(player), 6.0F); // (4 + 2)
            helper.succeed();
        });
    }

    /** The beam leaves his left hand, held out toward whoever it is for. */
    @GameTest(template = FLOOR)
    public static void beamLeavesHisLeftHand(GameTestHelper helper) {
        Shadowlord lord = helper.spawnWithNoFreeWill(GMMTest.SHADOWLORD.get(), new BlockPos(6, 2, 3));
        lord.setYRot(0.0F); // south: his left is east
        lord.yBodyRot = lord.yHeadRot = 0.0F;
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, new BlockPos(6, 2, 10));
        Vec3 from = EnervationSpell.cast(GMMTest.ENERVATION.get(), lord, golem).position().subtract(lord.position());
        helper.assertTrue(from.x > 0.4D && from.z > 1.0D && from.y < lord.getEyeHeight(), "it left from " + from);
        helper.succeed();
    }

    /** Rooted to the spot, he still comes for whoever is across the dark room. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void shadowlordStepsThroughTheDark(GameTestHelper helper) {
        room(helper);
        Shadowlord lord = rooted(helper);
        IronGolem golem = golem(helper);
        helper.runAfterDelay(SETTLE, () -> lord.setTarget(golem));
        boolean[] stepped = {false};
        int[] pool = {0};
        helper.onEachTick(() -> {
            stepped[0] |= lord.isStepping();
            pool[0] = lord.isPoolOpen() ? pool[0] + 1 : lord.isSunk() ? pool[0] : 0;
            if (lord.isUnder()) {
                helper.assertFalse(lord.isPickable() || lord.hurt(lord.damageSources().generic(), 5.0F), "he can be hit while he is gone");
            }
            helper.assertTrue(!lord.isSunk() || pool[0] >= 7, "he sank before there was a pool");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(stepped[0] && !lord.isStepping(), "he has not stepped");
            helper.assertTrue(lord.distanceTo(golem) < 6.0F, "he is " + lord.distanceTo(golem) + " away");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 220)
    public static void lightKeepsShadowlordFromStepping(GameTestHelper helper) {
        room(helper);
        lamps(helper);
        Shadowlord lord = rooted(helper);
        IronGolem golem = golem(helper);
        helper.runAfterDelay(SETTLE, () -> lord.setTarget(golem));
        helper.onEachTick(() -> helper.assertTrue(!lord.isStepping(), "he stepped in the light"));
        helper.runAfterDelay(200, helper::succeed);
    }

    /** Hit him on his way down and he stays where he is. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void blowStopsTheStep(GameTestHelper helper) {
        room(helper);
        Shadowlord lord = rooted(helper);
        IronGolem golem = golem(helper);
        helper.runAfterDelay(SETTLE, () -> lord.setTarget(golem));
        Vec3 at = lord.position();
        int[] hitAt = {-1};
        helper.onEachTick(() -> {
            if (hitAt[0] < 0 && lord.isStepping()) {
                lord.hurt(lord.damageSources().mobAttack(golem), 2.0F);
                hitAt[0] = lord.tickCount;
            } else if (hitAt[0] >= 0 && lord.tickCount == hitAt[0] + 50) {
                helper.assertTrue(lord.position().distanceTo(at) < 0.5D, "he went anyway");
                helper.succeed();
            }
        });
    }

    /** Two, once, and his own. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void shadowlordShedsTwoShadows(GameTestHelper helper) {
        room(helper);
        Shadowlord lord = helper.spawnWithNoFreeWill(GMMTest.SHADOWLORD.get(), new BlockPos(6, 2, 6));
        lord.hurt(lord.damageSources().fellOutOfWorld(), 10.0F);
        helper.assertTrue(shadows(helper).isEmpty(), "he shed too soon");
        lord.invulnerableTime = 0;
        lord.hurt(lord.damageSources().fellOutOfWorld(), 31.0F);
        lord.invulnerableTime = 0;
        lord.hurt(lord.damageSources().fellOutOfWorld(), 4.0F);
        helper.runAfterDelay(5, () -> {
            List<Shadow> shed = shadows(helper);
            helper.assertTrue(shed.size() == 2, shed.size() + " shadows");
            shed.forEach(shadow -> helper.assertTrue(Ownership.isOwnedBy(shadow, lord), "one is nobody's"));
            shed.forEach(Shadow::discard);
            helper.succeed();
        });
    }

    private static float taken(Shadowlord lord, DamageSource source) {
        lord.setHealth(lord.getMaxHealth());
        lord.invulnerableTime = 0;
        lord.hurt(source, 4.0F);
        return lord.getMaxHealth() - lord.getHealth();
    }

    private static void lose(GameTestHelper helper, Shadowlord lord, DamageSource source, float expected) {
        float taken = taken(lord, source);
        helper.assertTrue(Math.abs(taken - expected) < 0.01F, "he lost " + taken + ", not " + expected);
    }

    private static List<Shadow> shadows(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(Shadow.class, new AABB(helper.absolutePos(new BlockPos(6, 3, 6))).inflate(6.0D, 4.0D, 6.0D));
    }

    private static Shadowlord rooted(GameTestHelper helper) {
        Shadowlord lord = helper.spawn(GMMTest.SHADOWLORD.get(), LORD);
        lord.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        return lord;
    }

    private static IronGolem golem(GameTestHelper helper) {
        IronGolem golem = still(helper, EntityType.IRON_GOLEM, FAR);
        golem.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0D);
        return golem;
    }

    private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, BlockPos at) {
        T mob = helper.spawnWithNoFreeWill(type, at);
        mob.setPersistenceRequired();
        return mob;
    }

    private static void lamps(GameTestHelper helper) {
        for (int x = 2; x <= 10; x += 4) {
            for (int z = 2; z <= 10; z += 4) {
                helper.setBlock(new BlockPos(x, 5, z), Blocks.GLOWSTONE);
            }
        }
    }

    /** Shut in with stone on every side. */
    private static void room(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                boolean wall = x == 0 || z == 0 || x == 12 || z == 12;
                for (int y = wall ? 2 : 5; y <= (wall ? 5 : 6); y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
    }
}
