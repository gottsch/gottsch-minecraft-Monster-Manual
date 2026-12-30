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

import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MagmaMephit;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * The evoker, second of the mage family: everything it knows is fire. It is meant to cast Scorching Ray
 * (weight 3), Fireball (2) and Firewall (1), and to summon a Magma Mephit. Register it, and the
 * mephit, {@code fireImmune()}, or its own fires will kill it.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class RedMage extends Mage {
    /** Consumer-supplied spells. Set before any is created (e.g. in common setup). */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spellCaster;

    /** Consumer-supplied creatures it summons, meant to be a MagmaMephit. Set with {@link #spellCaster}. */
    public static WeightedCollection<Double, EntityType<? extends Mob>> summonMobs;

    public RedMage(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 26.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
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
        return MagmaMephit.COLOR;
    }

    @Override
    protected int getDefaultChargeTime() {
        return 70;
    }

    @Override
    protected int getDefaultCooldown() {
        return 40;
    }
}
