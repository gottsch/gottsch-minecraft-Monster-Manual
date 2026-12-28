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

import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;

/**
 * A mob with a breath weapon, driven by {@link mod.gottsch.forge.gmm.core.entity.ai.goal.BreathAttackGoal}.
 * The goal owns the cone, the timing and the recharge; the mob supplies what the breath <em>is</em>
 * (its particle, sound and damage type), what it does to whoever it catches, and who it spares.
 *
 * <p>{@link #isBreathing()} is synched, like {@link IChargingMob#isCharging()}, because the pose is a
 * client-side read.
 *
 * @author Mark Gottschling on 10/28/2026
 */
public interface IBreathingMob {

    /** Synched: is a breath in progress right now. */
    boolean isBreathing();

    /** Also called with false when it gives up before the breath began. */
    void setBreathing(boolean breathing);

    /** The breath comes out of its back end: it breathes with its back to the target. */
    default boolean breathesBackward() {
        return false;
    }

    /**
     * Asked every tick from when the breath is chosen until it says yes; then the aim is fixed and the
     * breath begins. A mob that has to turn or rear up first says no until it has, and moves itself.
     */
    default boolean readyToBreathe(LivingEntity target) {
        return true;
    }

    /** The particle streamed along the cone. */
    ParticleOptions getBreathParticle();

    /** How much faster than flame the particle is thrown, for one that falls or drags. Looks only. */
    default double getBreathParticleSpeed() {
        return 1.0D;
    }

    /** False for a breath the mob draws for itself. It then hurts the moment its front arrives. */
    default boolean hasBreathParticles() {
        return true;
    }

    /** How fast the front of the breath crosses the cone, in blocks a tick. */
    default double getBreathFrontSpeed() {
        return 0.5D;
    }

    /**
     * The aim is fixed and the breath begins; called just before {@link #setBreathing}.
     *
     * @param aim      unit vector down the middle of the cone
     * @param range    cone length, in blocks
     * @param angle    half-angle of the cone, in degrees
     * @param crossing ticks the front takes to reach the end
     */
    default void onBreathBegin(Vec3 aim, double range, double angle, int crossing) {
    }

    /** Every tick of the breath, server side: its front has moved from {@code from} to {@code to} blocks from the mouth. */
    default void onBreathAdvance(ServerLevel level, Vec3 mouth, Vec3 aim, double from, double to, double cosAngle) {
    }

    /** Played once as the breath starts. */
    SoundEvent getBreathSound();

    /** The damage type each victim is hurt with (see {@code GMMDamageTypes}). */
    ResourceKey<DamageType> getBreathDamageType();

    /**
     * Called once per victim per breath, after the breath damage landed. A breath that does no
     * damage calls it for everyone caught who is not behind a shield.
     */
    void onBreathHit(LivingEntity target);

    /** Whoever this returns true for is never caught in the breath (pack mates, the owner). */
    boolean isBreathAlly(LivingEntity entity);
}
