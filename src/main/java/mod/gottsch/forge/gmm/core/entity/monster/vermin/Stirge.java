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
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.entity.part.BodySocket;
import mod.gottsch.forge.gmm.core.particle.GMMParticles;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.util.HoverRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * D&amp;D's stirge: a small, four-winged bloodsucker. It hangs under a ceiling until someone comes near,
 * swoops, latches on, and drinks through any armour until it is full. Then it flies off, red and swollen,
 * and leaves people alone for a while.
 *
 * <h2>Getting it off</h2>
 * <p>Swing an arm, at anything or nothing: the second swing knocks it to the floor, stunned. The server
 * already hears of every swing, so this needs no message of its own. Its victim's crosshair passes through
 * it, or it would be in the way of everything else. Any damage knocks it off too, and so does going under
 * water. A raised shield it flies into stops it latching.
 *
 * <p>Attached, it is not a passenger: it holds its victim's id and snaps to a {@link BodySocket} every tick
 * on both sides, as the {@code Leech} does.
 *
 * <p>{@code gmm:mob_config}: {@code drainDamage} (1), {@code drainInterval} (20), {@code drainTotal} (4),
 * {@code maxAttached} (3, on one victim), {@code swatSwings} (2), {@code stunTicks} (20), {@code satedTicks}
 * (1200), {@code roost} (flag, true), {@code roostRange} (8), and the companion keys.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class Stirge extends GMMMonster {
    public static final float WIDTH = 0.4F;
    public static final float HEIGHT = 0.4F;

    /** Clear of the face, and far enough out that only the beak is in the body. */
    private static final BodySocket[] SOCKETS = {
            new BodySocket(0.12F, 1.15F, 0.42F),
            new BodySocket(-0.14F, 0.85F, 0.42F),
            new BodySocket(0.05F, 1.2F, -0.42F),
    };

    private static final EntityDataAccessor<Integer> VICTIM_ID = SynchedEntityData.defineId(Stirge.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> SOCKET = SynchedEntityData.defineId(Stirge.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> ROOSTING = SynchedEntityData.defineId(Stirge.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> STUNNED = SynchedEntityData.defineId(Stirge.class, EntityDataSerializers.BOOLEAN);
    /** How full it is, 0 to 1. */
    private static final EntityDataAccessor<Float> FULLNESS = SynchedEntityData.defineId(Stirge.class, EntityDataSerializers.FLOAT);

    private static final String DRUNK_TAG = "drunk";
    private static final String SATED_TAG = "satedTicks";
    private static final String ROOSTING_TAG = "roosting";

    private static final int CEILING_SEARCH = 8;
    /** A held attack button swings far faster than a person does; only this often counts. */
    private static final int SWING_GAP = 5;
    /** After coming off, before it can latch on again. The stun is on top. */
    private static final int RELATCH_TICKS = 40;
    private static final int BOUNCE_TICKS = 30;

    // server only
    @Nullable
    private UUID victimUUID;
    private int victimLostTicks;
    private double drunk;
    private int nextDrain;
    private int satedTicks;
    private int stunTicks;
    private int latchCooldown;
    private int swings;
    private int lastSwingTime;
    private int nextSwing;

    public Stirge(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 4.0D)
                // it drains instead of hitting; the drain is a config value
                .add(Attributes.ATTACK_DAMAGE, 0.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.15D)
                .add(Attributes.FLYING_SPEED, 0.15D)
                .add(Attributes.FOLLOW_RANGE, 16.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(VICTIM_ID, -1);
        this.entityData.define(SOCKET, (byte) 0);
        this.entityData.define(ROOSTING, false);
        this.entityData.define(STUNNED, false);
        this.entityData.define(FULLNESS, 0.0F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FlyOffGoal());
        this.goalSelector.addGoal(2, new SwoopGoal());
        this.goalSelector.addGoal(4, new RoostGoal());
        this.goalSelector.addGoal(6, new WaterAvoidingRandomFlyingGoal(this, 0.8D));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false,
                target -> this.playerNotOwner.test(target) && this.satedTicks <= 0
                        && (!this.isRoosting() || this.distanceTo(target) <= roostRange())));
    }

    private MobConfig config() {
        return MobConfigHelper.get(this);
    }

    private double roostRange() {
        return config().number("roostRange", 8.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
        // the move control reads flying speed in the air; mob_config only knows movement speed
        this.getAttribute(Attributes.FLYING_SPEED).setBaseValue(this.getAttributeBaseValue(Attributes.MOVEMENT_SPEED));
        BlockPos roost = config().flag("roost", true) ? findRoost() : null;
        if (roost != null) {
            this.setPos(this.getX(), roost.getY() + 1.0D - this.getBbHeight(), this.getZ());
            this.setRoosting(true);
        }
        return groupData;
    }

    @Override
    protected TagKey<EntityType<?>> getCompanionPool() {
        return GMMTags.EntityTypes.STIRGE_COMPANIONS;
    }

    @Override
    protected int getDefaultCompanionMax() {
        return 3;
    }

    // --- roosting -----------------------------------------------------------------------------------

    public boolean isRoosting() {
        return this.entityData.get(ROOSTING);
    }

    private void setRoosting(boolean roosting) {
        this.entityData.set(ROOSTING, roosting);
    }

    /** The open block under the ceiling straight above, if there is one close enough. */
    @Nullable
    private BlockPos findRoost() {
        BlockPos.MutableBlockPos pos = this.blockPosition().mutable();
        for (int i = 0; i <= CEILING_SEARCH; i++) {
            if (!this.level().getBlockState(pos).getCollisionShape(this.level(), pos).isEmpty()
                    || !this.level().getFluidState(pos).isEmpty()) {
                return null;
            }
            if (isCeilingOver(pos)) {
                return pos.immutable();
            }
            pos.move(Direction.UP);
        }
        return null;
    }

    private boolean isCeilingOver(BlockPos pos) {
        BlockPos above = pos.above();
        return this.level().getBlockState(above).isFaceSturdy(this.level(), above, Direction.DOWN);
    }

    // --- latching on --------------------------------------------------------------------------------

    public boolean isAttached() {
        return this.level().isClientSide ? this.entityData.get(VICTIM_ID) >= 0 : this.victimUUID != null;
    }

    public boolean isAttachedTo(Entity entity) {
        return entity != null && (this.level().isClientSide
                ? this.entityData.get(VICTIM_ID) == entity.getId()
                : entity.getUUID().equals(this.victimUUID));
    }

    /** The victim, if it is loaded on this side. */
    @Nullable
    public LivingEntity getVictim() {
        if (this.level().isClientSide) {
            int id = this.entityData.get(VICTIM_ID);
            return id >= 0 && this.level().getEntity(id) instanceof LivingEntity living ? living : null;
        }
        return this.victimUUID != null && this.level() instanceof ServerLevel serverLevel
                && serverLevel.getEntity(this.victimUUID) instanceof LivingEntity living ? living : null;
    }

    public BodySocket bodySocket() {
        return SOCKETS[Math.floorMod(this.entityData.get(SOCKET), SOCKETS.length)];
    }

    public boolean isStunned() {
        return this.entityData.get(STUNNED);
    }

    /** How full of blood it is, 0 to 1. */
    public float getFullness() {
        return this.entityData.get(FULLNESS);
    }

    /** Full, and not interested in anyone until it has digested. */
    public boolean isSated() {
        return this.satedTicks > 0;
    }

    private static List<Stirge> attachedTo(LivingEntity victim) {
        return victim.level().getEntitiesOfClass(Stirge.class, victim.getBoundingBox().inflate(2.0D),
                stirge -> stirge.isAlive() && stirge.isAttachedTo(victim));
    }

    private boolean hasRoomFor(LivingEntity victim) {
        return attachedTo(victim).size() < (int) config().number("maxAttached", 3);
    }

    /** Takes hold of {@code victim}, unless it is full, on someone already, or meets a raised shield. */
    public boolean tryLatch(LivingEntity victim) {
        if (this.level().isClientSide || this.isAttached() || this.isSated() || this.stunTicks > 0 || this.latchCooldown > 0
                || !victim.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(victim) || victim.isUnderWater()) {
            return false;
        }
        if (victim.isDamageSourceBlocked(this.damageSources().mobAttack(this))) {
            this.latchCooldown = BOUNCE_TICKS;
            throwClear(victim, 0.5D);
            this.playSound(SoundEvents.SHIELD_BLOCK, 0.7F, 1.4F);
            return false;
        }
        List<Stirge> others = attachedTo(victim);
        if (others.size() >= (int) config().number("maxAttached", 3)) {
            return false;
        }
        int socket = 0;
        while (socket < SOCKETS.length - 1 && holds(others, socket)) {
            socket++;
        }
        if (others.isEmpty() && victim instanceof Player player) {
            player.displayClientMessage(Component.translatable("message.gmm.stirge.attached"), true);
        }
        this.victimUUID = victim.getUUID();
        this.entityData.set(VICTIM_ID, victim.getId());
        this.entityData.set(SOCKET, (byte) socket);
        this.victimLostTicks = 0;
        this.swings = 0;
        this.lastSwingTime = victim.swinging ? victim.swingTime : Integer.MAX_VALUE;
        this.nextSwing = 0;
        this.nextDrain = this.tickCount + drainInterval();
        this.setRoosting(false);
        this.setTarget(null);
        this.getNavigation().stop();
        this.noPhysics = true;
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(bodySocket().position(victim, this.getBbHeight(), 1.0F));
        this.playSound(SoundEvents.SPIDER_HURT, 0.6F, 1.9F);
        return true;
    }

    private static boolean holds(List<Stirge> stirges, int socket) {
        return stirges.stream().anyMatch(stirge -> stirge.entityData.get(SOCKET) == socket);
    }

    private int drainInterval() {
        return Math.max(1, (int) config().number("drainInterval", 20));
    }

    private void letGo() {
        this.victimUUID = null;
        this.entityData.set(VICTIM_ID, -1);
        this.noPhysics = false;
        this.latchCooldown = RELATCH_TICKS;
    }

    /** Knocked off: thrown clear, and down on the floor for a moment. */
    private void knockOff(@Nullable LivingEntity victim) {
        letGo();
        throwClear(victim, 0.3D);
        this.stunTicks = (int) config().number("stunTicks", 20);
        this.entityData.set(STUNNED, this.stunTicks > 0);
        this.setTarget(victim);
        this.playSound(SoundEvents.BAT_HURT, 0.8F, 0.8F);
    }

    private void throwClear(@Nullable LivingEntity victim, double speed) {
        if (victim == null) {
            return;
        }
        Vec3 away = this.position().subtract(victim.position()).multiply(1.0D, 0.0D, 1.0D);
        if (away.lengthSqr() < 1.0E-4D) {
            away = Vec3.directionFromRotation(0.0F, victim.getYRot());
        }
        away = away.normalize().scale(speed);
        this.setDeltaMovement(away.x, 0.15D, away.z);
    }

    // --- ticking ------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        if (this.isRoosting()) {
            this.setDeltaMovement(Vec3.ZERO);
            this.setPosRaw(this.getX(), Mth.floor(this.getY()) + 1.0D - this.getBbHeight(), this.getZ());
            return;
        }
        if (!this.isAttached()) {
            return;
        }
        LivingEntity victim = this.getVictim();
        if (victim != null) {
            this.setPos(bodySocket().position(victim, this.getBbHeight(), 1.0F));
            this.setDeltaMovement(Vec3.ZERO);
            float yaw = victim.yBodyRot + (bodySocket().onBack() ? 0.0F : 180.0F);
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
        if (!this.level().isClientSide) {
            tickAttached(victim);
        }
    }

    private void tickAttached(@Nullable LivingEntity victim) {
        if (victim == null) {
            if (++this.victimLostTicks > RELATCH_TICKS) {
                letGo();
            }
            return;
        }
        this.victimLostTicks = 0;
        if (!victim.isAlive() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(victim)) {
            letGo();
            return;
        }
        if (victim.isUnderWater() || countSwing(victim) >= (int) config().number("swatSwings", 2)) {
            knockOff(victim);
            return;
        }
        if (this.tickCount >= this.nextDrain) {
            drain(victim);
        }
    }

    /** A swing under way starts its count again from the bottom when the next one begins. */
    private int countSwing(LivingEntity victim) {
        int time = victim.swinging ? victim.swingTime : Integer.MAX_VALUE;
        if (time < this.lastSwingTime && this.tickCount >= this.nextSwing) {
            this.swings++;
            this.nextSwing = this.tickCount + SWING_GAP;
        }
        this.lastSwingTime = time;
        return this.swings;
    }

    private void drain(LivingEntity victim) {
        float damage = (float) config().number("drainDamage", 1.0D);
        Vec3 motion = victim.getDeltaMovement();
        // refused while the victim is still reeling from something else: try again next tick
        if (damage > 0.0F && !victim.hurt(GMMDamageTypes.source(this.level(), GMMDamageTypes.STIRGE_DRAIN, this, this), damage)) {
            return;
        }
        // a sip does not shove
        victim.setDeltaMovement(motion);
        this.nextDrain = this.tickCount + drainInterval();
        this.heal(damage);
        this.drunk += damage;
        double total = Math.max(1.0D, config().number("drainTotal", 4.0D));
        this.entityData.set(FULLNESS, (float) Math.min(1.0D, this.drunk / total));
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(GMMParticles.BLOOD_DRIP.get(), this.getX(), this.getY(0.5D), this.getZ(), 2, 0.1D, 0.1D, 0.1D, 0.0D);
        }
        this.playSound(SoundEvents.HONEY_DRINK, 0.5F, 1.6F);
        if (this.drunk >= total || !victim.isAlive()) {
            letGo();
            this.satedTicks = (int) config().number("satedTicks", 1200);
            throwClear(victim, 0.3D);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        if (this.latchCooldown > 0) {
            this.latchCooldown--;
        }
        if (this.stunTicks > 0 && --this.stunTicks == 0) {
            this.entityData.set(STUNNED, false);
        }
        if (this.satedTicks > 0 && --this.satedTicks == 0) {
            this.drunk = 0.0D;
            this.entityData.set(FULLNESS, 0.0F);
        }
        LivingEntity target = this.getTarget();
        if (this.isRoosting() && (target != null || !isCeilingOver(this.blockPosition()))) {
            this.setRoosting(false);
            this.playSound(SoundEvents.BAT_TAKEOFF, 0.6F, 0.8F);
        }
        if (target != null && !this.isNoAi() && this.getBoundingBox().inflate(0.2D).intersects(target.getBoundingBox())) {
            tryLatch(target);
        }
    }

    /** On someone or stunned: no thinking, no moving. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || this.isAttached() || this.isStunned();
    }

    // --- flight -------------------------------------------------------------------------------------

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    /** As the Mephit, but it drops like a stone while it is stunned. */
    @Override
    public void travel(Vec3 input) {
        if (this.isControlledByLocalInstance() && !this.isAttached()) {
            boolean fluid = this.isInWater() || this.isInLava();
            if (this.isStunned()) {
                this.setDeltaMovement(this.getDeltaMovement().add(0.0D, -0.08D, 0.0D));
            } else {
                this.moveRelative(fluid ? 0.02F : this.getSpeed(), input);
            }
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(fluid ? 0.8D : 0.91D));
        }
        this.calculateEntityAnimation(false);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    // --- being hit and being in the way ---------------------------------------------------------------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        LivingEntity victim = this.isAttached() ? this.getVictim() : null;
        boolean hurt = super.hurt(source, amount);
        if (hurt && !this.level().isClientSide) {
            this.setRoosting(false);
            if (this.isAttached() && this.isAlive()) {
                knockOff(victim);
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        if (this.isAttached() && !this.level().isClientSide) {
            letGo();
        }
        super.die(source);
    }

    /** Its victim aims past it. Picking is client-side, so only the local player needs excluding. */
    @Override
    public boolean isPickable() {
        return !(this.isAttached() && this.getVictim() instanceof Player player && player.isLocalPlayer()) && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !this.isAttached() && !this.isRoosting() && super.isPushable();
    }

    @Override
    protected void pushEntities() {
        if (!this.isAttached() && !this.isRoosting()) {
            super.pushEntities();
        }
    }

    /** The client places an attached one itself; the server's updates would only fight it. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (!this.isAttached()) {
            super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (VICTIM_ID.equals(key) && this.level().isClientSide) {
            this.noPhysics = this.isAttached();
        }
    }

    // --- saving. One saved on someone comes back in the air beside them ----------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putDouble(DRUNK_TAG, this.drunk);
        tag.putInt(SATED_TAG, this.satedTicks);
        tag.putBoolean(ROOSTING_TAG, this.isRoosting());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.drunk = tag.getDouble(DRUNK_TAG);
        this.satedTicks = tag.getInt(SATED_TAG);
        this.setRoosting(tag.getBoolean(ROOSTING_TAG));
        this.entityData.set(FULLNESS, (float) Mth.clamp(this.drunk / Math.max(1.0D, config().number("drainTotal", 4.0D)), 0.0D, 1.0D));
    }

    // --- nature and sounds --------------------------------------------------------------------------

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return this.isRoosting() || this.isAttached() ? null : SoundEvents.BEE_LOOP;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- goals --------------------------------------------------------------------------------------

    /** Finds its way to the target, then dives straight at it. The latch itself is on contact. */
    private class SwoopGoal extends Goal {
        private static final double DIVE_DISTANCE = 4.0D;
        private int nextPath;

        SwoopGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && !isSated() && latchCooldown <= 0 && hasRoomFor(target);
        }

        @Override
        public void start() {
            this.nextPath = 0;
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
            if (distanceToSqr(target) < DIVE_DISTANCE * DIVE_DISTANCE && hasLineOfSight(target)) {
                getNavigation().stop();
                getMoveControl().setWantedPosition(target.getX(), target.getY(0.6D), target.getZ(), 1.2D);
            } else if (tickCount >= this.nextPath) {
                this.nextPath = tickCount + 10;
                getNavigation().moveTo(target, 1.1D);
            }
        }
    }

    /** Full: away from people. */
    private class FlyOffGoal extends Goal {
        private static final double CLEAR = 12.0D;

        FlyOffGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            Player player = isSated() ? level().getNearestPlayer(Stirge.this, CLEAR) : null;
            if (player == null) {
                return false;
            }
            Vec3 away = position().subtract(player.position());
            Vec3 to = HoverRandomPos.getPos(Stirge.this, 10, 7, away.x, away.z, Mth.HALF_PI, 4, 2);
            return to != null && getNavigation().moveTo(to.x, to.y, to.z, 1.2D);
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** Idle under a ceiling, it goes up and hangs there; hanging, it does nothing else. */
    private class RoostGoal extends Goal {
        @Nullable
        private BlockPos roost;

        RoostGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isRoosting()) {
                return true;
            }
            if (getTarget() != null || getRandom().nextInt(reducedTickDelay(60)) != 0 || !config().flag("roost", true)) {
                return false;
            }
            this.roost = findRoost();
            return this.roost != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isRoosting() || getTarget() == null && this.roost != null && isCeilingOver(this.roost);
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void stop() {
            this.roost = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (isRoosting() || this.roost == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(this.roost).add(0.0D, 1.0D - getBbHeight(), 0.0D);
            if (blockPosition().equals(this.roost) && position().distanceToSqr(at) < 0.25D) {
                setRoosting(true);
            } else {
                getMoveControl().setWantedPosition(at.x, at.y, at.z, 0.8D);
            }
        }
    }
}
