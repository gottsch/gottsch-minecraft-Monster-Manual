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
package mod.gottsch.forge.gmm.core.entity.animal;

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gmm.core.util.BlinkUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BegGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

/**
 * D&D's Blink Dog: an honorable, pack-minded hound that hunts monsters by vanishing and reappearing
 * behind them. The look and temper are Pathfinder's.
 *
 * <p>A vanilla {@link Wolf} underneath, for its owner, follow, sit and anger handling. It is not a
 * {@code GMMCanine}: those are monsters, so they vanish on Peaceful and iron golems attack them.
 * <ul>
 *     <li><b>Blink</b> - up to {@code blinkRange} blocks, to land behind its target and bite, or to
 *     get clear once hurt below {@code blinkAwayHealth}. Both share {@code blinkCooldown}.</li>
 *     <li><b>Prey</b> - whatever is in {@code gmm:blink_dog/prey}. Players only if they hit one, and
 *     then the whole pack answers.</li>
 *     <li><b>Friendship</b> - {@code foodChance} per piece of meat, or {@code friendshipChance} when a
 *     player kills a monster within {@code friendshipRange} of a wild one ({@link #onPlayerKill}).
 *     Bones do nothing. A friend behaves as a tame wolf, collar and all.</li>
 * </ul>
 * It never breeds, and no pups spawn.
 *
 * <p>{@code gmm:mob_config} keys: {@code blink} (flag, true), {@code blinkRange} (8.0),
 * {@code blinkCooldown} (100 ticks), {@code blinkAwayHealth} (0.35 of maximum), {@code foodChance}
 * (0.333), {@code friendshipChance} (0.333), {@code friendshipRange} (16.0), and the attribute keys
 * every GMM mob takes.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BlinkDog extends Wolf {
    public static final float WIDTH = 0.7F;
    public static final float HEIGHT = 0.95F;
    /** The blue of its nimbus and of its blinks. */
    public static final int COLOR = 0x7FC4FF;

    private static final double DEFAULT_BLINK_RANGE = 8.0D;
    private static final int DEFAULT_BLINK_COOLDOWN = 100;
    private static final double DEFAULT_BLINK_AWAY_HEALTH = 0.35D;
    private static final double DEFAULT_FRIEND_CHANCE = 1.0D / 3.0D;
    private static final double DEFAULT_FRIENDSHIP_RANGE = 16.0D;
    /** Nearer than this it simply bites. */
    private static final double MIN_BLINK_DISTANCE = 3.0D;
    /** How much farther from its attacker an escape has to take it. */
    private static final double MIN_ESCAPE_GAIN = 3.0D;
    /** Wait this long to look again after finding nowhere to land. */
    private static final int NO_SPOT_DELAY = 20;

    /** A jump longer than this in one update is a blink, not a stride. */
    private static final double SNAP_DISTANCE = 2.0D;

    private static final byte EVENT_TAME_FAILED = 6;
    private static final byte EVENT_TAMED = 7;

    private static final ParticleOptions NIMBUS = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 0.5F);

    private int nextBlinkTick;

    public BlinkDog(EntityType<? extends BlinkDog> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.33D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(1, new PanicGoal(this, 1.5D) {
            @Override
            protected boolean shouldPanic() {
                return this.mob.isFreezing() || this.mob.isOnFire();
            }
        });
        this.goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        this.goalSelector.addGoal(3, new BlinkAttackGoal());
        this.goalSelector.addGoal(4, new LeapAtTargetGoal(this, 0.4F));
        this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.0D, true));
        this.goalSelector.addGoal(6, new FollowOwnerGoal(this, 1.0D, 10.0F, 2.0F, false));
        this.goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        // vanilla's begs for bones, which mean nothing to this one
        this.goalSelector.addGoal(9, new BegGoal(this, 8.0F) {
            @Override
            public boolean canUse() {
                Player player = level().getNearestPlayer(BlinkDog.this, 8.0D);
                return player != null && (isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())) && super.canUse();
            }
        });
        this.goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(10, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        this.targetSelector.addGoal(3, new HurtByTargetGoal(this).setAlertOthers());
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                mob -> mob.getType().is(GMMTags.EntityTypes.BLINK_DOG_PREY)));
        this.targetSelector.addGoal(8, new ResetUniversalAngerTargetGoal<>(this, true));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
        this.setAge(0);     // vanilla makes one in twenty of an animal group a baby
        MobConfigHelper.applyAttributes(this, MobConfigHelper.get(level, EntityType.getKey(this.getType())));
        return groupData;
    }

    // --- blinking ------------------------------------------------------------------------------------

    private boolean canBlink() {
        return this.tickCount >= this.nextBlinkTick && !this.isInSittingPose() && !this.isOrderedToSit()
                && !this.isLeashed() && !this.isPassenger() && MobConfigHelper.get(this).flag("blink", true);
    }

    private double getBlinkRange() {
        return MobConfigHelper.get(this).number("blinkRange", DEFAULT_BLINK_RANGE);
    }

    private boolean blinkTo(@Nullable Vec3 spot) {
        if (spot == null || !BlinkUtil.blink(this, spot, COLOR)) {
            this.nextBlinkTick = this.tickCount + NO_SPOT_DELAY;
            return false;
        }
        this.nextBlinkTick = this.tickCount + (int) MobConfigHelper.get(this).number("blinkCooldown", DEFAULT_BLINK_COOLDOWN);
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        Entity attacker = source.getEntity();
        if (hurt && !this.level().isClientSide && this.isAlive() && attacker != null && canBlink()
                && this.getHealth() < this.getMaxHealth() * MobConfigHelper.get(this).number("blinkAwayHealth", DEFAULT_BLINK_AWAY_HEALTH)) {
            blinkTo(BlinkUtil.findSpotAwayFrom(this, attacker.position(), MIN_ESCAPE_GAIN, getBlinkRange()));
        }
        return hurt;
    }

    /** Appear behind the target and bite. One tick long, and claims no flags, so the chase carries on. */
    private class BlinkAttackGoal extends Goal {
        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive() || !canBlink()) {
                return false;
            }
            double distance = distanceTo(target);
            return distance >= MIN_BLINK_DISTANCE && distance <= getBlinkRange() && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            // the far side of a target at full range is a little beyond it
            if (target != null && blinkTo(BlinkUtil.findSpotBehind(BlinkDog.this, target, getBlinkRange() + 2.0D))) {
                lookAt(target, 360.0F, 360.0F);
                setYBodyRot(getYRot());
                setYHeadRot(getYRot());
                swing(InteractionHand.MAIN_HAND);
                doHurtTarget(target);
            }
        }
    }

    // --- friendship ----------------------------------------------------------------------------------

    /** A player killed a monster nearby. Call on the nearest wild dog only: one kill, one chance. */
    public void onPlayerKill(Player player) {
        offerFriendship(player, MobConfigHelper.get(this).number("friendshipChance", DEFAULT_FRIEND_CHANCE));
    }

    /** Whether this one is wild and has no quarrel with {@code player}. */
    public boolean canBefriend(Player player) {
        return this.isAlive() && !this.isTame() && !this.isAngryAt(player) && this.getTarget() != player;
    }

    public double getFriendshipRange() {
        return MobConfigHelper.get(this).number("friendshipRange", DEFAULT_FRIENDSHIP_RANGE);
    }

    private void offerFriendship(Player player, double chance) {
        if (canBefriend(player) && this.random.nextDouble() < chance && !ForgeEventFactory.onAnimalTame(this, player)) {
            this.tame(player);
            this.level().broadcastEntityEvent(this, EVENT_TAMED);
        } else {
            this.level().broadcastEntityEvent(this, EVENT_TAME_FAILED);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (this.isTame()) {
            return super.mobInteract(player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack) || this.isAngry()) {
            return InteractionResult.PASS;
        }
        if (!this.level().isClientSide) {
            this.usePlayerItem(player, hand, stack);
            offerFriendship(player, MobConfigHelper.get(this).number("foodChance", DEFAULT_FRIEND_CHANCE));
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    /** Vanilla's rewrites health and damage to a wolf's numbers; this dog keeps its own. */
    @Override
    public void setTame(boolean tame) {
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        AttributeInstance damage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        double baseHealth = maxHealth.getBaseValue();
        double baseDamage = damage.getBaseValue();
        float health = this.getHealth();
        super.setTame(tame);
        maxHealth.setBaseValue(baseHealth);
        damage.setBaseValue(baseDamage);
        this.setHealth(health);
    }

    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Nullable
    @Override
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return null;
    }

    // --- looks ---------------------------------------------------------------------------------------

    /** Client: jump straight to the far end of a blink; smoothing it would show the dog sliding there. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps, boolean teleport) {
        if (this.distanceToSqr(x, y, z) > SNAP_DISTANCE * SNAP_DISTANCE) {
            this.moveTo(x, y, z, yRot, xRot);
        }
        super.lerpTo(x, y, z, yRot, xRot, steps, teleport);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide && this.random.nextInt(12) == 0 && !this.isInvisible()) {
            this.level().addParticle(NIMBUS, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.15F;
    }
}
