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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * D&amp;D's mud mephit. It hardly hurts; it holds you still for something that does. Its breath is a
 * short cone of mud that slows heavily and does no damage (a raised shield stops it), and its death
 * splashes a weaker slow on whoever is close.
 *
 * <p>{@code gmm:mob_config}: the breath keys (defaults: {@code breathRange} 4, {@code breathAngle} 35,
 * {@code breathDuration} 20, {@code breathDamage} 0, {@code breathRechargeInterval} 60,
 * {@code breathRechargeChance} 0.5), {@code breathSlowTicks} (60), {@code breathSlowAmplifier} (2),
 * {@code burst} (flag, true), {@code burstRadius} (2.0), {@code burstSlowTicks} (40),
 * {@code burstSlowAmplifier} (1).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MudMephit extends Mephit {
    /** Its color as a spell: a summoner's hand glows with it. */
    public static final int COLOR = 0xC08A48;

    private static final BreathAttackGoal.Defaults BREATH = new BreathAttackGoal.Defaults(
            4.0D, 35.0D, 20, 0.0D, 60, 0.5D);
    /** Packed mud: vanilla's wet mud is blue-grey. */
    private static final ParticleOptions MUD = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.PACKED_MUD));

    public MudMephit(EntityType<? extends Monster> entityType, Level level) {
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
        return MUD;
    }

    /** Mud falls, so it has to be spat harder than flame to reach as far. */
    @Override
    public double getBreathParticleSpeed() {
        return 2.2D;
    }

    @Override
    public SoundEvent getBreathSound() {
        return SoundEvents.SLIME_ATTACK;
    }

    @Override
    public ResourceKey<DamageType> getBreathDamageType() {
        return GMMDamageTypes.MUD_BREATH;
    }

    @Override
    public void onBreathHit(LivingEntity target) {
        MobConfig config = MobConfigHelper.get(this);
        slow(target, (int) config.number("breathSlowTicks", 60), (int) config.number("breathSlowAmplifier", 2));
    }

    @Override
    protected void burst(ServerLevel level) {
        MobConfig config = MobConfigHelper.get(this);
        if (!config.flag("burst", true)) {
            return;
        }
        double radius = config.number("burstRadius", 2.0D);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PACKED_MUD.defaultBlockState()),
                this.getX(), this.getY(0.5D), this.getZ(), 50, radius * 0.4D, 0.4D, radius * 0.4D, 0.1D);
        this.playSound(SoundEvents.MUD_BREAK, 1.5F, 0.7F);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                entity -> entity != this && entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
                        && !isMephitAlly(entity))) {
            slow(victim, (int) config.number("burstSlowTicks", 40), (int) config.number("burstSlowAmplifier", 1));
        }
    }

    private void slow(LivingEntity target, int ticks, int amplifier) {
        if (ticks > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, amplifier), this);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(10) == 0) {
            this.level().addParticle(MUD, this.getRandomX(0.5D), this.getY(0.2D), this.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
        }
    }
}
