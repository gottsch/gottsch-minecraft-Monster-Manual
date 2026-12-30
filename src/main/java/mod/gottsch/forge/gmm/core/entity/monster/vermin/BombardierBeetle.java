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

import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.ai.goal.BreathAttackGoal;
import mod.gottsch.forge.gmm.core.entity.monster.IBreathingMob;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A {@link GiantBeetle} that sprays acid from its back end. To do it, it has to turn round, no faster than
 * it ever turns, tail lifted: the warning and the opening are the same thing, since its back is soft.
 *
 * <p>{@code gmm:mob_config}: the giant beetle's keys, and the breath keys (defaults: {@code breathRange} 4,
 * {@code breathAngle} 30, {@code breathDuration} 15, {@code breathDamage} 4, {@code breathRechargeInterval}
 * 50, {@code breathRechargeChance} 0.5).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BombardierBeetle extends GiantBeetle implements IBreathingMob {
    public static final float WIDTH = 1.1F;
    public static final float HEIGHT = 0.7F;

    private static final BreathAttackGoal.Defaults SPRAY = new BreathAttackGoal.Defaults(
            4.0D, 30.0D, 15, 4.0D, 50, 0.5D);
    private static final ParticleOptions ACID = new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SLIME_BALL));
    private static final float TAIL_LIFT_SPEED = 0.12F;

    /** Turning its back to spray. */
    private static final EntityDataAccessor<Boolean> DATA_AIMING = SynchedEntityData.defineId(BombardierBeetle.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BREATHING = SynchedEntityData.defineId(BombardierBeetle.class, EntityDataSerializers.BOOLEAN);

    private float tailLift;
    private float oldTailLift;

    public BombardierBeetle(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 7;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GiantBeetle.createAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.ARMOR, 3.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_AIMING, false);
        this.entityData.define(DATA_BREATHING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new BreathAttackGoal<>(this, SPRAY));
    }

    // --- spray --------------------------------------------------------------------------------------

    @Override
    public boolean breathesBackward() {
        return true;
    }

    @Override
    public boolean readyToBreathe(LivingEntity target) {
        this.entityData.set(DATA_AIMING, true);
        return this.degreesOffFront(this.position().subtract(target.position())) <= this.turnSpeed();
    }

    @Nullable
    @Override
    protected Vec3 wantedFront(LivingEntity target) {
        if (this.isBreathing()) {
            return null;
        }
        Vec3 front = super.wantedFront(target);
        return front != null && this.isAiming() ? front.reverse() : front;
    }

    public boolean isAiming() {
        return this.entityData.get(DATA_AIMING);
    }

    @Override
    public boolean isBreathing() {
        return this.entityData.get(DATA_BREATHING);
    }

    @Override
    public void setBreathing(boolean breathing) {
        this.entityData.set(DATA_BREATHING, breathing);
        this.entityData.set(DATA_AIMING, false);
    }

    @Override
    public ParticleOptions getBreathParticle() {
        return ACID;
    }

    /** It falls, so it has to be thrown harder than flame to reach as far. */
    @Override
    public double getBreathParticleSpeed() {
        return 2.2D;
    }

    @Override
    public SoundEvent getBreathSound() {
        return SoundEvents.FIRE_EXTINGUISH;
    }

    @Override
    public ResourceKey<DamageType> getBreathDamageType() {
        return GMMDamageTypes.ACID_SPRAY;
    }

    @Override
    public void onBreathHit(LivingEntity target) {
        // damage only: the Acid Skeleton and the Gray Ooze are the ones that eat gear
    }

    @Override
    public boolean isBreathAlly(LivingEntity entity) {
        return this.isBeetleAlly(entity);
    }

    // --- pose ---------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.oldTailLift = this.tailLift;
            this.tailLift = Mth.approach(this.tailLift, this.isAiming() || this.isBreathing() ? 1.0F : 0.0F, TAIL_LIFT_SPEED);
        }
    }

    /** Client side: 0 with the tail down, 1 with it raised to spray. */
    public float getTailLift(float partialTick) {
        return Mth.lerp(partialTick, this.oldTailLift, this.tailLift);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.25F;
    }
}
