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
package mod.gottsch.forge.gmm.core.entity.projectile;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.effect.SkullfireEffect;
import mod.gottsch.forge.gmm.core.particle.GMMParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Flameskull's green fire: one straight, fairly slow gout, aimed where its target is as it leaves.
 * Step aside, block it with a shield, or knock it back.
 *
 * <p>Damage type {@code gmm:skullfire_spell}, which is fire. {@code gmm:mob_config} keys, under this
 * projectile's own type id: {@code damage} (4), {@code burnTime} (2 seconds), {@code speed} (0.55 blocks a
 * tick), {@code lifetime} (60 ticks).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class SkullfireSpell extends StraightSpell {
    public SkullfireSpell(EntityType<SkullfireSpell> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.55D);
    }

    @Override
    protected int getLifetime() {
        return (int) MobConfigHelper.get(this).number("lifetime", 60.0D);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide) {
            MobConfig config = MobConfigHelper.get(this);
            Entity victim = hitResult.getEntity();
            if (victim.hurt(GMMDamageTypes.source(level(), GMMDamageTypes.SKULLFIRE_SPELL, this, this.getOwner()),
                    (float) config.number("damage", 4.0D))) {
                if (victim instanceof LivingEntity living) {
                    SkullfireEffect.ignite(living, config.number("burnTime", 2.0D), config.number("burnDamage", 0.5D), this.getOwner());
                }
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 at = hitResult.getType() == HitResult.Type.BLOCK ? hitResult.getLocation() : this.position();
            serverLevel.sendParticles(GMMParticles.GREEN_FLAME.get(), at.x, at.y, at.z, 12, 0.1D, 0.1D, 0.1D, 0.04D);
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.4F, 1.5F);
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return GMMParticles.GREEN_FLAME.get();
    }
}
