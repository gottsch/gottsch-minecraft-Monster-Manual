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
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One ray of D&amp;D's Scorching Ray. Three leave the caster's hand one after another, each aimed at
 * where the target is at that moment, and fly dead straight. Magic Missile the other way about: keep
 * moving and they miss.
 *
 * <p>Consumers cast the whole volley with {@link #cast}. Uses {@code gmm:scorching_ray_spell}, which is
 * fire damage and in {@code minecraft:bypasses_cooldown}, so every ray counts. {@code gmm:mob_config}
 * keys, under this projectile's own type id: {@code damage} (2, per ray), {@code rays} (3),
 * {@code interval} (10 ticks between them), {@code speed} (0.9 blocks a tick), {@code lifetime} (40).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class ScorchingRaySpell extends StraightSpell {
    /** The color a caster's hand glows for this spell. */
    public static final int COLOR = 0xFFE04A;

    private static final EntityDataAccessor<Integer> DATA_DELAY = SynchedEntityData.defineId(ScorchingRaySpell.class, EntityDataSerializers.INT);

    private static final int FIRST_DELAY = 2;

    /** Server only. A ray saved before it left has no target, and is dropped. */
    private LivingEntity target;

    public ScorchingRaySpell(EntityType<ScorchingRaySpell> entityType, Level level) {
        super(entityType, level);
    }

    public static void cast(EntityType<ScorchingRaySpell> type, LivingEntity caster, LivingEntity target) {
        MobConfig config = MobConfigHelper.get(caster.level(), EntityType.getKey(type));
        int rays = (int) config.number("rays", 3);
        int interval = (int) config.number("interval", 10);
        for (int i = 0; i < rays; i++) {
            ScorchingRaySpell ray = new ScorchingRaySpell(type, caster.level());
            ray.setOwner(caster);
            ray.target = target;
            ray.entityData.set(DATA_DELAY, FIRST_DELAY + i * interval);
            ray.setPos(launchPoint(caster));
            caster.level().addFreshEntity(ray);
        }
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DELAY, 0);
    }

    @Override
    public void clientSideTick() {
        if (!isLaunched()) {
            waitAtHand();
        }
        super.clientSideTick();
    }

    /** Unseen in the caster's hand until its turn. A caster or a target who dies first takes it along. */
    private void waitAtHand() {
        if (this.getOwner() instanceof LivingEntity caster) {
            this.setPos(launchPoint(caster));
            if (this.level().isClientSide || caster.isAlive() && this.target != null && this.target.isAlive()) {
                if (!this.level().isClientSide && this.tickCount >= this.entityData.get(DATA_DELAY)) {
                    setHeading(this.target.getBoundingBox().getCenter().subtract(this.position()));
                    this.playSound(SoundEvents.FIRECHARGE_USE, 0.6F, 1.6F + this.random.nextFloat() * 0.2F);
                }
                return;
            }
        }
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.9D);
    }

    @Override
    protected int getLifetime() {
        return this.entityData.get(DATA_DELAY) + (int) MobConfigHelper.get(this).number("lifetime", 40);
    }

    /** Nothing to hit until it is on its way. */
    @Override
    public boolean isPickable() {
        return isLaunched();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return isLaunched() && super.hurt(source, amount);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide) {
            Entity victim = hitResult.getEntity();
            victim.hurt(GMMDamageTypes.source(level(), GMMDamageTypes.SCORCHING_RAY_SPELL, this, this.getOwner()),
                    (float) MobConfigHelper.get(this).number("damage", 2.0D));
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverLevel) {
            Vec3 at = hitResult.getType() == HitResult.Type.BLOCK ? hitResult.getLocation() : this.position();
            serverLevel.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 8, 0.1D, 0.1D, 0.1D, 0.04D);
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.4F, 1.8F);
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.SMALL_FLAME;
    }
}
