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
package mod.gottsch.forge.gmm.core.effect;

import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.particle.GMMParticles;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import org.jetbrains.annotations.Nullable;

/**
 * Burning with the Flameskull's green fire: half as harmful as being on fire, which it otherwise follows.
 * It is a mob effect because vanilla's own burning has only the one color. {@code SkullfireEvents} puts it
 * out and tells other players' clients about it, and {@code SkullfireOverlay} draws the flames.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class SkullfireEffect extends MobEffect {
    /** What each level burns for, every second. */
    public static final float DAMAGE_PER_LEVEL = 0.5F;

    public SkullfireEffect() {
        super(MobEffectCategory.HARMFUL, 0x7FE838);
    }

    /**
     * Sets {@code victim} alight, unless fire cannot touch it or it is wet. Fire Protection shortens it, as it
     * does any fire. Server side.
     *
     * @param damage a second, rounded to the nearest half
     */
    public static void ignite(LivingEntity victim, double seconds, double damage, @Nullable Entity source) {
        int ticks = ProtectionEnchantment.getFireAfterDampener(victim, Mth.floor(seconds * 20.0D));
        int level = (int) Math.round(damage / DAMAGE_PER_LEVEL);
        if (ticks > 0 && level > 0 && !victim.fireImmune() && !victim.isInWaterRainOrBubble()) {
            victim.addEffect(new MobEffectInstance(GMMMobEffects.SKULLFIRE.get(), ticks, level - 1, false, false, true), source);
        }
    }

    /** Whether to draw it alight. A client keeps an effect that has run out until the server takes it away. */
    public static boolean isBurning(LivingEntity entity) {
        MobEffectInstance effect = entity.getEffect(GMMMobEffects.SKULLFIRE.get());
        return effect != null && (effect.getDuration() > 0 || effect.isInfiniteDuration());
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    /** Runs on both sides, every tick. */
    @Override
    public void applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) {
            if (entity.getRandom().nextInt(4) == 0) {
                entity.level().addParticle(GMMParticles.GREEN_FLAME.get(), entity.getRandomX(0.6D), entity.getRandomY(),
                        entity.getRandomZ(0.6D), 0.0D, 0.03D, 0.0D);
            }
            return;
        }
        MobEffectInstance effect = entity.getEffect(this);
        int time = effect == null || effect.isInfiniteDuration() ? entity.tickCount : effect.getDuration();
        if (time % 20 == 0) {
            entity.hurt(GMMDamageTypes.source(entity.level(), GMMDamageTypes.SKULLFIRE), DAMAGE_PER_LEVEL * (amplifier + 1));
        }
    }
}
