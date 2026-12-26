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
package mod.gottsch.forge.gmm.core.entity.part;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;

import javax.annotation.Nullable;

/**
 * One hittable link of a segmented mob's body, placed each tick by its {@link SegmentChain}. It has
 * no health, physics or AI of its own: whatever is done to it is done to the parent.
 *
 * <p>Its facing is a pair of vectors, {@link #getForward(float)} and {@link #getUp(float)}, rather than
 * yaw and pitch, because on a wall the segment is vertical and yaw means nothing.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class BodySegment extends PartEntity<Mob> {
    private final EntityDimensions size;

    // where the body touches the surface it is on; the hitbox is hung around this
    private Vec3 anchor = Vec3.ZERO;
    private Vec3 anchorO = Vec3.ZERO;
    private Vec3 forward = new Vec3(0.0D, 0.0D, 1.0D);
    private Vec3 forwardO = forward;
    private Vec3 up = new Vec3(0.0D, 1.0D, 0.0D);
    private Vec3 upO = up;

    public BodySegment(Mob parent, float width, float height) {
        super(parent);
        this.size = EntityDimensions.scalable(width, height);
        this.refreshDimensions();
    }

    /**
     * @param snap true to arrive with no interpolation from the previous place (first tick, teleport)
     */
    void place(Vec3 anchor, Vec3 forward, Vec3 up, boolean snap) {
        this.anchorO = snap ? anchor : this.anchor;
        this.forwardO = snap ? forward : this.forward;
        this.upO = snap ? up : this.up;
        this.anchor = anchor;
        this.forward = forward;
        this.up = up;

        // lying flat the box stands on the anchor; upright on a wall it is centred on it
        double y = anchor.y - this.getBbHeight() * 0.5D * Math.abs(forward.y);
        if (snap) {
            this.setPos(anchor.x, y, anchor.z);
            this.setOldPosAndRot();
        } else {
            this.setOldPosAndRot();
            this.setPos(anchor.x, y, anchor.z);
        }
    }

    public Vec3 getAnchor(float partialTick) {
        return anchorO.lerp(anchor, partialTick);
    }

    public Vec3 getForward(float partialTick) {
        return forwardO.lerp(forward, partialTick);
    }

    public Vec3 getUp(float partialTick) {
        return upO.lerp(up, partialTick);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !this.isInvulnerableTo(source) && this.getParent().hurt(source, amount);
    }

    /** Knockback and fire land on the mob, not on a segment that would ignore them. */
    @Override
    public void push(double x, double y, double z) {
        this.getParent().push(x, y, z);
    }

    @Override
    public void setSecondsOnFire(int seconds) {
        this.getParent().setSecondsOnFire(seconds);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return this.getParent().interact(player, hand);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Nullable
    @Override
    public ItemStack getPickResult() {
        return this.getParent().getPickResult();
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || this.getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return this.size;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
