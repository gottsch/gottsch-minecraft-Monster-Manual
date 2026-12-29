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
package mod.gottsch.forge.gmm.core.entity.ai.goal;

import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Throws back a crowd. With enough enemies about it the mob raises its hand, a ring on the floor shows how far the
 * burst will reach, and then everyone still inside is hurt, thrown outward and slowed.
 * Settings: {@code burstEnemies} (2), {@code burstTrigger} (4.0), {@code burstRadius} (5.0), {@code burstDamage} (6.0),
 * {@code burstWindup} (24), {@code burstCooldown} (160), {@code burstSlowTicks} (60); flag {@code burst} (true).
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class SoulBurstGoal extends Goal {
    private static final int RING_POINTS = 28;
    private static final int RING_TICKS = 3;
    private static final double KNOCKBACK = 1.3D;
    /** How far above or below the mob it still reaches. */
    private static final double HEIGHT = 2.0D;

    private final Mob mob;
    private final int rgb;
    private final BooleanSupplier ready;
    private final Predicate<LivingEntity> enemy;
    private int nextTick;
    private int elapsed;
    private int windup;
    private double radius;

    /**
     * @param rgb   the color of the ring
     * @param ready asked first; false holds the burst back
     * @param enemy who counts toward a crowd, and is hurt
     */
    public <T extends Mob & ICastingMob> SoulBurstGoal(T mob, int rgb, BooleanSupplier ready, Predicate<LivingEntity> enemy) {
        this.mob = mob;
        this.rgb = rgb;
        this.ready = ready;
        this.enemy = enemy;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (this.mob.tickCount < this.nextTick || !this.ready.getAsBoolean()) {
            return false;
        }
        MobConfig config = MobConfigHelper.get(this.mob);
        return config.flag("burst", true)
                && enemiesWithin(config.number("burstTrigger", 4.0D)).size() >= (int) config.number("burstEnemies", 2);
    }

    @Override
    public boolean canContinueToUse() {
        return this.elapsed < this.windup;
    }

    @Override
    public void start() {
        MobConfig config = MobConfigHelper.get(this.mob);
        this.elapsed = 0;
        this.windup = (int) config.number("burstWindup", 24);
        this.radius = config.number("burstRadius", 5.0D);
        this.mob.getNavigation().stop();
        ((ICastingMob) this.mob).setCastColor(this.rgb);
        ((ICastingMob) this.mob).setCasting(true);
        this.mob.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.5F, 0.6F);
    }

    @Override
    public void stop() {
        this.windup = 0;
        this.nextTick = this.mob.tickCount + (int) MobConfigHelper.get(this.mob).number("burstCooldown", 160);
        ((ICastingMob) this.mob).setCasting(false);
    }

    /** Whether it is gathering now. */
    public boolean isBursting() {
        return this.windup > 0;
    }

    /** Lose it before it breaks, for a mob that is struck down. */
    public void cancel() {
        this.elapsed = this.windup;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ServerLevel level = (ServerLevel) this.mob.level();
        // a spell goal that gives way as this begins would drop the hand
        ((ICastingMob) this.mob).setCasting(true);
        if (this.elapsed++ % RING_TICKS == 0) {
            ring(level, this.radius, 0.0D);
        }
        if (this.elapsed == this.windup) {
            burst(level);
        }
    }

    private void burst(ServerLevel level) {
        MobConfig config = MobConfigHelper.get(this.mob);
        for (LivingEntity victim : enemiesWithin(this.radius)) {
            if (victim.hurt(this.mob.damageSources().indirectMagic(this.mob, this.mob), (float) config.number("burstDamage", 6.0D))) {
                victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) config.number("burstSlowTicks", 60), 1), this.mob);
            }
            victim.knockback(KNOCKBACK, this.mob.getX() - victim.getX(), this.mob.getZ() - victim.getZ());
            victim.hurtMarked = true;
        }
        for (double at = 1.0D; at <= this.radius; at += 1.0D) {
            ring(level, at, 0.4D);
        }
        level.sendParticles(ParticleTypes.SOUL, this.mob.getX(), this.mob.getY() + 0.4D, this.mob.getZ(), 40, this.radius * 0.4D, 0.3D, this.radius * 0.4D, 0.05D);
        this.mob.playSound(SoundEvents.WITHER_SHOOT, 1.2F, 0.6F);
    }

    private void ring(ServerLevel level, double at, double up) {
        DustParticleOptions dust = new DustParticleOptions(Vec3.fromRGB24(this.rgb).toVector3f(), 1.4F);
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = Math.PI * 2.0D * i / RING_POINTS;
            level.sendParticles(dust, this.mob.getX() + Math.cos(angle) * at, this.mob.getY() + 0.15D + up, this.mob.getZ() + Math.sin(angle) * at,
                    1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    private List<LivingEntity> enemiesWithin(double range) {
        return this.mob.level().getEntitiesOfClass(LivingEntity.class, this.mob.getBoundingBox().inflate(range, HEIGHT, range),
                other -> other != this.mob && other.isAlive() && this.enemy.test(other)
                        && flatDistanceSqr(other) <= range * range && this.mob.hasLineOfSight(other));
    }

    private double flatDistanceSqr(LivingEntity other) {
        double x = other.getX() - this.mob.getX();
        double z = other.getZ() - this.mob.getZ();
        return x * x + z * z;
    }
}
