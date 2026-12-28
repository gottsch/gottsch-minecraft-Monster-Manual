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
import mod.gottsch.forge.gmm.core.entity.monster.mage.BlackMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BrownMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.RedMage;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MagmaMephit;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.SmokeMephit;
import mod.gottsch.forge.gmm.core.entity.projectile.DisintegrateSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FireballSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FirewallColumnSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.ParalysisSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.ScorchingRaySpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Headless checks of the Red and Black Mages, their spells and their mephits:
 * {@code gradlew runTestGameTestServer}. A spell that may miss has a wall behind its target, or it
 * would fly on into the test next door.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class MageSpellGameTests {
    private static final String FLOOR = "floor";
    private static final String NO_GRIEFING = "gmmNoGriefing";
    private static final BlockPos MAGE = new BlockPos(3, 2, 6);
    private static final BlockPos TARGET = new BlockPos(9, 2, 6);

    @BeforeBatch(batch = NO_GRIEFING)
    public static void griefingOff(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false, level.getServer());
    }

    @AfterBatch(batch = NO_GRIEFING)
    public static void griefingOn(ServerLevel level) {
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true, level.getServer());
    }

    // --- Scorching Ray -------------------------------------------------------------------------------

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void everyScorchingRayCounts(GameTestHelper helper) {
        wall(helper, 11, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        ScorchingRaySpell.cast(GMMTest.SCORCHING_RAY.get(), redMage(helper), golem);
        helper.succeedWhen(() -> helper.assertTrue(lost(golem) == 6.0F, "the rays did " + lost(golem)));
    }

    /** They fly straight: whoever steps aside once they are in the air is not hit. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void scorchingRayDoesNotSeek(GameTestHelper helper) {
        wall(helper, 11, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        ScorchingRaySpell.cast(GMMTest.SCORCHING_RAY.get(), redMage(helper), golem);
        boolean[] left = {false};
        Vec3 near = golem.position();
        helper.onEachTick(() -> {
            // out of the way of each ray as soon as it leaves, and back to draw the next
            boolean flying = rays(helper).stream().anyMatch(ScorchingRaySpell::isLaunched);
            left[0] |= flying;
            golem.setPos(near.add(0.0D, 0.0D, flying ? 4.0D : 0.0D));
        });
        helper.runAfterDelay(70, () -> {
            helper.assertTrue(left[0], "no ray ever left the hand");
            helper.assertTrue(rays(helper).isEmpty(), "a ray is still about");
            helper.assertTrue(lost(golem) == 0.0F, "a ray followed it: " + lost(golem));
            helper.succeed();
        });
    }

    // --- Fireball ------------------------------------------------------------------------------------

    /** All of it for whoever it hits, less for whoever is near, and nothing behind cover or for a fellow mage. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void fireballBursts(GameTestHelper helper) {
        wall(helper, 12, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        IronGolem near = golem(helper, new BlockPos(9, 2, 9));
        BrownMage friend = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), new BlockPos(9, 2, 4));
        FireballSpell.cast(GMMTest.FIREBALL.get(), redMage(helper), golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(lost(golem) == 8.0F, "the direct hit did " + lost(golem));
            helper.assertTrue(golem.isOnFire(), "it is not alight");
            helper.assertTrue(lost(near) > 3.0F && lost(near) < 8.0F, "the edge did " + lost(near));
            helper.assertTrue(friend.getHealth() == friend.getMaxHealth() && !friend.isOnFire(), "it burned a fellow mage");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void coverStopsFireballAndItBreaksNothing(GameTestHelper helper) {
        wall(helper, 7, Blocks.OAK_PLANKS);
        IronGolem golem = golem(helper, new BlockPos(9, 2, 6));
        FireballSpell.cast(GMMTest.FIREBALL.get(), redMage(helper), golem);
        helper.assertEntityPresent(GMMTest.FIREBALL.get());
        helper.runAfterDelay(40, () -> {
            helper.assertEntityNotPresent(GMMTest.FIREBALL.get());
            helper.assertTrue(lost(golem) == 0.0F, "it burned through the wall: " + lost(golem));
            for (int y = 2; y <= 5; y++) {
                helper.assertBlockPresent(Blocks.OAK_PLANKS, new BlockPos(7, y, 6));
            }
            helper.succeed();
        });
    }

    /** Hit back at its caster it is the striker's: it burns the mage's friends, and spares the striker. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void fireballCanBeKnockedBack(GameTestHelper helper) {
        wall(helper, 1, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        BlackMage caster = helper.spawnWithNoFreeWill(GMMTest.BLACK_MAGE.get(), MAGE);
        FireballSpell.cast(GMMTest.FIREBALL.get(), caster, golem);
        helper.runAfterDelay(4, () -> {
            FireballSpell ball = helper.getLevel().getEntities(GMMTest.FIREBALL.get(), spell -> spell.getOwner() == caster).get(0);
            Vec3 back = caster.getBoundingBox().getCenter().subtract(golem.getEyePosition());
            golem.setYRot((float) Math.toDegrees(Math.atan2(-back.x, back.z)));
            golem.setYHeadRot(golem.getYRot());
            golem.setXRot(0.0F);
            helper.assertTrue(ball.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F), "it could not be hit");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(caster.getHealth() < caster.getMaxHealth(), "it did not come back");
            helper.assertTrue(lost(golem) == 0.0F, "it burned the striker");
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void redMageIsImmuneToFire(GameTestHelper helper) {
        RedMage mage = redMage(helper);
        helper.assertTrue(mage.getMaxHealth() == 26.0F, "max health is " + mage.getMaxHealth());
        IronGolem golem = golem(helper, TARGET);
        FireballSpell.cast(GMMTest.FIREBALL.get(), golem, mage);
        FirewallColumnSpell.cast(GMMTest.FIREWALL_COLUMN.get(), golem, mage);
        wall(helper, 1, Blocks.STONE);
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(mage.getHealth() == mage.getMaxHealth(), "fire hurt it: " + mage.getHealth());
            helper.succeed();
        });
    }

    // --- Firewall ------------------------------------------------------------------------------------

    /** Nine columns less a gap of two, and never a gap right in front of the target. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void firewallHasOneGapAndBurns(GameTestHelper helper) {
        wall(helper, 12, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        BrownMage friend = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), new BlockPos(6, 2, 6));
        RedMage mage = redMage(helper);
        FirewallColumnSpell.cast(GMMTest.FIREWALL_COLUMN.get(), mage, golem);
        List<? extends FirewallColumnSpell> columns = helper.getLevel().getEntities(GMMTest.FIREWALL_COLUMN.get(), column -> column.getOwner() == mage);
        helper.assertTrue(columns.size() == 7, "there are " + columns.size() + " columns");
        helper.assertTrue(columns.stream().anyMatch(column -> Math.abs(column.getZ() - mage.getZ()) < 0.1D), "the gap is right in front of the target");
        boolean[] burned = {false};
        helper.succeedWhen(() -> {
            burned[0] |= lost(golem) >= 4.0F && golem.isOnFire();
            helper.assertTrue(burned[0], "it did not burn its target: " + lost(golem));
            helper.assertTrue(friend.getHealth() == friend.getMaxHealth(), "it burned a fellow mage");
            helper.assertEntityNotPresent(GMMTest.FIREWALL_COLUMN.get());     // the wall at the end put it out
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void coverStopsFirewall(GameTestHelper helper) {
        wall(helper, 6, Blocks.STONE);
        IronGolem golem = golem(helper, TARGET);
        FirewallColumnSpell.cast(GMMTest.FIREWALL_COLUMN.get(), redMage(helper), golem);
        helper.assertEntityPresent(GMMTest.FIREWALL_COLUMN.get());
        helper.runAfterDelay(50, () -> {
            helper.assertEntityNotPresent(GMMTest.FIREWALL_COLUMN.get());
            helper.assertTrue(lost(golem) == 0.0F, "it came through the wall");
            helper.succeed();
        });
    }

    /** A tree puts out the column that meets it, and only that one. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void treeStopsOneFirewallColumn(GameTestHelper helper) {
        wall(helper, 12, Blocks.STONE);
        for (int y = 2; y <= 5; y++) {
            helper.setBlock(new BlockPos(7, y, 6), Blocks.OAK_LOG);
        }
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(8, 2, 6));
        husk.setNoAi(true);
        RedMage mage = redMage(helper);
        FirewallColumnSpell.cast(GMMTest.FIREWALL_COLUMN.get(), mage, husk);
        double past = helper.absoluteVec(new Vec3(9.0D, 2.0D, 6.5D)).x;
        int[] most = {0};
        helper.onEachTick(() -> {
            List<? extends FirewallColumnSpell> beyond = helper.getLevel().getEntities(GMMTest.FIREWALL_COLUMN.get(),
                    column -> column.getOwner() == mage && column.getX() > past);
            most[0] = Math.max(most[0], beyond.size());
            helper.assertTrue(beyond.stream().noneMatch(column -> Math.abs(column.getZ() - mage.getZ()) < 0.6D), "a column came through the tree");
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(most[0] == 6, most[0] + " columns got past the tree, not 6");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "it burned whoever was behind the tree");
            helper.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(7, 2, 6));
            helper.succeed();
        });
    }

    // --- casting -------------------------------------------------------------------------------------

    /** Crowded, it runs between spells, but from the moment its hand goes up it stands. */
    @GameTest(template = FLOOR, timeoutTicks = 400)
    public static void mageStandsStillToCast(GameTestHelper helper) {
        for (int i = 0; i <= 12; i++) {
            for (int y = 2; y <= 4; y++) {
                for (BlockPos pos : List.of(new BlockPos(i, y, 0), new BlockPos(i, y, 12), new BlockPos(0, y, i), new BlockPos(12, y, i))) {
                    helper.setBlock(pos, Blocks.OBSIDIAN);
                }
            }
        }
        BrownMage mage = helper.spawn(GMMTest.BROWN_MAGE.get(), new BlockPos(5, 2, 6));
        mage.delaySummon(10000);
        IronGolem golem = golem(helper, new BlockPos(2, 2, 6));
        mage.setTarget(golem);
        int[] casting = {0, 0};      // ticks into this charge, charges finished
        double[] ran = {0.0D};
        Vec3[] last = {mage.position()};
        helper.onEachTick(() -> {
            double moved = mage.position().subtract(last[0]).horizontalDistance();
            last[0] = mage.position();
            if (mage.isCasting()) {
                // a stride or two to come to a stop
                helper.assertTrue(++casting[0] < 8 || moved < 0.01D, "it moved " + moved + " in the middle of a spell");
            } else {
                casting[1] += casting[0] > 0 ? 1 : 0;
                casting[0] = 0;
                ran[0] += casting[1] > 0 ? moved : 0.0D;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(casting[1] >= 2, "it has cast " + casting[1] + " times");
            helper.assertTrue(ran[0] > 1.0D, "it did not back away between spells: " + ran[0]);
        });
    }

    // --- the Black Mage's ----------------------------------------------------------------------------

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void blackMageSpellsLand(GameTestHelper helper) {
        wall(helper, 12, Blocks.OBSIDIAN);
        BlackMage mage = helper.spawnWithNoFreeWill(GMMTest.BLACK_MAGE.get(), MAGE);
        helper.assertTrue(mage.getMaxHealth() == 40.0F, "max health is " + mage.getMaxHealth());
        IronGolem harmed = golem(helper, new BlockPos(9, 2, 2));
        IronGolem held = golem(helper, TARGET);
        IronGolem burned = golem(helper, new BlockPos(9, 2, 10));
        ServerLevel level = helper.getLevel();
        GMMHurtingProjectile.launch(new HarmSpell(GMMTest.HARM.get(), level), mage, harmed);
        GMMHurtingProjectile.launch(new ParalysisSpell(GMMTest.PARALYSIS.get(), level), mage, held);
        GMMHurtingProjectile.launch(new DisintegrateSpell(GMMTest.DISINTEGRATE.get(), level), mage, burned);
        boolean[] paralyzed = {false};
        helper.succeedWhen(() -> {
            paralyzed[0] |= held.hasEffect(GMMMobEffects.PARALYZED.get());
            helper.assertTrue(lost(harmed) > 0.0F, "harm missed");
            helper.assertTrue(paralyzed[0], "paralysis missed");
            helper.assertTrue(lost(burned) == 8.0F, "disintegrate did " + lost(burned));
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void disintegrateBreaksBlocks(GameTestHelper helper) {
        disintegrateDirt(helper);
        helper.succeedWhen(() -> helper.assertBlockNotPresent(Blocks.DIRT, new BlockPos(6, 3, 6)));
    }

    @GameTest(template = FLOOR, timeoutTicks = 100, batch = NO_GRIEFING)
    public static void disintegrateHeedsMobGriefing(GameTestHelper helper) {
        disintegrateDirt(helper);
        helper.runAfterDelay(50, () -> {
            helper.assertEntityNotPresent(GMMTest.DISINTEGRATE.get());
            for (int y = 2; y <= 5; y++) {
                helper.assertBlockPresent(Blocks.DIRT, new BlockPos(6, y, 6));
            }
            helper.succeed();
        });
    }

    private static void disintegrateDirt(GameTestHelper helper) {
        wall(helper, 6, Blocks.DIRT);
        wall(helper, 7, Blocks.OBSIDIAN);
        BlackMage mage = helper.spawnWithNoFreeWill(GMMTest.BLACK_MAGE.get(), MAGE);
        GMMHurtingProjectile.launch(new DisintegrateSpell(GMMTest.DISINTEGRATE.get(), helper.getLevel()), mage, golem(helper, TARGET));
        helper.assertEntityPresent(GMMTest.DISINTEGRATE.get());
    }

    /** The creature comes first, and sooner than any other spell would. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void summoningIsQuick(GameTestHelper helper) {
        BrownMage mage = helper.spawn(GMMTest.BROWN_MAGE.get(), new BlockPos(2, 2, 6));
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(9, 2, 6));
        golem.setNoAi(true);
        mage.setTarget(golem);
        int[] charged = {0};
        helper.onEachTick(() -> charged[0] += mage.isCasting() && mage.getSummoned().isEmpty() ? 1 : 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(mage.getSummoned().size() == 1, "nothing came");
            helper.assertTrue(charged[0] >= 35 && charged[0] <= 45, "it took " + charged[0]);
        });
    }

    /** Crowded, it stays put for as long as a spell is charging, then gets clear in one jump. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void crowdedBlackMageBlinksButNotMidSpell(GameTestHelper helper) {
        for (int x : new int[] {0, 12}) {
            wall(helper, x, Blocks.OBSIDIAN);
        }
        BlackMage mage = helper.spawn(GMMTest.BLACK_MAGE.get(), MAGE);
        mage.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        IronGolem golem = golem(helper, TARGET);
        mage.setTarget(golem);
        Vec3 start = mage.position();
        boolean[] seen = {false, false};     // crowded mid-spell, blinked
        helper.onEachTick(() -> {
            boolean blinked = mage.position().distanceTo(start) > 1.5D;
            if (!seen[0] && mage.isCasting()) {
                golem.setPos(start.add(2.0D, 0.0D, 0.0D));
                seen[0] = true;
            } else if (seen[0] && !seen[1]) {
                helper.assertTrue(!blinked || !mage.isCasting(), "it blinked in the middle of a spell");
            }
            seen[1] |= blinked;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(seen[0], "it never charged a spell");
            helper.assertTrue(mage.distanceTo(golem) >= 4.9F, "it is still " + mage.distanceTo(golem) + " away");
        });
    }

    // --- mephits -------------------------------------------------------------------------------------

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void magmaBreathBurns(GameTestHelper helper) {
        IronGolem golem = golem(helper, new BlockPos(6, 2, 6));
        MagmaMephit mephit = helper.spawn(GMMTest.MAGMA_MEPHIT.get(), MAGE);
        mephit.setTarget(golem);
        helper.succeedWhen(() -> helper.assertTrue(golem.isOnFire(), "it is not alight"));
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void smokeBreathBlindsWithoutHurting(GameTestHelper helper) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(6, 2, 6));
        SmokeMephit mephit = helper.spawn(GMMTest.SMOKE_MEPHIT.get(), MAGE);
        mephit.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(0.0D);     // its claws are another matter
        mephit.setTarget(husk);
        helper.succeedWhen(() -> {
            helper.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "it is not blind");
            helper.assertTrue(husk.getHealth() == husk.getMaxHealth(), "the breath did damage");
        });
    }

    @GameTest(template = FLOOR)
    public static void magmaAndSmokeBurst(GameTestHelper helper) {
        MagmaMephit magma = helper.spawnWithNoFreeWill(GMMTest.MAGMA_MEPHIT.get(), new BlockPos(3, 2, 3));
        IronGolem burned = golem(helper, new BlockPos(5, 2, 3));
        SmokeMephit smoke = helper.spawnWithNoFreeWill(GMMTest.SMOKE_MEPHIT.get(), new BlockPos(3, 2, 10));
        IronGolem blinded = golem(helper, new BlockPos(5, 2, 10));
        magma.hurt(helper.getLevel().damageSources().mobAttack(burned), 1000.0F);
        smoke.hurt(helper.getLevel().damageSources().mobAttack(blinded), 1000.0F);
        helper.assertTrue(lost(burned) == 3.0F && burned.isOnFire(), "the magma burst did " + lost(burned));
        helper.assertTrue(blinded.hasEffect(MobEffects.BLINDNESS) && lost(blinded) == 0.0F, "the smoke burst missed, or hurt");
        helper.succeed();
    }

    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void eachMageSummonsItsOwnMephit(GameTestHelper helper) {
        for (int z = 2; z <= 5; z++) {
            for (int x = 1; x <= 11; x++) {
                helper.setBlock(new BlockPos(x, z, 6), Blocks.OBSIDIAN);     // a wall between the two
            }
        }
        wall(helper, 12, Blocks.OBSIDIAN);
        RedMage red = helper.spawn(GMMTest.RED_MAGE.get(), new BlockPos(3, 2, 3));
        BlackMage black = helper.spawn(GMMTest.BLACK_MAGE.get(), new BlockPos(3, 2, 9));
        for (Mob mage : List.of(red, black)) {
            mage.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        }
        red.setTarget(golem(helper, new BlockPos(10, 2, 3)));
        black.setTarget(golem(helper, new BlockPos(10, 2, 9)));
        helper.succeedWhen(() -> {
            helper.assertTrue(red.getSummoned().size() == 1 && red.getSummoned().get(0) instanceof MagmaMephit, "red has " + red.getSummoned());
            helper.assertTrue(black.getSummoned().size() == 1 && black.getSummoned().get(0) instanceof SmokeMephit, "black has " + black.getSummoned());
        });
    }

    // --- helpers -------------------------------------------------------------------------------------

    private static RedMage redMage(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(GMMTest.RED_MAGE.get(), MAGE);
    }

    private static IronGolem golem(GameTestHelper helper, BlockPos pos) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, pos);
        golem.setNoAi(true);     // it stays where it is put
        return golem;
    }

    private static List<? extends ScorchingRaySpell> rays(GameTestHelper helper) {
        Vec3 middle = helper.absoluteVec(new Vec3(6.5D, 3.0D, 6.5D));
        return helper.getLevel().getEntities(GMMTest.SCORCHING_RAY.get(), (Entity ray) -> ray.position().distanceTo(middle) < 12.0D);
    }

    private static float lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    /** Right across the floor at x. */
    private static void wall(GameTestHelper helper, int x, Block block) {
        for (int y = 2; y <= 5; y++) {
            for (int z = 0; z <= 12; z++) {
                helper.setBlock(new BlockPos(x, y, z), block);
            }
        }
    }
}
