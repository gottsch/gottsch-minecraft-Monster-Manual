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
package mod.gottsch.forge.gmm.core.entity.monster.construct;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.GatedGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.UUID;

/**
 * D&amp;D's Flesh Golem: a patchwork of the dead, slow and heavy-handed. Lightning heals it. Fire hurts it,
 * but may drive it berserk: for a while it is faster, hits harder and goes for whatever is nearest, friend
 * or foe, its owner included.
 *
 * <p>Unlike the {@link WoodGolem} it is hostile to players by default, as a dungeon guard. Anchor one with
 * {@code restrictTo} to have it keep a post.
 *
 * <h2>Guardian</h2>
 * <p>One set to guard ({@link #guard}, {@code Guardian:1b} in its NBT, or the {@code guardian} flag for them all)
 * stands dormant at its post, slumped and silent, like something laid out with the dead. It wakes when a player it
 * can see comes within {@code wakeRange} (4), when a player opens or breaks a container within
 * {@code chestRange} (8), or when it is hurt. With nobody left to fight it walks back and goes dormant again. It
 * never despawns.
 *
 * <p>{@code gmm:mob_config}: {@code berserkChance} (0.34, for each fire hurt), {@code berserkDuration} (200
 * ticks), {@code berserkRange} (12), {@code berserkSpeed} (0.35 faster), {@code berserkDamage} (0.25 harder);
 * {@code guardRadius} (8); flags {@code berserk} (true), {@code attacksPlayers} (true), {@code attacksMonsters}
 * (false) and {@code guardian} (false).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class FleshGolem extends GMMMonster {
    /** Narrow and low enough for a doorway. */
    public static final float WIDTH = 0.9F;
    public static final float HEIGHT = 1.95F;

    private static final UUID BERSERK_SPEED = UUID.fromString("5c1f1f0a-6f0e-4b0c-9a56-0b8f2c1d7e31");
    private static final UUID BERSERK_DAMAGE = UUID.fromString("a7d2b3c4-1e5f-4a68-8b79-3c4d5e6f7a82");
    private static final String TAG_BERSERK = "BerserkTicks";
    /** Ticks between looks for something nearer while berserk. */
    private static final int RETARGET_INTERVAL = 10;

    private static final EntityDataAccessor<Boolean> DATA_BERSERK = SynchedEntityData.defineId(FleshGolem.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Boolean> DATA_DORMANT = SynchedEntityData.defineId(FleshGolem.class, EntityDataSerializers.BOOLEAN);
    private static final String TAG_GUARDIAN = "Guardian";
    private static final String TAG_DORMANT = "Dormant";
    private static final String TAG_GUARD_YAW = "GuardYaw";
    /** Ticks back at its post before it goes dormant again. */
    private static final int SETTLE_TICKS = 60;
    private static final double AT_POST = 1.0D;

    private int berserkTicks;
    private boolean guardian;
    private float guardYaw;
    private int settledTicks;

    // client: 1 slumped, 0 awake
    private float slump;
    private float slumpO;

    public FleshGolem(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 12;
    }

    /** From D&amp;D's 93 HP and 13 damage, scaled as {@link WoodGolem#createAttributes} explains. */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 44.0D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ATTACK_KNOCKBACK, 1.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_BERSERK, false);
        this.entityData.define(DATA_DORMANT, false);
    }

    @Override
    protected void registerGoals() {
        MobConfig config = MobConfigHelper.get(this);
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, awake(new MeleeAttackGoal(this, 1.0D, true)));
        this.goalSelector.addGoal(3, new ReturnToPostGoal());
        this.goalSelector.addGoal(3, new GatedGoal(new MoveTowardsRestrictionGoal(this, 1.0D), () -> !this.guardian));
        this.goalSelector.addGoal(5, new GatedGoal(new WaterAvoidingRandomStrollGoal(this, 0.8D), () -> !this.guardian));
        this.goalSelector.addGoal(6, awake(new LookAtPlayerGoal(this, Player.class, 6.0F)));
        this.goalSelector.addGoal(6, awake(new RandomLookAroundGoal(this)));

        this.targetSelector.addGoal(1, awake(new SummonedOwnerTargetGoal(this)));
        this.targetSelector.addGoal(2, awake(new HurtByTargetGoal(this)));
        if (config.flag("attacksPlayers", true)) {
            this.targetSelector.addGoal(3, awake(new NearestAttackableTargetGoal<>(this, Player.class, true, playerNotOwner)));
        }
        if (config.flag("attacksMonsters", false)) {
            this.targetSelector.addGoal(4, awake(new NearestAttackableTargetGoal<>(this, Mob.class, true,
                    mob -> mob.getType().is(GMMTags.EntityTypes.CATEGORY_HOSTILE_MONSTERS))));
        }
    }

    // --- guardian ------------------------------------------------------------------------------------

    private Goal awake(Goal goal) {
        return new GatedGoal(goal, () -> !this.isDormant());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
        if (MobConfigHelper.get(this).flag("guardian", false)) {
            guard(this.blockPosition());
        }
        return groupData;
    }

    /** Server side: posts it here, facing as it does now, and dormant until someone disturbs it. */
    public void guard(BlockPos post) {
        this.guardian = true;
        this.guardYaw = this.getYRot();
        this.restrictTo(post, (int) MobConfigHelper.get(this).number("guardRadius", 8.0D));
        goDormant();
    }

    public boolean isGuardian() {
        return this.guardian;
    }

    /** Standing slumped at its post. */
    public boolean isDormant() {
        return this.entityData.get(DATA_DORMANT);
    }

    private void goDormant() {
        this.settledTicks = 0;
        this.getNavigation().stop();
        this.setTarget(null);
        this.setYRot(this.guardYaw);
        this.setYBodyRot(this.guardYaw);
        this.setYHeadRot(this.guardYaw);
        this.setXRot(0.0F);
        this.entityData.set(DATA_DORMANT, true);
    }

    /** Does nothing unless it is dormant. */
    public void wake(@Nullable LivingEntity disturber) {
        if (!isDormant()) {
            return;
        }
        this.entityData.set(DATA_DORMANT, false);
        this.playSound(SoundEvents.RAVAGER_ROAR, 0.8F, 0.6F);
        if (disturber != null && this.canAttack(disturber)) {
            this.setTarget(disturber);
        }
    }

    /** Told by {@code GuardianEvents} that a player has opened or broken a container. */
    public void onContainerDisturbed(Player player, BlockPos pos) {
        double range = MobConfigHelper.get(this).number("chestRange", 8.0D);
        if (isDormant() && pos.closerToCenterThan(this.position(), range) && isIntruder(player)) {
            wake(player);
        }
    }

    private boolean isIntruder(Player player) {
        return EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive()
                && !player.getUUID().equals(this.getOwnerId()) && MobConfigHelper.get(this).flag("attacksPlayers", true);
    }

    private void tickGuard() {
        if (!this.hasRestriction()) {
            guard(this.blockPosition()); // set by NBT alone
        }
        // no goal is minding a target it was handed on waking, so nothing else would drop it
        LivingEntity target = this.getTarget();
        if (target != null && (!target.isAlive() || !this.canAttack(target) || this.distanceTo(target) > this.getAttributeValue(Attributes.FOLLOW_RANGE))) {
            this.setTarget(null);
        }
        if (isDormant()) {
            if (this.tickCount % 5 == 0) {
                double range = MobConfigHelper.get(this).number("wakeRange", 4.0D);
                for (Player player : this.level().players()) {
                    if (player.distanceToSqr(this) < range * range && isIntruder(player) && this.hasLineOfSight(player)) {
                        wake(player);
                        return;
                    }
                }
            }
        } else if (this.getTarget() != null || isBerserk() || !isAtPost()) {
            this.settledTicks = 0;
        } else if (++this.settledTicks >= SETTLE_TICKS) {
            goDormant();
        }
    }

    private boolean isAtPost() {
        return this.getRestrictCenter().closerToCenterThan(this.position(), AT_POST + 0.5D);
    }

    @Override
    public boolean isPushable() {
        return !isDormant() && super.isPushable();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.slumpO = this.slump;
            this.slump = Mth.approach(this.slump, isDormant() ? 1.0F : 0.0F, isDormant() ? 0.05F : 0.15F);
        }
    }

    /** Client: 1 slumped and dormant, 0 awake. */
    public float getSlump(float partialTick) {
        return Mth.lerp(partialTick, this.slumpO, this.slump);
    }

    /** Back to its post, once there is nobody left to fight. */
    private class ReturnToPostGoal extends Goal {
        ReturnToPostGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return guardian && !isDormant() && getTarget() == null && hasRestriction() && !isAtPost();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone()) {
                // onto the very spot: the plain moveTo is content to stop a block short
                getNavigation().moveTo(getNavigation().createPath(getRestrictCenter(), 0), 1.0D);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    // --- lightning and fire --------------------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_LIGHTNING)) {
            if (this.level() instanceof ServerLevel level && this.isAlive()) {
                this.heal(amount);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY(0.6D), this.getZ(), 15, 0.4D, 0.6D, 0.4D, 0.1D);
            }
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && this.isAlive()) {
            wake(source.getEntity() instanceof LivingEntity attacker ? attacker : null);
        }
        if (hurt && !this.level().isClientSide && this.isAlive() && !isBerserk() && source.is(DamageTypeTags.IS_FIRE)) {
            MobConfig config = MobConfigHelper.get(this);
            if (config.flag("berserk", true) && this.random.nextDouble() < config.number("berserkChance", 0.34D)) {
                goBerserk((int) config.number("berserkDuration", 200.0D));
            }
        }
        return hurt;
    }

    /** A bolt heals it, and does not set it alight. */
    @Override
    public void thunderHit(ServerLevel level, LightningBolt lightning) {
        this.hurt(this.damageSources().lightningBolt(), lightning.getDamage());
    }

    public boolean isBerserk() {
        return this.entityData.get(DATA_BERSERK);
    }

    /** Server side. */
    public void goBerserk(int ticks) {
        if (ticks <= 0) {
            return;
        }
        MobConfig config = MobConfigHelper.get(this);
        this.berserkTicks = ticks;
        this.entityData.set(DATA_BERSERK, true);
        boost(Attributes.MOVEMENT_SPEED, BERSERK_SPEED, config.number("berserkSpeed", 0.35D));
        boost(Attributes.ATTACK_DAMAGE, BERSERK_DAMAGE, config.number("berserkDamage", 0.25D));
        this.playSound(SoundEvents.RAVAGER_ROAR, 1.0F, 0.8F);
        targetNearest();
    }

    private void calmDown() {
        this.berserkTicks = 0;
        this.entityData.set(DATA_BERSERK, false);
        this.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(BERSERK_SPEED);
        this.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(BERSERK_DAMAGE);
        this.setTarget(null);
        this.setLastHurtByMob(null);
    }

    private void boost(Attribute attribute, UUID id, double amount) {
        AttributeInstance instance = this.getAttribute(attribute);
        instance.removeModifier(id);
        instance.addTransientModifier(new AttributeModifier(id, "Berserk", amount, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    private void targetNearest() {
        double range = MobConfigHelper.get(this).number("berserkRange", 12.0D);
        this.setTarget(this.level().getNearestEntity(LivingEntity.class,
                TargetingConditions.forCombat().range(range).selector(LivingEntity::attackable),
                this, this.getX(), this.getEyeY(), this.getZ(), this.getBoundingBox().inflate(range)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.guardian) {
            tickGuard();
        }
        if (this.berserkTicks <= 0) {
            return;
        }
        if (--this.berserkTicks == 0) {
            calmDown();
        } else if (this.berserkTicks % RETARGET_INTERVAL == 0) {
            targetNearest();
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY(1.0D), this.getZ(), 1, 0.3D, 0.1D, 0.3D, 0.0D);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_BERSERK, this.berserkTicks);
        if (this.guardian) {
            tag.putBoolean(TAG_GUARDIAN, true);
            tag.putBoolean(TAG_DORMANT, isDormant());
            tag.putFloat(TAG_GUARD_YAW, this.guardYaw);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.guardian = tag.getBoolean(TAG_GUARDIAN);
        this.guardYaw = tag.contains(TAG_GUARD_YAW) ? tag.getFloat(TAG_GUARD_YAW) : this.getYRot();
        this.entityData.set(DATA_DORMANT, this.guardian && tag.getBoolean(TAG_DORMANT));
        goBerserk(tag.getInt(TAG_BERSERK));
    }

    // --- nature --------------------------------------------------------------------------------------

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.ZOMBIE_STEP, 0.3F, 0.6F);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isDormant() ? null : SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }
}
