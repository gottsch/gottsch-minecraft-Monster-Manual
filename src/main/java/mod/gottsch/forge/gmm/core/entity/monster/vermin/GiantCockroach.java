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

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CircleHeldLightGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.FleeLightGoal;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * Pathfinder's giant cockroach: weak, fast, and never alone. It climbs walls and flutters down from them.
 *
 * <h2>Light</h2>
 * <p>An idle one scurries from anyone who comes near with a light ({@link FleeLightGoal}).
 *
 * <p>On the hunt, it will not come at a light its target is holding ({@code gmm:giant_cockroach/repellents}), but a
 * light only covers the holder's front, so it goes round behind ({@link CircleHeldLightGoal}). Hit one and
 * it forgets the light for a moment.
 *
 * <p>An entity that is itself a light ({@code gmm:giant_cockroach/lights}: a light spell, a blaze) has no
 * front to go round, so it scatters them all, hunting or not.
 *
 * <p>Lights on the walls do not stop it, or a torch-lit dungeon would be
 * safe from them; idle ones only prefer the dark, as every vanilla monster does.
 *
 * <p>{@code gmm:mob_config}: {@code lightFear} (flag, true), {@code lightRange} (5.0),
 * {@code lightEntitiesScatter} (flag, true: hunting ones flee a light entity too), {@code angerTicks} (80), and the companion keys (defaults here: {@code companionMin} 2,
 * {@code companionMax} 4).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantCockroach extends GMMMonster {
    public static final float WIDTH = 0.7F;
    public static final float HEIGHT = 0.3F;

    private static final double DEFAULT_LIGHT_RANGE = 5.0D;
    private static final int DEFAULT_ANGER_TICKS = 80;
    private static final double FLUTTER = 0.6D;
    private static final float CLIMB_EASE = 0.25F;

    /** The 2D index of the direction of the wall it is on, or {@link WallClimb#NO_WALL}. */
    private static final EntityDataAccessor<Byte> DATA_WALL = SynchedEntityData.defineId(GiantCockroach.class, EntityDataSerializers.BYTE);

    // server only
    private final WallClimb climb = new WallClimb(this);
    private int angryUntil;

    // client only: how far it has turned up the wall, 0 to 1, and which way that wall is
    private float climbTilt;
    private float climbTiltO;
    private float wallYaw;

    public GiantCockroach(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_WALL, WallClimb.NO_WALL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // first, as it has no front to go round
        this.goalSelector.addGoal(1, new FleeLightGoal(this, entity -> entity.getType().is(GMMTags.EntityTypes.GIANT_COCKROACH_LIGHTS),
                this::lightRange, this::fearsLightEntities, 1.2D));
        this.goalSelector.addGoal(2, new CircleHeldLightGoal(this, GMMTags.Items.GIANT_COCKROACH_REPELLENTS,
                this::lightRange, () -> this.fearsLight() && !this.isAngry(), 1.0D));
        this.goalSelector.addGoal(2, new FleeLightGoal(this, FleeLightGoal.holding(GMMTags.Items.GIANT_COCKROACH_REPELLENTS),
                this::lightRange, () -> this.getTarget() == null && this.fearsLight(), 1.2D));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, playerNotOwner));
    }

    private boolean fearsLight() {
        return MobConfigHelper.get(this).flag("lightFear", true);
    }

    /** Idle, always. On the hunt, unless it was just hit or the config says it does not care. */
    private boolean fearsLightEntities() {
        return this.fearsLight() && (this.getTarget() == null
                || !this.isAngry() && MobConfigHelper.get(this).flag("lightEntitiesScatter", true));
    }

    private boolean isAngry() {
        return this.tickCount < this.angryUntil;
    }

    private double lightRange() {
        return MobConfigHelper.get(this).number("lightRange", DEFAULT_LIGHT_RANGE);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide && source.getEntity() != null) {
            this.angryUntil = this.tickCount + (int) MobConfigHelper.get(this).number("angerTicks", DEFAULT_ANGER_TICKS);
        }
        return hurt;
    }

    @Override
    protected TagKey<EntityType<?>> getCompanionPool() {
        return GMMTags.EntityTypes.GIANT_COCKROACH_COMPANIONS;
    }

    @Override
    protected int getDefaultCompanionMin() {
        return 2;
    }

    @Override
    protected int getDefaultCompanionMax() {
        return 4;
    }

    // --- climbing and fluttering --------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimb.Navigation(this, level, () -> this.climb.isClimbing());
    }

    @Override
    public void tick() {
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_WALL, this.climb.update(this.entityData.get(DATA_WALL)));
        }
        super.tick();
        if (this.level().isClientSide) {
            Direction wall = this.getWall();
            if (wall != null) {
                this.wallYaw = wall.toYRot();
            }
            this.climbTiltO = this.climbTilt;
            this.climbTilt = Mth.approach(this.climbTilt, wall != null ? 1.0F : 0.0F, CLIMB_EASE);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        Vec3 motion = this.getDeltaMovement();
        if (this.isFluttering() && motion.y < 0.0D) {
            this.setDeltaMovement(motion.multiply(1.0D, FLUTTER, 1.0D));
        }
    }

    /** In the air with nothing to hold on to: wings out. */
    public boolean isFluttering() {
        return !this.onGround() && this.getWall() == null && !this.isInWater();
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** The wall it is on, or null when it is on the floor or in the air. */
    @Nullable
    public Direction getWall() {
        return WallClimb.toDirection(this.entityData.get(DATA_WALL));
    }

    /** Client side: 0 flat on the floor, 1 upright on a wall. */
    public float getClimbTilt(float partialTick) {
        return Mth.lerp(partialTick, this.climbTiltO, this.climbTilt);
    }

    /** Client side: the yaw that faces the wall it is, or was last, on. */
    public float getWallYaw() {
        return this.wallYaw;
    }

    @Override
    public boolean onClimbable() {
        return this.level().isClientSide ? this.getWall() != null : this.climb.isClimbing();
    }

    /** Count climbing as walking, so the legs keep going on a wall. */
    @Override
    public void calculateEntityAnimation(boolean includeHeight) {
        super.calculateEntityAnimation(true);
    }

    // --- nature and sounds ------------------------------------------------------------------------

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SILVERFISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SILVERFISH_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SILVERFISH_STEP, 0.15F, 1.2F);
    }
}
