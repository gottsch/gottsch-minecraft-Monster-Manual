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
package mod.gottsch.forge.gmm.core.entity.monster.vermin;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.particle.GMMParticles;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * D&amp;D's giant fire beetle: a small {@link GiantBeetle} with three glowing glands. They are drawn at full
 * brightness, so it shows up in the dark, but they do not light the room.
 *
 * <p>The flare is ours: the first attack it survives makes its glands swell and pulse white, and a second
 * later they burst, setting everyone close alight. Then they are dark for good. Killed before that,
 * it does nothing, and it never burns blocks.
 *
 * <p>{@code gmm:mob_config}: the giant beetle's keys, {@code flare} (flag, true), {@code flareHealth} (1.0,
 * the share of its health below which an attack sets it off), {@code flareDelay} (20, ticks of warning),
 * {@code flareRadius} (2.0), {@code flareFireSeconds} (3), {@code flareDamage} (0, on top of the burning).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class FireBeetle extends GiantBeetle {
    public static final float WIDTH = 0.8F;
    public static final float HEIGHT = 0.5F;

    private static final String TAG_FLARE = "Flare";
    private static final byte READY = 0;
    private static final byte FLARING = 1;
    private static final byte SPENT = 2;
    private static final EntityDataAccessor<Byte> DATA_FLARE = SynchedEntityData.defineId(FireBeetle.class, EntityDataSerializers.BYTE);

    /** Below this much of its health. All of it, so the first hit counts: from behind a sword kills it in two. */
    private static final double DEFAULT_FLARE_HEALTH = 1.0D;
    private static final int DEFAULT_FLARE_DELAY = 20;
    // looks only
    private static final int RING_FLAMES = 28;
    private static final double RING_SPEED = 0.4D;
    private static final int HISS_INTERVAL = 5;

    /** Ticks since the flare began, on each side. */
    private int flareAge;

    public FireBeetle(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 3;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GiantBeetle.createAttributes()
                .add(Attributes.MAX_HEALTH, 10.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2D)
                .add(Attributes.ARMOR, 2.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_FLARE, READY);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(TAG_FLARE, this.entityData.get(DATA_FLARE));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.entityData.set(DATA_FLARE, tag.getByte(TAG_FLARE));
    }

    // --- flare --------------------------------------------------------------------------------------

    /** Glands swelling, about to burst. */
    public boolean isFlaring() {
        return this.entityData.get(DATA_FLARE) == FLARING;
    }

    /** It has burst; its glands are dark. */
    public boolean isSpent() {
        return this.entityData.get(DATA_FLARE) == SPENT;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        // only an attack: a fall or a cactus must not waste it
        if (hurt && !this.level().isClientSide && this.isAlive() && source.getEntity() != null && this.entityData.get(DATA_FLARE) == READY) {
            MobConfig config = MobConfigHelper.get(this);
            if (config.flag("flare", true) && this.getHealth() < this.getMaxHealth() * config.number("flareHealth", DEFAULT_FLARE_HEALTH)) {
                this.entityData.set(DATA_FLARE, FLARING);
                this.playSound(SoundEvents.CREEPER_PRIMED, 1.0F, 1.3F);
            }
        }
        return hurt;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isFlaring() || !this.isAlive()) {
            return;
        }
        this.flareAge++;
        if (this.level() instanceof ServerLevel serverLevel) {
            MobConfig config = MobConfigHelper.get(this);
            int delay = (int) config.number("flareDelay", DEFAULT_FLARE_DELAY);
            if (this.flareAge >= delay) {
                this.entityData.set(DATA_FLARE, SPENT);
                burst(serverLevel, config);
            } else if (this.flareAge % HISS_INTERVAL == 0) {
                this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.3F, 1.0F + (float) this.flareAge / delay);
            }
        } else {
            this.level().addParticle(ParticleTypes.SMALL_FLAME, this.getRandomX(0.6D), this.getY(0.8D), this.getRandomZ(0.6D),
                    this.random.nextGaussian() * 0.03D, 0.05D + this.random.nextDouble() * 0.05D, this.random.nextGaussian() * 0.03D);
        }
    }

    private void burst(ServerLevel level, MobConfig config) {
        double radius = config.number("flareRadius", 2.0D);
        for (int i = 0; i < RING_FLAMES; i++) {
            double angle = Math.PI * 2.0D * i / RING_FLAMES;
            // count 0: these are the particle's own arguments, the middle one being how far it runs
            level.sendParticles(GMMParticles.BURNING_AURA.get(), this.getX(), this.getY() + 0.2D, this.getZ(), 0,
                    Math.cos(angle) * RING_SPEED, radius, Math.sin(angle) * RING_SPEED, 1.0D);
        }
        level.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY(0.7D), this.getZ(), 20, 0.3D, 0.2D, 0.3D, 0.05D);
        this.playSound(SoundEvents.FIRECHARGE_USE, 1.2F, 1.0F);

        float damage = (float) config.number("flareDamage", 0.0D);
        DamageSource source = GMMDamageTypes.source(level, GMMDamageTypes.FIRE_FLARE, this, this);
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                entity -> entity != this && entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
                        && !this.isBeetleAlly(entity) && this.distanceTo(entity) <= radius + entity.getBbWidth() * 0.5D
                        && this.hasLineOfSight(entity))) {
            if (victim.isDamageSourceBlocked(source)) {
                continue;
            }
            if (damage > 0.0F) {
                victim.hurt(source, damage);
            }
            victim.setSecondsOnFire((int) config.number("flareFireSeconds", 3.0D));
        }
    }

    /** Client side: how white the glands are, 0 to 1. It pulses, faster and faster. */
    public float getFlareHeat(float partialTick) {
        if (!this.isFlaring()) {
            return 0.0F;
        }
        float age = this.flareAge + partialTick;
        float pulse = 0.5F - 0.5F * Mth.cos(age * (0.4F + age * 0.04F));
        return Math.min(1.0F, age / DEFAULT_FLARE_DELAY) * 0.35F + pulse * 0.65F;
    }

    /** Client side: how big the glands are, 1 to 1.5. */
    public float getGlandSize(float partialTick) {
        return this.isFlaring() ? 1.0F + 0.5F * Math.min(1.0F, (this.flareAge + partialTick) / DEFAULT_FLARE_DELAY)
                * (0.75F + 0.25F * this.getFlareHeat(partialTick)) : 1.0F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.7F;
    }
}
