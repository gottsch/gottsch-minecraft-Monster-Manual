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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * D&amp;D's smoke mephit. It hardly hurts; it takes your sight away while something else does. Its
 * breath is a cone of smoke that blinds and does no damage (a raised shield stops it), and it dies in
 * a cloud that blinds whoever is close for a little less long. Register it {@code fireImmune()}.
 *
 * <p>{@code gmm:mob_config}: the breath keys (defaults: {@code breathRange} 4, {@code breathAngle} 35,
 * {@code breathDuration} 20, {@code breathDamage} 0, {@code breathRechargeInterval} 80,
 * {@code breathRechargeChance} 0.4), {@code breathBlindTicks} (60), {@code burst} (flag, true),
 * {@code burstRadius} (2.5), {@code burstBlindTicks} (40).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class SmokeMephit extends Mephit {
    /** Its color as a spell: a summoner's hand glows with it. */
    public static final int COLOR = 0x9A9AA6;

    private static final BreathAttackGoal.Defaults BREATH = new BreathAttackGoal.Defaults(
            4.0D, 35.0D, 20, 0.0D, 80, 0.4D);

    public SmokeMephit(EntityType<? extends Monster> entityType, Level level) {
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
        return ParticleTypes.LARGE_SMOKE;
    }

    @Override
    public SoundEvent getBreathSound() {
        return SoundEvents.FIRE_EXTINGUISH;
    }

    @Override
    public ResourceKey<DamageType> getBreathDamageType() {
        return GMMDamageTypes.SMOKE_BREATH;
    }

    @Override
    public void onBreathHit(LivingEntity target) {
        blind(target, (int) MobConfigHelper.get(this).number("breathBlindTicks", 60));
    }

    @Override
    protected void burst(ServerLevel level) {
        MobConfig config = MobConfigHelper.get(this);
        if (!config.flag("burst", true)) {
            return;
        }
        double radius = config.number("burstRadius", 2.5D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.5D), this.getZ(), 60, radius * 0.4D, 0.5D, radius * 0.4D, 0.02D);
        this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.6F);
        for (LivingEntity victim : burstVictims(level, radius)) {
            blind(victim, (int) config.number("burstBlindTicks", 40));
        }
    }

    private void blind(LivingEntity target, int ticks) {
        if (ticks > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks), this);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(5) == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getRandomX(0.5D), this.getRandomY(), this.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
        }
    }
}
