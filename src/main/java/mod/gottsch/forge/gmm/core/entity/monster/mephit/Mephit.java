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

import mod.gottsch.forge.gmm.core.entity.ai.goal.BreathAttackGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.entity.monster.IBreathingMob;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The shared base of D&amp;D's mephits: small, spiteful elemental imps that fly, claw, breathe their
 * element ({@link BreathAttackGoal}) and burst when they die. A subclass supplies the element.
 *
 * <p>Wild, or summoned: a summoned one ({@code Ownership}) fights for its owner, spares it, drops no
 * experience and does not burst when its time runs out. Mobs in {@code gmm:mephit/allies} are spared
 * by all of it.
 *
 * <p>Flies by pathfinding, so it finds its way round corners. {@code movementSpeed} in
 * {@code gmm:mob_config} is its flying speed too.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public abstract class Mephit extends GMMMonster implements IBreathingMob {
    public static final float WIDTH = 0.5F;
    public static final float HEIGHT = 0.9F;

    private static final EntityDataAccessor<Boolean> DATA_BREATHING = SynchedEntityData.defineId(Mephit.class, EntityDataSerializers.BOOLEAN);

    protected Mephit(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 4;
    }

    protected abstract BreathAttackGoal.Defaults getBreathDefaults();

    /** What its death does to whoever is close. Server side; not called when it is unsummoned. */
    protected abstract void burst(ServerLevel level);

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_BREATHING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BreathAttackGoal<>(this, getBreathDefaults()));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> this.playerNotOwner.test(entity)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
        // the move control reads flying speed in the air; mob_config only knows movement speed
        this.getAttribute(Attributes.FLYING_SPEED).setBaseValue(this.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        return groupData;
    }

    // --- flight --------------------------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    /** As the Allay: in the air it is driven by its own speed, not by vanilla's crawl for grounded mobs. */
    @Override
    public void travel(Vec3 input) {
        if (this.isControlledByLocalInstance()) {
            boolean fluid = this.isInWater() || this.isInLava();
            this.moveRelative(fluid ? 0.02F : this.getSpeed(), input);
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(this.isInLava() ? 0.5D : fluid ? 0.8D : 0.91D));
        }
        this.calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.75F;
    }

    // --- allies --------------------------------------------------------------------------------------

    protected boolean isMephitAlly(Entity entity) {
        return entity.getType().is(GMMTags.EntityTypes.MEPHIT_ALLIES)
                || entity.getUUID().equals(this.getOwnerId());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isMephitAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return isMephitAlly(entity) || super.isAlliedTo(entity);
    }

    @Override
    public boolean isBreathAlly(LivingEntity entity) {
        return isMephitAlly(entity);
    }

    @Override
    public boolean canSummonedHaveOwner() {
        return true;
    }

    @Override
    public boolean shouldDropExperience() {
        return this.getOwnershipType() != OwnershipType.SUMMONED && super.shouldDropExperience();
    }

    // --- breath, burst -------------------------------------------------------------------------------

    @Override
    public boolean isBreathing() {
        return this.entityData.get(DATA_BREATHING);
    }

    @Override
    public void setBreathing(boolean breathing) {
        this.entityData.set(DATA_BREATHING, breathing);
    }

    @Override
    public void die(DamageSource source) {
        boolean wasDead = this.dead;
        super.die(source);
        // a cancelled death leaves it alive, and it must not burst twice
        if (!wasDead && this.dead && this.level() instanceof ServerLevel serverLevel) {
            burst(serverLevel);
        }
    }

    /** Whoever a burst of this radius catches. */
    protected List<LivingEntity> burstVictims(ServerLevel level, double radius) {
        return level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(radius),
                entity -> entity != this && entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity)
                        && !isMephitAlly(entity));
    }

    /** Every mephit is immune to poison. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }
}
