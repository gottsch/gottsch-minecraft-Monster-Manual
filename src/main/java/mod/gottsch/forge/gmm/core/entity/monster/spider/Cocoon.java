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
package mod.gottsch.forge.gmm.core.entity.monster.spider;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;

import javax.annotation.Nullable;

/**
 * A crypt spider's cocoon: a spawner that works once. It lies still until a player comes near, then hatches
 * after a while and is gone. Break it first and nothing comes out. It rocks and rustles shortly before.
 *
 * <p>{@code gmm:mob_config} keys: {@code wakeRange} (8), {@code hatchTime} (200 ticks, plus up to 40),
 * {@code warning} (40 ticks), {@code hatchMin} (2), {@code hatchMax} (3).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class Cocoon extends GMMMonster {
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 0.85F;

    private static final EntityDataAccessor<Boolean> STIRRING = SynchedEntityData.defineId(Cocoon.class, EntityDataSerializers.BOOLEAN);
    private static final String HATCH_TAG = "hatchTicks";
    private static final int NOT_STARTED = -1;
    private static final int STAGGER = 40;

    /** Consumer-supplied. Without it a cocoon never hatches. */
    public static EntityType<? extends Mob> spiderlingType;

    private int hatchTicks = NOT_STARTED;

    public Cocoon(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 1;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(STIRRING, false);
    }

    @Override
    protected void registerGoals() {
    }

    /** About to hatch. */
    public boolean isStirring() {
        return this.entityData.get(STIRRING);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel level) || !this.isAlive() || spiderlingType == null) {
            return;
        }
        MobConfig config = MobConfigHelper.get(this);
        if (this.hatchTicks == NOT_STARTED) {
            if (this.tickCount % 10 == 0 && findIntruder(config) != null) {
                this.hatchTicks = (int) config.number("hatchTime", 200.0D) + this.random.nextInt(STAGGER + 1);
            }
            return;
        }
        this.hatchTicks--;
        if (this.hatchTicks <= 0) {
            hatch(level, config);
        } else if (this.hatchTicks <= config.number("warning", 40.0D)) {
            this.entityData.set(STIRRING, true);
            if (this.hatchTicks % 8 == 0) {
                this.playSound(SoundEvents.SPIDER_STEP, 0.8F, 1.6F);
            }
        }
    }

    @Nullable
    private Player findIntruder(MobConfig config) {
        double range = config.number("wakeRange", 8.0D);
        for (Player player : this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(range))) {
            if (!player.isSpectator() && !player.isCreative() && player.isAlive() && this.distanceTo(player) <= range && this.hasLineOfSight(player)) {
                return player;
            }
        }
        return null;
    }

    private void hatch(ServerLevel level, MobConfig config) {
        Player intruder = findIntruder(config);
        int min = (int) config.number("hatchMin", 2.0D);
        int count = min + this.random.nextInt(Math.max(0, (int) config.number("hatchMax", 3.0D) - min) + 1);
        for (int i = 0; i < count; i++) {
            Mob spiderling = spiderlingType.create(level);
            spiderling.moveTo(this.getX(), this.getY() + 0.1D, this.getZ(), this.random.nextFloat() * 360.0F, 0.0F);
            ForgeEventFactory.onFinalizeSpawn(spiderling, level, level.getCurrentDifficultyAt(this.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            spiderling.setDeltaMovement(this.random.nextGaussian() * 0.12D, 0.25D, this.random.nextGaussian() * 0.12D);
            spiderling.setTarget(intruder);
            level.addFreshEntity(spiderling);
        }
        burst(level);
        this.playSound(SoundEvents.TURTLE_EGG_HATCH, 1.0F, 0.7F);
        this.discard();
    }

    private void burst(ServerLevel level) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STRING)), this.getX(), this.getY(0.5D), this.getZ(),
                20, 0.2D, 0.25D, 0.2D, 0.05D);
    }

    /** It falls apart at once instead of toppling over. */
    @Override
    protected void tickDeath() {
        if (this.level() instanceof ServerLevel level && !this.isRemoved()) {
            burst(level);
            this.remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOL_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(HATCH_TAG, this.hatchTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.hatchTicks = tag.contains(HATCH_TAG) ? tag.getInt(HATCH_TAG) : NOT_STARTED;
    }
}
