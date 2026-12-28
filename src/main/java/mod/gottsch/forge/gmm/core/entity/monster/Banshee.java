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

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.ai.goal.BreathAttackGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.joml.Vector3f;

/**
 * A wailing spirit that attacks the light as well as the living. She draws breath, then screams down a
 * cone fixed when the scream starts: rings of sound cross it, hurting whoever the first one reaches and
 * breaking the torches it passes ({@code gmm:banshee/breakable_lights}). Step out of the cone, get behind
 * a wall or raise a shield. Between wails she drifts in and claws. She hovers, but not through walls.
 *
 * <p>{@code gmm:mob_config}: {@code wailWindup} (30 ticks, at most 55), {@code wailSpeed} (0.4 blocks a tick),
 * the flag {@code breakLights} (true; also needs {@code mobGriefing}), and the breath keys (defaults:
 * {@code breathRange} 8, {@code breathAngle} 35, {@code breathDuration} 40, {@code breathDamage} 6,
 * {@code breathRechargeInterval} 60, {@code breathRechargeChance} 0.33).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class Banshee extends HoveringMonster implements IBreathingMob {
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 1.95F;

    private static final BreathAttackGoal.Defaults WAIL = new BreathAttackGoal.Defaults(8.0D, 35.0D, 40, 6.0D, 60, 0.33D);
    /** Short of the goal's three seconds, after which it gives up on a mob that is not ready. */
    private static final int MAX_WINDUP = 55;

    private static final EntityDataAccessor<Boolean> DATA_DRAWING_BREATH = SynchedEntityData.defineId(Banshee.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WAILING = SynchedEntityData.defineId(Banshee.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> DATA_AIM = SynchedEntityData.defineId(Banshee.class, EntityDataSerializers.VECTOR3);
    /** Range, half-angle in degrees, ticks to cross. */
    private static final EntityDataAccessor<Vector3f> DATA_CONE = SynchedEntityData.defineId(Banshee.class, EntityDataSerializers.VECTOR3);

    private int drawnTicks;

    // client side, for the pose and the rings
    private int wailAge;
    private float draw;
    private float oldDraw;
    private float scream;
    private float oldScream;

    public Banshee(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.1D)
                .add(Attributes.FLYING_SPEED, 0.1D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_DRAWING_BREATH, false);
        this.entityData.define(DATA_WAILING, false);
        this.entityData.define(DATA_AIM, new Vector3f(0.0F, 0.0F, 1.0F));
        this.entityData.define(DATA_CONE, new Vector3f(8.0F, 35.0F, 20.0F));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new BreathAttackGoal<>(this, WAIL));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.6D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> this.playerNotOwner.test(entity)));
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) {
        return dimensions.height * 0.87F;
    }

    // --- the wail ------------------------------------------------------------------------------------

    @Override
    public boolean readyToBreathe(LivingEntity target) {
        if (!this.entityData.get(DATA_DRAWING_BREATH)) {
            this.entityData.set(DATA_DRAWING_BREATH, true);
            this.drawnTicks = 0;
            this.playSound(SoundEvents.PHANTOM_SWOOP, 1.0F, 0.5F);
        }
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        int windup = Mth.clamp((int) MobConfigHelper.get(this).number("wailWindup", 30.0D), 0, MAX_WINDUP);
        return this.drawnTicks++ >= windup;
    }

    @Override
    public void onBreathBegin(Vec3 aim, double range, double angle, int crossing) {
        this.entityData.set(DATA_AIM, aim.toVector3f());
        this.entityData.set(DATA_CONE, new Vector3f((float) range, (float) angle, crossing));
    }

    /** The sound goes all round her, whatever way she screams: every light as far off as the first ring, unless walled off. */
    @Override
    public void onBreathAdvance(ServerLevel level, Vec3 mouth, Vec3 aim, double from, double to, double cosAngle) {
        if (to <= from || !MobConfigHelper.get(this).flag("breakLights", true) || !ForgeEventFactory.getMobGriefingEvent(level, this)) {
            return;
        }
        AABB box = new AABB(mouth, mouth).inflate(to);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            Vec3 center = Vec3.atCenterOf(pos);
            double distance = center.distanceTo(mouth);
            if (distance > to || distance <= from
                    || !level.isLoaded(pos) || !level.getBlockState(pos).is(GMMTags.Blocks.BANSHEE_BREAKABLE_LIGHTS)) {
                continue;
            }
            HitResult wall = level.clip(new ClipContext(mouth, center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (wall.getType() == HitResult.Type.MISS) {
                level.destroyBlock(pos, true, this);
            }
        }
    }

    @Override
    public boolean isBreathing() {
        return this.entityData.get(DATA_WAILING);
    }

    @Override
    public void setBreathing(boolean breathing) {
        this.entityData.set(DATA_DRAWING_BREATH, false);
        this.entityData.set(DATA_WAILING, breathing);
    }

    @Override
    public boolean hasBreathParticles() {
        return false;
    }

    @Override
    public ParticleOptions getBreathParticle() {
        return ParticleTypes.SONIC_BOOM;
    }

    @Override
    public double getBreathFrontSpeed() {
        return MobConfigHelper.get(this).number("wailSpeed", 0.4D);
    }

    @Override
    public SoundEvent getBreathSound() {
        return SoundEvents.GHAST_SCREAM;
    }

    @Override
    public ResourceKey<DamageType> getBreathDamageType() {
        return GMMDamageTypes.WAIL;
    }

    @Override
    public void onBreathHit(LivingEntity target) {
    }

    @Override
    public boolean isBreathAlly(LivingEntity entity) {
        return isBansheeAlly(entity);
    }

    // --- what the renderer needs ---------------------------------------------------------------------

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            this.wailAge = isBreathing() ? this.wailAge + 1 : 0;
            this.oldDraw = this.draw;
            this.draw = Mth.approach(this.draw, this.entityData.get(DATA_DRAWING_BREATH) ? 1.0F : 0.0F, this.draw > 0.0F && isBreathing() ? 0.34F : 0.06F);
            this.oldScream = this.scream;
            this.scream = Mth.approach(this.scream, isBreathing() ? 1.0F : 0.0F, 0.25F);
        }
    }

    /** 0-1: how far she has reared back to draw breath. */
    public float getDrawPose(float partialTick) {
        return Mth.lerp(partialTick, this.oldDraw, this.draw);
    }

    /** 0-1: how far her jaw has dropped to scream. */
    public float getScreamPose(float partialTick) {
        return Mth.lerp(partialTick, this.oldScream, this.scream);
    }

    /** Ticks since the wail began, client side. */
    public float getWailAge(float partialTick) {
        return isBreathing() ? this.wailAge + partialTick : 0.0F;
    }

    public Vector3f getWailAim() {
        return this.entityData.get(DATA_AIM);
    }

    /** Range, half-angle in degrees, ticks to cross. */
    public Vector3f getWailCone() {
        return this.entityData.get(DATA_CONE);
    }

    /** The rings can be on screen while she is not. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return isBreathing() ? super.getBoundingBoxForCulling().inflate(getWailCone().x) : super.getBoundingBoxForCulling();
    }

    // --- allies and nature ---------------------------------------------------------------------------

    private boolean isBansheeAlly(Entity entity) {
        return entity.getType().is(GMMTags.EntityTypes.BANSHEE_ALLIES) || entity.getUUID().equals(this.getOwnerId());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isBansheeAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return isBansheeAlly(entity) || super.isAlliedTo(entity);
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
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }
}
