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
import mod.gottsch.forge.gmm.core.entity.monster.vermin.CarrionCrawler;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.Stirge;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.function.Predicate;

/**
 * Headless checks of the stirge and the carrion crawler: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class BloodAndCarrionGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CENTER = new BlockPos(6, 2, 6);

    // --- stirge -------------------------------------------------------------------------------------

    /** Sent at someone in full armour, it latches on, takes exactly its fill through it, and leaves. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void stirgeDrinksItsFill(GameTestHelper helper) {
        Husk husk = husk(helper, CENTER);
        husk.setItemSlot(EquipmentSlot.CHEST, Items.DIAMOND_CHESTPLATE.getDefaultInstance());
        Stirge stirge = helper.spawn(GMMTest.STIRGE.get(), new BlockPos(2, 4, 2));
        stirge.setTarget(husk);
        helper.succeedWhen(() -> {
            helper.assertTrue(stirge.isSated(), "not full yet, " + husk.getHealth());
            helper.assertTrue(!stirge.isAttached() && stirge.getFullness() == 1.0F, "it did not let go");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth() - 4.0F, "it took " + (husk.getMaxHealth() - husk.getHealth()));
        });
    }

    /** One swing is not enough; the second puts it on the floor, stunned, and it wakes up again. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void stirgeSwattedOff(GameTestHelper helper) {
        Husk husk = husk(helper, CENTER);
        Stirge stirge = latched(helper, husk);
        helper.runAtTickTime(3, () -> husk.swing(InteractionHand.MAIN_HAND));
        helper.runAtTickTime(10, () -> {
            helper.assertTrue(stirge.isAttached(), "one swing knocked it off");
            husk.swing(InteractionHand.MAIN_HAND);
        });
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(!stirge.isAttached() && stirge.isStunned(), "two swings did not knock it off");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "it drank first");
        });
        helper.runAtTickTime(28, () -> helper.assertTrue(stirge.onGround(), "it did not fall"));
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(!stirge.isStunned(), "still stunned");
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR)
    public static void stirgeStoppedByShield(GameTestHelper helper) {
        Husk husk = husk(helper, CENTER);
        shield(husk);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(husk.isBlocking(), "the shield is not up");
            Stirge front = helper.spawnWithNoFreeWill(GMMTest.STIRGE.get(), CENTER);
            front.setPos(husk.position().add(husk.getViewVector(1.0F).scale(0.6D)).add(0.0D, 1.0D, 0.0D));
            helper.assertTrue(!front.tryLatch(husk) && !front.isAttached(), "it latched on through the shield");
            Stirge back = helper.spawnWithNoFreeWill(GMMTest.STIRGE.get(), CENTER);
            back.setPos(husk.position().subtract(husk.getViewVector(1.0F).scale(0.6D)).add(0.0D, 1.0D, 0.0D));
            helper.assertTrue(back.tryLatch(husk), "the shield covered its back");
            helper.succeed();
        });
    }

    /** Three at most on one victim, each in its own place. */
    @GameTest(template = FLOOR)
    public static void stirgesShareAVictim(GameTestHelper helper) {
        Husk husk = husk(helper, CENTER);
        Stirge first = latched(helper, husk);
        Stirge second = latched(helper, husk);
        Stirge third = latched(helper, husk);
        helper.assertTrue(first.bodySocket() != second.bodySocket() && second.bodySocket() != third.bodySocket()
                && first.bodySocket() != third.bodySocket(), "two share a place");
        helper.assertTrue(!helper.spawn(GMMTest.STIRGE.get(), CENTER).tryLatch(husk), "a fourth latched on");
        helper.succeed();
    }

    /** Spawned under a ceiling it hangs from it, stays there, and drops when it has someone to hunt. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void stirgeRoosts(GameTestHelper helper) {
        for (int x = 4; x <= 8; x++) {
            for (int z = 4; z <= 8; z++) {
                helper.setBlock(new BlockPos(x, 6, z), Blocks.STONE);
            }
        }
        Stirge stirge = (Stirge) GMMTest.spawnNaturally(helper.getLevel(), GMMTest.STIRGE.get(), Vec3.atBottomCenterOf(helper.absolutePos(CENTER)));
        double ceiling = helper.absolutePos(new BlockPos(6, 6, 6)).getY();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(stirge.isRoosting() && Math.abs(stirge.getBoundingBox().maxY - ceiling) < 0.01D, "it is not hanging from the ceiling");
            Husk husk = husk(helper, new BlockPos(9, 2, 9));
            stirge.setTarget(husk);
            helper.succeedWhen(() -> helper.assertTrue(stirge.isAttachedTo(husk), "it never dropped on them"));
        });
    }

    // --- carrion crawler ----------------------------------------------------------------------------

    @GameTest(template = FLOOR)
    public static void crawlerStats(GameTestHelper helper) {
        CarrionCrawler crawler = helper.spawnWithNoFreeWill(GMMTest.CARRION_CRAWLER.get(), CENTER);
        helper.assertTrue(crawler.getMaxHealth() == 36.0F, "max health is " + crawler.getMaxHealth());
        helper.assertTrue(crawler.getAttributeValue(Attributes.ATTACK_DAMAGE) == 4.0D, "wrong bite");
        helper.runAfterDelay(3, () -> {
            BodySegment[] segments = crawler.getSegments();
            double length = segments[segments.length - 1].getAnchor(1.0F).distanceTo(crawler.position()) + crawler.getBbWidth();
            helper.assertTrue(length > 6.5D && length < 8.0D, "it is " + length + " long");
            helper.succeed();
        });
    }

    /** Down a tunnel one block wide and one high, round its corner, to its target; body and all. */
    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void crawlerFitsTunnel(GameTestHelper helper) {
        crawlsRoundCorner(helper, 1);
    }

    /** The same with open sky over it: it must not go up the walls it brushes against. */
    @GameTest(template = FLOOR, timeoutTicks = 700)
    public static void crawlerFitsCorridor(GameTestHelper helper) {
        crawlsRoundCorner(helper, 4);
    }

    private static void crawlsRoundCorner(GameTestHelper helper, int height) {
        Predicate<BlockPos> open = pos -> pos.getX() == 2 && pos.getZ() >= 1 && pos.getZ() <= 10 || pos.getZ() == 10 && pos.getX() >= 2 && pos.getX() <= 11;
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                for (int y = 0; y < 4; y++) {
                    BlockPos pos = new BlockPos(x, 2 + y, z);
                    // the target's end is head high either way
                    if (!open.test(pos) || y >= height && x < 10) {
                        helper.setBlock(pos, Blocks.STONE);
                    }
                }
            }
        }
        Husk husk = husk(helper, new BlockPos(11, 2, 10));
        CarrionCrawler crawler = helper.spawn(GMMTest.CARRION_CRAWLER.get(), new BlockPos(2, 2, 2));
        double floor = helper.absolutePos(CENTER).getY();
        Vec3 corner = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(2, 2, 10)));
        boolean[] turned = new boolean[1];
        helper.onEachTick(() -> {
            crawler.setTarget(husk);
            helper.assertTrue(crawler.getY() - floor < 0.6D, "it climbed the wall");
            turned[0] |= crawler.position().distanceTo(corner) < 0.7D;
            if (!turned[0]) {
                return;     // still laid out straight, as it spawned
            }
            for (BodySegment segment : crawler.getSegments()) {
                Vec3 offset = segment.getAnchor(1.0F).subtract(corner);
                double off = Math.min(Math.abs(offset.x), Math.abs(offset.z));
                helper.assertTrue(off < 0.2D, "a segment is " + off + " off the middle of the corridor");
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(husk.getHealth() < husk.getMaxHealth(),
                "it is " + crawler.distanceTo(husk) + " away"));
    }

    /** Rears for a second, then roots its target; and not again until well after that has worn off. */
    @GameTest(template = FLOOR, timeoutTicks = 500)
    public static void crawlerParalyzesOnce(GameTestHelper helper) {
        Husk husk = husk(helper, new BlockPos(6, 2, 9));
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500.0D);
        husk.setHealth(500.0F);
        CarrionCrawler crawler = helper.spawn(GMMTest.CARRION_CRAWLER.get(), CENTER);
        int[] reared = {-1};
        int[] first = {-1};
        int[] ended = {-1};
        helper.onEachTick(() -> {
            crawler.setTarget(husk);
            int now = (int) helper.getTick();
            MobEffectInstance effect = husk.getEffect(GMMMobEffects.PARALYZED.get());
            if (reared[0] < 0 && crawler.isLashing()) {
                reared[0] = now;
                helper.assertTrue(crawler.getBbHeight() > 1.7F, "it did not rear up, " + crawler.getBbHeight());
            }
            if (first[0] < 0 && effect != null) {
                first[0] = now;
                helper.assertTrue(now - reared[0] >= 18 && effect.getDuration() >= 38, "no warning, or the wrong length: " + (now - reared[0]) + ", " + effect);
            } else if (first[0] >= 0 && ended[0] < 0 && effect == null) {
                ended[0] = now;
            } else if (ended[0] >= 0 && effect != null) {
                helper.assertTrue(now - ended[0] >= 115, "paralysed again after only " + (now - ended[0]));
                helper.succeed();
            }
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void crawlerLashBlocked(GameTestHelper helper) {
        Husk husk = husk(helper, new BlockPos(6, 2, 8));
        CarrionCrawler crawler = helper.spawn(GMMTest.CARRION_CRAWLER.get(), CENTER);
        face(husk, crawler);
        shield(husk);
        boolean[] lashed = new boolean[1];
        helper.onEachTick(() -> {
            crawler.setTarget(husk);
            face(husk, crawler);
            helper.assertTrue(!husk.hasEffect(GMMMobEffects.PARALYZED.get()), "it was paralysed through a shield");
            if (lashed[0] && !crawler.isLashing()) {
                helper.succeed();
            }
            lashed[0] |= crawler.isLashing();
        });
    }

    // --- helpers ------------------------------------------------------------------------------------

    private static Husk husk(GameTestHelper helper, BlockPos at) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, at);
        husk.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            husk.setItemSlot(slot, Items.AIR.getDefaultInstance());
        }
        return husk;
    }

    private static Stirge latched(GameTestHelper helper, Husk husk) {
        Stirge stirge = helper.spawn(GMMTest.STIRGE.get(), new BlockPos(6, 3, 6));
        helper.assertTrue(stirge.tryLatch(husk), "it did not latch on");
        return stirge;
    }

    private static void shield(Husk husk) {
        husk.setItemInHand(InteractionHand.OFF_HAND, Items.SHIELD.getDefaultInstance());
        husk.startUsingItem(InteractionHand.OFF_HAND);
    }

    private static void face(LivingEntity mob, LivingEntity at) {
        Vec3 toward = at.position().subtract(mob.position());
        float yaw = (float) Math.toDegrees(Math.atan2(toward.z, toward.x)) - 90.0F;
        mob.setYRot(yaw);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
    }
}
