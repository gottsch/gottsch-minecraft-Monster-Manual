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
package mod.gottsch.forge.gmm.core.entity.monster.mage;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.projectile.DarkStarSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FingerOfDeathSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import net.minecraft.world.entity.LivingEntity;
import mod.gottsch.forge.gmm.core.entity.ai.goal.BlinkAwayGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.SmokeMephit;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * The master, third of the mage family. It casts its own, stronger Harm (weight 3), Dark Star (2),
 * Enervation (2) and Finger of Death (1), and is meant to summon a Smoke Mephit. {@link #createSpells}
 * makes the whole pool from the consumer's types.
 *
 * <p>Its Harm takes maximum health too. {@code gmm:mob_config} keys, under the mage's own id:
 * {@code harmDamage} (8), {@code harmWither} (2 levels of {@code gmm:withered} a hit, a heart each),
 * {@code harmMaxWither} (4 levels) and {@code harmWitherTicks} (400). The other spells have keys of
 * their own.
 *
 * <p>Corner it and it blinks away (D&amp;D's Misty Step; see {@link BlinkAwayGoal}), but never while a
 * spell is charging: that is still the time to hit it. {@code gmm:mob_config}: {@code blink} (flag,
 * true), {@code blinkRange} (8), {@code blinkTrigger} (4 blocks), {@code blinkCooldown} (160 ticks).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class BlackMage extends Mage {
    /** The violet of its eyes, and of its blinks. */
    public static final int BLINK_COLOR = 0xC478FF;

    /** A jump longer than this in one update is a blink, not a stride. */
    private static final double SNAP_DISTANCE = 2.0D;

    /** Consumer-supplied spells. Set before any is created (e.g. in common setup). */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spellCaster;

    /** Consumer-supplied creatures it summons, meant to be a SmokeMephit. Set with {@link #spellCaster}. */
    public static WeightedCollection<Double, EntityType<? extends Mob>> summonMobs;

    /** Everything it knows, at the usual weights, for {@link #spellCaster}. */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> createSpells(EntityType<HarmSpell> harm,
            EntityType<DarkStarSpell> darkStar, EntityType<EnervationSpell> enervation, EntityType<FingerOfDeathSpell> fingerOfDeath) {
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = new WeightedCollection<>();
        spells.add(3, CastSpellGoal.telegraphed(HarmSpell.COLOR, (caster, target, x, y, z) -> castHarm(harm, caster, target)));
        spells.add(2, DarkStarSpell.launcher(darkStar));
        spells.add(2, EnervationSpell.launcher(enervation));
        spells.add(1, FingerOfDeathSpell.launcher(fingerOfDeath));
        return spells;
    }

    /** The master's Harm. The strength is the caster's: other mobs may share the projectile's type. */
    public static void castHarm(EntityType<HarmSpell> type, LivingEntity caster, LivingEntity target) {
        MobConfig config = MobConfigHelper.get(caster);
        GMMHurtingProjectile.launch(new HarmSpell(type, caster.level()).empower((float) config.number("harmDamage", 8.0D),
                (int) config.number("harmWither", 2), (int) config.number("harmMaxWither", 4),
                (int) config.number("harmWitherTicks", 400)), caster, target);
    }

    public BlackMage(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    protected WeightedCollection<Integer, CastSpellGoal.SpellLauncher> getSpells() {
        return spellCaster;
    }

    @Override
    protected WeightedCollection<Double, EntityType<? extends Mob>> getSummonMobs() {
        return summonMobs;
    }

    @Override
    protected int getSummonColor() {
        return SmokeMephit.COLOR;
    }

    @Override
    protected int getDefaultChargeTime() {
        return 60;
    }

    @Override
    protected int getDefaultCooldown() {
        return 30;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new BlinkAwayGoal(this, BLINK_COLOR, () -> !this.isCasting()));
    }

    /** Client: jump straight to the far end of a blink; smoothing it would show the mage sliding there. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.distanceToSqr(x, y, z) > SNAP_DISTANCE * SNAP_DISTANCE) {
            this.moveTo(x, y, z, yRot, xRot);
        }
        super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
    }
}
