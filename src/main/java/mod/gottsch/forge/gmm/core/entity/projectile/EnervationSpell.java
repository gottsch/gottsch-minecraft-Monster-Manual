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
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * D&amp;D's Enervation: a beam from the caster's hand that drains whoever it touches and heals the caster
 * by part of it. It does not lock on. It sweeps after its target as fast as a walk, so sprint
 * sideways and it falls behind, or run out of its reach. A brush with it does nothing: it hurts after
 * each {@code interval} of unbroken contact.
 *
 * <p>It lasts until its time is up, a wall comes between it and its target, or the caster stops: an
 * {@link ICastingMob} has to hold it, casting nothing else, and a melee hit breaks it. A raised shield turns each pulse,
 * and then there is nothing to heal with.
 *
 * <p>The entity stays at the caster's hand; its renderer draws the beam from there to {@link #getEnd}.
 * Register its type {@code noSave()}. Uses {@code gmm:enervation_spell}, which is in
 * {@code minecraft:bypasses_cooldown}, so every pulse counts. {@code gmm:mob_config} keys, under this
 * projectile's own type id: {@code damage} (2, per pulse), {@code interval} (10 ticks of contact to a
 * pulse), {@code duration} (80 ticks), {@code heal} (0.5 of the damage done), {@code range} (14 blocks)
 * and {@code trackSpeed} (0.22 blocks a tick; a walk is 0.22, a sprint 0.28).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class EnervationSpell extends GMMHurtingProjectile {
    /** The color a caster's hand glows for this spell. */
    public static final int COLOR = 0xE06CFF;

    private static final ParticleOptions MOTE = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 0.7F);
    /** Ticks out of sight before it breaks, so that brushing past a corner is not enough. */
    private static final int BLIND_TICKS = 4;

    /** How far inside its reach a target must be for a caster to choose it. */
    private static final double RANGE_MARGIN = 3.0D;
    /** Half the thickness of the beam, as far as touching someone goes. */
    private static final double BEAM_RADIUS = 0.15D;

    /** Where the beam ends, from this entity's position. */
    private static final EntityDataAccessor<Vector3f> DATA_END = SynchedEntityData.defineId(EnervationSpell.class, EntityDataSerializers.VECTOR3);

    // server only
    private LivingEntity target;
    /** What it points at: this follows the target, and is left behind by one that keeps moving. */
    private Vec3 aim = Vec3.ZERO;
    private LivingEntity touching;
    private int contactTicks;
    private int blindTicks;

    // client only: the end, smoothed between updates
    private Vec3 end;
    private Vec3 endO;

    public EnervationSpell(EntityType<EnervationSpell> entityType, Level level) {
        super(entityType, level);
    }

    public static EnervationSpell cast(EntityType<EnervationSpell> type, LivingEntity caster, LivingEntity target) {
        EnervationSpell beam = new EnervationSpell(type, caster.level());
        beam.setOwner(caster);
        beam.setPos(launchPoint(caster));
        beam.target = target;
        beam.aim = target.getBoundingBox().getCenter();
        beam.entityData.set(DATA_END, beam.aim.subtract(beam.position()).toVector3f());
        caster.level().addFreshEntity(beam);
        if (caster instanceof ICastingMob holder) {
            holder.channel(beam);
        }
        beam.playSound(SoundEvents.BEACON_ACTIVATE, 0.8F, 1.7F);
        return beam;
    }

    /** For a caster's pool. It is passed over for a target near the end of its reach, or past it. */
    public static CastSpellGoal.SpellLauncher launcher(EntityType<EnervationSpell> type) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                EnervationSpell.cast(type, caster, target);
            }

            @Override
            public int chargeColor() {
                return COLOR;
            }

            @Override
            public boolean canCast(Mob caster, LivingEntity target) {
                return caster.distanceTo(target) <= range(MobConfigHelper.get(caster.level(), EntityType.getKey(type))) - RANGE_MARGIN;
            }
        };
    }

    private static double range(MobConfig config) {
        return config.number("range", 14.0D);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_END, new Vector3f());
    }

    /** Client: where the beam ends, from this entity's position. */
    public Vec3 getEnd(float partialTick) {
        return this.end == null ? new Vec3(this.entityData.get(DATA_END)) : this.endO.lerp(this.end, partialTick);
    }

    @Override
    public void clientSideTick() {
        boolean cast = this.getOwner() instanceof LivingEntity owner && owner.isAlive();
        if (this.level().isClientSide) {
            if (cast) {
                this.setPos(launchPoint((LivingEntity) this.getOwner()));
            }
            Vec3 latest = new Vec3(this.entityData.get(DATA_END));
            this.endO = this.end == null ? latest : this.end;
            this.end = this.endO.lerp(latest, 0.5D);
            showBeam();
        } else if (!cast || this.target == null || !this.target.isAlive()) {
            this.discard();
        } else {
            LivingEntity caster = (LivingEntity) this.getOwner();
            this.setPos(launchPoint(caster));
            sweep((ServerLevel) this.level(), caster);
        }
    }

    private void sweep(ServerLevel level, LivingEntity caster) {
        MobConfig config = MobConfigHelper.get(this);
        this.blindTicks = reaches(this.position(), this.target) ? 0 : this.blindTicks + 1;
        if (this.blindTicks >= BLIND_TICKS) {
            this.playSound(SoundEvents.BEACON_DEACTIVATE, 0.8F, 1.8F);
            this.discard();
            return;
        }
        Vec3 behind = this.target.getBoundingBox().getCenter().subtract(this.aim);
        double step = config.number("trackSpeed", 0.22D);
        this.aim = this.aim.add(behind.length() <= step ? behind : behind.normalize().scale(step));

        Vec3 from = this.position();
        Vec3 full = from.add(this.aim.subtract(from).normalize().scale(range(config)));
        Vec3 to = level.clip(new ClipContext(from, full, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        LivingEntity touched = null;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.0D),
                entity -> entity.isAlive() && !entity.isSpectator() && !spares(entity))) {
            AABB box = victim.getBoundingBox().inflate(BEAM_RADIUS);
            Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (at != null) {
                to = at;
                touched = victim;
            }
        }
        this.entityData.set(DATA_END, to.subtract(from).toVector3f());

        this.contactTicks = touched != null && touched == this.touching ? this.contactTicks + 1 : touched != null ? 1 : 0;
        this.touching = touched;
        if (touched != null && this.contactTicks % Math.max(1, (int) config.number("interval", 10)) == 0) {
            drain(level, caster, touched, config);
        }
        if (this.tickCount >= (int) config.number("duration", 80)) {
            this.discard();
        }
    }

    private void drain(ServerLevel level, LivingEntity caster, LivingEntity victim, MobConfig config) {
        float before = victim.getHealth() + victim.getAbsorptionAmount();
        if (victim.hurt(GMMDamageTypes.source(level, GMMDamageTypes.ENERVATION_SPELL, this, caster), (float) config.number("damage", 2.0D))) {
            float done = before - victim.getHealth() - victim.getAbsorptionAmount();
            caster.heal(done * (float) config.number("heal", 0.5D));
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, victim.getX(), victim.getY(0.6D), victim.getZ(), 2, 0.2D, 0.2D, 0.2D, 0.05D);
        }
        this.playSound(SoundEvents.SCULK_CLICKING, 0.8F, 0.6F);
    }

    /** Motes along the beam, and more where it ends, so that it can be seen coming. */
    private void showBeam() {
        for (int i = 0; i < 4; i++) {
            Vec3 at = this.position().add(this.end.scale(i < 2 ? this.random.nextDouble() : 1.0D));
            this.level().addParticle(MOTE, at.x + this.random.nextGaussian() * 0.08D, at.y + this.random.nextGaussian() * 0.08D,
                    at.z + this.random.nextGaussian() * 0.08D, 0.0D, 0.0D, 0.0D);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }
}
