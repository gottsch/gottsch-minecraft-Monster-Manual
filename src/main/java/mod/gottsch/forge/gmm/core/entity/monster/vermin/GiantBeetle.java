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
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A walking shield. Its shell turns most of any blow from the front; the sides and the back are soft. It
 * turns slowly and bites only what is before it, so the way to fight one is to get round it.
 *
 * <p>The shell judges by direction: a projectile by the way it is flying, anything else by where it
 * struck from. What has no direction (fire, falls, drowning) and what ignores armour (magic) ignores it.
 *
 * <p>{@code gmm:mob_config}: {@code shell} (flag, true), {@code shellAngle} (120.0, degrees across the
 * front), {@code shellDamage} (0.25, what gets through), {@code turnSpeed} (5.0, degrees a tick).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantBeetle extends GMMMonster {
    public static final float WIDTH = 1.3F;
    public static final float HEIGHT = 0.9F;

    private static final double DEFAULT_SHELL_ANGLE = 120.0D;
    private static final double DEFAULT_SHELL_DAMAGE = 0.25D;
    private static final double DEFAULT_TURN_SPEED = 5.0D;
    /** It bites what is within this many degrees of straight ahead. */
    private static final float BITE_ANGLE = 70.0F;
    /** Further off course than this it stops and turns; walking would only take it round in circles. */
    private static final float PIVOT_ANGLE = 45.0F;

    public GiantBeetle(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new SlowTurnMoveControl(this);
        this.xpReward = 6;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.18D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6D)
                .add(Attributes.ARMOR, 4.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BiteAheadGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, playerNotOwner));
    }

    // --- shell --------------------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        MobConfig config = MobConfigHelper.get(this);
        if (this.level().isClientSide || !config.flag("shell", true) || !hitsShell(source, config)) {
            return super.hurt(source, amount);
        }
        boolean hurt = super.hurt(source, amount * (float) config.number("shellDamage", DEFAULT_SHELL_DAMAGE));
        if (hurt) {
            this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.3F + this.random.nextFloat() * 0.2F);
            Vec3 front = this.position().add(Vec3.directionFromRotation(0.0F, this.yBodyRot).scale(this.getBbWidth() * 0.6D));
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.CRIT, front.x, this.getY(0.6D), front.z, 8, 0.2D, 0.15D, 0.2D, 0.2D);
        }
        return hurt;
    }

    private boolean hitsShell(DamageSource source, MobConfig config) {
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            return false;
        }
        Vec3 from = null;
        if (source.getDirectEntity() instanceof Projectile projectile) {
            // it may already be inside the beetle, so where it is says nothing
            from = projectile.getDeltaMovement().reverse();
        }
        if ((from == null || from.horizontalDistanceSqr() < 1.0E-4D) && source.getSourcePosition() != null) {
            from = source.getSourcePosition().subtract(this.position());
        }
        return from != null && from.horizontalDistanceSqr() > 1.0E-6D
                && degreesOffFront(from) <= config.number("shellAngle", DEFAULT_SHELL_ANGLE) * 0.5D;
    }

    /** Degrees between straight ahead and {@code way}, on the flat. */
    protected float degreesOffFront(Vec3 way) {
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        return Mth.degreesDifferenceAbs(yaw, this.yBodyRot);
    }

    /** Whom its acid or fire spares: its own kind and its owner. */
    protected boolean isBeetleAlly(LivingEntity entity) {
        return entity.getType().is(GMMTags.EntityTypes.GIANT_BEETLE_ALLIES) || entity.getUUID().equals(this.getOwnerId());
    }

    // --- turning ------------------------------------------------------------------------------------

    protected float turnSpeed() {
        return (float) MobConfigHelper.get(this).number("turnSpeed", DEFAULT_TURN_SPEED);
    }

    /** Which way it turns to while it stands and has a target. Null: it holds still. */
    @Nullable
    protected Vec3 wantedFront(LivingEntity target) {
        return target.position().subtract(this.position());
    }

    @Override
    public int getMaxHeadYRot() {
        return 40;
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new SlowBodyControl();
    }

    /** Steers as any mob does, but no faster than it can turn, and stands still while it is far off course. */
    private static class SlowTurnMoveControl extends MoveControl {
        private final GiantBeetle beetle;
        private boolean steering;

        SlowTurnMoveControl(GiantBeetle beetle) {
            super(beetle);
            this.beetle = beetle;
        }

        @Override
        public void tick() {
            float before = this.beetle.getYRot();
            this.steering = this.operation != Operation.WAIT;
            super.tick();
            float wanted = this.beetle.getYRot();
            this.beetle.setYRot(Mth.approachDegrees(before, wanted, this.beetle.turnSpeed()));
            if (Mth.degreesDifferenceAbs(this.beetle.getYRot(), wanted) > PIVOT_ANGLE) {
                this.beetle.setZza(0.0F);
            }
        }
    }

    /**
     * Vanilla swings a standing mob's body round after its head at once. Here the body is always the
     * synced yaw, on both sides, and standing still it comes round at the beetle's own pace.
     */
    private class SlowBodyControl extends BodyRotationControl {
        SlowBodyControl() {
            super(GiantBeetle.this);
        }

        @Override
        public void clientTick() {
            GiantBeetle beetle = GiantBeetle.this;
            if (!beetle.level().isClientSide && beetle.getTarget() != null
                    && beetle.moveControl instanceof SlowTurnMoveControl control && !control.steering) {
                Vec3 way = beetle.wantedFront(beetle.getTarget());
                if (way != null) {
                    float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
                    beetle.setYRot(Mth.approachDegrees(beetle.getYRot(), yaw, beetle.turnSpeed()));
                }
            }
            beetle.yBodyRot = beetle.getYRot();
            beetle.yHeadRot = Mth.rotateIfNecessary(beetle.yHeadRot, beetle.yBodyRot, beetle.getMaxHeadYRot());
        }
    }

    /** A melee attack that waits until the target is in front of it. */
    private static class BiteAheadGoal extends MeleeAttackGoal {
        private final GiantBeetle beetle;

        BiteAheadGoal(GiantBeetle beetle) {
            super(beetle, 1.0D, true);
            this.beetle = beetle;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distanceSqr) {
            if (this.beetle.degreesOffFront(target.position().subtract(this.beetle.position())) <= BITE_ANGLE) {
                super.checkAndPerformAttack(target, distanceSqr);
            }
        }
    }

    // --- nature and sounds ------------------------------------------------------------------------

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt) {
            this.playSound(SoundEvents.RAVAGER_ATTACK, 0.6F, 1.7F);
        }
        return hurt;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.2F, 0.7F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }
}
