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

import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.monster.spider.Cocoon;
import mod.gottsch.forge.gmm.core.entity.monster.spider.CryptSpider;
import mod.gottsch.forge.gmm.core.entity.monster.spider.CryptSpiderling;
import mod.gottsch.forge.gmm.core.entity.monster.spider.WebSpider;
import mod.gottsch.forge.gmm.core.entity.projectile.WebSnare;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Checks of the Web Spider and the Crypt Spider: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class SpiderGameTests {
    private static final String FLOOR = "floor";

    /** It spits from a distance, and the web lands where its target stands. */
    @GameTest(template = FLOOR, timeoutTicks = 160)
    public static void webSpiderWebsItsTarget(GameTestHelper helper) {
        WebSpider spider = helper.spawn(GMMTest.WEB_SPIDER.get(), new BlockPos(2, 2, 6));
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(9, 2, 6));
        spider.setTarget(pig);
        helper.succeedWhen(() -> {
            helper.assertTrue(pig.hasEffect(GMMMobEffects.WEBBED.get()), "the pig is not caught");
            helper.assertTrue(!near(helper, WebSnare.class).isEmpty(), "there is no web");
            helper.assertTrue(!spider.hasEffect(GMMMobEffects.WEBBED.get()), "it caught itself");
        });
    }

    /** Six tenths of walking speed in it, all of it again soon after, and nothing at all for a spider. */
    @GameTest(template = FLOOR)
    public static void webSlowsButNotSpiders(GameTestHelper helper) {
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(4, 2, 4));
        Spider vanilla = helper.spawnWithNoFreeWill(EntityType.SPIDER, new BlockPos(9, 2, 9));
        double full = pig.getAttributeValue(Attributes.MOVEMENT_SPEED);
        web(helper, pig.position());
        web(helper, vanilla.position());
        helper.runAfterDelay(20, () -> {
            double share = pig.getAttributeValue(Attributes.MOVEMENT_SPEED) / full;
            helper.assertTrue(Math.abs(share - 0.6D) < 0.01D, "the pig walks at " + share);
            helper.assertTrue(!vanilla.hasEffect(GMMMobEffects.WEBBED.get()), "the spider is caught");
            pig.setPos(helper.absoluteVec(new Vec3(7.5D, 2.0D, 2.5D)));
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(pig.getAttributeValue(Attributes.MOVEMENT_SPEED) == full, "it is still slow");
            helper.succeed();
        });
    }

    /** A fist takes a few blows, a sword one, and a second web on the same spot only renews the first. */
    @GameTest(template = FLOOR)
    public static void webCanBeCut(GameTestHelper helper) {
        Vec3 at = helper.absoluteVec(new Vec3(5.5D, 2.0D, 5.5D));
        web(helper, at);
        web(helper, at);
        List<WebSnare> webs = near(helper, WebSnare.class);
        helper.assertTrue(webs.size() == 1, webs.size() + " webs");
        WebSnare web = webs.get(0);
        web.hurt(helper.getLevel().damageSources().generic(), 1.0F);
        helper.assertTrue(!web.isRemoved(), "a fist tore it at once");
        web.hurt(helper.getLevel().damageSources().generic(), 4.0F);
        helper.assertTrue(web.isRemoved(), "a sword did not cut it");
        helper.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 360)
    public static void webFallsApart(GameTestHelper helper) {
        web(helper, helper.absoluteVec(new Vec3(5.5D, 2.0D, 5.5D)));
        helper.runAfterDelay(280, () -> helper.assertTrue(near(helper, WebSnare.class).size() == 1, "it went too soon"));
        helper.runAfterDelay(310, () -> {
            helper.assertTrue(near(helper, WebSnare.class).isEmpty(), "it is still there");
            helper.succeed();
        });
    }

    /** Two or three cocoons with one that spawns, on the floor and apart. */
    @GameTest(template = FLOOR)
    public static void cryptSpiderBringsItsClutch(GameTestHelper helper) {
        spawn(helper, MobSpawnType.SPAWN_EGG);
        helper.runAfterDelay(10, () -> {
            List<Cocoon> clutch = near(helper, Cocoon.class);
            helper.assertTrue(clutch.size() >= 2 && clutch.size() <= 3, clutch.size() + " cocoons");
            CryptSpider spider = near(helper, CryptSpider.class).get(0);
            clutch.forEach(cocoon -> {
                helper.assertTrue(cocoon.onGround(), "one hangs in the air");
                helper.assertTrue(cocoon.hasLineOfSight(spider), "one is out of sight");
            });
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void conjuredCryptSpiderComesAlone(GameTestHelper helper) {
        spawn(helper, MobSpawnType.MOB_SUMMONED);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(near(helper, Cocoon.class).isEmpty(), "it brought cocoons");
            helper.succeed();
        });
    }

    /** Nothing happens until a player is near; then it stirs, and hatches once. */
    @GameTest(template = FLOOR, timeoutTicks = 420)
    public static void cocoonHatchesForAPlayer(GameTestHelper helper) {
        Cocoon cocoon = helper.spawn(GMMTest.COCOON.get(), new BlockPos(5, 2, 5));
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absoluteVec(new Vec3(8.5D, 2.0D, 5.5D)));
        helper.runAfterDelay(80, () -> helper.getLevel().addFreshEntity(player));
        boolean[] stirred = {false};
        helper.onEachTick(() -> stirred[0] |= cocoon.isStirring());
        helper.runAfterDelay(270, () -> helper.assertTrue(cocoon.isAlive(), "it did not wait for the player"));
        helper.runAfterDelay(345, () -> {
            int young = near(helper, CryptSpiderling.class).size();
            player.discard();
            helper.assertTrue(cocoon.isRemoved() && stirred[0], "it did not stir and hatch");
            helper.assertTrue(young >= 2 && young <= 3, young + " spiderlings");
            helper.succeed();
        });
    }

    /** From the very middle of a block, where a spawn egg puts it, and with its cocoons still whole. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void cryptSpiderHuntsBesideItsCocoons(GameTestHelper helper) {
        spawn(helper, MobSpawnType.SPAWN_EGG);
        helper.runAfterDelay(5, () -> hunts(helper, near(helper, CryptSpider.class).get(0)));
    }

    @GameTest(template = FLOOR, timeoutTicks = 160)
    public static void webSpiderClosesIn(GameTestHelper helper) {
        hunts(helper, helper.spawn(GMMTest.WEB_SPIDER.get(), new BlockPos(6, 2, 6)));
    }

    private static void hunts(GameTestHelper helper, Mob spider) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(2, 2, 2));
        spider.setTarget(golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "it has not bitten; it is "
                + spider.distanceTo(golem) + " away"));
    }

    /** A sword's two blows, the second when it is about to hatch; then past the time it would have. */
    @GameTest(template = FLOOR, timeoutTicks = 340)
    public static void cocoonBrokenLateIsEmpty(GameTestHelper helper) {
        Cocoon cocoon = helper.spawn(GMMTest.COCOON.get(), new BlockPos(5, 2, 5));
        Player player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absoluteVec(new Vec3(8.5D, 2.0D, 5.5D)));
        helper.getLevel().addFreshEntity(player);
        helper.runAfterDelay(30, () -> cocoon.hurt(cocoon.damageSources().playerAttack(player), 5.0F));
        boolean[] broken = {false};
        helper.onEachTick(() -> {
            if (cocoon.isStirring() && !broken[0]) {
                broken[0] = cocoon.hurt(cocoon.damageSources().playerAttack(player), 5.0F);
            }
            // looked for here, close by, before any from another room can stray in
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(CryptSpiderling.class, cocoon.getBoundingBox().inflate(1.0D)).isEmpty(), "something came out");
        });
        helper.runAfterDelay(300, () -> {
            player.discard();
            helper.assertTrue(broken[0] && cocoon.isRemoved(), "it was not broken in time");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void brokenCocoonIsEmpty(GameTestHelper helper) {
        Cocoon cocoon = helper.spawn(GMMTest.COCOON.get(), new BlockPos(5, 2, 5));
        cocoon.hurt(helper.getLevel().damageSources().generic(), 7.0F);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(cocoon.isRemoved(), "it is still there");
            helper.assertTrue(near(helper, CryptSpiderling.class).isEmpty(), "something came out");
            helper.succeed();
        });
    }

    private static void web(GameTestHelper helper, Vec3 at) {
        WebSnare.spread(GMMTest.WEB_SNARE.get(), helper.getLevel(), at, null);
    }

    private static void spawn(GameTestHelper helper, MobSpawnType type) {
        CryptSpider spider = GMMTest.CRYPT_SPIDER.get().create(helper.getLevel());
        spider.moveTo(helper.absoluteVec(new Vec3(6.5D, 2.0D, 6.5D)));
        ForgeEventFactory.onFinalizeSpawn(spider, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(spider.blockPosition()), type, null, null);
        helper.getLevel().addFreshEntity(spider);
    }

    /** Everything of a kind in this test's own room. */
    private static <T extends Entity> List<T> near(GameTestHelper helper, Class<T> kind) {
        return helper.getLevel().getEntitiesOfClass(kind, new AABB(helper.absolutePos(new BlockPos(6, 3, 6))).inflate(6.5D, 4.0D, 6.5D));
    }
}
