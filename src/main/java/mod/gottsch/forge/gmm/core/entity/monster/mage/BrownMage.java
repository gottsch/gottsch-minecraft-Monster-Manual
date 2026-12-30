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
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MudMephit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * The apprentice, first of the mage family: frail, slow to cast, and meant to know a single spell
 * (Magic Missile). It teaches the player to watch the hand and to break the spell.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BrownMage extends Mage {
    /** Consumer-supplied spells. Set before any Brown Mage is created (e.g. in common setup). */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spellCaster;

    /** Consumer-supplied creatures it summons, meant to be a Mud Mephit. Set with {@link #spellCaster}. */
    public static WeightedCollection<Double, EntityType<? extends Mob>> summonMobs;

    public BrownMage(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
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
        return MudMephit.COLOR;
    }

    @Override
    protected int getDefaultChargeTime() {
        return 65;
    }

    @Override
    protected int getDefaultCooldown() {
        return 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }
}
