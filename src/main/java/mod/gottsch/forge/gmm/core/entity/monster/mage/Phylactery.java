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
package mod.gottsch.forge.gmm.core.entity.monster.mage;

import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The box a {@link Lich} keeps its soul in. It does nothing but hum and be broken. While it is whole its lich can't be
 * killed; it rattles and shines while the lich is gathering itself again beside it.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class Phylactery extends GMMMonster {
    public static final float WIDTH = 0.55F;
    public static final float HEIGHT = 0.8F;

    private static final EntityDataAccessor<Boolean> DATA_STIRRING = SynchedEntityData.defineId(Phylactery.class, EntityDataSerializers.BOOLEAN);
    private static final String TAG_LICH = "Lich";

    @Nullable
    private UUID lichId;

    public Phylactery(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STIRRING, false);
    }

    @Override
    protected void registerGoals() {
    }

    /** Whether its lich is gathering itself again. */
    public boolean isStirring() {
        return this.entityData.get(DATA_STIRRING);
    }

    void setStirring(boolean stirring) {
        this.entityData.set(DATA_STIRRING, stirring);
    }

    // --- its lich ------------------------------------------------------------------------------------

    void bind(@Nullable Lich lich) {
        this.lichId = lich == null ? null : lich.getUUID();
    }

    /** No living lich here has a claim to it. */
    boolean isFree() {
        return lich() == null;
    }

    @Nullable
    private Lich lich() {
        return this.lichId != null && this.level() instanceof ServerLevel level
                && level.getEntity(this.lichId) instanceof Lich lich && lich.isAlive() ? lich : null;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.dead && this.level() instanceof ServerLevel level) {
            Vec3 at = this.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 20, 0.2D, 0.3D, 0.2D, 0.08D);
            this.playSound(SoundEvents.WITHER_DEATH, 0.7F, 1.8F);
            Lich lich = lich();
            if (lich != null) {
                lich.phylacteryBroken(source);
            }
        }
    }

    /** It falls apart at once instead of toppling over. */
    @Override
    protected void tickDeath() {
        if (this.level() instanceof ServerLevel && !this.isRemoved()) {
            crumble();
        }
    }

    void crumble() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, this.getX(), this.getY(0.5D), this.getZ(), 12, 0.2D, 0.25D, 0.2D, 0.03D);
        }
        this.remove(Entity.RemovalReason.KILLED);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide && this.isAlive() && this.random.nextInt(isStirring() ? 1 : 12) == 0) {
            this.level().addParticle(new DustParticleOptions(Vec3.fromRGB24(Lich.SOUL_COLOR).toVector3f(), isStirring() ? 1.2F : 0.7F),
                    this.getRandomX(0.7D), this.getRandomY(), this.getRandomZ(0.7D), 0.0D, 0.03D, 0.0D);
        }
    }

    // --- a thing, not a creature ---------------------------------------------------------------------

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    /** A hum, to be found by. */
    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.BEACON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.NETHERITE_BLOCK_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GLASS_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (this.lichId != null) {
            tag.putUUID(TAG_LICH, this.lichId);
        }
        tag.putBoolean("Stirring", isStirring());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.lichId = tag.hasUUID(TAG_LICH) ? tag.getUUID(TAG_LICH) : null;
        setStirring(tag.getBoolean("Stirring"));
    }
}
