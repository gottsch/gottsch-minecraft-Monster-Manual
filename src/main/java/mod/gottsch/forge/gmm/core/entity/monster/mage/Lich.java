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
import mod.gottsch.forge.gmm.core.entity.ai.goal.BlinkAwayGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.SoulBurstGoal;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.projectile.DarkStarSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DisintegrateSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FingerOfDeathSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.ParalysisSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.RayOfFrostSpell;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gmm.core.util.CompanionSpawner;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.UUID;

/**
 * A dead wizard that will not stay dead. It keeps its distance, blinks away when crowded, raises the dead and casts from
 * a deep pool, and a blow does not break its spells.
 *
 * <p>It turns on whoever is closest within {@code closeRange} (5.0), and with nobody that near, on whoever raised the
 * one it is fighting; flag {@code switchTargets} (true). A crowd gets a {@link SoulBurstGoal}. It raises the dead again
 * after {@code summonCooldown} (700) once fewer than {@code summonAgainBelow} (2) are left.</p>
 *
 * <p>Its soul is in a {@link Phylactery}, hidden somewhere near. Struck down, its body falls in a heap and the soul
 * streams off to the phylactery, where the lich stands up again after {@code reformTime}. Once the phylactery is
 * broken it dies like anything else, at once if it was in a heap. Loot, XP and the death event come only with that.</p>
 *
 * <p>A phylactery that is already standing near and belongs to no lich is taken before a new one is hidden, so a
 * structure can place its own.</p>
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class Lich extends Mage {
    public static final float WIDTH = 0.9F;
    public static final float HEIGHT = 2.9F;

    /** The light of its eyes, its phylactery and its blinks. */
    public static final int SOUL_COLOR = 0x5AFFCD;

    /** Consumer-supplied spells; see {@link #createSpells}. Set before any is created. */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells;
    /** Consumer-supplied dead that it raises. */
    public static WeightedCollection<Double, EntityType<? extends Mob>> summonMobs;
    /** Consumer-supplied. Without it a lich is as mortal as any other mob. */
    public static EntityType<Phylactery> phylacteryType;

    private static final EntityDataAccessor<Boolean> DATA_COLLAPSED = SynchedEntityData.defineId(Lich.class, EntityDataSerializers.BOOLEAN);

    private static final String TAG_SELF = "PhylacteryOwner";
    private static final String TAG_PHYLACTERY = "Phylactery";
    private static final String TAG_PHYLACTERY_POS = "PhylacteryPos";
    private static final String TAG_LOST = "PhylacteryLost";
    private static final String TAG_REFORM = "ReformTicks";

    /** Late enough for the entities of a structure to be there too. */
    private static final int BIND_TICK = 20;
    private static final int CHECK_TICKS = 10;
    private static final int RETHINK_TICKS = 10;
    private static final double ADOPT_RANGE = 32.0D;
    private static final int HIDING_TRIES = 24;
    /** Ticks the soul takes to cross to the phylactery. It keeps crossing until the lich is up again. */
    private static final int SOUL_TICKS = 50;
    /** A jump longer than this in one update is a blink, not a stride. */
    private static final double SNAP_DISTANCE = 2.0D;
    private static final float POSE_STEP = 0.08F;

    /** Set in registerGoals, which runs in Mob's constructor: an initializer here would wipe it. */
    private SoulBurstGoal burst;

    @Nullable
    private UUID phylacteryId;
    /** Where it was last seen. */
    @Nullable
    private BlockPos phylacteryPos;
    /** It had one and it was broken: there is never another. */
    private boolean phylacteryLost;
    private int reformTicks;
    /** Who struck it down, for the kill to be theirs if the phylactery goes while it is in a heap. */
    @Nullable
    private Player feller;

    // client: 0 standing, 1 in a heap
    private float collapse;
    private float collapseO;

    /** Everything it knows, at the usual weights, for {@link #spells}. */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> createSpells(EntityType<RayOfFrostSpell> rayOfFrost,
            EntityType<DisintegrateSpell> disintegrate, EntityType<ParalysisSpell> paralysis, EntityType<DarkStarSpell> darkStar,
            EntityType<FingerOfDeathSpell> fingerOfDeath) {
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = new WeightedCollection<>();
        spells.add(3, GMMHurtingProjectile.launcher(rayOfFrost, RayOfFrostSpell.COLOR));
        spells.add(2, GMMHurtingProjectile.launcher(disintegrate, DisintegrateSpell.COLOR));
        spells.add(1, GMMHurtingProjectile.launcher(paralysis, ParalysisSpell.COLOR));
        spells.add(1, DarkStarSpell.launcher(darkStar));
        spells.add(1, FingerOfDeathSpell.launcher(fingerOfDeath));
        return spells;
    }

    public Lich(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 60;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 120.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_COLLAPSED, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.burst = new SoulBurstGoal(this, SOUL_COLOR, () -> !this.isCasting(), this::isFighting);
        this.goalSelector.addGoal(2, this.burst);
        this.goalSelector.addGoal(3, new BlinkAwayGoal(this, SOUL_COLOR, () -> !this.isCasting(), 100));
    }

    // --- choosing whom to fight ----------------------------------------------------------------------

    /** Whoever is after it, or it is after. */
    private boolean isFighting(LivingEntity other) {
        return canAttack(other) && !isAlliedTo(other) && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other)
                && (other == this.getTarget() || other instanceof Player || other == this.getLastHurtByMob()
                        || other instanceof Mob mob && mob.getTarget() == this);
    }

    /**
     * Whoever has got close comes first, the nearest of them. With nobody close it goes for whoever raised or commands
     * the one it is fighting. Not while it casts: the spell is meant for someone.
     */
    private void rethinkTarget() {
        LivingEntity target = this.getTarget();
        if (target == null || isCasting() || !MobConfigHelper.get(this).flag("switchTargets", true)) {
            return;
        }
        double close = MobConfigHelper.get(this).number("closeRange", 5.0D);
        LivingEntity nearest = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(close),
                other -> other != this && other.isAlive() && isFighting(other) && this.distanceToSqr(other) <= close * close && this.hasLineOfSight(other))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (nearest == null) {
            nearest = Ownership.resolveOwner(target);
            if (nearest == null || !nearest.isAlive() || !canAttack(nearest) || isAlliedTo(nearest)
                    || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(nearest) || !this.hasLineOfSight(nearest)) {
                return;
            }
        }
        if (nearest != target) {
            this.setTarget(nearest);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (this.tickCount % RETHINK_TICKS == 0) {
            rethinkTarget();
        }
    }

    @Override
    protected WeightedCollection<Integer, CastSpellGoal.SpellLauncher> getSpells() {
        return spells;
    }

    @Override
    protected WeightedCollection<Double, EntityType<? extends Mob>> getSummonMobs() {
        return summonMobs;
    }

    @Override
    protected int getSummonColor() {
        return SOUL_COLOR;
    }

    @Override
    protected int getDefaultChargeTime() {
        return 40;
    }

    @Override
    protected int getDefaultCooldown() {
        return 25;
    }

    @Override
    protected int getDefaultSummonCooldown() {
        return 700;
    }

    /** It raises more before the last of them has fallen. */
    @Override
    protected boolean wantsSummon() {
        return getSummoned().size() < (int) MobConfigHelper.get(this).number("summonAgainBelow", 2);
    }

    @Override
    protected boolean summonWaitsForLoss() {
        return false;
    }

    @Override
    protected boolean isInterruptibleByDefault() {
        return false;
    }

    /** Several at once, out of the floor round it. */
    @Override
    protected void summon(EntityType<? extends Mob> type, LivingEntity target) {
        MobConfig config = MobConfigHelper.get(this);
        int min = (int) config.number("summonMin", 2);
        int count = min + this.random.nextInt(Math.max(0, (int) config.number("summonMax", 3) - min) + 1);
        for (int i = 0; i < count; i++) {
            Mob dead = CompanionSpawner.spawnNear(this, i == 0 ? type : summonMobs.next());
            if (dead != null) {
                Ownership.stampOwnership(dead, this, OwnershipType.SUMMONED, (int) config.number("summonLifespan", 3600));
                dead.setTarget(target);
                ((ServerLevel) this.level()).sendParticles(ParticleTypes.SOUL, dead.getX(), dead.getY() + 0.3D, dead.getZ(), 10, 0.25D, 0.3D, 0.25D, 0.03D);
            }
        }
        startSummonCooldown();
        this.playSound(SoundEvents.EVOKER_PREPARE_SUMMON, 1.5F, 0.7F);
    }

    /** Its touch is as cold as the grave. */
    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity victim) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) MobConfigHelper.get(this).number("touchSlowTicks", 60), 1), this);
        }
        return hurt;
    }

    // --- the phylactery ------------------------------------------------------------------------------

    /** Keep its soul in {@code phylactery} from now on, for one placed by hand. */
    public void bindTo(Phylactery phylactery) {
        phylactery.bind(this);
        this.phylacteryId = phylactery.getUUID();
        this.phylacteryPos = phylactery.blockPosition();
        this.phylacteryLost = false;
    }

    /** The one its soul is in, or null if there is none, or it is not loaded. */
    @Nullable
    public Phylactery getPhylactery() {
        return this.phylacteryId != null && this.level() instanceof ServerLevel level
                && level.getEntity(this.phylacteryId) instanceof Phylactery phylactery && phylactery.isAlive() ? phylactery : null;
    }

    /** Whether striking it down would only put it in a heap. */
    public boolean isBound() {
        return this.phylacteryId != null;
    }

    /** Told by the phylactery itself, or found out later if the lich was not there to be told. */
    void phylacteryBroken(@Nullable DamageSource source) {
        this.phylacteryId = null;
        this.phylacteryPos = null;
        this.phylacteryLost = true;
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        if (isCollapsed()) {
            if (source != null && source.getEntity() instanceof Player breaker) {
                this.setLastHurtByPlayer(breaker);
            } else if (this.feller != null) {
                this.setLastHurtByPlayer(this.feller);
            }
            this.setHealth(0.0F);
            super.die(source == null ? this.damageSources().generic() : source);
            return;
        }
        breakSpell();
        this.playSound(getDeathSound(), 2.0F, 1.4F);
        level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(0.6D), this.getZ(), 30, 0.3D, 0.6D, 0.3D, 0.05D);
    }

    private void tendPhylactery(ServerLevel level) {
        Phylactery phylactery = getPhylactery();
        if (phylactery != null) {
            this.phylacteryPos = phylactery.blockPosition();
        } else if (this.phylacteryId != null) {
            // not there, though what is saved where it stood has been loaded
            if (this.phylacteryPos == null || level.areEntitiesLoaded(ChunkPos.asLong(this.phylacteryPos))) {
                phylacteryBroken(null);
            }
        } else if (!this.phylacteryLost && this.tickCount >= BIND_TICK && phylacteryType != null
                && MobConfigHelper.get(this).flag("phylactery", true)) {
            Phylactery found = level.getEntitiesOfClass(Phylactery.class, this.getBoundingBox().inflate(ADOPT_RANGE), box -> box.isAlive() && box.isFree())
                    .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (found == null) {
                found = hidePhylactery(level);
            }
            if (found != null) {
                bindTo(found);
            }
        }
    }

    /** Somewhere it could walk to, out of its sight if there is such a place and as far off as may be; or else at its feet. */
    @Nullable
    private Phylactery hidePhylactery(ServerLevel level) {
        Phylactery phylactery = phylacteryType.create(level);
        if (phylactery == null) {
            return null;
        }
        int range = (int) MobConfigHelper.get(this).number("phylacteryRange", 16);
        Vec3 best = this.position();
        double bestScore = 0.0D;
        for (int i = 0; i < HIDING_TRIES; i++) {
            Vec3 spot = LandRandomPos.getPos(this, range, 6);
            if (spot == null || !level.noCollision(phylacteryType.getAABB(spot.x, spot.y, spot.z))) {
                continue;
            }
            // its foot and its top: over a ledge only the skull may show
            boolean inSight = hasSightOf(spot.add(0.0D, 0.2D, 0.0D)) || hasSightOf(spot.add(0.0D, phylactery.getEyeHeight(), 0.0D));
            double score = spot.distanceTo(this.position()) + (inSight ? 0.0D : range);
            if (score > bestScore) {
                Path path = this.getNavigation().createPath(BlockPos.containing(spot), 1);
                if (path != null && path.canReach()) {
                    best = spot;
                    bestScore = score;
                }
            }
        }
        phylactery.moveTo(best.x, best.y, best.z, this.random.nextInt(4) * 90.0F, 0.0F);
        ForgeEventFactory.onFinalizeSpawn(phylactery, level, level.getCurrentDifficultyAt(phylactery.blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
        level.addFreshEntity(phylactery);
        return phylactery;
    }

    private boolean hasSightOf(Vec3 spot) {
        return this.level().clip(new ClipContext(this.getEyePosition(), spot, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    // --- falling and rising again --------------------------------------------------------------------

    /** Whether its body is in a heap, waiting on the phylactery. Nothing can hurt it. */
    public boolean isCollapsed() {
        return this.entityData.get(DATA_COLLAPSED);
    }

    @Override
    public void die(DamageSource source) {
        if (this.level() instanceof ServerLevel level) {
            tendPhylactery(level);
            if (isBound() && !isCollapsed() && !this.isRemoved() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                collapse();
                return;
            }
        }
        super.die(source);
        if (this.dead && !this.level().isClientSide) {
            Phylactery phylactery = getPhylactery();
            if (phylactery != null) {
                phylactery.crumble();
            }
        }
    }

    private void collapse() {
        this.setHealth(1.0F);
        this.feller = this.lastHurtByPlayer;
        this.removeAllEffects();
        this.clearFire();
        breakSpell();
        this.burst.cancel();
        this.setTarget(null);
        this.getNavigation().stop();
        this.reformTicks = (int) MobConfigHelper.get(this).number("reformTime", 300);
        this.entityData.set(DATA_COLLAPSED, true);
        this.playSound(getDeathSound(), 2.0F, getVoicePitch());
        ((ServerLevel) this.level()).sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.4D), this.getZ(), 24, 0.3D, 0.6D, 0.3D, 0.01D);
    }

    private void tickCollapsed(ServerLevel level) {
        Phylactery phylactery = getPhylactery();
        if (phylactery == null) {
            return;     // broken is dealt with elsewhere; not loaded is waited out
        }
        phylactery.setStirring(true);
        streamSoul(level, phylactery);
        if (--this.reformTicks <= 0) {
            reform(level, phylactery);
        }
    }

    /** From the heap to the phylactery, over and over: the way to it. */
    private void streamSoul(ServerLevel level, Phylactery phylactery) {
        Vec3 from = this.position().add(0.0D, 0.5D, 0.0D);
        Vec3 to = phylactery.getBoundingBox().getCenter();
        double along = (this.tickCount % SOUL_TICKS) / (double) SOUL_TICKS;
        Vec3 at = from.lerp(to, along).add(0.0D, Math.sin(along * Math.PI) * 1.2D, 0.0D);
        level.sendParticles(new DustParticleOptions(Vec3.fromRGB24(SOUL_COLOR).toVector3f(), 1.5F), at.x, at.y, at.z, 4, 0.08D, 0.08D, 0.08D, 0.0D);
        if (this.tickCount % 4 == 0) {
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 1, 0.05D, 0.05D, 0.05D, 0.01D);
        }
    }

    private void reform(ServerLevel level, Phylactery phylactery) {
        phylactery.setStirring(false);
        Vec3 spot = roomBeside(level, phylactery);
        this.teleportTo(spot.x, spot.y, spot.z);
        this.setDeltaMovement(Vec3.ZERO);
        this.fallDistance = 0.0F;
        this.feller = null;
        this.setHealth(Math.max(1.0F, this.getMaxHealth() * (float) MobConfigHelper.get(this).number("reformHealth", 0.5D)));
        this.entityData.set(DATA_COLLAPSED, false);
        this.playSound(SoundEvents.EVOKER_PREPARE_WOLOLO, 2.0F, 0.6F);
        level.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY(0.4D), this.getZ(), 30, 0.4D, 0.8D, 0.4D, 0.04D);
    }

    /** A step from the phylactery, or on top of it if there is no room. */
    private Vec3 roomBeside(ServerLevel level, Phylactery phylactery) {
        int turn = this.random.nextInt(8);
        for (int i = 0; i < 24; i++) {
            double angle = (turn + i) * Math.PI / 4.0D;
            double distance = 1.1D + (i / 8) * 0.8D;
            double x = phylactery.getX() + Math.cos(angle) * distance;
            double z = phylactery.getZ() + Math.sin(angle) * distance;
            BlockPos pos = BlockPos.containing(x, phylactery.getY() + 0.1D, z);
            Vec3 spot = new Vec3(x, WalkNodeEvaluator.getFloorLevel(level, pos), z);
            if (WalkNodeEvaluator.getBlockPathTypeStatic(level, pos.mutable()) == BlockPathTypes.WALKABLE
                    && level.noCollision(this, this.getDimensions(this.getPose()).makeBoundingBox(spot))) {
                return spot;
            }
        }
        return phylactery.position();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel level) {
            if (this.isAlive() && (this.tickCount + this.getId()) % CHECK_TICKS == 0) {
                tendPhylactery(level);
            }
            if (this.isAlive() && isCollapsed()) {
                tickCollapsed(level);
            }
        } else {
            this.collapseO = this.collapse;
            this.collapse = Mth.approach(this.collapse, isCollapsed() ? 1.0F : 0.0F, POSE_STEP);
        }
    }

    /** Client: how far down in a heap it is, 0 to 1. */
    public float getCollapse(float partialTick) {
        return Mth.lerp(partialTick, this.collapseO, this.collapse);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isCollapsed();
    }

    @Override
    public boolean isTooBusyToCast() {
        return isCollapsed() || this.burst.isBursting() || super.isTooBusyToCast();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isCollapsed() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isCollapsed() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean isPickable() {
        return !isCollapsed() && super.isPickable();
    }

    @Override
    public boolean isPushable() {
        return !isCollapsed() && super.isPushable();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !MobConfigHelper.get(this).flag("despawn", false) || super.requiresCustomPersistence();
    }

    // --- saving --------------------------------------------------------------------------------------

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putUUID(TAG_SELF, this.getUUID());
        if (this.phylacteryId != null) {
            tag.putUUID(TAG_PHYLACTERY, this.phylacteryId);
        }
        if (this.phylacteryPos != null) {
            tag.put(TAG_PHYLACTERY_POS, NbtUtils.writeBlockPos(this.phylacteryPos));
        }
        tag.putBoolean(TAG_LOST, this.phylacteryLost);
        if (isCollapsed()) {
            tag.putInt(TAG_REFORM, this.reformTicks);
        }
    }

    /** A copy, as a structure makes, is another lich: it has yet to find a phylactery of its own. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.hasUUID(TAG_SELF) || !tag.getUUID(TAG_SELF).equals(this.getUUID())) {
            return;
        }
        this.phylacteryLost = tag.getBoolean(TAG_LOST);
        this.phylacteryId = tag.hasUUID(TAG_PHYLACTERY) ? tag.getUUID(TAG_PHYLACTERY) : null;
        this.phylacteryPos = tag.contains(TAG_PHYLACTERY_POS) ? NbtUtils.readBlockPos(tag.getCompound(TAG_PHYLACTERY_POS)) : null;
        if (tag.contains(TAG_REFORM)) {
            this.reformTicks = tag.getInt(TAG_REFORM);
            this.entityData.set(DATA_COLLAPSED, true);
        }
    }

    // --- allies and nature ---------------------------------------------------------------------------

    @Override
    protected boolean isKin(Entity entity) {
        return entity instanceof Phylactery || entity.getType().is(GMMTags.EntityTypes.LICH_ALLIES);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }

    /** Client: jump straight to the far end of a blink; smoothing it would show the lich sliding there. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.distanceToSqr(x, y, z) > SNAP_DISTANCE * SNAP_DISTANCE) {
            this.moveTo(x, y, z, yRot, xRot);
        }
        super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
    }

    /** The outstretched right hand; the staff is in the left. */
    @Override
    public Vec3 getCastingPoint() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        return this.position().add(-Mth.cos(yaw) * 0.45D, 2.0D, -Mth.sin(yaw) * 0.45D)
                .add(this.calculateViewVector(this.getXRot(), this.yHeadRot).scale(1.2D));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isCollapsed() ? null : SoundEvents.STRAY_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WITHER_SKELETON_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_SKELETON_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }
}
