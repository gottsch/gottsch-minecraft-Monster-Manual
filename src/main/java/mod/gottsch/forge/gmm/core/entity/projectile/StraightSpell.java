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

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * A spell that flies dead straight at one speed, where a plain {@link GMMHurtingProjectile} speeds up
 * as it goes. Its heading is synched, so a client always draws it where the server has it, and hitting
 * it sends it off the way the striker is looking, now the striker's own.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public abstract class StraightSpell extends GMMHurtingProjectile {
    private static final EntityDataAccessor<Vector3f> DATA_HEADING = SynchedEntityData.defineId(StraightSpell.class, EntityDataSerializers.VECTOR3);

    protected StraightSpell(EntityType<? extends StraightSpell> entityType, Level level) {
        super(entityType, level);
    }

    /** Blocks a tick. */
    protected abstract double getSpeed();

    /** Ticks it may fly before it is spent. */
    protected abstract int getLifetime();

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_HEADING, new Vector3f());
    }

    @Override
    public void init(LivingEntity owner, double x, double y, double z, double x2, double y2, double z2) {
        super.init(owner, x, y, z, x2, y2, z2);
        setHeading(new Vec3(x2, y2, z2));
    }

    /** Which way it flies: a unit vector, or zero before it has been launched. */
    public Vec3 getHeading() {
        return new Vec3(this.entityData.get(DATA_HEADING));
    }

    public boolean isLaunched() {
        return getHeading().lengthSqr() > 1.0E-6D;
    }

    protected void setHeading(Vec3 direction) {
        Vec3 heading = direction.normalize();
        this.entityData.set(DATA_HEADING, heading.toVector3f());
        // the base saves the power, so the heading comes back with it
        this.xPower = heading.x * 0.1D;
        this.yPower = heading.y * 0.1D;
        this.zPower = heading.z * 0.1D;
        this.setDeltaMovement(heading.scale(getSpeed()));
    }

    @Override
    public void clientSideTick() {
        if (!isLaunched()) {
            return;
        }
        if (!this.level().isClientSide && this.tickCount > getLifetime()) {
            expire();
            return;
        }
        this.setDeltaMovement(getHeading().scale(getSpeed()));
        fly();
    }

    protected void fly() {
        super.clientSideTick();
    }

    /** Flown its time without hitting anything. Server side. */
    protected void expire() {
        this.discard();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !spares(entity);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean deflected = super.hurt(source, amount);
        if (deflected && !this.level().isClientSide && source.getEntity() != null) {
            setHeading(source.getEntity().getLookAngle());
        }
        return deflected;
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        Vec3 power = new Vec3(this.xPower, this.yPower, this.zPower);
        if (power.lengthSqr() > 1.0E-9D) {
            setHeading(power);
        }
    }

    @Override
    protected boolean shouldBurn() {
        return false;
    }
}
