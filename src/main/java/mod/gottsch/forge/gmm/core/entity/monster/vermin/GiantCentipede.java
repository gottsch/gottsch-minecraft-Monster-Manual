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
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.monster.SegmentedMonster;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * The D&amp;D giant centipede, grown to about four blocks long: a head and {@value #SEGMENTS} segments
 * that follow it round corners and up walls. Any segment can be hit; there is one pool of health.
 *
 * <h2>The bite</h2>
 * <p>It poisons. Vanilla poison stops at half a heart, much as D&amp;D's venom leaves its victim stable
 * but <b>paralysed</b> at 0 HP. So a bite on a target already poisoned down to its last heart does no
 * damage and roots it instead ({@code gmm:paralyzed}); hurting it as well would simply kill it and the
 * paralysis would never be seen. The next bite is an ordinary one.
 *
 * <h2>Climbing</h2>
 * <p>The movement is the vanilla spider's. The look is not: the head turns up the wall with its legs to
 * it, and the body bends after it. Up only. It drops off a ledge rather than crawling down.
 *
 * <p>{@code gmm:mob_config}: {@code poison} (flag, true), {@code poisonTicks} (140),
 * {@code poisonAmplifier} (0), {@code paralysis} (flag, true), {@code paralysisHealth} (2.0),
 * {@code paralysisTicks} (40).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class GiantCentipede extends SegmentedMonster {
    /** The head's hitbox, which is the entity's. */
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 0.5F;
    public static final int SEGMENTS = 8;

    private static final double HEAD_GAP = 0.45D;
    private static final double SPACING = 0.45D;

    private static final int DEFAULT_POISON_TICKS = 140;
    private static final int DEFAULT_POISON_AMPLIFIER = 0;
    private static final double DEFAULT_PARALYSIS_HEALTH = 2.0D;
    private static final int DEFAULT_PARALYSIS_TICKS = 40;

    /** The 2D index of the direction of the wall it is on, or {@link WallClimb#NO_WALL}. */
    private static final EntityDataAccessor<Byte> DATA_WALL = SynchedEntityData.defineId(GiantCentipede.class, EntityDataSerializers.BYTE);

    // server only
    private final WallClimb climb = new WallClimb(this);

    public GiantCentipede(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level, SEGMENTS, WIDTH, HEIGHT, HEAD_GAP, SPACING);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.ARMOR, 3.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_WALL, WallClimb.NO_WALL);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // true: keep at it with no path. On a wall there is none, and the goal would end and let the stroll
        // goal walk it off
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true, playerNotOwner));
    }

    // --- bite -------------------------------------------------------------------------------------

    @Override
    public boolean doHurtTarget(Entity entity) {
        MobConfig config = MobConfigHelper.get(this);
        if (entity instanceof LivingEntity target && tryParalyze(target, config)) {
            return true;
        }
        if (!super.doHurtTarget(entity)) {
            return false;
        }
        int ticks = (int) config.number("poisonTicks", DEFAULT_POISON_TICKS);
        if (entity instanceof LivingEntity target && config.flag("poison", true) && ticks > 0) {
            target.addEffect(new MobEffectInstance(MobEffects.POISON, ticks,
                    (int) config.number("poisonAmplifier", DEFAULT_POISON_AMPLIFIER)), this);
        }
        return true;
    }

    /** The venom has done its work: root the target in place of hurting it. A raised shield still stops it. */
    private boolean tryParalyze(LivingEntity target, MobConfig config) {
        int ticks = (int) config.number("paralysisTicks", DEFAULT_PARALYSIS_TICKS);
        if (!config.flag("paralysis", true) || ticks <= 0
                || !target.hasEffect(MobEffects.POISON)
                || target.getHealth() > config.number("paralysisHealth", DEFAULT_PARALYSIS_HEALTH)
                || target.hasEffect(GMMMobEffects.PARALYZED.get())
                || target.isDamageSourceBlocked(this.damageSources().mobAttack(this))) {
            return false;
        }
        if (!target.addEffect(new MobEffectInstance(GMMMobEffects.PARALYZED.get(), ticks, 0), this)) {
            return false;
        }
        this.playSound(SoundEvents.SPIDER_HURT, 1.0F, 0.6F);
        return true;
    }

    /** Its own venom does nothing to it. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    // --- climbing ---------------------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimb.Navigation(this, level, () -> this.climb.isClimbing());
    }

    @Override
    public void tick() {
        // before super, so the body is laid with this tick's surface; the collision is last tick's
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_WALL, this.climb.update(this.entityData.get(DATA_WALL)));
        }
        super.tick();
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
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        this.playSound(SoundEvents.SPIDER_STEP, 0.15F, 1.2F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.8F;
    }
}
