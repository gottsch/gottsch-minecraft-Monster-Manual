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
package mod.gottsch.forge.gmm.core.entity.monster.zombie;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.GraspingWrapSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.util.CompanionSpawner;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The king they were buried to serve. He stands still with one hand out to cast, and walks you down in between: he
 * raises {@link Mummy mummies} out of the floor, and throws out a bandage that drags whoever it catches to his feet.
 * His rot builds to two levels, at which nothing heals. When he falls, so do the mummies he raised.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class MummyLord extends Mummy implements ICastingMob {
    public static final float WIDTH = 0.9F;
    public static final float HEIGHT = 2.9F;

    /** RGB of the dust that gathers as he raises the dead. */
    public static final int RAISE_COLOR = 0xFF7A1E;

    /** Consumer-supplied spells; see {@link #createSpells}. Without them he neither casts nor raises anything. */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells;
    /** Consumer-supplied: what he raises, meant to be a {@link Mummy}. */
    public static EntityType<? extends Mob> servantType;

    private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(MummyLord.class, EntityDataSerializers.BOOLEAN);
    private static final String TAG_RAISE_COOLDOWN = "RaiseCooldown";
    private static final double SERVANT_SEARCH = 48.0D;
    private static final double SHOULDER_OUT = 0.39D;
    private static final double SHOULDER_UP = 2.28D;
    private static final double ARM_LENGTH = 1.2D;
    private static final float POSE_STEP = 0.15F;
    /** Ticks the arm stays out after a cast, for the length of the wrap. */
    private static final int FOLLOW_THROUGH = 14;

    private int raiseReadyTick;

    // client only
    private float castPose;
    private float castPoseO;
    private int followThrough;

    /** What he knows, at the usual weights, for {@link #spells}. */
    public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> createSpells(EntityType<GraspingWrapSpell> wrap,
            EntityType<HarmSpell> harm) {
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = new WeightedCollection<>();
        spells.add(3, GraspingWrapSpell.launcher(wrap));
        spells.add(1, GMMHurtingProjectile.launcher(harm, HarmSpell.COLOR));
        return spells;
    }

    public MummyLord(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 40;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 100.0D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8D)
                .add(Attributes.MOVEMENT_SPEED, 0.22D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CASTING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        if (spells != null) {
            MobConfig config = MobConfigHelper.get(this);
            CastSpellGoal cast = new CastSpellGoal(this, (int) config.number("spellChargeTime", 35), 0.0D,
                    (int) config.number("spellCooldown", 80), ParticleTypes.WITCH, spells);
            if (servantType != null && config.flag("raise", true)) {
                cast.castFirst(raising((int) config.number("raiseChargeTime", 45)), this::wantsServants);
            }
            this.goalSelector.addGoal(4, cast);
        }
    }

    /** He does not walk with a spell in his hand. */
    @Override
    protected MeleeAttackGoal createMeleeGoal() {
        return new MeleeAttackGoal(this, 1.0D, false) {
            @Override
            public boolean canUse() {
                return !isCasting() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !isCasting() && super.canContinueToUse();
            }
        };
    }

    @Override
    protected int getDefaultMaxRot() {
        return 2;
    }

    @Override
    protected double getDefaultFireDamage() {
        return 1.25D;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return !MobConfigHelper.get(this).flag("despawn", false) || super.requiresCustomPersistence();
    }

    // --- the dead he raises --------------------------------------------------------------------------

    private boolean wantsServants() {
        return this.tickCount >= this.raiseReadyTick
                && getServants().size() < (int) MobConfigHelper.get(this).number("maxServants", 4);
    }

    /** Whatever he has raised that is still about. */
    public List<Mob> getServants() {
        return this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(SERVANT_SEARCH),
                mob -> mob.isAlive() && Ownership.isOwnedBy(mob, this) && Ownership.of(mob).getOwnershipType() == OwnershipType.SUMMONED);
    }

    private CastSpellGoal.SpellLauncher raising(int chargeTime) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                raise(target);
            }

            @Override
            public int chargeColor() {
                return RAISE_COLOR;
            }

            @Override
            public int chargeTime(Mob caster, int usual) {
                return chargeTime;
            }

            @Override
            public void charging(Mob caster, LivingEntity target, int tick, int total) {
                if (tick == 1) {
                    playSound(SoundEvents.HUSK_AMBIENT, 2.0F, 0.5F);
                }
            }
        };
    }

    private void raise(LivingEntity target) {
        MobConfig config = MobConfigHelper.get(this);
        int count = Math.min((int) config.number("raiseCount", 2), (int) config.number("maxServants", 4) - getServants().size());
        for (int i = 0; i < count; i++) {
            Mob servant = CompanionSpawner.spawnNear(this, servantType);
            if (servant == null) {
                continue;
            }
            Ownership.stampOwnership(servant, this, OwnershipType.SUMMONED, (int) config.number("servantLifespan", -1));
            servant.setTarget(target);
            BlockState floor = servant.getBlockStateOn();
            ((ServerLevel) this.level()).sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, floor.isAir() ? Blocks.SAND.defaultBlockState() : floor),
                    servant.getX(), servant.getY() + 0.2D, servant.getZ(), 40, 0.35D, 0.3D, 0.35D, 0.1D);
            servant.playSound(SoundEvents.SAND_BREAK, 1.2F, 0.6F);
        }
        this.raiseReadyTick = this.tickCount + (int) config.number("raiseCooldown", 500);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (this.dead && !this.level().isClientSide) {
            getServants().forEach(Ownership::unsummon);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_RAISE_COOLDOWN, Math.max(0, this.raiseReadyTick - this.tickCount));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.raiseReadyTick = this.tickCount + tag.getInt(TAG_RAISE_COOLDOWN);
    }

    // --- casting -------------------------------------------------------------------------------------

    public boolean isCasting() {
        return this.entityData.get(DATA_CASTING);
    }

    @Override
    public void setCasting(boolean casting) {
        this.entityData.set(DATA_CASTING, casting);
    }

    /** The outstretched right hand. */
    @Override
    public Vec3 getCastingPoint() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        return this.position().add(-Mth.cos(yaw) * SHOULDER_OUT, SHOULDER_UP, -Mth.sin(yaw) * SHOULDER_OUT)
                .add(this.calculateViewVector(this.getXRot(), this.yHeadRot).scale(ARM_LENGTH));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.followThrough = isCasting() ? FOLLOW_THROUGH : Math.max(0, this.followThrough - 1);
            this.castPoseO = this.castPose;
            this.castPose = Mth.approach(this.castPose, this.followThrough > 0 ? 1.0F : 0.0F, POSE_STEP);
        }
    }

    /** Client: how far into the casting pose he is, 0 to 1. */
    public float getCastPose(float partialTick) {
        return Mth.lerp(partialTick, this.castPoseO, this.castPose);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.75F;
    }
}
