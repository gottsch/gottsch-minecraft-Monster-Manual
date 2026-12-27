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
package mod.gottsch.forge.gmm.core.entity.monster.mephit;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.ai.goal.BreathAttackGoal;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * D&amp;D's magma mephit: the one that hurts. Its breath is a short cone of fire, and it dies in a burst
 * of the same. Register it {@code fireImmune()}.
 *
 * <p>{@code gmm:mob_config}: the breath keys (defaults: {@code breathRange} 4, {@code breathAngle} 30,
 * {@code breathDuration} 20, {@code breathDamage} 3, {@code breathRechargeInterval} 60,
 * {@code breathRechargeChance} 0.4), {@code breathFireSeconds} (2), {@code burst} (flag, true),
 * {@code burstRadius} (2.0), {@code burstDamage} (3), {@code burstFireSeconds} (2).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class MagmaMephit extends Mephit {
    /** Its color as a spell: a summoner's hand glows with it. */
    public static final int COLOR = 0xA84A2A;

    private static final BreathAttackGoal.Defaults BREATH = new BreathAttackGoal.Defaults(
            4.0D, 30.0D, 20, 3.0D, 60, 0.4D);

    public MagmaMephit(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 12.0D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.12D)
                .add(Attributes.FLYING_SPEED, 0.12D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected BreathAttackGoal.Defaults getBreathDefaults() {
        return BREATH;
    }

    @Override
    public ParticleOptions getBreathParticle() {
        return ParticleTypes.FLAME;
    }

    @Override
    public SoundEvent getBreathSound() {
        return SoundEvents.BLAZE_SHOOT;
    }

    @Override
    public ResourceKey<DamageType> getBreathDamageType() {
        return GMMDamageTypes.FIRE_BREATH;
    }

    @Override
    public void onBreathHit(LivingEntity target) {
        ignite(target, (int) MobConfigHelper.get(this).number("breathFireSeconds", 2));
    }

    @Override
    protected void burst(ServerLevel level) {
        MobConfig config = MobConfigHelper.get(this);
        if (!config.flag("burst", true)) {
            return;
        }
        double radius = config.number("burstRadius", 2.0D);
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(0.5D), this.getZ(), 40, radius * 0.3D, 0.3D, radius * 0.3D, 0.06D);
        level.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY(0.5D), this.getZ(), 12, 0.2D, 0.2D, 0.2D, 0.0D);
        this.playSound(SoundEvents.GENERIC_EXPLODE, 0.7F, 1.6F);
        float damage = (float) config.number("burstDamage", 3.0D);
        for (LivingEntity victim : burstVictims(level, radius)) {
            if (damage <= 0.0F || victim.hurt(GMMDamageTypes.source(level, GMMDamageTypes.FIRE_FLARE, this, this), damage)) {
                ignite(victim, (int) config.number("burstFireSeconds", 2));
            }
        }
    }

    private static void ignite(LivingEntity target, int seconds) {
        if (seconds > 0) {
            target.setSecondsOnFire(seconds);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(10) == 0) {
            this.level().addParticle(this.random.nextInt(4) == 0 ? ParticleTypes.LAVA : ParticleTypes.SMALL_FLAME,
                    this.getRandomX(0.5D), this.getRandomY(), this.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
        }
    }
}
