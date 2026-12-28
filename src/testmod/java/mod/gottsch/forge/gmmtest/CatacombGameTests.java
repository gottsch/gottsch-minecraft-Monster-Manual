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

import com.mojang.authlib.GameProfile;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.monster.Banshee;
import mod.gottsch.forge.gmm.core.entity.monster.construct.FleshGolem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

/**
 * Headless checks of the banshee and the flesh golem: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class CatacombGameTests {
    private static final String FLOOR = "floor";

    /** Not before she has drawn breath; then the golem, and the torches all round her, but not the lantern. */
    @GameTest(template = FLOOR, timeoutTicks = 150)
    public static void wailHurtsAndBreaksTorches(GameTestHelper helper) {
        BlockPos torch = new BlockPos(7, 2, 7);
        BlockPos soulTorch = new BlockPos(8, 2, 5);
        BlockPos lantern = new BlockPos(7, 2, 5);
        BlockPos behind = new BlockPos(1, 2, 6);
        helper.setBlock(torch, Blocks.TORCH);
        helper.setBlock(soulTorch, Blocks.SOUL_TORCH);
        helper.setBlock(lantern, Blocks.LANTERN);
        helper.setBlock(behind, Blocks.TORCH);
        IronGolem golem = golem(helper, 10, 6);
        Banshee banshee = helper.spawn(GMMTest.BANSHEE.get(), new BlockPos(3, 2, 6));
        banshee.setTarget(golem);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(!banshee.isBreathing() && golem.getHealth() == golem.getMaxHealth(), "she gave no warning");
            helper.assertBlockPresent(Blocks.TORCH, torch);
        });
        helper.runAfterDelay(27, () -> helper.succeedWhen(() -> {
            helper.assertTrue(golem.getLastDamageSource() != null && golem.getLastDamageSource().is(GMMDamageTypes.WAIL), "the wail has not hit");
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 6.0F, "it did " + (golem.getMaxHealth() - golem.getHealth()));
            helper.assertBlockPresent(Blocks.AIR, torch);
            helper.assertBlockPresent(Blocks.AIR, soulTorch);
            helper.assertBlockPresent(Blocks.LANTERN, lantern);
            helper.assertBlockPresent(Blocks.AIR, behind);
            helper.assertItemEntityPresent(Items.TORCH, torch, 2.0D);
        }));
    }

    /** A wall hides whoever, and whatever, is behind it; another banshee is spared. */
    @GameTest(template = FLOOR, timeoutTicks = 150)
    public static void wallsAndSistersStopTheWail(GameTestHelper helper) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        for (int z = 7; z <= 10; z++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(6, y, z), stone);
            }
        }
        BlockPos torch = new BlockPos(8, 2, 8);
        helper.setBlock(torch, Blocks.TORCH);
        IronGolem seen = golem(helper, 10, 5);
        IronGolem hidden = golem(helper, 9, 9);
        Banshee sister = helper.spawnWithNoFreeWill(GMMTest.BANSHEE.get(), new BlockPos(6, 2, 5));
        Banshee banshee = helper.spawn(GMMTest.BANSHEE.get(), new BlockPos(3, 2, 6));
        banshee.setTarget(seen);
        boolean[] wailed = {false};
        helper.onEachTick(() -> wailed[0] |= banshee.isBreathing());
        helper.succeedWhen(() -> {
            helper.assertTrue(wailed[0] && !banshee.isBreathing(), "the wail is not over");
            helper.assertTrue(seen.getHealth() < seen.getMaxHealth(), "it missed the one in the open");
            helper.assertTrue(hidden.getHealth() == hidden.getMaxHealth(), "it went through the wall");
            helper.assertTrue(sister.getHealth() == sister.getMaxHealth(), "it hurt her sister");
            helper.assertBlockPresent(Blocks.TORCH, torch);
        });
    }

    @GameTest(template = FLOOR)
    public static void lightningHealsFleshGolem(GameTestHelper helper) {
        FleshGolem golem = helper.spawnWithNoFreeWill(GMMTest.FLESH_GOLEM.get(), new BlockPos(6, 2, 6));
        golem.setHealth(20.0F);
        golem.hurt(golem.damageSources().lightningBolt(), 5.0F);
        helper.assertTrue(golem.getHealth() == 25.0F, "it has " + golem.getHealth());
        helper.succeed();
    }

    /** Fire drives it at the nearest thing, a harmless pig, and it is itself again ten seconds later. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void fireDrivesFleshGolemBerserk(GameTestHelper helper) {
        FleshGolem golem = helper.spawn(GMMTest.FLESH_GOLEM.get(), new BlockPos(6, 2, 6));
        double speed = golem.getAttributeValue(Attributes.MOVEMENT_SPEED);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(8, 2, 6));
        IronGolem further = golem(helper, 2, 6);
        for (int i = 0; i < 200 && !golem.isBerserk(); i++) {
            golem.invulnerableTime = 0;
            golem.setHealth(golem.getMaxHealth());
            golem.hurt(golem.damageSources().inFire(), 1.0F);
        }
        helper.assertTrue(golem.isBerserk() && golem.getTarget() == pig, "fire did not set it on the nearest: " + golem.getTarget());
        helper.assertTrue(golem.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed, "it is no faster");
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(!pig.isAlive(), "the pig lives");
            further.remove(Entity.RemovalReason.DISCARDED);
        });
        helper.runAfterDelay(205, () -> {
            helper.assertTrue(!golem.isBerserk() && golem.getAttributeValue(Attributes.MOVEMENT_SPEED) == speed, "it has not calmed down");
            helper.succeed();
        });
    }

    /** Dormant until a chest near it is opened; then after the thief, and back to its post when they are gone. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void guardianWakesForAChestAndSettlesAgain(GameTestHelper helper) {
        BlockPos chest = new BlockPos(3, 2, 9);
        helper.setBlock(chest, Blocks.CHEST);
        BlockPos post = new BlockPos(3, 2, 6);
        FleshGolem golem = helper.spawn(GMMTest.FLESH_GOLEM.get(), post);
        golem.guard(helper.absolutePos(post));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 2, 6));
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(golem.isDormant() && golem.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(post))) < 0.6D, "it stirred");
            BlockPos at = helper.absolutePos(chest);
            Player player = thief(helper, at);
            player.setPos(Vec3.atCenterOf(at.above()));
            MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, at,
                    new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
            helper.assertTrue(!golem.isDormant() && golem.getTarget() == player, "the chest did not wake it");
            golem.setTarget(pig);
        });
        helper.runAfterDelay(65, () -> helper.succeedWhen(() -> {
            helper.assertTrue(!pig.isAlive(), "the pig lives");
            helper.assertTrue(golem.isDormant(), "it has not settled");
            helper.assertTrue(golem.position().distanceTo(helper.absoluteVec(Vec3.atBottomCenterOf(post))) < 1.6D, "it settled away from its post");
        }));
    }

    /** A blow wakes it, and what it was is there again after a save. */
    @GameTest(template = FLOOR)
    public static void guardianWakesWhenHurtAndIsSaved(GameTestHelper helper) {
        FleshGolem golem = helper.spawn(GMMTest.FLESH_GOLEM.get(), new BlockPos(6, 2, 6));
        golem.guard(golem.blockPosition());
        CompoundTag tag = golem.saveWithoutId(new CompoundTag());
        FleshGolem loaded = GMMTest.FLESH_GOLEM.get().create(helper.getLevel());
        loaded.load(tag);
        helper.assertTrue(loaded.isGuardian() && loaded.isDormant() && loaded.hasRestriction(), "it forgot its post");
        IronGolem attacker = golem(helper, 8, 6);
        golem.hurt(golem.damageSources().mobAttack(attacker), 1.0F);
        helper.assertTrue(!golem.isDormant() && golem.getTarget() == attacker, "it slept through it");
        helper.succeed();
    }

    /** The helper's own mock player is in Creative, and so is let alone. */
    private static Player thief(GameTestHelper helper, BlockPos at) {
        return new Player(helper.getLevel(), at, 0.0F, new GameProfile(UUID.randomUUID(), "thief")) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
    }

    private static IronGolem golem(GameTestHelper helper, int x, int z) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 2, z));
        golem.setNoAi(true);
        return golem;
    }
}
