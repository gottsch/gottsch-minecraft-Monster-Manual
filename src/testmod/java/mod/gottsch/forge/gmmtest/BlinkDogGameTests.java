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

import mod.gottsch.forge.gmm.core.entity.animal.BlinkDog;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the blink dog: {@code gradlew runTestGameTestServer}. Its prey here is husks,
 * which daylight does not burn.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlinkDogGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos DOG = new BlockPos(3, 2, 6);
    private static final BlockPos PREY = new BlockPos(8, 2, 6);
    /** Enough tries at a 1 in 3 chance that failing them all means it is broken (about 1 in 10^17). */
    private static final int TRIES = 100;

    /** Vanilla resets a wolf's health and damage when it is tamed; this one keeps its own. */
    @GameTest(template = FLOOR)
    public static void blinkDogStats(GameTestHelper helper) {
        BlinkDog dog = helper.spawnWithNoFreeWill(GMMTest.BLINK_DOG.get(), DOG);
        for (boolean tame : new boolean[] {false, true}) {
            dog.setTame(tame);
            helper.assertTrue(dog.getMaxHealth() == 22.0F && dog.getHealth() == 22.0F, "tame " + tame + ": health " + dog.getHealth() + "/" + dog.getMaxHealth());
            helper.assertTrue(dog.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0D, "tame " + tame + ": wrong bite");
        }
        helper.succeed();
    }

    /** Unprompted, it picks out its prey, crosses the gap in one tick and bites from behind. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void blinksBehindPrey(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, PREY);
        husk.setYRot(90.0F);        // facing the dog
        BlinkDog dog = helper.spawn(GMMTest.BLINK_DOG.get(), DOG);
        Vec3[] last = {dog.position()};
        boolean[] landedBehind = {false};
        helper.onEachTick(() -> {
            if (dog.position().distanceTo(last[0]) > 2.5D) {
                landedBehind[0] = dog.getX() > husk.getX() && husk.getHealth() < husk.getMaxHealth();
            }
            last[0] = dog.position();
        });
        helper.succeedWhen(() -> helper.assertTrue(landedBehind[0], "the dog has not blinked behind its prey"));
    }

    @GameTest(template = FLOOR)
    public static void blinksAwayWhenHurt(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 6));
        BlinkDog dog = helper.spawnWithNoFreeWill(GMMTest.BLINK_DOG.get(), new BlockPos(5, 2, 6));
        dog.hurt(helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        helper.assertTrue(dog.distanceTo(husk) < 2.0F, "it fled from a scratch");
        dog.setHealth(6.0F);
        dog.invulnerableTime = 0;
        dog.hurt(helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        helper.assertTrue(dog.distanceTo(husk) >= 3.0F, "badly hurt, it is still " + dog.distanceTo(husk) + " away");
        helper.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 140)
    public static void leavesCreepersAlone(GameTestHelper helper) {
        Creeper creeper = helper.spawnWithNoFreeWill(EntityType.CREEPER, PREY);
        BlinkDog dog = helper.spawn(GMMTest.BLINK_DOG.get(), DOG);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(dog.getTarget() != creeper && creeper.getHealth() == creeper.getMaxHealth(), "the dog went for a creeper");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void befriendedByMeatNotBones(GameTestHelper helper) {
        BlinkDog dog = helper.spawnWithNoFreeWill(GMMTest.BLINK_DOG.get(), DOG);
        Player player = helper.makeMockSurvivalPlayer();
        feed(dog, player, Items.BONE);
        helper.assertTrue(!dog.isTame(), "bones won it over");
        feed(dog, player, Items.BEEF);
        helper.assertTrue(isFriendOf(dog, player), "meat did not win it over");
        helper.assertTrue(player.getMainHandItem().getCount() < 64, "the meat was free");
        helper.succeed();
    }

    @GameTest(template = FLOOR)
    public static void befriendedByFightingBesideIt(GameTestHelper helper) {
        BlinkDog dog = helper.spawnWithNoFreeWill(GMMTest.BLINK_DOG.get(), DOG);
        Player player = helper.makeMockSurvivalPlayer();
        kill(helper, dog, player, EntityType.PIG);
        helper.assertTrue(!dog.isTame(), "killing pigs won it over");
        kill(helper, dog, player, EntityType.HUSK);
        helper.assertTrue(isFriendOf(dog, player), "killing monsters did not win it over");
        helper.succeed();
    }

    /** By id: the mock player is not in the world, so the dog cannot look its owner up. */
    private static boolean isFriendOf(BlinkDog dog, Player player) {
        return dog.isTame() && player.getUUID().equals(dog.getOwnerUUID());
    }

    private static void feed(BlinkDog dog, Player player, Item food) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(food, 64));
        for (int i = 0; i < 64 && !dog.isTame(); i++) {
            dog.mobInteract(player, InteractionHand.MAIN_HAND);
        }
    }

    private static void kill(GameTestHelper helper, BlinkDog dog, Player player, EntityType<? extends Mob> type) {
        for (int i = 0; i < TRIES && !dog.isTame(); i++) {
            Mob victim = helper.spawnWithNoFreeWill(type, PREY);
            victim.hurt(helper.getLevel().damageSources().playerAttack(player), 1000.0F);
            victim.discard();
        }
    }
}
