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
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BlackMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BrownMage;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Bodak;
import mod.gottsch.forge.gmm.core.entity.projectile.DarkStarSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FingerOfDeathSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.potion.GMMPotions;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.lang.reflect.Method;
import java.util.List;

/**
 * Headless checks of the Black Mage's own spells and of what stops them:
 * {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class BlackMageGameTests {
    private static final String FLOOR = "floor";
    private static final BlockPos MAGE = new BlockPos(2, 2, 6);
    private static final BlockPos TARGET = new BlockPos(9, 2, 6);

    // --- Harm ----------------------------------------------------------------------------------------

    /** 8 a hit and two hearts of maximum health, never more than four. Anyone else's Harm is as it was. */
    @GameTest(template = FLOOR, timeoutTicks = 150)
    public static void mastersHarmTakesMaximumHealth(GameTestHelper helper) {
        wall(helper, 11);
        BlackMage mage = mage(helper);
        IronGolem golem = golem(helper, TARGET);
        IronGolem other = golem(helper, new BlockPos(9, 2, 2));
        GMMHurtingProjectile.launch(new HarmSpell(GMMTest.HARM.get(), helper.getLevel()), mage, other);
        BlackMage.castHarm(GMMTest.HARM.get(), mage, golem);
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(golem.getHealth() == 92.0F, "it is at " + golem.getHealth());
            helper.assertTrue(golem.getMaxHealth() == 96.0F, "its maximum is " + golem.getMaxHealth());
            helper.assertTrue(other.getHealth() == 94.0F && other.getMaxHealth() == 100.0F, "plain harm left " + other.getHealth() + "/" + other.getMaxHealth());
            BlackMage.castHarm(GMMTest.HARM.get(), mage, golem);
        });
        helper.runAfterDelay(70, () -> BlackMage.castHarm(GMMTest.HARM.get(), mage, golem));
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(golem.getMaxHealth() == 92.0F, "after three its maximum is " + golem.getMaxHealth());
            helper.succeed();
        });
    }

    // --- Dark Star -----------------------------------------------------------------------------------

    /** It opens where the target was, drags it back in when it is thrown clear, and crushes it. Friends are spared. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void darkStarPullsThenCrushes(GameTestHelper helper) {
        wall(helper, 12);
        BlackMage mage = mage(helper);
        Husk husk = husk(helper, new BlockPos(7, 2, 6));
        BrownMage friend = helper.spawnWithNoFreeWill(GMMTest.BROWN_MAGE.get(), new BlockPos(7, 2, 4));
        Vec3 friendAt = friend.position();
        DarkStarSpell.cast(GMMTest.DARK_STAR.get(), mage, husk);
        Vec3 clear = helper.absoluteVec(new Vec3(7.5D, 2.0D, 10.5D));
        boolean[] opened = {false};
        double[] nearest = {99.0D};
        helper.onEachTick(() -> helper.getLevel().getEntities(GMMTest.DARK_STAR.get(), star -> star.getOwner() == mage).forEach(star -> {
            if (star.isOpen() && !opened[0]) {
                opened[0] = true;
                husk.setPos(clear);
            } else if (star.isOpen()) {
                nearest[0] = Math.min(nearest[0], husk.position().subtract(star.position()).horizontalDistance());
            }
        }));
        helper.succeedWhen(() -> {
            helper.assertTrue(opened[0], "it never opened");
            helper.assertEntityNotPresent(GMMTest.DARK_STAR.get());
            helper.assertTrue(nearest[0] < 2.0D, "it dragged it no nearer than " + nearest[0]);
            helper.assertTrue(lost(husk) > 5.0F, "it did " + lost(husk));
            helper.assertTrue(lost(friend) == 0.0F && friend.position().distanceTo(friendAt) < 0.1D, "it caught a fellow mage");
        });
    }

    /** A wall is cover from the pull and from the blast. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void coverStopsDarkStar(GameTestHelper helper) {
        wall(helper, 7);
        Husk husk = husk(helper, new BlockPos(8, 2, 6));
        Vec3 at = husk.position();
        DarkStarSpell.cast(GMMTest.DARK_STAR.get(), mage(helper), husk);
        helper.runAfterDelay(20, () -> helper.assertEntityPresent(GMMTest.DARK_STAR.get()));
        helper.runAfterDelay(130, () -> {
            helper.assertEntityNotPresent(GMMTest.DARK_STAR.get());
            helper.assertTrue(lost(husk) == 0.0F, "it did " + lost(husk));
            helper.assertTrue(husk.position().distanceTo(at) < 0.1D, "it pulled through the wall");
            helper.succeed();
        });
    }

    /** Neither a second star nor a Finger of Death while there is one about. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void noFingerOfDeathBesideADarkStar(GameTestHelper helper) {
        BlackMage mage = mage(helper);
        IronGolem golem = golem(helper, TARGET);
        wall(helper, 11);
        CastSpellGoal.SpellLauncher finger = FingerOfDeathSpell.launcher(GMMTest.FINGER_OF_DEATH.get());
        CastSpellGoal.SpellLauncher star = DarkStarSpell.launcher(GMMTest.DARK_STAR.get());
        DarkStarSpell.cast(GMMTest.DARK_STAR.get(), mage, golem);
        helper.assertTrue(!finger.canCast(mage, golem) && !star.canCast(mage, golem), "it would cast with a star out");
        helper.assertTrue(finger.chargeTime(mage, 60) == 100, "it charges in " + finger.chargeTime(mage, 60));
        helper.succeed();
    }

    // --- Enervation ----------------------------------------------------------------------------------

    /** Eight pulses of 2, half of it back to the caster. */
    @GameTest(template = FLOOR, timeoutTicks = 150)
    public static void enervationDrainsAndHeals(GameTestHelper helper) {
        BlackMage mage = mage(helper);
        mage.setHealth(20.0F);
        IronGolem golem = golem(helper, TARGET);
        EnervationSpell.cast(GMMTest.ENERVATION.get(), mage, golem);
        helper.runAfterDelay(95, () -> {
            helper.assertEntityNotPresent(GMMTest.ENERVATION.get());
            helper.assertTrue(lost(golem) == 16.0F, "it drained " + lost(golem));
            helper.assertTrue(mage.getHealth() == 28.0F, "the mage is at " + mage.getHealth());
            helper.succeed();
        });
    }

    /** Sprinting sideways leaves the beam behind, after one pulse at the most. Whoever stops soon after is caught. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void sprintingOutrunsEnervation(GameTestHelper helper) {
        int[] ticks = {0};
        Husk husk = strafe(helper, 0.28D, 28, ticks);
        float[] sprinting = {0.0F};
        helper.onEachTick(() -> {
            if (ticks[0] <= 28) {
                sprinting[0] = lost(husk);
                helper.assertTrue(sprinting[0] <= 2.0F, "it kept up, and did " + sprinting[0]);
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(ticks[0] > 28 && lost(husk) > sprinting[0], "it never caught up"));
    }

    /** A walk is not enough. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void walkingDoesNotOutrunEnervation(GameTestHelper helper) {
        int[] ticks = {0};
        Husk husk = strafe(helper, 0.216D, 42, ticks);
        helper.runAfterDelay(42, () -> {
            helper.assertTrue(lost(husk) > 5.0F, "a walk got away from it: " + lost(husk));
            helper.succeed();
        });
    }

    /** A husk moved sideways across the beam, {@code speed} blocks a tick, for so many {@code ticks}. */
    private static Husk strafe(GameTestHelper helper, double speed, int forTicks, int[] ticks) {
        wall(helper, 11);
        Husk husk = husk(helper, new BlockPos(8, 2, 1));
        husk.setNoAi(true);
        Vec3 start = husk.position();
        EnervationSpell.cast(GMMTest.ENERVATION.get(), mage(helper), husk);
        helper.onEachTick(() -> {
            if (++ticks[0] <= forTicks) {
                husk.setPos(start.add(0.0D, 0.0D, speed * ticks[0]));
            }
        });
        return husk;
    }

    /** Past the end of its reach it does nothing, and a mage does not choose it for someone that far off. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void enervationHasAReach(GameTestHelper helper) {
        BlackMage mage = mage(helper);
        CastSpellGoal.SpellLauncher spell = EnervationSpell.launcher(GMMTest.ENERVATION.get());
        IronGolem golem = golem(helper, TARGET);
        helper.assertTrue(spell.canCast(mage, golem), "it would not cast at 7 blocks");
        Vec3 far = mage.position().add(0.0D, 16.0D, 0.0D);     // up, clear of the test next door
        golem.setNoGravity(true);
        golem.setPos(far);
        helper.assertTrue(!spell.canCast(mage, golem), "it would cast at 16 blocks");
        EnervationSpell.cast(GMMTest.ENERVATION.get(), mage, golem);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lost(golem) == 0.0F, "it reached 16 blocks: " + lost(golem));
            golem.discard();
            helper.succeed();
        });
    }

    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void coverBreaksEnervation(GameTestHelper helper) {
        IronGolem golem = golem(helper, TARGET);
        EnervationSpell.cast(GMMTest.ENERVATION.get(), mage(helper), golem);
        helper.runAfterDelay(15, () -> wall(helper, 6));
        helper.runAfterDelay(25, () -> {
            helper.assertEntityNotPresent(GMMTest.ENERVATION.get());
            helper.assertTrue(lost(golem) == 2.0F, "it drained " + lost(golem));
            helper.succeed();
        });
    }

    /** With its mind its own, the mage stands with its hand up for the whole beam, until it is struck. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void blowBreaksEnervation(GameTestHelper helper) {
        BlackMage mage = mageKnowing(helper, EnervationSpell.launcher(GMMTest.ENERVATION.get()));
        IronGolem golem = golem(helper, TARGET);
        mage.setTarget(golem);
        int[] held = {0};
        Vec3[] at = {null};
        helper.onEachTick(() -> {
            if (!mage.isChanneling()) {
                return;
            }
            at[0] = at[0] == null ? mage.position() : at[0];
            helper.assertTrue(mage.isCasting(), "its hand came down after " + held[0]);
            helper.assertTrue(mage.position().distanceTo(at[0]) < 0.3D, "it walked off");
            if (++held[0] == 40) {
                mage.hurt(helper.getLevel().damageSources().mobAttack(golem), 1.0F);
                helper.assertTrue(!mage.isChanneling() && !mage.isCasting(), "the blow did not break it");
                helper.assertEntityNotPresent(GMMTest.ENERVATION.get());
                helper.succeed();
            }
        });
    }

    /** Holding the beam, it begins no other spell: that would leave its hand glowing in the wrong color. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void handKeepsItsColorWhileHoldingEnervation(GameTestHelper helper) {
        int otherColor = 0x00FF00;
        boolean[] beganAnother = {false};
        BlackMage mage = mageKnowing(helper, new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                EnervationSpell.cast(GMMTest.ENERVATION.get(), caster, target);
            }

            @Override
            public boolean canCast(Mob caster, LivingEntity target) {
                beganAnother[0] |= caster instanceof BlackMage black && black.isChanneling();
                return true;
            }

            @Override
            public int chargeColor() {
                return beganAnother[0] ? otherColor : EnervationSpell.COLOR;
            }

            /** Goals are asked whether to go on only every other tick: an odd charge leaves a tick over after the cast. */
            @Override
            public int chargeTime(Mob caster, int usual) {
                return 21;
            }
        });
        IronGolem golem = golem(helper, TARGET);
        // not at once: on its first tick a mob's goals are always asked, which would upset the count
        helper.runAfterDelay(5, () -> mage.setTarget(golem));
        int[] held = {0};
        helper.onEachTick(() -> {
            if (mage.isChanneling()) {
                held[0]++;
                helper.assertTrue(!beganAnother[0], "it began another spell while holding the beam");
                helper.assertTrue(mage.getCastColor() == EnervationSpell.COLOR, "its hand glows " + Integer.toHexString(mage.getCastColor()));
            }
        });
        helper.succeedWhen(() -> helper.assertTrue(held[0] >= 40, "it held the beam for only " + held[0]));
    }

    // --- Finger of Death -----------------------------------------------------------------------------

    /** Full armor makes no difference. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void fingerOfDeathIgnoresArmor(GameTestHelper helper) {
        wall(helper, 11);
        Husk husk = husk(helper, TARGET);
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        husk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.NETHERITE_LEGGINGS));
        FingerOfDeathSpell.cast(GMMTest.FINGER_OF_DEATH.get(), mage(helper), husk);
        helper.succeedWhen(() -> helper.assertTrue(Math.abs(lost(husk) - 14.0F) < 0.01F, "it did " + lost(husk)));
    }

    /** A shield stops it and is knocked down. Turned away, it is no help. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void shieldStopsFingerOfDeathOnce(GameTestHelper helper) {
        wall(helper, 11);
        BlackMage mage = mage(helper);
        Husk facing = shielded(helper, new BlockPos(9, 2, 3), 90.0F);
        Husk away = shielded(helper, new BlockPos(9, 2, 9), -90.0F);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(facing.isBlocking() && away.isBlocking(), "the shields are not up");
            FingerOfDeathSpell.cast(GMMTest.FINGER_OF_DEATH.get(), mage, facing);
            FingerOfDeathSpell.cast(GMMTest.FINGER_OF_DEATH.get(), mage, away);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(lost(facing) == 0.0F, "it went through the shield: " + lost(facing));
            helper.assertTrue(!facing.isBlocking(), "the shield is still up");
            helper.assertTrue(lost(away) > 0.0F, "a shield turned away stopped it");
            helper.succeed();
        });
    }

    /** The ward takes one and is gone; the next goes through. */
    @GameTest(template = FLOOR, timeoutTicks = 100)
    public static void deathWardCancelsOne(GameTestHelper helper) {
        wall(helper, 11);
        BlackMage mage = mage(helper);
        IronGolem golem = golem(helper, TARGET);
        golem.addEffect(new MobEffectInstance(GMMMobEffects.DEATH_WARD.get(), 1200));
        FingerOfDeathSpell.cast(GMMTest.FINGER_OF_DEATH.get(), mage, golem);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(lost(golem) == 0.0F, "it got past the ward: " + lost(golem));
            helper.assertTrue(!golem.hasEffect(GMMMobEffects.DEATH_WARD.get()), "the ward is still there");
            FingerOfDeathSpell.cast(GMMTest.FINGER_OF_DEATH.get(), mage, golem);
        });
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(lost(golem) == 14.0F, "the second did " + lost(golem));
            helper.succeed();
        });
    }

    /** Awkward potion and golden apple, in any of the three bottles; and gunpowder makes the plain one a splash one. */
    @GameTest(template = FLOOR)
    public static void deathWardIsBrewed(GameTestHelper helper) {
        for (Item bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
            ItemStack brewed = BrewingRecipeRegistry.getOutput(PotionUtils.setPotion(new ItemStack(bottle), Potions.AWKWARD),
                    new ItemStack(Items.GOLDEN_APPLE));
            helper.assertTrue(brewed.is(bottle) && PotionUtils.getPotion(brewed) == GMMPotions.DEATH_WARD.get(), "it brewed " + brewed);
        }
        ItemStack splash = BrewingRecipeRegistry.getOutput(PotionUtils.setPotion(new ItemStack(Items.POTION), GMMPotions.DEATH_WARD.get()),
                new ItemStack(Items.GUNPOWDER));
        helper.assertTrue(splash.is(Items.SPLASH_POTION) && PotionUtils.getPotion(splash) == GMMPotions.DEATH_WARD.get(), "gunpowder made " + splash);
        helper.assertTrue(BrewingRecipeRegistry.getOutput(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.WATER),
                new ItemStack(Items.GOLDEN_APPLE)).isEmpty(), "plain water brewed too");
        MobEffectInstance ward = GMMPotions.DEATH_WARD.get().getEffects().get(0);
        helper.assertTrue(ward.getEffect() == GMMMobEffects.DEATH_WARD.get() && ward.getDuration() == 9600, "it gives " + ward);
        helper.succeed();
    }

    /** The Bodak's stare is spent on the ward. Without one it hurts. */
    @GameTest(template = FLOOR)
    public static void deathWardCancelsOneDeathGaze(GameTestHelper helper) throws ReflectiveOperationException {
        Bodak bodak = helper.spawnWithNoFreeWill(GMMTest.BODAK.get(), MAGE);
        Player player = helper.makeMockPlayer();
        player.setPos(helper.absoluteVec(new Vec3(5.5D, 2.0D, 6.5D)));
        player.addEffect(new MobEffectInstance(GMMMobEffects.DEATH_WARD.get(), 1200));
        Method gaze = Bodak.class.getDeclaredMethod("fireDeathGaze", Player.class);
        gaze.setAccessible(true);
        gaze.invoke(bodak, player);
        helper.assertTrue(lost(player) == 0.0F, "it got past the ward: " + lost(player));
        helper.assertTrue(!player.hasEffect(GMMMobEffects.DEATH_WARD.get()), "the ward is still there");
        gaze.invoke(bodak, player);
        helper.assertTrue(lost(player) > 0.0F, "the second did nothing");
        helper.succeed();
    }

    /** The mage itself takes the whole long charge over it. */
    @GameTest(template = FLOOR, timeoutTicks = 250)
    public static void fingerOfDeathIsALongTimeComing(GameTestHelper helper) {
        wall(helper, 11);
        BlackMage mage = mageKnowing(helper, FingerOfDeathSpell.launcher(GMMTest.FINGER_OF_DEATH.get()));
        IronGolem golem = golem(helper, TARGET);
        mage.setTarget(golem);
        int[] charged = {0};
        helper.onEachTick(() -> charged[0] += mage.isCasting() && lost(golem) == 0.0F ? 1 : 0);
        helper.succeedWhen(() -> {
            helper.assertTrue(lost(golem) == 14.0F, "it did " + lost(golem));
            helper.assertTrue(charged[0] >= 95, "it charged for only " + charged[0]);
        });
    }

    // --- helpers -------------------------------------------------------------------------------------

    private static BlackMage mage(GameTestHelper helper) {
        return helper.spawnWithNoFreeWill(GMMTest.BLACK_MAGE.get(), MAGE);
    }

    /** A mage with its wits about it, standing its ground, that knows one spell and has no mephit. */
    private static BlackMage mageKnowing(GameTestHelper helper, CastSpellGoal.SpellLauncher spell) {
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> all = BlackMage.spellCaster;
        BlackMage.spellCaster = new WeightedCollection<Integer, CastSpellGoal.SpellLauncher>().add(1, spell);
        BlackMage mage;
        try {
            mage = helper.spawn(GMMTest.BLACK_MAGE.get(), MAGE);
        } finally {
            BlackMage.spellCaster = all;
        }
        mage.delaySummon(10000);
        mage.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0D);
        return mage;
    }

    private static IronGolem golem(GameTestHelper helper, BlockPos pos) {
        IronGolem golem = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, pos);
        golem.setNoAi(true);
        return golem;
    }

    /** Without goals, but still able to be moved. */
    private static Husk husk(GameTestHelper helper, BlockPos pos) {
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, pos);
        husk.setBaby(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            husk.setItemSlot(slot, ItemStack.EMPTY);
        }
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.0D);
        return husk;
    }

    private static Husk shielded(GameTestHelper helper, BlockPos pos, float yaw) {
        Husk husk = husk(helper, pos);
        husk.setNoAi(true);
        husk.setYRot(yaw);
        husk.setYHeadRot(yaw);
        husk.setYBodyRot(yaw);
        husk.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        husk.startUsingItem(InteractionHand.OFF_HAND);
        return husk;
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
