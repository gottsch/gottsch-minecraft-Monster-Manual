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
 * The master, third of the mage family. It is meant to cast Harm (weight 3), Paralysis (2) and
 * Disintegrate (1), and to summon a Smoke Mephit.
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
