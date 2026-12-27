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

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import mod.gottsch.forge.gmm.core.entity.part.BodySegment;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * D&amp;D's carrion crawler: a slow, pale scavenger about seven blocks long, with eight tentacles that
 * paralyse. It rears up and spreads them, strikes, then bites whoever can no longer move.
 *
 * <h2>The lash</h2>
 * <p>The aim is fixed when it rears, so a step aside or back avoids it, and so does a raised shield. After
 * a paralysis wears off its victim cannot be paralysed by <em>any</em> crawler for a while: in a corridor
 * there is nowhere to step to, and it must not chain. It rears only as far as the ceiling lets it, and
 * its hitbox rises with it.
 *
 * <h2>Corridors</h2>
 * <p>Head and segments are under one block wide and high, so it walks a 1x1 tunnel. Unlike the
 * {@link GiantCentipede} it climbs only when its target is above it; it brushes the walls of a narrow
 * corridor all the time, and would go up them at every corner.
 *
 * <h2>Light</h2>
 * <p>It takes a light for food: it notices a player holding a {@code gmm:carrion_crawler/lures} item from
 * further off.
 *
 * <p>{@code gmm:mob_config}: {@code lash} (flag, true), {@code lashDamage} (1), {@code lashRange} (2.5),
 * {@code lashAngle} (35), {@code lashWindup} (20), {@code lashCooldown} (100), {@code paralysisTicks} (40),
 * {@code paralysisImmunity} (120, counted from when it wears off), {@code lightDraw} (1.5).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class CarrionCrawler extends SegmentedMonster {
    /** Under 1.0 both ways: see {@code Orc} for the doorway rule. */
    public static final float WIDTH = 0.9F;
    public static final float HEIGHT = 0.8F;
    public static final int SEGMENTS = 10;
    /** How far to each side its splayed legs need clear, in blocks. */
    private static final double LEG_REACH = 0.62D;

    private static final double HEAD_GAP = 0.65D;
    private static final double SPACING = 0.65D;

    private static final byte CALM = 0;
    private static final byte REARING = 1;
    private static final byte STRIKING = 2;
    private static final int STRIKE_TICKS = 8;
    private static final float MAX_LIFT = 1.0F;
    private static final float LIFT_STEP = 0.1F;

    /** On the victim: the game time until which no crawler can paralyse it. */
    private static final String IMMUNE_KEY = GMM.MOD_ID + ":crawlerParalysisImmuneUntil";

    private static final EntityDataAccessor<Byte> DATA_WALL = SynchedEntityData.defineId(CarrionCrawler.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_LASH = SynchedEntityData.defineId(CarrionCrawler.class, EntityDataSerializers.BYTE);
    /** How far its head comes up when it rears, in blocks. */
    private static final EntityDataAccessor<Float> DATA_LIFT = SynchedEntityData.defineId(CarrionCrawler.class, EntityDataSerializers.FLOAT);

    // server only
    private final WallClimb climb = new WallClimb(this);

    // client only
    private float rear;
    private float rearO;
    private float strike;
    private float strikeO;
    private boolean roomToSpread = true;
    private float spread = 1.0F;
    private float spreadO = 1.0F;
    private final boolean[] legRoom = new boolean[SEGMENTS];
    private final float[] legSpread = new float[SEGMENTS];
    private final float[] legSpreadO = new float[SEGMENTS];

    public CarrionCrawler(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level, SEGMENTS, WIDTH, HEIGHT, HEAD_GAP, SPACING);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                // under the 46 that D&D's 51 converts to: it should not outlast a Minotaur
                .add(Attributes.MAX_HEALTH, 36.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.2D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.ARMOR, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_WALL, WallClimb.NO_WALL);
        this.entityData.define(DATA_LASH, CALM);
        this.entityData.define(DATA_LIFT, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new LashGoal());
        // true: keep at it with no path, as on a wall
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, playerNotOwner));
        this.targetSelector.addGoal(3, new DrawnToLightGoal());
    }

    // --- lash ---------------------------------------------------------------------------------------

    /** How far up it has reared, in blocks. */
    public float getLift(float partialTick) {
        float t = Mth.lerp(partialTick, this.rearO, this.rear);
        return this.entityData.get(DATA_LIFT) * t * t * (3.0F - 2.0F * t);
    }

    /** Tentacles spread to strike, 0 to 1. */
    public float getRear(float partialTick) {
        return Mth.lerp(partialTick, this.rearO, this.rear);
    }

    /** Tentacles thrown out, 0 to 1. */
    public float getStrike(float partialTick) {
        return Mth.lerp(partialTick, this.strikeO, this.strike);
    }

    /** Client only: 1 in the open, 0 in a corridor too narrow to spread its tentacles or turn its head. */
    public float getSpread(float partialTick) {
        return Mth.lerp(partialTick, this.spreadO, this.spread);
    }

    /** Client only: 1 with a segment's legs splayed, 0 with them folded in because there is a wall beside it. */
    public float getLegSpread(int segment, float partialTick) {
        return Mth.lerp(partialTick, this.legSpreadO[segment], this.legSpread[segment]);
    }

    private void updateLegs() {
        for (int i = 0; i < SEGMENTS; i++) {
            // two segments a tick
            if ((this.tickCount + i) % 5 == 0) {
                BodySegment segment = this.getSegments()[i];
                Vec3 up = segment.getUp(1.0F);
                Vec3 side = segment.getForward(1.0F).cross(up).normalize().scale(LEG_REACH);
                Vec3 middle = segment.getAnchor(1.0F).add(up.scale(0.35D));
                this.legRoom[i] = isClear(middle.add(side)) && isClear(middle.subtract(side));
            }
            this.legSpreadO[i] = this.legSpread[i];
            this.legSpread[i] = Mth.approach(this.legSpread[i], this.legRoom[i] ? 1.0F : 0.0F, 0.2F);
        }
    }

    private boolean isClear(Vec3 at) {
        return this.level().noCollision(this, AABB.ofSize(at, 0.2D, 0.2D, 0.2D));
    }

    /** It turns early for a corner; in a corridor the head keeps to the line of the body, out of the wall. */
    @Override
    public Vec3 getHeadForward(float partialTick) {
        Vec3 forward = super.getHeadForward(partialTick);
        float room = getSpread(partialTick);
        return room >= 1.0F ? forward : this.getSegments()[0].getForward(partialTick).lerp(forward, room);
    }

    public boolean isLashing() {
        return this.entityData.get(DATA_LASH) != CALM;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        EntityDimensions size = super.getDimensions(pose);
        return this.isLashing() ? EntityDimensions.scalable(size.width, size.height + this.entityData.get(DATA_LIFT)) : size;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_LASH.equals(key) || DATA_LIFT.equals(key)) {
            this.refreshDimensions();
        }
    }

    /** As much as there is room for over its head. */
    private float findLift() {
        float lift = 0.0F;
        while (lift < MAX_LIFT && this.level().noCollision(this, this.getBoundingBox().expandTowards(0.0D, lift + LIFT_STEP, 0.0D))) {
            lift += LIFT_STEP;
        }
        return lift;
    }

    public static boolean isImmuneToParalysis(LivingEntity victim) {
        return victim.hasEffect(GMMMobEffects.PARALYZED.get())
                || victim.level().getGameTime() < victim.getPersistentData().getLong(IMMUNE_KEY);
    }

    /** Whoever is in front, within reach and in sight. Other crawlers are spared. */
    private void strike(Vec3 aim, MobConfig config) {
        double range = config.number("lashRange", 2.5D) + this.getBbWidth() * 0.5D;
        double cosAngle = Math.cos(Math.toRadians(Mth.clamp(config.number("lashAngle", 35.0D), 0.0D, 90.0D)));
        float damage = (float) config.number("lashDamage", 1.0D);
        int ticks = (int) config.number("paralysisTicks", 40);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(range),
                entity -> entity != this && entity.isAlive() && !(entity instanceof CarrionCrawler)
                        && !entity.getUUID().equals(this.getOwnerId()) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity))) {
            Vec3 toward = victim.position().subtract(this.position()).multiply(1.0D, 0.0D, 1.0D);
            double distance = toward.length();
            if (distance > range + victim.getBbWidth() * 0.5D
                    || distance > victim.getBbWidth() && toward.scale(1.0D / distance).dot(aim) < cosAngle
                    || !this.hasLineOfSight(victim)) {
                continue;
            }
            DamageSource source = this.damageSources().mobAttack(this);
            // a harmless lash is still stopped by a shield
            boolean landed = damage > 0.0F ? victim.hurt(source, damage) : !victim.isDamageSourceBlocked(source);
            if (landed && ticks > 0 && !isImmuneToParalysis(victim)
                    && victim.addEffect(new MobEffectInstance(GMMMobEffects.PARALYZED.get(), ticks, 0), this)) {
                victim.getPersistentData().putLong(IMMUNE_KEY,
                        this.level().getGameTime() + ticks + (int) config.number("paralysisImmunity", 120));
            }
        }
    }

    // --- climbing -----------------------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimb.Navigation(this, level, this::isClimbing);
    }

    private boolean isClimbing() {
        return this.getWall() != null && this.climb.isClimbing();
    }

    private boolean wantsToClimb() {
        return this.getWall() != null || this.getTarget() != null && this.getTarget().getY() > this.getY() + 1.0D;
    }

    @Override
    public void tick() {
        // before super, so the body is laid with this tick's surface; the collision is last tick's
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_WALL, wantsToClimb() ? this.climb.update(this.entityData.get(DATA_WALL)) : WallClimb.NO_WALL);
        }
        super.tick();
        if (this.level().isClientSide) {
            byte lash = this.isAlive() ? this.entityData.get(DATA_LASH) : CALM;
            if (this.tickCount % 5 == 0) {
                this.roomToSpread = this.getWall() != null || this.level().noCollision(this, this.getBoundingBox().inflate(0.3D, -0.1D, 0.3D));
            }
            updateLegs();
            this.spreadO = this.spread;
            this.spread = Mth.approach(this.spread, this.roomToSpread ? 1.0F : 0.0F, 0.2F);
            this.rearO = this.rear;
            this.rear = Mth.approach(this.rear, lash != CALM ? 1.0F : 0.0F, 0.1F);
            this.strikeO = this.strike;
            this.strike = Mth.approach(this.strike, lash == STRIKING ? 1.0F : 0.0F, 0.34F);
        }
    }

    /** The wall it is on, or null when it is on the floor or in the air. */
    @Nullable
    public Direction getWall() {
        return WallClimb.toDirection(this.entityData.get(DATA_WALL));
    }

    @Override
    protected Vec3 getSurfaceUp() {
        Direction wall = this.getWall();
        return wall == null ? FLOOR_UP : Vec3.atLowerCornerOf(wall.getOpposite().getNormal());
    }

    @Override
    public boolean onClimbable() {
        return this.level().isClientSide ? this.getWall() != null : isClimbing();
    }

    /** Count climbing as walking, so the legs keep going on a wall. */
    @Override
    public void calculateEntityAnimation(boolean includeHeight) {
        super.calculateEntityAnimation(true);
    }

    // --- nature and sounds --------------------------------------------------------------------------

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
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
        return super.getVoicePitch() * 0.55F;
    }

    // --- goals --------------------------------------------------------------------------------------

    /** Rear, wait, strike. The body is held on the aim throughout, so what the player sees is what it hits. */
    private class LashGoal extends Goal {
        private Vec3 aim = Vec3.ZERO;
        private float yaw;
        private int elapsed;
        private int windup;
        private int readyAt;

        LashGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || tickCount < this.readyAt || getWall() != null || !onGround()
                    || isImmuneToParalysis(target)) {
                return false;
            }
            MobConfig config = MobConfigHelper.get(CarrionCrawler.this);
            // a little inside its reach, so standing still is not enough to be missed
            double reach = config.number("lashRange", 2.5D) - 0.3D + (getBbWidth() + target.getBbWidth()) * 0.5D;
            return config.flag("lash", true) && distanceToSqr(target) <= reach * reach && hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return this.elapsed < this.windup + STRIKE_TICKS;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            Vec3 toward = target == null ? Vec3.ZERO : target.position().subtract(position()).multiply(1.0D, 0.0D, 1.0D);
            this.aim = toward.lengthSqr() < 1.0E-4D ? Vec3.directionFromRotation(0.0F, getYRot()) : toward.normalize();
            this.yaw = (float) Math.toDegrees(Mth.atan2(this.aim.z, this.aim.x)) - 90.0F;
            this.elapsed = 0;
            this.windup = Math.max(1, (int) MobConfigHelper.get(CarrionCrawler.this).number("lashWindup", 20));
            getNavigation().stop();
            entityData.set(DATA_LIFT, findLift());
            entityData.set(DATA_LASH, REARING);
            playSound(SoundEvents.SPIDER_AMBIENT, 1.2F, 0.4F);
        }

        @Override
        public void stop() {
            entityData.set(DATA_LASH, CALM);
            this.readyAt = tickCount + (int) MobConfigHelper.get(CarrionCrawler.this).number("lashCooldown", 100);
        }

        @Override
        public void tick() {
            setYRot(this.yaw);
            yBodyRot = this.yaw;
            yHeadRot = this.yaw;
            if (++this.elapsed == this.windup) {
                entityData.set(DATA_LASH, STRIKING);
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.7F);
                strike(this.aim, MobConfigHelper.get(CarrionCrawler.this));
            }
        }
    }

    /** Anyone holding a light, from further off than it would notice them otherwise. */
    private class DrawnToLightGoal extends NearestAttackableTargetGoal<Player> {
        DrawnToLightGoal() {
            super(CarrionCrawler.this, Player.class, 10, true, false, target -> playerNotOwner.test(target)
                    && (target.getMainHandItem().is(GMMTags.Items.CARRION_CRAWLER_LURES)
                    || target.getOffhandItem().is(GMMTags.Items.CARRION_CRAWLER_LURES)));
        }

        @Override
        protected double getFollowDistance() {
            return super.getFollowDistance() * MobConfigHelper.get(this.mob).number("lightDraw", 1.5D);
        }
    }
}
