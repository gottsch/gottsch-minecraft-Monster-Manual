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
package mod.gottsch.forge.gmm.core.entity.ai.goal;

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.util.BlinkUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

/**
 * Vanishes and reappears out of reach when its target gets too close. It takes one tick and no goal
 * flags, so it never holds up whatever else the mob is doing.
 *
 * <p>{@code gmm:mob_config}: {@code blink} (flag, true), {@code blinkRange} (8 blocks),
 * {@code blinkTrigger} (4 blocks: how close is too close), {@code blinkCooldown} (160 ticks).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class BlinkAwayGoal extends Goal {
    private static final double MIN_GAIN = 3.0D;
    /** With nowhere to land it looks again this many ticks later. */
    private static final int NO_SPOT_DELAY = 20;
    private static final int DEFAULT_COOLDOWN = 160;

    private final PathfinderMob mob;
    private final int rgb;
    private final BooleanSupplier ready;
    private final int defaultCooldown;
    private int nextBlinkTick;

    /**
     * @param rgb   the color of the puffs
     * @param ready asked first; false holds the blink back
     */
    public BlinkAwayGoal(PathfinderMob mob, int rgb, BooleanSupplier ready) {
        this(mob, rgb, ready, DEFAULT_COOLDOWN);
    }

    /** @param defaultCooldown the wait when {@code blinkCooldown} is not set */
    public BlinkAwayGoal(PathfinderMob mob, int rgb, BooleanSupplier ready, int defaultCooldown) {
        this.defaultCooldown = defaultCooldown;
        this.mob = mob;
        this.rgb = rgb;
        this.ready = ready;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = this.mob.getTarget();
        if (target == null || !target.isAlive() || this.mob.tickCount < this.nextBlinkTick
                || this.mob.isPassenger() || this.mob.isLeashed() || !this.ready.getAsBoolean()) {
            return false;
        }
        MobConfig config = MobConfigHelper.get(this.mob);
        double trigger = config.number("blinkTrigger", 4.0D);
        return config.flag("blink", true) && this.mob.distanceToSqr(target) <= trigger * trigger;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        LivingEntity target = this.mob.getTarget();
        MobConfig config = MobConfigHelper.get(this.mob);
        Vec3 spot = target == null ? null
                : BlinkUtil.findSpotAwayFrom(this.mob, target.position(), MIN_GAIN, config.number("blinkRange", 8.0D));
        boolean blinked = spot != null && BlinkUtil.blink(this.mob, spot, this.rgb);
        this.nextBlinkTick = this.mob.tickCount + (blinked ? (int) config.number("blinkCooldown", this.defaultCooldown) : NO_SPOT_DELAY);
    }
}
