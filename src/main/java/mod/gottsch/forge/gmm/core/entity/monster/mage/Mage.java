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
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.particles.ParticleTypes;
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
import org.jetbrains.annotations.Nullable;

/**
 * The shared base of the mage family: a robed caster that keeps its distance, raises its staff to
 * charge a spell, and strikes with the staff only when cornered.
 * <ul>
 *     <li><b>Telegraph</b> - while a spell charges, the staff is up and its head glows in the color
 *     of the spell that is coming (see {@link CastSpellGoal#telegraphed}).</li>
 *     <li><b>Broken concentration</b> - a melee hit during the charge breaks the spell and starts the
 *     cooldown. Arrows and spells do not. The {@code interruptible} flag turns this off.</li>
 *     <li><b>Allies</b> - mobs in the {@code gmm:mage/allies} tag are never its targets, and its
 *     spells spare them.</li>
 * </ul>
 * The spells themselves are the consumer's, since GMM registers no entity types: see
 * {@link #getSpells()}. {@code gmm:mob_config} keys: {@code spellChargeTime}, {@code spellCooldown}
 * (ticks, defaults per mage) and {@code interruptible} (flag, true).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public abstract class Mage extends GMMMonster implements ICastingMob {
    public static final float WIDTH = 0.6F;
    public static final float HEIGHT = 1.95F;

    private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(Mage.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_CAST_COLOR = SynchedEntityData.defineId(Mage.class, EntityDataSerializers.INT);

    private static final int DEFAULT_CAST_COLOR = 0xFFFFFF;
    /** How far the staff rises each tick, as a fraction of the way up. */
    private static final float RAISE_STEP = 0.15F;

    /** Set in registerGoals, which runs in Mob's constructor: an initializer here would wipe it. */
    @Nullable
    private CastSpellGoal castGoal;

    // client only: how far up the staff is, 0 to 1
    private float raise;
    private float raiseO;

    protected Mage(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    /** The consumer-supplied weighted pool this mage casts from. Null or unset means it never casts. */
    @Nullable
    protected abstract WeightedCollection<Integer, CastSpellGoal.SpellLauncher> getSpells();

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
        // positioning and the cornered staff strike only: with no launcher it throws nothing
        this.goalSelector.addGoal(4, new ThrowProjectileGoal(this, 1.0D, 40, 16.0F, mob -> true, null));
        WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = getSpells();
        if (spells != null) {
            MobConfig config = MobConfigHelper.get(this);
            this.castGoal = new CastSpellGoal(this, (int) config.number("spellChargeTime", getDefaultChargeTime()), 0.0D,
                    (int) config.number("spellCooldown", getDefaultCooldown()), ParticleTypes.WITCH, spells);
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
                && MobConfigHelper.get(this).flag("interruptible", true) && this.castGoal.interrupt()) {
            Vec3 tip = getCastingPoint();
            serverLevel.sendParticles(ParticleTypes.LARGE_SMOKE, tip.x, tip.y, tip.z, 8, 0.15D, 0.15D, 0.15D, 0.02D);
            this.playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
        }
        return hurt;
    }

    private static boolean isMageAlly(Entity entity) {
        return entity.getType().is(GMMTags.EntityTypes.MAGE_ALLIES);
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
        this.entityData.set(DATA_CASTING, casting);
    }

    public int getCastColor() {
        return this.entityData.get(DATA_CAST_COLOR);
    }

    @Override
    public void setCastColor(int rgb) {
        this.entityData.set(DATA_CAST_COLOR, rgb < 0 ? DEFAULT_CAST_COLOR : rgb);
    }

    /** The head of the raised staff: above, ahead and to the right. */
    @Override
    public Vec3 getCastingPoint() {
        float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
        float sin = Mth.sin(yaw);
        float cos = Mth.cos(yaw);
        return this.position().add(-sin * 0.6D - cos * 0.35D, 2.45D, cos * 0.6D - sin * 0.35D);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.raiseO = this.raise;
            this.raise = Mth.approach(this.raise, isCasting() ? 1.0F : 0.0F, RAISE_STEP);
        }
    }

    /** Client only: how far up the staff is, 0 to 1. */
    public float getStaffRaise(float partialTick) {
        return Mth.lerp(partialTick, this.raiseO, this.raise);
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
