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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.BombardierBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.FireBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCockroach;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Headless checks of the giant cockroach and the giant beetle: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class InsectGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CENTER = new BlockPos(6, 2, 6);

    // --- cockroach ----------------------------------------------------------------------------------

    /** Started in front of a held torch, it goes round and bites from behind, never from the front. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void cockroachGoesRoundTheLight(GameTestHelper helper) {
        Husk husk = holder(helper, CENTER, new BlockPos(6, 2, 10), Items.TORCH.getDefaultInstance());
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 10));
        roach.setTarget(husk);
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it has not bitten");
            helper.assertTrue(offFront(husk, roach.position()) > 75.0F, "it bit from the front, " + offFront(husk, roach.position()));
        });
    }

    /** With walls behind and beside the holder the torch keeps it off, until the torch is put away. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void cockroachKeptOffByLight(GameTestHelper helper) {
        BlockPos nook = new BlockPos(6, 2, 2);
        Husk husk = nookHolder(helper, nook);
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 6));
        roach.setTarget(husk);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the torch did not keep it off");
            husk.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            putBack(helper, roach, new BlockPos(6, 2, 6));
            helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it never attacked"));
        });
    }

    /** Hit it and it comes straight through the light. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void angryCockroachIgnoresLight(GameTestHelper helper) {
        Husk husk = nookHolder(helper, new BlockPos(6, 2, 2));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 6));
        roach.setTarget(husk);
        // soon, or it may back right off the edge of the floor first
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "it attacked before it was hit");
            roach.hurt(helper.getLevel().damageSources().mobAttack(husk), 1.0F);
            helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is still afraid"));
        });
    }

    /** With nothing to hunt it runs from a light, even from behind the holder's back. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void idleCockroachScurriesFromLight(GameTestHelper helper) {
        Husk husk = holder(helper, new BlockPos(3, 2, 6), new BlockPos(0, 2, 6), Items.LANTERN.getDefaultInstance());
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(5, 2, 6));
        helper.succeedWhen(() -> helper.assertTrue(roach.distanceTo(husk) > 5.0F, "it is only " + roach.distanceTo(husk) + " away"));
    }

    /** An idle one runs from a thing that is a light itself. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void idleCockroachFleesLightEntity(GameTestHelper helper) {
        Mob blaze = stillBlaze(helper, new BlockPos(3, 2, 6));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(5, 2, 6));
        helper.succeedWhen(() -> helper.assertTrue(roach.distanceTo(blaze) > 5.0F, "it is only " + roach.distanceTo(blaze) + " away"));
    }

    /** So does one on the hunt, though its way is to the holder's back; with the light gone it comes on. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void lightEntityScattersHuntingCockroach(GameTestHelper helper) {
        Husk husk = holder(helper, new BlockPos(3, 2, 6), new BlockPos(0, 2, 6), ItemStack.EMPTY);
        Mob blaze = stillBlaze(helper, new BlockPos(3, 2, 7));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 6));
        roach.setTarget(husk);
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(roach.getTarget() == husk, "it gave up the hunt");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the light did not keep it off");
            blaze.discard();
            putBack(helper, roach, new BlockPos(6, 2, 6));
            helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it never came back"));
        });
    }

    /** Hit, it comes on through the light. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void angryCockroachIgnoresLightEntity(GameTestHelper helper) {
        Husk husk = holder(helper, new BlockPos(3, 2, 6), new BlockPos(0, 2, 6), ItemStack.EMPTY);
        stillBlaze(helper, new BlockPos(3, 2, 7));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 6));
        roach.setTarget(husk);
        roach.hurt(helper.getLevel().damageSources().mobAttack(husk), 1.0F);
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(), "it is still afraid"));
    }

    private static Mob stillBlaze(GameTestHelper helper, BlockPos at) {
        Mob blaze = helper.spawnWithNoFreeWill(EntityType.BLAZE, at);
        blaze.setNoAi(true);
        return blaze;
    }

    /** A player in Creative is never its target, but the torch counts all the same. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void idleCockroachScurriesFromCreativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Vec3 at = helper.absoluteVec(new Vec3(3.5D, 2.0D, 6.5D));
        player.moveTo(at.x, at.y, at.z);
        // the mock says it is in Creative but lacks the ability that keeps mobs, here and next door, off it
        player.getAbilities().invulnerable = true;
        helper.getLevel().addFreshEntity(player);
        helper.onEachTick(() -> helper.assertTrue(!hunted(helper, player), "something is hunting the player"));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(5, 2, 6));
        roach.goalSelector.removeAllGoals(goal -> goal instanceof WaterAvoidingRandomStrollGoal);
        float before = roach.distanceTo(player);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(player.isCreative(), "the player is not in Creative");
            helper.assertTrue(Math.abs(roach.distanceTo(player) - before) < 0.5F, "it ran before there was a light");
            player.setItemInHand(InteractionHand.OFF_HAND, Items.TORCH.getDefaultInstance());
            helper.succeedWhen(() -> {
                helper.assertTrue(roach.distanceTo(player) > 5.0F, "it is only " + roach.distanceTo(player) + " away");
                player.discard();
            });
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void cockroachClimbs(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int y = 2; y <= 5; y++) {
                helper.setBlock(new BlockPos(x, y, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, y, 11), Blocks.STONE);
            }
        }
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 6, 11));
        GiantCockroach roach = helper.spawn(GMMTest.GIANT_COCKROACH.get(), new BlockPos(6, 2, 5));
        roach.setTarget(golem);
        boolean[] walled = {false};
        helper.onEachTick(() -> walled[0] |= roach.getWall() != null);
        helper.succeedWhen(() -> {
            helper.assertTrue(roach.getY() > helper.absolutePos(new BlockPos(6, 6, 10)).getY() - 0.1D, "it is not up yet");
            helper.assertTrue(walled[0], "it never took to the wall");
        });
    }

    /** They come 3 to 5 at a time. */
    @GameTest(template = FLOOR)
    public static void cockroachesComeInNumbers(GameTestHelper helper) {
        Vec3 at = helper.absoluteVec(new Vec3(6.5D, 2.0D, 6.5D));
        Mob leader = GMMTest.spawnNaturally(helper.getLevel(), GMMTest.GIANT_COCKROACH.get(), at);
        int count = helper.getLevel().getEntitiesOfClass(GiantCockroach.class, leader.getBoundingBox().inflate(12.0D)).size();
        helper.assertTrue(count >= 3 && count <= 5, "there are " + count);
        helper.succeed();
    }

    // --- beetle -------------------------------------------------------------------------------------

    /** A quarter from the front, everything from the side and behind, and magic does not care. */
    @GameTest(template = FLOOR)
    public static void beetleShellFacesFront(GameTestHelper helper) {
        BlockPos ahead = new BlockPos(6, 2, 9);
        float front = loss(helper, ahead, ahead, false);
        float side = loss(helper, ahead, new BlockPos(9, 2, 6), false);
        float back = loss(helper, ahead, new BlockPos(6, 2, 3), false);
        float magic = loss(helper, ahead, ahead, true);
        helper.assertTrue(front > 0.0F && front < back * 0.3F, "front " + front + ", back " + back);
        helper.assertTrue(side == back, "side " + side + ", back " + back);
        helper.assertTrue(magic == 8.0F, "magic " + magic);
        helper.succeed();
    }

    /** An arrow counts by its flight, even when it is already past the beetle's middle. */
    @GameTest(template = FLOOR)
    public static void beetleShellJudgesArrowsByFlight(GameTestHelper helper) {
        GiantBeetle beetle = helper.spawnWithNoFreeWill(GMMTest.GIANT_BEETLE.get(), CENTER);
        face(beetle, helper.absoluteVec(new Vec3(6.5D, 2.0D, 9.5D)));
        Vec3 ahead = Vec3.directionFromRotation(0.0F, beetle.yBodyRot);
        Arrow arrow = new Arrow(helper.getLevel(), beetle.getX() - ahead.x * 0.3D, beetle.getY(0.5D), beetle.getZ() - ahead.z * 0.3D);
        arrow.setDeltaMovement(ahead.scale(-2.0D));
        beetle.hurt(helper.getLevel().damageSources().arrow(arrow, null), 8.0F);
        helper.assertTrue(beetle.getMaxHealth() - beetle.getHealth() < 2.5F, "the shell missed it: " + beetle.getHealth());
        helper.succeed();
    }

    /** It comes round to a target behind it, but slowly, and does not bite until it is facing it. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void beetleTurnsSlowlyThenBites(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 2, 8));
        GiantBeetle beetle = helper.spawn(GMMTest.GIANT_BEETLE.get(), CENTER);
        face(beetle, helper.absoluteVec(new Vec3(6.5D, 2.0D, 2.5D)));
        beetle.setTarget(golem);
        float[] last = {beetle.yBodyRot};
        float[] turned = {0.0F};
        helper.onEachTick(() -> {
            float step = Mth.degreesDifferenceAbs(last[0], beetle.yBodyRot);
            helper.assertTrue(step < 5.1F, "it turned " + step + " degrees in a tick");
            turned[0] += step;
            last[0] = beetle.yBodyRot;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "it has not bitten");
            helper.assertTrue(turned[0] > 90.0F, "it bit after turning only " + turned[0]);
        });
    }

    /** The small one is the same beetle: a quarter from the front, everything from behind. */
    @GameTest(template = FLOOR)
    public static void fireBeetleHasTheShell(GameTestHelper helper) {
        BlockPos ahead = new BlockPos(6, 2, 9);
        float front = loss(helper, GMMTest.FIRE_BEETLE.get(), ahead, ahead, false);
        float back = loss(helper, GMMTest.FIRE_BEETLE.get(), ahead, new BlockPos(6, 2, 3), false);
        helper.assertTrue(front > 0.0F && front < back * 0.3F, "front " + front + ", back " + back);
        helper.succeed();
    }

    /** Hurt below half, it warns for a second, then sets fire to whoever is close, once. Its kin are spared. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void fireBeetleFlares(GameTestHelper helper) {
        FireBeetle beetle = still(helper, GMMTest.FIRE_BEETLE.get(), CENTER);
        Husk near = still(helper, EntityType.HUSK, new BlockPos(6, 2, 8));
        Husk far = still(helper, EntityType.HUSK, new BlockPos(6, 2, 10));
        FireBeetle kin = still(helper, GMMTest.FIRE_BEETLE.get(), new BlockPos(5, 2, 6));
        beetle.hurt(helper.getLevel().damageSources().cactus(), 1.0F);
        helper.assertTrue(!beetle.isFlaring(), "it flared without being attacked");
        beetle.invulnerableTime = 0;
        beetle.hurt(helper.getLevel().damageSources().mobAttack(near), 2.0F);
        helper.assertTrue(beetle.isFlaring(), "it did not flare at " + beetle.getHealth());
        helper.runAfterDelay(15, () -> helper.assertTrue(beetle.isFlaring() && !near.isOnFire(), "it burst without warning"));
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(beetle.isSpent(), "it has not burst");
            helper.assertTrue(near.isOnFire(), "the one beside it is not on fire");
            helper.assertTrue(!far.isOnFire(), "it reached too far");
            helper.assertTrue(!kin.isOnFire() && !beetle.isOnFire(), "it burned itself or its kin");
            beetle.invulnerableTime = 0;
            beetle.hurt(helper.getLevel().damageSources().mobAttack(near), 1.0F);
            helper.assertTrue(beetle.isAlive() && !beetle.isFlaring(), "it flared twice");
            helper.succeed();
        });
    }

    /** Killed while its glands swell, it never bursts. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void fireBeetleKilledInTimeDoesNotBurst(GameTestHelper helper) {
        FireBeetle beetle = still(helper, GMMTest.FIRE_BEETLE.get(), CENTER);
        Husk near = still(helper, EntityType.HUSK, new BlockPos(6, 2, 7));
        beetle.hurt(helper.getLevel().damageSources().mobAttack(near), 6.0F);
        helper.assertTrue(beetle.isFlaring(), "it did not flare");
        helper.runAfterDelay(12, () -> beetle.hurt(helper.getLevel().damageSources().magic(), 20.0F));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(!beetle.isAlive() && !near.isOnFire(), "it burst anyway");
            helper.succeed();
        });
    }

    private static <T extends Mob> T still(GameTestHelper helper, EntityType<T> type, BlockPos at) {
        T mob = helper.spawnWithNoFreeWill(type, at);
        mob.setNoAi(true);
        return mob;
    }

    /** Facing its target, it comes right round at its own pace before it sprays, and spares its kin. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void bombardierSpraysFromItsBack(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 2, 9));
        golem.setNoAi(true);
        FireBeetle kin = helper.spawnWithNoFreeWill(GMMTest.FIRE_BEETLE.get(), new BlockPos(6, 2, 8));
        kin.setNoAi(true);
        BombardierBeetle beetle = helper.spawn(GMMTest.BOMBARDIER_BEETLE.get(), CENTER);
        face(beetle, golem.position());
        beetle.setTarget(golem);
        float[] last = {beetle.yBodyRot};
        helper.onEachTick(() -> {
            float step = Mth.degreesDifferenceAbs(last[0], beetle.yBodyRot);
            helper.assertTrue(step < 5.1F, "it turned " + step + " degrees in a tick");
            last[0] = beetle.yBodyRot;
            helper.assertTrue(!beetle.isBreathing() || offFront(beetle, golem.position()) > 170.0F,
                    "it sprayed with the target " + offFront(beetle, golem.position()) + " degrees off its front");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getHealth() == golem.getMaxHealth() - 4.0F, "the golem has lost " + (golem.getMaxHealth() - golem.getHealth())
                    + ", aiming " + beetle.isAiming() + ", target " + offFront(beetle, golem.position()) + " degrees off its front");
            helper.assertTrue(golem.getLastDamageSource().is(GMMDamageTypes.ACID_SPRAY), "it was " + golem.getLastDamageSource());
            helper.assertTrue(kin.getHealth() == kin.getMaxHealth(), "it sprayed its kin");
        });
    }

    /** Its spray spent, it comes back round and bites. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void bombardierComesBackToBite(GameTestHelper helper) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(6, 2, 8));
        golem.setNoAi(true);
        BombardierBeetle beetle = helper.spawn(GMMTest.BOMBARDIER_BEETLE.get(), CENTER);
        face(beetle, golem.position());
        beetle.setTarget(golem);
        boolean[] sprayed = {false};
        helper.onEachTick(() -> sprayed[0] |= beetle.isBreathing());
        helper.succeedWhen(() -> {
            helper.assertTrue(sprayed[0], "it has not sprayed");
            helper.assertTrue(golem.getLastDamageSource() != null && golem.getLastDamageSource().is(DamageTypes.MOB_ATTACK),
                    "it has not bitten: aiming " + beetle.isAiming() + ", target " + offFront(beetle, golem.position()) + " degrees off its front");
        });
    }

    private static boolean hunted(GameTestHelper helper, Player player) {
        return !helper.getLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0D), mob -> mob.getTarget() == player).isEmpty();
    }

    /** What a fresh beetle at the centre, facing {@code ahead}, loses to a blow of 8 from {@code from}. */
    private static float loss(GameTestHelper helper, BlockPos ahead, BlockPos from, boolean magic) {
        return loss(helper, GMMTest.GIANT_BEETLE.get(), ahead, from, magic);
    }

    private static float loss(GameTestHelper helper, EntityType<? extends GiantBeetle> type, BlockPos ahead, BlockPos from, boolean magic) {
        GiantBeetle beetle = helper.spawnWithNoFreeWill(type, CENTER);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, from);
        face(beetle, Vec3.atBottomCenterOf(helper.absolutePos(ahead)));
        DamageSource source = magic ? helper.getLevel().damageSources().indirectMagic(husk, husk) : helper.getLevel().damageSources().mobAttack(husk);
        beetle.hurt(source, 8.0F);
        float loss = beetle.getMaxHealth() - beetle.getHealth();
        beetle.discard();
        husk.discard();
        return loss;
    }

    /** Kept off for a while, it may have backed right off the edge of the floor. */
    private static void putBack(GameTestHelper helper, Mob mob, BlockPos at) {
        Vec3 pos = Vec3.atBottomCenterOf(helper.absolutePos(at));
        mob.getNavigation().stop();
        mob.moveTo(pos.x, pos.y, pos.z);
    }

    private static Husk nookHolder(GameTestHelper helper, BlockPos nook) {
        for (int y = 0; y <= 2; y++) {
            for (int x = 0; x <= 12; x++) {
                helper.setBlock(new BlockPos(x, 2 + y, nook.getZ() - 1), Blocks.STONE);
                if (x != nook.getX()) {
                    helper.setBlock(new BlockPos(x, 2 + y, nook.getZ()), Blocks.STONE);
                }
            }
        }
        helper.setBlock(nook.above(2), Blocks.STONE);
        return holder(helper, nook, nook.south(4), Items.TORCH.getDefaultInstance());
    }

    private static Husk holder(GameTestHelper helper, BlockPos at, BlockPos lookAt, ItemStack held) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        husk.setNoAi(true);
        husk.setItemInHand(InteractionHand.MAIN_HAND, held);
        face(husk, Vec3.atBottomCenterOf(helper.absolutePos(lookAt)));
        return husk;
    }

    private static void face(LivingEntity entity, Vec3 at) {
        float yaw = yawTo(entity, at);
        entity.setYRot(yaw);
        entity.setYBodyRot(yaw);
        entity.setYHeadRot(yaw);
    }

    private static float offFront(LivingEntity entity, Vec3 at) {
        return Mth.degreesDifferenceAbs(yawTo(entity, at), entity.getYHeadRot());
    }

    private static float yawTo(LivingEntity entity, Vec3 at) {
        Vec3 way = at.subtract(entity.position());
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }
}
