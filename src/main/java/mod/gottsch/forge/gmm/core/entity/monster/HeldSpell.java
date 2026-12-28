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
package mod.gottsch.forge.gmm.core.entity.monster;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The spell a caster holds after casting it, such as a beam, for an {@link ICastingMob} that is not a
 * {@code Mage}. A blow from the attacker's own hand breaks it. Arrows and spells do not. Server side.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class HeldSpell {
    @Nullable
    private Entity spell;

    public void hold(Entity spell) {
        this.spell = spell;
    }

    public boolean isHeld() {
        return this.spell != null && !this.spell.isRemoved();
    }

    /** Call with whatever has just hurt {@code caster}. */
    public void struck(LivingEntity caster, DamageSource source) {
        // an arrow or a spell is its own direct entity
        if (isHeld() && caster.level() instanceof ServerLevel level
                && source.getEntity() instanceof LivingEntity && source.getEntity() == source.getDirectEntity()) {
            Vec3 at = this.spell.position();
            this.spell.discard();
            this.spell = null;
            level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 8, 0.15D, 0.15D, 0.15D, 0.02D);
            caster.playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
        }
    }
}
