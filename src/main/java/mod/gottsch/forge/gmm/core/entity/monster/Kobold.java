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

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.FetchPackGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.ThrowProjectileGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.AllyAlertHurtByTargetGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.AllyAlertNearestAttackableTargetGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.SummonedOwnerTargetGoal;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gmm.core.util.PackTactics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;

/**
 * A small, scaly pack fighter: brave together, a coward alone.
 *
 * <p>With enough allies ({@code gmm:kobold/allies}) close by it rushes in, and hits harder while one of
 * them is beside the target. Without them it runs for the nearest others and comes back with them
 * ({@link FetchPackGoal}); if there are none, it keeps away and slings stones, biting only when
 * cornered. Some are slingers, who always hang back. One with a master is always brave.
 *
 * <p>The consumer supplies the stone through {@link #stoneLauncher}, usually {@code SlingStone.sling},
 * and puts the kobold in its own {@code allies} and {@code companions} tags; both are empty in gmm.
 * Weapons come from {@code gmm:kobold/weapons}. Register it at {@link #WIDTH} x {@link #HEIGHT}, which
 * fits a doorway.
 *
 * <p>{@code gmm:mob_config} keys: {@code braveAllies} (2), {@code braveRange} (10.0), {@code fetchPack}
 * (flag, true), {@code fetchRange} (24.0), {@code packTactics} (flag, true),
 * {@code packTacticsMultiplier} (1.5), {@code packTacticsRange} (3.0), {@code slingerProbability} (0.33).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class Kobold extends GMMMonster {
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 1.2F;
    /** How many colors of scale there are. */
    public static final int VARIANTS = 3;

    /** Launches the stone a kobold slings. Left null, it hangs back but throws nothing. */
    public static ThrowProjectileGoal.ProjectileLauncher stoneLauncher;

    private static final EntityDataAccessor<Byte> DATA_VARIANT = SynchedEntityData.defineId(Kobold.class, EntityDataSerializers.BYTE);
    private static final String VARIANT_TAG = "variant";
    private static final String SLINGER_TAG = "slinger";

    private static final int NERVE_INTERVAL = 10;
    private static final int SLING_TIME = 40;
    private static final float SLING_RANGE = 10.0F;

    private boolean slinger;
    private boolean brave;
    private int nextNerveCheck;

    public Kobold(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 1.0D)     // and its pick adds 1 or 2
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    protected void registerGoals() {
        TagKey<EntityType<?>> allies = GMMTags.EntityTypes.KOBOLD_ALLIES;
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new FetchPackGoal(this, allies, 1.25D,
                () -> !isBrave() && MobConfigHelper.get(this).flag("fetchPack", true),
                this::getBraveRange, () -> MobConfigHelper.get(this).number("fetchRange", 24.0D)));
        this.goalSelector.addGoal(3, new ThrowProjectileGoal(this, 1.0D, SLING_TIME, SLING_RANGE, mob -> hangsBack(),
                (mob, target, x, y, z) -> {
                    if (stoneLauncher != null) {
                        stoneLauncher.launch(mob, target, x, y, z);
                    }
                }) {
            /** Not one step further back once its friends are here. */
            @Override
            public boolean canContinueToUse() {
                return canUse();
            }

            @Override
            public void stop() {
                super.stop();
                Kobold.this.getNavigation().stop();
            }
        });
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.15D, false) {
            @Override
            public boolean canUse() {
                return !hangsBack() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return !hangsBack() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new SummonedOwnerTargetGoal(this));
        this.targetSelector.addGoal(2, new AllyAlertHurtByTargetGoal(this, allies));
        this.targetSelector.addGoal(3, new AllyAlertNearestAttackableTargetGoal<>(this, Player.class, true, allies) {
            {
                // read lazily: registerGoals runs inside Mob's constructor, before playerNotOwner is set
                this.targetConditions.selector(entity -> playerNotOwner == null || playerNotOwner.test(entity));
            }
        });
    }

    private double getBraveRange() {
        return MobConfigHelper.get(this).number("braveRange", 10.0D);
    }

    /** Whether it has company enough to fight, looked at twice a second. */
    public boolean isBrave() {
        if (this.tickCount >= this.nextNerveCheck) {
            this.nextNerveCheck = this.tickCount + NERVE_INTERVAL;
            boolean before = this.brave;
            this.brave = getOwnerId() != null || countAllies() >= (int) MobConfigHelper.get(this).number("braveAllies", 2);
            if (before && !this.brave && this.getTarget() != null) {
                this.playSound(SoundEvents.FOX_SCREECH, 0.6F, 1.6F);
            }
        }
        return this.brave;
    }

    private int countAllies() {
        double range = getBraveRange();
        return this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(range),
                mob -> mob != this && mob.isAlive() && isKoboldAlly(mob) && this.distanceToSqr(mob) <= range * range).size();
    }

    /** Keeps its distance and slings: a slinger always, any other while it is short of friends. */
    private boolean hangsBack() {
        return isSlinger() || !isBrave();
    }

    public static boolean isKoboldAlly(Entity entity) {
        return entity.getType().is(GMMTags.EntityTypes.KOBOLD_ALLIES);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !isKoboldAlly(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return isKoboldAlly(entity) || super.isAlliedTo(entity);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        MobConfig config = MobConfigHelper.get(this);
        boolean flanked = config.flag("packTactics", true) && target instanceof LivingEntity living
                && PackTactics.isFlanked(this, living, config.number("packTacticsRange", 3.0D), Kobold::isKoboldAlly);
        return PackTactics.strike(this, flanked ? config.number("packTacticsMultiplier", 1.5D) : 1.0D,
                () -> super.doHurtTarget(target));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
        setVariant(this.random.nextInt(VARIANTS));
        setSlinger(this.random.nextDouble() < MobConfigHelper.get(level, EntityType.getKey(this.getType())).number("slingerProbability", 0.33D));
        this.populateDefaultEquipmentSlots(level.getRandom(), difficulty);
        return groupData;
    }

    /** A slinger's hands are free for stones. */
    @Override
    protected void populateDefaultEquipmentSlots(RandomSource randomSource, DifficultyInstance difficulty) {
        if (!isSlinger()) {
            ForgeRegistries.ITEMS.tags().getTag(GMMTags.Items.KOBOLD_WEAPONS).getRandomElement(randomSource)
                    .ifPresent(item -> this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item)));
        }
    }

    @Override
    protected TagKey<EntityType<?>> getCompanionPool() {
        return GMMTags.EntityTypes.KOBOLD_COMPANIONS;
    }

    @Override
    protected int getDefaultCompanionMin() {
        return 2;
    }

    @Override
    protected int getDefaultCompanionMax() {
        return 4;
    }

    public boolean isSlinger() {
        return this.slinger;
    }

    public void setSlinger(boolean slinger) {
        this.slinger = slinger;
    }

    /** Its color: 0 to {@link #VARIANTS} - 1. */
    public int getVariant() {
        return Mth.clamp(this.entityData.get(DATA_VARIANT), 0, VARIANTS - 1);
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, (byte) variant);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VARIANT, (byte) 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte(VARIANT_TAG, (byte) getVariant());
        tag.putBoolean(SLINGER_TAG, isSlinger());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setVariant(tag.getByte(VARIANT_TAG));
        setSlinger(tag.getBoolean(SLINGER_TAG));
    }

    @Override
    public float getVoicePitch() {
        return 1.4F + (this.random.nextFloat() - this.random.nextFloat()) * 0.15F;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return this.getTarget() != null ? SoundEvents.FOX_AGGRO : SoundEvents.FOX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FOX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FOX_DEATH;
    }
}
