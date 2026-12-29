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
package mod.gottsch.forge.gmm.core.entity.monster;

import java.util.EnumSet;
import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.effect.SkullfireEffect;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.particle.GMMParticles;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A skull that burns with green fire and will not stay dead. It circles at a distance and spits
 * {@link mod.gottsch.forge.gmm.core.entity.projectile.SkullfireSpell}. Now and then it stops, chatters and
 * flares, then throws itself dead straight at where its target was. Step aside: if it meets a wall, or a
 * raised shield, it drops to the floor dazed, and takes more damage there.
 *
 * <p>Killed, it falls as a bare skull with a little health left, and lights itself again in a few seconds.
 * Break the skull, or douse it with water, a splash water bottle or a snowball, and it is gone for good. The
 * loot and experience come then. Water and snowballs also hurt it while it burns.
 *
 * <p>Register it {@code fireImmune()}. {@code gmm:mob_config}: {@code spellChargeTime} (35),
 * {@code spellCooldown} (45), {@code hoverDistance} (6), {@code dashWindup} (22), {@code dashSpeed} (0.75
 * blocks a tick), {@code dashRange} (12), {@code dashDamage} (6), {@code dashBurn} (3 seconds),
 * {@code dashCooldown} (120), {@code dazeTime} (50), {@code dazedDamage} (1.5, a multiplier),
 * {@code skullHealth} (6), {@code rekindleTime} (160), {@code rekindleHealth} (0.6 of its full health), and the
 * flags {@code dash} and {@code rekindle} (both true).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class Flameskull extends HoveringMonster implements ICastingMob {
    public static final float WIDTH = 0.65F;
    public static final float HEIGHT = 0.8F;

    /** Consumer-supplied spells, meant to be a SkullfireSpell with no color of its own (-1), so it charges in green flame. Set before any is created (e.g. in common setup). */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spellCaster;

    private static final byte HOVERING = 0;
    private static final byte GATHERING = 1;
    private static final byte DASHING = 2;
    private static final byte DAZED = 3;
    private static final byte FALLEN = 4;

    /** Ticks before it lights again during which it stirs. */
    private static final int STIR_TICKS = 50;
    private static final float WATER_DAMAGE = 3.0F;

    private static final EntityDataAccessor<Byte> DATA_STATE = SynchedEntityData.defineId(Flameskull.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(Flameskull.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_STIRRING = SynchedEntityData.defineId(Flameskull.class, EntityDataSerializers.BOOLEAN);

    /** Set in registerGoals, which runs in Mob's constructor: an initializer here would wipe it. */
    @Nullable
    private CastSpellGoal castGoal;
    /** Server: ticks left dazed or fallen. */
    private int downTicks;
    /** Server: who put it out, for the credit if water finishes it. */
    @Nullable
    private Player feller;

    // client side, 0 to 1
    private float fallen;
    private float oldFallen;
    private float flare;
    private float oldFlare;
    private float spit;
    private float oldSpit;
    private float stir;
    private float oldStir;

    public Flameskull(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.12D)
                .add(Attributes.FLYING_SPEED, 0.12D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, HOVERING);
        this.entityData.define(DATA_CASTING, false);
        this.entityData.define(DATA_STIRRING, false);
    }

    @Override
    protected void registerGoals() {
        MobConfig config = MobConfigHelper.get(this);
        this.goalSelector.addGoal(1, new DashGoal());
        if (spellCaster != null) {
            this.castGoal = new CastSpellGoal(this, (int) config.number("spellChargeTime", 35.0D), 0.0D,
                    (int) config.number("spellCooldown", 45.0D), GMMParticles.GREEN_FLAME.get(), spellCaster);
            this.goalSelector.addGoal(2, this.castGoal);
        }
        this.goalSelector.addGoal(3, new CircleGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.7D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> this.playerNotOwner.test(entity)));
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.55F;
    }

    // --- its state -----------------------------------------------------------------------------------

    private byte getState() {
        return this.entityData.get(DATA_STATE);
    }

    private void setState(byte state) {
        this.entityData.set(DATA_STATE, state);
    }

    /** Stopped, flaring, about to throw itself at its target. */
    public boolean isGathering() {
        return getState() == GATHERING;
    }

    public boolean isDashing() {
        return getState() == DASHING;
    }

    /** On the floor, still alight, unable to act. */
    public boolean isDazed() {
        return getState() == DAZED;
    }

    /** Out: a bare skull, soon to light again. */
    public boolean isFallen() {
        return getState() == FALLEN;
    }

    private boolean isDown() {
        return isDazed() || isFallen();
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isDown();
    }

    private void drop(byte state, int ticks) {
        setState(state);
        this.downTicks = ticks;
        if (this.castGoal != null) {
            this.castGoal.interrupt();
        }
        setCasting(false);
        this.getNavigation().stop();
        this.setDeltaMovement(this.getDeltaMovement().multiply(0.2D, 0.0D, 0.2D));
    }

    private void daze() {
        drop(DAZED, (int) MobConfigHelper.get(this).number("dazeTime", 50.0D));
        this.playSound(SoundEvents.SKELETON_HURT, 1.0F, 0.6F);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(GMMParticles.GREEN_FLAME.get(), this.getX(), this.getY(0.8D), this.getZ(), 10, 0.3D, 0.2D, 0.3D, 0.1D);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level && !isFallen() && !this.isInWaterRainOrBubble()
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && MobConfigHelper.get(this).flag("rekindle", true)) {
            MobConfig config = MobConfigHelper.get(this);
            this.setHealth((float) Mth.clamp(config.number("skullHealth", 6.0D), 1.0D, this.getMaxHealth()));
            this.feller = this.lastHurtByPlayer;
            this.removeAllEffects();
            drop(FALLEN, (int) config.number("rekindleTime", 160.0D));
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.8F, 1.2F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.8D), this.getZ(), 10, 0.2D, 0.2D, 0.2D, 0.02D);
            return;
        }
        super.die(source);
    }

    /** Water on the bare skull: no more fire. */
    private void douse(DamageSource source) {
        if (this.feller != null && this.lastHurtByPlayer == null) {
            this.setLastHurtByPlayer(this.feller);
        }
        this.playSound(SoundEvents.FIRE_EXTINGUISH, 1.0F, 0.8F);
        this.setHealth(0.0F);
        this.die(source);
    }

    private void rekindle() {
        setState(HOVERING);
        this.entityData.set(DATA_STIRRING, false);
        this.feller = null;
        this.setHealth((float) (this.getMaxHealth() * Mth.clamp(MobConfigHelper.get(this).number("rekindleHealth", 0.6D), 0.05D, 1.0D)));
        this.setDeltaMovement(0.0D, 0.35D, 0.0D);
        this.playSound(SoundEvents.BLAZE_SHOOT, 0.8F, 1.4F);
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(GMMParticles.GREEN_FLAME.get(), this.getX(), this.getY(0.7D), this.getZ(), 30, 0.25D, 0.25D, 0.25D, 0.03D);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide && !this.isDeadOrDying()) {
            boolean snowball = source.getDirectEntity() instanceof Snowball;
            // a thrown potion only hurts it itself when it is water
            if (isFallen() && (snowball || source.getDirectEntity() instanceof ThrownPotion)) {
                if (source.getEntity() instanceof Player player) {
                    this.setLastHurtByPlayer(player);
                }
                douse(source);
                return true;
            }
            if (snowball) {
                amount = Math.max(amount, WATER_DAMAGE);
            } else if (isDazed()) {
                amount *= (float) MobConfigHelper.get(this).number("dazedDamage", 1.5D);
            }
        }
        return super.hurt(source, amount);
    }

    /** Vanilla hurts it for being in water or rain, or splashed. */
    @Override
    public boolean isSensitiveToWater() {
        return true;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            animate();
        } else if (this.isAlive() && isDown()) {
            tickDown();
        }
    }

    private void tickDown() {
        if (isFallen() && this.isInWaterRainOrBubble()) {
            douse(this.damageSources().drown());
            return;
        }
        this.downTicks--;
        if (isFallen()) {
            boolean stirring = this.downTicks <= STIR_TICKS;
            this.entityData.set(DATA_STIRRING, stirring);
            if (this.level() instanceof ServerLevel level) {
                if (stirring && this.downTicks % 3 == 0) {
                    level.sendParticles(GMMParticles.GREEN_FLAME.get(), this.getX(), this.getY(0.5D), this.getZ(), 1 + (STIR_TICKS - this.downTicks) / 15, 0.2D, 0.2D, 0.2D, 0.0D);
                } else if (this.downTicks % 8 == 0) {
                    level.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.8D), this.getZ(), 1, 0.1D, 0.05D, 0.1D, 0.0D);
                }
                if (stirring && this.downTicks % 10 == 0) {
                    this.playSound(SoundEvents.SKELETON_STEP, 0.8F, 1.6F);
                }
            }
        }
        if (this.downTicks <= 0) {
            if (isFallen()) {
                rekindle();
            } else {
                setState(HOVERING);
            }
        }
    }

    /** Down, it falls like anything else. */
    @Override
    public void travel(Vec3 input) {
        if (isDown() && this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * 0.7D, (motion.y - 0.08D) * 0.98D, motion.z * 0.7D);
            this.calculateEntityAnimation(false);
            return;
        }
        super.travel(input);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (isDown()) {
            tag.putByte("down", getState());
            tag.putInt("downTicks", this.downTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        byte state = tag.getByte("down");
        if (state == DAZED || state == FALLEN) {
            setState(state);
            this.downTicks = tag.getInt("downTicks");
        }
    }

    // --- casting -------------------------------------------------------------------------------------

    @Override
    public void setCasting(boolean casting) {
        this.entityData.set(DATA_CASTING, casting);
    }

    public boolean isCasting() {
        return this.entityData.get(DATA_CASTING);
    }

    @Override
    public boolean isTooBusyToCast() {
        return getState() != HOVERING;
    }

    /** Its mouth. */
    @Override
    public Vec3 getCastingPoint() {
        return this.position().add(0.0D, this.getBbHeight() * 0.3D, 0.0D).add(this.getViewVector(1.0F).scale(0.45D));
    }

    // --- what the model needs ------------------------------------------------------------------------

    private void animate() {
        this.oldFallen = this.fallen;
        this.fallen = Mth.approach(this.fallen, isFallen() ? 1.0F : isDazed() ? 0.45F : 0.0F, 0.2F);
        this.oldFlare = this.flare;
        this.flare = Mth.approach(this.flare, isGathering() ? 1.0F : 0.0F, 0.1F);
        this.oldSpit = this.spit;
        this.spit = Mth.approach(this.spit, isCasting() ? 1.0F : 0.0F, isCasting() ? 0.06F : 0.2F);
        this.oldStir = this.stir;
        this.stir = Mth.approach(this.stir, this.entityData.get(DATA_STIRRING) ? 1.0F : 0.0F, 0.05F);
        if (isDashing() || !isFallen() && this.random.nextInt(6) == 0) {
            this.level().addParticle(GMMParticles.GREEN_FLAME.get(),
                    this.getRandomX(0.4D), this.getY(0.9D), this.getRandomZ(0.4D), 0.0D, 0.02D, 0.0D);
        }
    }

    /** 0-1: how far it has tipped over on the floor. Past half, its fire is out. */
    public float getFallenPose(float partialTick) {
        return Mth.lerp(partialTick, this.oldFallen, this.fallen);
    }

    /** 0-1: how high its fire has flared before it dashes. */
    public float getFlarePose(float partialTick) {
        return Mth.lerp(partialTick, this.oldFlare, this.flare);
    }

    /** 0-1: how wide its jaw gapes to spit. */
    public float getSpitPose(float partialTick) {
        return Mth.lerp(partialTick, this.oldSpit, this.spit);
    }

    /** 0-1: how much the bare skull rattles, about to light. */
    public float getStirPose(float partialTick) {
        return Mth.lerp(partialTick, this.oldStir, this.stir);
    }

    // --- nature --------------------------------------------------------------------------------------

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
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return isFallen() ? null : SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SKELETON_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4F;
    }

    /** Drifts round its target at a distance, a little above its eyes, and holds still to spit. */
    private class CircleGoal extends Goal {
        private int repathIn;

        CircleGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive();
        }

        @Override
        public void start() {
            this.repathIn = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean seen = getSensing().hasLineOfSight(target);
            if (isCasting() && seen) {
                getNavigation().stop();
                return;
            }
            if (--this.repathIn > 0) {
                return;
            }
            this.repathIn = 15 + random.nextInt(15);
            if (!seen) {
                getNavigation().moveTo(target, 1.0D);
                return;
            }
            double distance = MobConfigHelper.get(Flameskull.this).number("hoverDistance", 6.0D);
            double bearing = Math.atan2(getZ() - target.getZ(), getX() - target.getX());
            for (int i = 0; i < 8; i++) {
                double angle = bearing + (random.nextDouble() - 0.5D) * 2.0D;
                double reach = distance * (0.75D + random.nextDouble() * 0.4D);
                Vec3 spot = new Vec3(target.getX() + Math.cos(angle) * reach, target.getEyeY() + random.nextDouble() * 0.8D, target.getZ() + Math.sin(angle) * reach);
                boolean open = level().noCollision(Flameskull.this, getDimensions(getPose()).makeBoundingBox(spot))
                        && level().clip(new ClipContext(spot, target.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Flameskull.this)).getType() == HitResult.Type.MISS;
                if (open && getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0D)) {
                    return;
                }
            }
        }
    }

    /** Stops and flares, then throws itself in a straight line, fixed as it leaves. */
    private class DashGoal extends Goal {
        private long readyAt;
        private int ticks;
        private Vec3 aim = Vec3.ZERO;
        private Vec3 last = Vec3.ZERO;

        DashGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || isCasting() || level().getGameTime() < this.readyAt) {
                return false;
            }
            MobConfig config = MobConfigHelper.get(Flameskull.this);
            double distance = distanceTo(target);
            return distance > 2.5D && distance < config.number("dashRange", 12.0D) * 0.75D && config.flag("dash", true)
                    && getSensing().hasLineOfSight(target) && random.nextInt(8) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return (isGathering() || isDashing()) && getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.ticks = 0;
            getNavigation().stop();
            setState(GATHERING);
            playSound(SoundEvents.SKELETON_AMBIENT, 1.2F, 2.0F);
        }

        /** Also asked when it gets up from the floor, already hovering. */
        @Override
        public void stop() {
            if (isGathering() || isDashing()) {
                setState(HOVERING);
            }
            this.readyAt = level().getGameTime() + (long) MobConfigHelper.get(Flameskull.this).number("dashCooldown", 120.0D);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            MobConfig config = MobConfigHelper.get(Flameskull.this);
            this.ticks++;
            if (isGathering()) {
                getLookControl().setLookAt(target, 40.0F, 40.0F);
                setDeltaMovement(getDeltaMovement().scale(0.5D));
                if (this.ticks >= (int) config.number("dashWindup", 22.0D)) {
                    this.aim = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter()).normalize();
                    this.last = position();
                    this.ticks = 0;
                    setState(DASHING);
                    playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 1.2F);
                    setDeltaMovement(this.aim.scale(config.number("dashSpeed", 0.75D)));
                }
                return;
            }
            if (!isDashing()) {
                return;
            }
            double speed = config.number("dashSpeed", 0.75D);
            if (this.ticks > 1) {
                for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.25D),
                        entity -> entity != Flameskull.this && canAttack(entity) && !isAlliedTo(entity) && entity.isPickable())) {
                    strike(victim, config);
                    return;
                }
                // it got less than half as far as it should have: something solid
                if (position().subtract(this.last).dot(this.aim) < speed * 0.5D) {
                    daze();
                    return;
                }
            }
            if (this.ticks * speed > config.number("dashRange", 12.0D)) {
                setState(HOVERING);
                return;
            }
            this.last = position();
            setDeltaMovement(this.aim.scale(speed));
            getLookControl().setLookAt(getEyePosition().add(this.aim.scale(4.0D)));
        }

        private void strike(LivingEntity victim, MobConfig config) {
            boolean blocked = victim.isBlocking() && victim.isDamageSourceBlocked(damageSources().mobAttack(Flameskull.this));
            if (victim.hurt(damageSources().mobAttack(Flameskull.this), (float) config.number("dashDamage", 6.0D))) {
                SkullfireEffect.ignite(victim, config.number("dashBurn", 3.0D), config.number("burnDamage", 0.5D), Flameskull.this);
                victim.knockback(0.8D, -this.aim.x, -this.aim.z);
            }
            if (blocked) {
                daze();
            } else {
                setState(HOVERING);
                setDeltaMovement(this.aim.scale(-0.3D).add(0.0D, 0.25D, 0.0D));
            }
        }
    }
}
