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

import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.Daemon;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import mod.gottsch.forge.gmm.core.entity.monster.Minotaur;
import mod.gottsch.forge.gmm.core.entity.monster.Shadowlord;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Beholder;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.DeathTyrant;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Gazer;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Spectator;
import mod.gottsch.forge.gmm.core.entity.monster.skeleton.SkeletonChampion;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Wight;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.RayOfFrostSpell;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The spell lists of the older casters, and beams held by casters that are not mages.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class CasterGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos CASTER = new BlockPos(2, 2, 6);
    private static final BlockPos TARGET = new BlockPos(9, 2, 6);

    /** Every spell in each list turns up, each with a color of its own. */
    /** Health and XP by weight of boss. The last four are not registered here, so they borrow a type. */
    @GameTest(template = FLOOR)
    public static void bossesAreWorthTheirWeight(GameTestHelper helper) {
        worth(helper, GMMTest.SHADOWLORD.get().create(helper.getLevel()), 80.0F, 40);
        worth(helper, GMMTest.BEHOLDER.get().create(helper.getLevel()), 50.0F, 35);
        worth(helper, GMMTest.DEATH_TYRANT.get().create(helper.getLevel()), 50.0F, 40);
        worth(helper, GMMTest.DAEMON.get().create(helper.getLevel()), 80.0F, 50);
        worth(helper, GMMTest.BODAK.get().create(helper.getLevel()), 53.0F, 15);
        for (Mob mob : List.of(new Wight(EntityType.ZOMBIE, helper.getLevel()), new Minotaur(EntityType.ZOMBIE, helper.getLevel()),
                new SkeletonChampion(EntityType.SKELETON, helper.getLevel()))) {
            helper.assertTrue(mob.getExperienceReward() == 15, mob.getClass().getSimpleName() + " gives " + mob.getExperienceReward());
        }
        helper.assertTrue(GMMTest.SHADOWLORD.get().create(helper.getLevel()).requiresCustomPersistence(), "the Shadowlord despawns");
        helper.succeed();
    }

    /** A Daemon met in the wild gives XP, a summoned one none. */
    @GameTest(template = FLOOR)
    public static void summonedDaemonGivesNoExperience(GameTestHelper helper) {
        Daemon wild = GMMTest.DAEMON.get().create(helper.getLevel());
        Daemon summoned = GMMTest.DAEMON.get().create(helper.getLevel());
        Ownership.stampOwnership(summoned, helper.spawnWithNoFreeWill(GMMTest.BEHOLDER.get(), new BlockPos(5, 3, 5)), OwnershipType.SUMMONED, 1200);
        helper.assertTrue(wild.shouldDropExperience() && !summoned.shouldDropExperience(), "wrong one pays");
        helper.succeed();
    }

    private static void worth(GameTestHelper helper, Mob mob, float health, int xp) {
        helper.assertTrue(mob.getMaxHealth() == health && mob.getExperienceReward() == xp,
                mob.getClass().getSimpleName() + " has " + mob.getMaxHealth() + " health and gives " + mob.getExperienceReward());
    }

    @GameTest(template = FLOOR)
    public static void everyListHoldsItsSpells(GameTestHelper helper) {
        holds(helper, "Beholder", Beholder.spellCaster, 4);
        holds(helper, "Death Tyrant", DeathTyrant.spells, 3);
        holds(helper, "Gazer", Gazer.spellCaster, 2);
        holds(helper, "Spectator", Spectator.spells, 2);
        holds(helper, "Shadowlord", Shadowlord.spells, 2);
        helper.succeed();
    }

    private static void holds(GameTestHelper helper, String name, WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells, int count) {
        Map<Integer, Integer> drawn = new HashMap<>();
        for (int i = 0; i < 500; i++) {
            drawn.merge(spells.next().chargeColor(), 1, Integer::sum);
        }
        helper.assertTrue(drawn.size() == count && !drawn.containsKey(-1), name + " drew " + drawn);
    }

    /** A mod that only sets the old single launcher still has a mob that casts. */
    @GameTest(template = FLOOR)
    public static void singleLauncherStillWorks(GameTestHelper helper) {
        CastSpellGoal.SpellLauncher single = (caster, target, x, y, z) -> { };
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> other = new WeightedCollection<Integer, CastSpellGoal.SpellLauncher>()
                .add(1, (caster, target, x, y, z) -> { });
        helper.assertTrue(CastSpellGoal.pool(null, single).next() == single, "the single spell was lost");
        helper.assertTrue(CastSpellGoal.pool(other, single) == other, "the pool did not win");
        helper.assertTrue(CastSpellGoal.pool(null, null) == null, "it made a pool of nothing");
        helper.succeed();
    }

    /** An arrow does not break a Shadowlord's beam. A blow does. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void blowBreaksShadowlordsBeam(GameTestHelper helper) {
        blowBreaksBeam(helper, GMMTest.SHADOWLORD.get());
    }

    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void blowBreaksBeholdersBeam(GameTestHelper helper) {
        blowBreaksBeam(helper, GMMTest.BEHOLDER.get());
    }

    private static <T extends Mob & ICastingMob> void blowBreaksBeam(GameTestHelper helper, EntityType<T> type) {
        wall(helper, 11);
        T caster = helper.spawnWithNoFreeWill(type, CASTER);
        caster.setNoGravity(true);
        IronGolem golem = golem(helper, TARGET);
        EnervationSpell.cast(GMMTest.ENERVATION.get(), caster, golem);
        helper.assertTrue(caster.isChanneling(), "it is not holding it");
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(lost(golem) > 0.0F, "it did nothing");
            caster.hurt(caster.damageSources().arrow(new Arrow(EntityType.ARROW, helper.getLevel()), golem), 6.0F);
            helper.assertTrue(caster.isChanneling(), "an arrow broke it");
            caster.invulnerableTime = 0;
            caster.hurt(caster.damageSources().mobAttack(golem), 6.0F);
            helper.assertTrue(!caster.isChanneling(), "a blow did not break it");
        });
        helper.runAfterDelay(27, () -> {
            helper.assertEntityNotPresent(GMMTest.ENERVATION.get());
            helper.succeed();
        });
    }

    /** With a mind of its own it stands to hold the beam, and starts nothing else until it is done. */
    @GameTest(template = FLOOR, timeoutTicks = 250)
    public static void shadowlordStandsToHoldItsBeam(GameTestHelper helper) {
        wall(helper, 12);
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> all = Shadowlord.spells;
        Shadowlord.spells = new WeightedCollection<Integer, CastSpellGoal.SpellLauncher>().add(1, EnervationSpell.launcher(GMMTest.ENERVATION.get()));
        Shadowlord lord;
        try {
            lord = helper.spawn(GMMTest.SHADOWLORD.get(), CASTER);
        } finally {
            Shadowlord.spells = all;
        }
        lord.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.1D);
        IronGolem golem = golem(helper, new BlockPos(11, 2, 6));
        lord.setTarget(golem);
        int[] held = {0};
        Vec3[] at = {null};
        helper.onEachTick(() -> {
            if (!lord.isChanneling()) {
                return;
            }
            helper.assertTrue(helper.getLevel().getEntities(GMMTest.ENERVATION.get(), beam -> beam.getOwner() == lord).size() == 1, "it holds two");
            if (++held[0] == 10) {
                at[0] = lord.position();
            } else if (held[0] > 10 && held[0] < 60) {
                helper.assertTrue(lord.position().distanceTo(at[0]) < 0.2D, "it walked off with it");
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(held[0] >= 60, "it held it for " + held[0]));
    }

    /** It stings, and slows. */
    @GameTest(template = FLOOR, timeoutTicks = 60)
    public static void rayOfFrostStingsAndSlows(GameTestHelper helper) {
        wall(helper, 11);
        Gazer gazer = helper.spawnWithNoFreeWill(GMMTest.GAZER.get(), CASTER);
        IronGolem golem = golem(helper, TARGET);
        GMMHurtingProjectile.launch(new RayOfFrostSpell(GMMTest.RAY_OF_FROST.get(), helper.getLevel()), gazer, golem);
        helper.succeedWhen(() -> {
            helper.assertTrue(lost(golem) == 3.0F, "it did " + lost(golem));
            helper.assertTrue(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                    && golem.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier() == 1, "it did not slow it");
            helper.assertEntityNotPresent(GMMTest.RAY_OF_FROST.get());
        });
    }

    /** Beyond its spouts it throws a fireball. */
    @GameTest(template = FLOOR, timeoutTicks = 120)
    public static void daemonThrowsFireballsFromAfar(GameTestHelper helper) {
        Daemon daemon = helper.spawn(GMMTest.DAEMON.get(), new BlockPos(1, 2, 1));
        daemon.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        IronGolem golem = golem(helper, new BlockPos(11, 2, 11));
        daemon.setTarget(golem);
        boolean[] spouted = {false};
        helper.onEachTick(() -> spouted[0] |= !helper.getLevel().getEntities(GMMTest.FIRE_SPOUT.get(), spout -> spout.getOwner() == daemon).isEmpty());
        helper.succeedWhen(() -> {
            helper.assertTrue(!helper.getLevel().getEntities(GMMTest.FIREBALL.get(), ball -> ball.getOwner() == daemon).isEmpty(), "no fireball");
            helper.assertTrue(!spouted[0], "it spouted at someone out of reach");
        });
    }

    /** Within reach of its spouts it uses those. */
    @GameTest(template = FLOOR, timeoutTicks = 120)
    public static void daemonSpoutsUpClose(GameTestHelper helper) {
        Daemon daemon = helper.spawn(GMMTest.DAEMON.get(), CASTER);
        daemon.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        daemon.setTarget(golem(helper, TARGET));
        boolean[] spouted = {false};
        helper.onEachTick(() -> {
            spouted[0] |= !helper.getLevel().getEntities(GMMTest.FIRE_SPOUT.get(), spout -> spout.getOwner() == daemon).isEmpty();
            helper.assertTrue(helper.getLevel().getEntities(GMMTest.FIREBALL.get(), ball -> ball.getOwner() == daemon).isEmpty(), "it threw a fireball up close");
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(spouted[0], "it never spouted");
            helper.succeed();
        });
    }

    // --- helpers -------------------------------------------------------------------------------------

    private static IronGolem golem(GameTestHelper helper, BlockPos pos) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, pos);
        golem.setNoAi(true);
        return golem;
    }

    private static float lost(LivingEntity entity) {
        return entity.getMaxHealth() - entity.getHealth();
    }

    private static void wall(GameTestHelper helper, int x) {
        for (int y = 2; y <= 5; y++) {
            for (int z = 0; z <= 12; z++) {
                helper.setBlock(new BlockPos(x, y, z), Blocks.OBSIDIAN);
            }
        }
    }
}
