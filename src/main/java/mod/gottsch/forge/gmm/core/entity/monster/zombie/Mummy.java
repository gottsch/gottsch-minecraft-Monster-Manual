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
package mod.gottsch.forge.gmm.core.entity.monster.zombie;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A slow, tough, wrapped corpse. Its blows leave {@link GMMMobEffects#MUMMY_ROT}, which halves whatever healing the
 * victim gets; a raised shield keeps it off. It is dry as tinder: fire does it extra harm and clings to it, but while
 * it burns its touch sets others alight.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class Mummy extends GMMMonster {
    public static final float WIDTH = 0.7F;
    public static final float HEIGHT = 1.95F;

    public Mummy(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 34.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(5, createMeleeGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> this.playerNotOwner.test(entity)));
    }

    protected MeleeAttackGoal createMeleeGoal() {
        return new MeleeAttackGoal(this, 1.0D, false);
    }

    // --- rot -----------------------------------------------------------------------------------------

    /** The most levels of rot its blows can build up. Each takes away half of all healing. */
    protected int getDefaultMaxRot() {
        return 1;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity victim) {
            MobConfig config = MobConfigHelper.get(this);
            GMMMobEffects.rot(victim, (int) config.number("rotLevel", 1), (int) config.number("rotMaxLevel", getDefaultMaxRot()),
                    (int) config.number("rotTicks", 300), this);
            if (this.isOnFire() && config.flag("burningTouch", true)) {
                victim.setSecondsOnFire((int) config.number("burningTouchTime", 3));
            }
        }
        return hurt;
    }

    // --- fire ----------------------------------------------------------------------------------------

    /** How many times over fire hurts it. */
    protected double getDefaultFireDamage() {
        return 1.5D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean fire = source.is(DamageTypeTags.IS_FIRE);
        MobConfig config = MobConfigHelper.get(this);
        boolean hurt = super.hurt(source, fire ? amount * (float) config.number("fireDamage", getDefaultFireDamage()) : amount);
        // burning already does not count, or it would never go out
        if (hurt && fire && !this.level().isClientSide && !source.is(DamageTypes.ON_FIRE)) {
            this.setSecondsOnFire((int) config.number("burnTime", 8));
        }
        return hurt;
    }

    // --- allies and nature ---------------------------------------------------------------------------

    /** Its own kind, unless either has been turned. */
    private boolean isMummyAlly(Entity entity) {
        return entity instanceof Mummy other && this.getOwnershipType() != OwnershipType.THRALL
                && other.getOwnershipType() != OwnershipType.THRALL;
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isMummyAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return isMummyAlly(entity) || super.isAlliedTo(entity);
    }

    @Override
    public boolean canSummonedHaveOwner() {
        return true;
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && effect.getEffect() != GMMMobEffects.MUMMY_ROT.get() && super.canBeAffected(effect);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HUSK_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HUSK_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HUSK_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.WOOL_STEP, 0.4F, 0.7F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }
}
