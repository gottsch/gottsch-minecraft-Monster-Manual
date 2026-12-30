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
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * D&amp;D's Dark Star: a slow black sphere that flies to where its target stood, opens there and drags
 * everyone in, then collapses and crushes whoever is still close. The pull is weaker further out and
 * never as fast as a sprint, so the answer is to run at once. A wall stops both the pull and the blast.
 *
 * <p>It goes out with its caster. It cannot be hit. Uses {@code gmm:dark_star_spell}.
 * {@code gmm:mob_config} keys, under this projectile's own type id: {@code damage} (10),
 * {@code edgeDamage} (0.5 of that, at the rim), {@code blastRadius} (3), {@code pullRadius} (6),
 * {@code pull} (0.07 blocks a tick, each tick, at the middle), {@code pullTicks} (60) and
 * {@code speed} (0.3 blocks a tick).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class DarkStarSpell extends StraightSpell {
    /** The color a caster's hand glows for this spell. */
    public static final int COLOR = 0x5B2BD6;
    /** Ticks it takes to fall in on itself at the end. */
    public static final int COLLAPSE_TICKS = 8;

    /** Nobody aims a second star, or a Finger of Death, at someone with a star this close. */
    private static final double NEARBY = 16.0D;
    private static final int MAX_FLIGHT = 80;
    /** At the rim it pulls this much as hard as in the middle. */
    private static final double EDGE_PULL = 0.4D;
    /** In the air there is next to no drag, so the same pull would add up to several times the speed. */
    private static final double AIRBORNE_PULL = 0.2D;
    private static final double STEP_OFF = 0.4D;

    private static final ParticleOptions TRAIL = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 1.2F);
    private static final String TAG_OPEN = "OpenTicks";
    private static final String TAG_FLIGHT = "FlightTicks";

    private static final EntityDataAccessor<Boolean> DATA_OPEN = SynchedEntityData.defineId(DarkStarSpell.class, EntityDataSerializers.BOOLEAN);
    /** Pull radius, pull and blast radius: a client pulls its own player, and does not have the config. */
    private static final EntityDataAccessor<Vector3f> DATA_REACH = SynchedEntityData.defineId(DarkStarSpell.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> DATA_PULL_TICKS = SynchedEntityData.defineId(DarkStarSpell.class, EntityDataSerializers.INT);

    private int openTicks;
    private int flightTicks = MAX_FLIGHT;

    public DarkStarSpell(EntityType<DarkStarSpell> entityType, Level level) {
        super(entityType, level);
    }

    public static void cast(EntityType<DarkStarSpell> type, LivingEntity caster, LivingEntity target) {
        DarkStarSpell star = new DarkStarSpell(type, caster.level());
        double distance = target.getBoundingBox().getCenter().distanceTo(launchPoint(caster));
        star.flightTicks = Math.min(MAX_FLIGHT, (int) Math.round(distance / Math.max(0.05D, star.getSpeed())));
        launch(star, caster, target);
        star.playSound(SoundEvents.EVOKER_PREPARE_ATTACK, 1.0F, 0.5F);
    }

    /** For a caster's pool. It is passed over while there is a star near the target already. */
    public static CastSpellGoal.SpellLauncher launcher(EntityType<DarkStarSpell> type) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                DarkStarSpell.cast(type, caster, target);
            }

            @Override
            public int chargeColor() {
                return COLOR;
            }

            @Override
            public boolean canCast(Mob caster, LivingEntity target) {
                return !isNear(target);
            }
        };
    }

    /** Whether there is a star close enough to {@code target} to trouble it, whoever cast it. */
    public static boolean isNear(LivingEntity target) {
        return !target.level().getEntitiesOfClass(DarkStarSpell.class, target.getBoundingBox().inflate(NEARBY)).isEmpty();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_OPEN, false);
        this.entityData.define(DATA_REACH, new Vector3f());
        this.entityData.define(DATA_PULL_TICKS, 0);
    }

    /** It has arrived, and is pulling. */
    public boolean isOpen() {
        return this.entityData.get(DATA_OPEN);
    }

    /** Ticks since it opened. */
    public int getOpenTicks() {
        return this.openTicks;
    }

    /** Ticks it stays open. */
    public int getPullTicks() {
        return this.entityData.get(DATA_PULL_TICKS);
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.3D);
    }

    @Override
    protected int getLifetime() {
        return this.flightTicks;
    }

    @Override
    public void clientSideTick() {
        if (isOpen()) {
            this.setDeltaMovement(Vec3.ZERO);
            hold();
        } else {
            super.clientSideTick();
        }
    }

    @Override
    protected void expire() {
        open(this.position());
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide && !isOpen()) {
            // off the face it hit, or its own wall would be in the way
            open(hitResult.getType() == HitResult.Type.BLOCK
                    ? hitResult.getLocation().subtract(getHeading().scale(STEP_OFF)) : this.position());
        }
    }

    private void open(Vec3 at) {
        MobConfig config = MobConfigHelper.get(this);
        this.entityData.set(DATA_REACH, new Vector3f((float) config.number("pullRadius", 6.0D),
                (float) config.number("pull", 0.07D), (float) config.number("blastRadius", 3.0D)));
        this.entityData.set(DATA_PULL_TICKS, (int) config.number("pullTicks", 60));
        this.entityData.set(DATA_OPEN, true);
        this.setDeltaMovement(Vec3.ZERO);
        this.setPos(at);
        this.playSound(SoundEvents.PORTAL_TRIGGER, 0.7F, 1.6F);
    }

    private void hold() {
        this.openTicks++;
        Vector3f reach = this.entityData.get(DATA_REACH);
        Vec3 center = center();
        for (LivingEntity victim : near(center, reach.x)) {
            // a player moves on their own client, and everything else on the server
            boolean here = this.level().isClientSide ? victim instanceof Player player && player.isLocalPlayer() : !(victim instanceof Player);
            if (here && reaches(center, victim)) {
                pull(victim, center, reach.x, reach.y);
            }
        }
        if (this.level().isClientSide) {
            showPull(center, reach.x, reach.z);
        } else if (this.openTicks >= getPullTicks()) {
            collapse((ServerLevel) this.level(), center);
        } else if (this.openTicks % 10 == 1) {
            this.playSound(SoundEvents.WARDEN_HEARTBEAT, 1.5F, 0.7F + 0.8F * this.openTicks / getPullTicks());
        }
    }

    private Vec3 center() {
        return this.position().add(0.0D, this.getBbHeight() / 2.0D, 0.0D);
    }

    private Iterable<LivingEntity> near(Vec3 center, double radius) {
        return this.level().getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !spares(entity)
                        && entity.getBoundingBox().distanceToSqr(center) <= radius * radius);
    }

    /** Along the ground only: it never lifts anyone. */
    private void pull(LivingEntity victim, Vec3 center, double radius, double pull) {
        Vec3 toward = center.subtract(victim.position()).multiply(1.0D, 0.0D, 1.0D);
        double distance = toward.length();
        if (distance < 0.3D) {
            return;
        }
        double strength = pull * (1.0D - (1.0D - EDGE_PULL) * Math.min(1.0D, distance / radius))
                * (1.0D - victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * (victim.onGround() ? 1.0D : AIRBORNE_PULL);
        victim.setDeltaMovement(victim.getDeltaMovement().add(toward.scale(Math.min(strength, distance) / distance)));
    }

    /** Motes falling in from as far out as it pulls, and a ring on the ground where it will crush. */
    private void showPull(Vec3 center, double pullRadius, double blastRadius) {
        for (int i = 0; i < 6; i++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double out = pullRadius * (0.4D + 0.6D * this.random.nextDouble());
            this.level().addParticle(ParticleTypes.PORTAL, center.x, center.y, center.z,
                    Math.cos(angle) * out, this.random.nextDouble() * 1.5D - 0.75D, Math.sin(angle) * out);
        }
        for (int i = 0; i < 3; i++) {
            double angle = (this.openTicks * 0.12D) + i * Math.PI * 2.0D / 3.0D;
            this.level().addParticle(TRAIL, center.x + Math.cos(angle) * blastRadius, center.y - 0.7D,
                    center.z + Math.sin(angle) * blastRadius, 0.0D, 0.0D, 0.0D);
        }
    }

    private void collapse(ServerLevel level, Vec3 center) {
        MobConfig config = MobConfigHelper.get(this);
        double radius = this.entityData.get(DATA_REACH).z;
        double damage = config.number("damage", 10.0D);
        double edge = config.number("edgeDamage", 0.5D);
        DamageSource source = GMMDamageTypes.source(level, GMMDamageTypes.DARK_STAR_SPELL, this, this.getOwner());
        for (LivingEntity victim : near(center, radius)) {
            if (reaches(center, victim)) {
                double distance = Math.sqrt(victim.getBoundingBox().distanceToSqr(center));
                victim.hurt(source, (float) (damage * (1.0D - (1.0D - edge) * distance / radius)));
            }
        }
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 120, 0.2D, 0.2D, 0.2D, 0.35D);
        level.sendParticles(ParticleTypes.SQUID_INK, center.x, center.y, center.z, 30, 0.3D, 0.3D, 0.3D, 0.15D);
        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 0.6F);
        this.discard();
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return TRAIL;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt(TAG_FLIGHT, Math.max(0, this.flightTicks - this.tickCount));
        tag.putInt(TAG_OPEN, isOpen() ? this.openTicks : -1);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.flightTicks = tag.contains(TAG_FLIGHT) ? tag.getInt(TAG_FLIGHT) : MAX_FLIGHT;
        if (tag.contains(TAG_OPEN) && tag.getInt(TAG_OPEN) >= 0) {
            open(this.position());
            this.openTicks = tag.getInt(TAG_OPEN);
        }
    }
}
