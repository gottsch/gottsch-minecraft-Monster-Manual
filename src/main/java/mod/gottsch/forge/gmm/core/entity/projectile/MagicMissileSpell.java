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
package mod.gottsch.forge.gmm.core.entity.projectile;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * One dart of a Magic Missile. The darts gather at the caster's hand, leave one after another in a
 * fan, and curve toward the target. They turn slowly, so cover beats them where a sidestep does not.
 * Hitting a dart knocks it away for good, as with any {@link GMMHurtingProjectile}.
 * <p>
 * Consumers cast the whole volley with {@link #cast(EntityType, LivingEntity, LivingEntity)}: the
 * number of darts and their fan belong to the spell, not to whoever casts it.
 * <p>
 * Uses {@code gmm:magic_missile_spell}, which is in {@code minecraft:bypasses_cooldown}; otherwise
 * hurt immunity would swallow every dart after the first. {@code gmm:mob_config} keys, under this
 * projectile's own type id: {@code damage} (2, per dart), {@code darts} (3), {@code speed} (0.5
 * blocks a tick), {@code turnRate} (8 degrees a tick), {@code lifetime} (80 ticks).
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class MagicMissileSpell extends GMMHurtingProjectile {
    /** The spell's color: its trail, and the caster's telegraph. */
    public static final int COLOR = 0xA45CFF;

    private static final EntityDataAccessor<Integer> DATA_TARGET = SynchedEntityData.defineId(MagicMissileSpell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_DELAY = SynchedEntityData.defineId(MagicMissileSpell.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FAN = SynchedEntityData.defineId(MagicMissileSpell.class, EntityDataSerializers.FLOAT);

    private static final int NO_TARGET = -1;
    private static final int FIRST_DELAY = 4;
    private static final int DELAY_STEP = 6;
    private static final float FAN_DEGREES = 30.0F;
    private static final double LOFT = 0.25D;

    private static final ParticleOptions TRAIL = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 0.6F);

    public MagicMissileSpell(EntityType<MagicMissileSpell> entityType, Level level) {
        super(entityType, level);
    }

    /** Cast the full volley at {@code target}. */
    public static void cast(EntityType<MagicMissileSpell> type, LivingEntity caster, LivingEntity target) {
        MobConfig config = MobConfigHelper.get(caster.level(), EntityType.getKey(type));
        int darts = (int) config.number("darts", 3);
        for (int i = 0; i < darts; i++) {
            MagicMissileSpell dart = new MagicMissileSpell(type, caster.level());
            dart.entityData.set(DATA_TARGET, target.getId());
            dart.entityData.set(DATA_DELAY, FIRST_DELAY + i * DELAY_STEP);
            dart.entityData.set(DATA_FAN, (i - (darts - 1) / 2.0F) * FAN_DEGREES);
            dart.setOwner(caster);
            Vec3 pos = dart.waitingPoint(caster);
            Vec3 aim = target.getBoundingBox().getCenter().subtract(pos);
            dart.init(caster, pos.x, pos.y, pos.z, aim.x, aim.y, aim.z);
            caster.level().addFreshEntity(dart);
        }
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TARGET, NO_TARGET);
        this.entityData.define(DATA_DELAY, 0);
        this.entityData.define(DATA_FAN, 0.0F);
    }

    @Override
    public void clientSideTick() {
        int delay = this.entityData.get(DATA_DELAY);
        if (this.tickCount < delay) {
            waitAtHand();
            return;
        }
        if (!this.level().isClientSide) {
            if (delay > 0 && this.tickCount == delay) {
                this.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.4F + this.random.nextFloat() * 0.3F);
            }
            if (this.tickCount > delay + (int) MobConfigHelper.get(this).number("lifetime", 80)) {
                this.discard();
                return;
            }
        }
        steer();
        super.clientSideTick();
    }

    /** Hang about the casting hand until this dart's turn. A caster who dies first takes its darts along. */
    private void waitAtHand() {
        if (!(this.getOwner() instanceof LivingEntity caster)) {
            return;
        }
        if (!caster.isAlive()) {
            if (!this.level().isClientSide) {
                this.discard();
            }
            return;
        }
        this.setPos(waitingPoint(caster));
    }

    private Vec3 waitingPoint(LivingEntity caster) {
        Vec3 point = caster instanceof ICastingMob mob ? mob.getCastingPoint() : null;
        if (point == null) {
            point = caster.getEyePosition().add(0.0D, 0.6D, 0.0D);
        }
        // spread along the caster's side-to-side line, the middle dart highest
        float fan = this.entityData.get(DATA_FAN) / FAN_DEGREES;
        float yaw = caster.getYRot() * Mth.DEG_TO_RAD;
        return point.add(-Mth.cos(yaw) * fan * 0.4D, 0.3D - Math.abs(fan) * 0.15D, -Mth.sin(yaw) * fan * 0.4D);
    }

    /** Constant speed, turning toward the target by at most {@code turnRate} degrees. */
    private void steer() {
        MobConfig config = MobConfigHelper.get(this);
        Vec3 heading = this.getDeltaMovement();
        if (heading.lengthSqr() < 1.0E-6D) {
            // just leaving the hand: the launch aim is in the power fields, which also reach the client
            Vec3 aim = new Vec3(this.xPower, this.yPower, this.zPower).normalize();
            heading = aim.yRot(-this.entityData.get(DATA_FAN) * Mth.DEG_TO_RAD).add(0.0D, LOFT, 0.0D);
        }
        heading = heading.normalize();
        this.xPower = this.yPower = this.zPower = 0.0D;

        Entity target = this.level().getEntity(this.entityData.get(DATA_TARGET));
        if (target != null && target.isAlive()) {
            Vec3 want = target.getBoundingBox().getCenter().subtract(this.position()).normalize();
            double turn = Math.toRadians(config.number("turnRate", 8.0));
            double dot = Mth.clamp(heading.dot(want), -1.0D, 1.0D);
            if (Math.acos(dot) <= turn) {
                heading = want;
            } else {
                Vec3 side = want.subtract(heading.scale(dot));
                side = side.lengthSqr() < 1.0E-6D ? new Vec3(0.0D, 1.0D, 0.0D) : side.normalize();
                heading = heading.scale(Math.cos(turn)).add(side.scale(Math.sin(turn))).normalize();
            }
        }
        this.setDeltaMovement(heading.scale(config.number("speed", 0.5)));
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        Entity owner = this.getOwner();
        return super.canHitEntity(entity) && !(entity instanceof GMMHurtingProjectile)
                && entity != owner && (owner == null || !owner.isAlliedTo(entity));
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (!this.level().isClientSide) {
            hitResult.getEntity().hurt(GMMDamageTypes.source(level(), GMMDamageTypes.MAGIC_MISSILE_SPELL, this, this.getOwner()),
                    (float) MobConfigHelper.get(this).number("damage", 2.0));
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverLevel) {
            this.playSound(SoundEvents.AMETHYST_BLOCK_BREAK, 0.7F, 1.6F);
            serverLevel.sendParticles(TRAIL, getX(), getY(), getZ(), 8, 0.12D, 0.12D, 0.12D, 0.02D);
            this.discard();
        }
    }

    /** Knocked away: it flies off the way it was hit and stops seeking. */
    @Override
    public boolean hurt(DamageSource damageSource, float amount) {
        boolean deflected = super.hurt(damageSource, amount);
        if (deflected) {
            this.entityData.set(DATA_TARGET, NO_TARGET);
            this.entityData.set(DATA_DELAY, 0);
        }
        return deflected;
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }

    @Override
    protected float getInertia() {
        return 1.0F;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return TRAIL;
    }
}
