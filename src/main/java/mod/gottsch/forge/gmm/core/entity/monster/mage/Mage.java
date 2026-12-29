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
package mod.gottsch.forge.gmm.core.entity.monster.mage;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.ThrowProjectileGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.entity.monster.GMMMonster;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The shared base of the mage family: a robed caster that keeps its distance, points at its
 * target to charge a spell, and strikes only when cornered.
 * <ul>
 *     <li><b>Telegraph</b> - while a spell charges, it turns side-on, right arm out, and that hand
 *     glows in the color
 *     of the spell that is coming (see {@link CastSpellGoal#telegraphed}).</li>
 *     <li><b>Stands to cast</b> - it backs away between spells, never during one.</li>
 *     <li><b>Broken concentration</b> - a melee hit during the charge breaks the spell and starts the
 *     cooldown. Arrows and spells do not. The {@code interruptible} flag turns this off.</li>
 *     <li><b>Held spells</b> - some spells go on for as long as it keeps its hand up
 *     ({@link #channel}). The same blow breaks those.</li>
 *     <li><b>Allies</b> - its own creature, and mobs in the {@code gmm:mage/allies} tag, are never its targets, and its
 *     spells spare them.</li>
 * </ul>
 * It also summons a creature ({@link #getSummonMobs()}): a spell like any other, cast first in a fight
 * and again {@code summonCooldown} ticks after the last creature is gone. One at a time, and it goes
 * when its mage dies. How long it stays is the creature's own {@code summonLifespan} (3600 ticks).
 *
 * <p>The spells themselves are the consumer's, since GMM registers no entity types: see
 * {@link #getSpells()}. {@code gmm:mob_config} keys: {@code spellChargeTime}, {@code spellCooldown}
 * (ticks, defaults per mage), {@code interruptible} (flag, true), {@code summon} (flag, true),
 * {@code summonChargeTime} (40 ticks) and {@code summonCooldown} (2400 ticks).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public abstract class Mage extends GMMMonster implements ICastingMob {
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 1.95F;

    private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(Mage.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_CAST_COLOR = SynchedEntityData.defineId(Mage.class, EntityDataSerializers.INT);

    private static final int DEFAULT_CAST_COLOR = 0xFFFFFF;
    /** How far it moves into the casting pose each tick, as a fraction of the whole. */
    private static final float POSE_STEP = 0.15F;
    /** Ticks the arm stays out after a cast, so a volley leaves a hand that is still pointing. */
    private static final int FOLLOW_THROUGH = 22;

    /** Quicker than its other spells, so that the creature is there to cover for those. */
    private static final int DEFAULT_SUMMON_CHARGE = 40;
    private static final int DEFAULT_SUMMON_COOLDOWN = 2400;
    private static final int DEFAULT_SUMMON_LIFESPAN = 3600;
    private static final String TAG_SUMMON_COOLDOWN = "SummonCooldown";
    /** Looks for its creature within this many blocks, this often. */
    private static final double SUMMON_SEARCH = 64.0D;
    private static final int SUMMON_CHECK_TICKS = 20;

    private int summonReadyTick;
    /** Server: it stands with its arm out until then, so that a volley is over before it moves. */
    private int holdUntilTick;

    /** Set in registerGoals, which runs in Mob's constructor: an initializer here would wipe it. */
    @Nullable
    private CastSpellGoal castGoal;

    /** Server: a spell already cast that lasts for as long as the hand stays up. */
    @Nullable
    private Entity channel;

    // client only: how far into the casting pose, 0 to 1
    private float castPose;
    private float castPoseO;
    private int followThrough;

    protected Mage(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    /** The consumer-supplied weighted pool this mage casts from. Null or unset means it never casts. */
    @Nullable
    protected abstract WeightedCollection<Integer, CastSpellGoal.SpellLauncher> getSpells();

    /** The consumer-supplied weighted pool of creatures this mage summons from. Null means it summons none. */
    @Nullable
    protected WeightedCollection<Double, EntityType<? extends Mob>> getSummonMobs() {
        return null;
    }

    /** RGB its hand glows while it summons. */
    protected int getSummonColor() {
        return DEFAULT_CAST_COLOR;
    }

    protected abstract int getDefaultChargeTime();

    protected abstract int getDefaultCooldown();

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CASTING, false);
        this.entityData.define(DATA_CAST_COLOR, DEFAULT_CAST_COLOR);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        // positioning and the cornered strike only: with no launcher it throws nothing
        this.goalSelector.addGoal(4, new ThrowProjectileGoal(this, 1.0D, 40, 16.0F, mob -> true, null)
                .holdGroundWhile(() -> isCasting() || this.tickCount < this.holdUntilTick));
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = getSpells();
        if (spells != null) {
            MobConfig config = MobConfigHelper.get(this);
            this.castGoal = new CastSpellGoal(this, (int) config.number("spellChargeTime", getDefaultChargeTime()), 0.0D,
                    (int) config.number("spellCooldown", getDefaultCooldown()), ParticleTypes.WITCH, spells);
            WeightedCollection<Double, EntityType<? extends Mob>> creatures = getSummonMobs();
            if (creatures != null && config.flag("summon", true)) {
                this.castGoal.castFirst(summoning(creatures,
                        (int) config.number("summonChargeTime", DEFAULT_SUMMON_CHARGE)),
                        () -> this.tickCount >= this.summonReadyTick && wantsSummon());
            }
            this.goalSelector.addGoal(4, this.castGoal);
        }
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true,
                entity -> this.playerNotOwner.test(entity)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        // a blow from the attacker's own hand: an arrow or a spell is its own direct entity
        if (hurt && this.castGoal != null && this.level() instanceof ServerLevel serverLevel
                && source.getEntity() instanceof LivingEntity && source.getEntity() == source.getDirectEntity()
                && MobConfigHelper.get(this).flag("interruptible", isInterruptibleByDefault()) && breakSpell()) {
            this.holdUntilTick = 0;     // broken: nothing is on its way, so run
            Vec3 tip = getCastingPoint();
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, tip.x, tip.y, tip.z, 8, 0.15D, 0.15D, 0.15D, 0.02D);
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
        }
        return hurt;
    }

    /** Whether a blow breaks its spell when {@code gmm:mob_config} does not say. */
    protected boolean isInterruptibleByDefault() {
        return true;
    }

    /** Lose whatever it is charging or holding. False if that was nothing. */
    protected boolean breakSpell() {
        return this.castGoal != null && this.castGoal.interrupt() || breakChannel();
    }

    // --- held spells ---------------------------------------------------------------------------------

    /** Hold {@code spell}: stand with the hand up until it is gone, or a blow breaks it. */
    @Override
    public void channel(Entity spell) {
        this.channel = spell;
        setCasting(true);
    }

    @Override
    public boolean isChanneling() {
        return this.channel != null && !this.channel.isRemoved();
    }

    private boolean breakChannel() {
        if (!isChanneling()) {
            return false;
        }
        this.channel.discard();
        endChannel();
        return true;
    }

    private void endChannel() {
        this.channel = null;
        setCasting(false);
    }

    // --- summoning -----------------------------------------------------------------------------------

    private CastSpellGoal.SpellLauncher summoning(WeightedCollection<Double, EntityType<? extends Mob>> creatures, int chargeTime) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                summon(creatures.next(), target);
            }

            @Override
            public int chargeColor() {
                return getSummonColor();
            }

            @Override
            public int chargeTime(Mob caster, int usual) {
                return chargeTime;
            }
        };
    }

    /** Bring {@code type} here and start the wait for the next. */
    protected void summon(EntityType<? extends Mob> type, LivingEntity target) {
        Mob creature = this.level() instanceof ServerLevel level ? type.create(level) : null;
        if (creature == null) {
            return;
        }
        // out of the hand, or beside the mage if the hand is up against a wall
        Vec3 spot = getCastingPoint();
        if (!this.level().noCollision(creature, creature.getDimensions(creature.getPose()).makeBoundingBox(spot))) {
            spot = this.position();
        }
        creature.moveTo(spot.x, spot.y, spot.z, this.getYRot(), 0.0F);
        ServerLevel level = (ServerLevel) this.level();
        Ownership.stampOwnership(creature, this, OwnershipType.SUMMONED,
                (int) MobConfigHelper.get(creature).number("summonLifespan", DEFAULT_SUMMON_LIFESPAN));
        ForgeEventFactory.onFinalizeSpawn(creature, level, level.getCurrentDifficultyAt(creature.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null, null);
        creature.setTarget(target);
        level.addFreshEntityWithPassengers(creature);
        startSummonCooldown();
        level.sendParticles(ParticleTypes.POOF, creature.getX(), creature.getY(0.5D), creature.getZ(), 16, 0.25D, 0.25D, 0.25D, 0.03D);
        this.playSound(SoundEvents.EVOKER_CAST_SPELL, 1.0F, 1.2F);
    }

    /** Whatever this mage has summoned that is still about. */
    public List<Mob> getSummoned() {
        return this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(SUMMON_SEARCH),
                mob -> mob.isAlive() && isOwnSummon(mob));
    }

    private boolean isOwnSummon(Entity entity) {
        return entity instanceof Mob && Ownership.isOwnedBy(entity, this)
                && Ownership.of(entity).getOwnershipType() == OwnershipType.SUMMONED;
    }

    /** Asked once the wait is over. */
    protected boolean wantsSummon() {
        return getSummoned().isEmpty();
    }

    /** Whether the wait for the next only runs while there is nothing it summoned left. */
    protected boolean summonWaitsForLoss() {
        return true;
    }

    protected int getDefaultSummonCooldown() {
        return DEFAULT_SUMMON_COOLDOWN;
    }

    /** Hold off summoning for at least this many ticks from now. */
    public void delaySummon(int ticks) {
        this.summonReadyTick = Math.max(this.summonReadyTick, this.tickCount + ticks);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.channel != null && !isChanneling()) {
            endChannel();
        }
        // counted from when the creature is gone, so while there is one the wait keeps starting over
        if (summonWaitsForLoss() && this.tickCount % SUMMON_CHECK_TICKS == 0 && getSummonMobs() != null && !getSummoned().isEmpty()) {
            startSummonCooldown();
        }
    }

    protected void startSummonCooldown() {
        delaySummon((int) MobConfigHelper.get(this).number("summonCooldown", getDefaultSummonCooldown()));
    }

    /** The wait is saved, or leaving and coming back would skip it. */
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_SUMMON_COOLDOWN, Math.max(0, this.summonReadyTick - this.tickCount));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.summonReadyTick = this.tickCount + tag.getInt(TAG_SUMMON_COOLDOWN);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.dead && !this.level().isClientSide) {
            getSummoned().forEach(Ownership::unsummon);
        }
    }

    // --- allies --------------------------------------------------------------------------------------

    /** Whoever it counts as a friend, besides what it has summoned. */
    protected boolean isKin(Entity entity) {
        return entity.getType().is(GMMTags.EntityTypes.MAGE_ALLIES);
    }

    private boolean isMageAlly(Entity entity) {
        return isKin(entity) || isOwnSummon(entity);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isMageAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return isMageAlly(entity) || super.isAlliedTo(entity);
    }

    public boolean isCasting() {
        return this.entityData.get(DATA_CASTING);
    }

    @Override
    public void setCasting(boolean casting) {
        casting |= isChanneling();      // the goal is done with a held spell long before the hand is
        if (isCasting() && !casting) {
            this.holdUntilTick = this.tickCount + FOLLOW_THROUGH;
        }
        this.entityData.set(DATA_CASTING, casting);
    }

    public int getCastColor() {
        return this.entityData.get(DATA_CAST_COLOR);
    }

    @Override
    public void setCastColor(int rgb) {
        this.entityData.set(DATA_CAST_COLOR, rgb < 0 ? DEFAULT_CAST_COLOR : rgb);
    }

    /** The outstretched right hand: from the turned shoulder, along the line of sight. */
    @Override
    public Vec3 getCastingPoint() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        return this.position().add(-sin * 0.2D - cos * 0.28D, 1.3D, cos * 0.2D - sin * 0.28D)
                .add(this.calculateViewVector(this.getXRot(), this.yHeadRot).scale(0.65D));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            if (isCasting()) {
                this.followThrough = FOLLOW_THROUGH;
            } else if (this.followThrough > 0) {
                // a blow that broke the spell drops the arm at once
                this.followThrough = this.hurtTime > 0 ? 0 : this.followThrough - 1;
            }
            this.castPoseO = this.castPose;
            this.castPose = Mth.approach(this.castPose, this.followThrough > 0 ? 1.0F : 0.0F, POSE_STEP);
        }
    }

    /** Client only: how far into the casting pose, 0 to 1. */
    public float getCastPose(float partialTick) {
        return Mth.lerp(partialTick, this.castPoseO, this.castPose);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.EVOKER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.EVOKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.EVOKER_DEATH;
    }
}
