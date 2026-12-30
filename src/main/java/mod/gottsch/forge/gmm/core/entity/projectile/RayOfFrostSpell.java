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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * D&amp;D's Ray of Frost: a shard of ice that flies dead straight, stings and slows. For the lesser
 * casters. Launch it with {@link GMMHurtingProjectile#launcher}.
 *
 * <p>Uses {@code gmm:ray_of_frost_spell}. {@code gmm:mob_config} keys, under this projectile's own type
 * id: {@code damage} (3), {@code slowTicks} (40), {@code slowLevel} (2, as in Slowness II),
 * {@code speed} (0.8 blocks a tick) and {@code lifetime} (40 ticks).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class RayOfFrostSpell extends StraightSpell {
    /** The color of the charge for this spell: ice blue. */
    public static final int COLOR = 0x9FE8FF;

    public RayOfFrostSpell(EntityType<RayOfFrostSpell> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.8D);
    }

    @Override
    protected int getLifetime() {
        return (int) MobConfigHelper.get(this).number("lifetime", 40);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide) {
            MobConfig config = MobConfigHelper.get(this);
            boolean hurt = hitResult.getEntity().hurt(GMMDamageTypes.source(this.level(), GMMDamageTypes.RAY_OF_FROST_SPELL, this, this.getOwner()),
                    (float) config.number("damage", 3.0D));
            int level = (int) config.number("slowLevel", 2);
            if (hurt && level > 0 && hitResult.getEntity() instanceof LivingEntity victim) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) config.number("slowTicks", 40), level - 1), this.getOwner());
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel level) {
            Vec3 at = hitResult.getLocation();
            level.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y, at.z, 12, 0.15D, 0.15D, 0.15D, 0.05D);
            this.playSound(SoundEvents.GLASS_BREAK, 0.6F, 1.6F);
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SNOWFLAKE;
    }
}
