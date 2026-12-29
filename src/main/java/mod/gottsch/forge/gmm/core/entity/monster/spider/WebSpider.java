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
package mod.gottsch.forge.gmm.core.entity.monster.spider;

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.ai.goal.ThrowProjectileGoal;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * An orb weaver that spits webs. It stops, tips its abdomen up over its back, and lobs a glob that spreads
 * into a {@code WebSnare} where it lands; then it comes for whoever is wading through it. It does not spit
 * at someone already caught.
 *
 * <p>{@code gmm:mob_config} keys: {@code webRange} (12), {@code webMinRange} (3), {@code webWindup} (20 ticks),
 * {@code webCooldown} (100 ticks). The web's own are on {@code WebSnare}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WebSpider extends GMMSpider {
    /** Narrow enough for a one-block doorway. */
    public static final float WIDTH = 0.95F;
    public static final float HEIGHT = 0.9F;

    private static final EntityDataAccessor<Boolean> SPITTING = SynchedEntityData.defineId(WebSpider.class, EntityDataSerializers.BOOLEAN);
    private static final float TILT_SPEED = 0.1F;

    /** Consumer-supplied: throws the glob, usually {@code WebGlob.spit}. Without it the spider only bites. */
    public static ThrowProjectileGoal.ProjectileLauncher webLauncher;

    private float tilt;
    private float tiltO;

    public WebSpider(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 18.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.29D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(SPITTING, false);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(3, new SpitWebGoal());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.tiltO = this.tilt;
            this.tilt = Mth.approach(this.tilt, this.entityData.get(SPITTING) ? 1.0F : 0.0F, TILT_SPEED);
        }
    }

    /** How far its abdomen is tipped up to spit, from 0 to 1. Client only. */
    public float getSpitTilt(float partialTick) {
        return Mth.lerp(partialTick, this.tiltO, this.tilt);
    }

    /** Stand, take aim, spit once. */
    private class SpitWebGoal extends Goal {
        private int windup;
        private int readyAt;

        SpitWebGoal() {
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (webLauncher == null || target == null || !target.isAlive() || tickCount < this.readyAt
                    || !onGround() || target.hasEffect(GMMMobEffects.WEBBED.get())) {
                return false;
            }
            double distance = distanceTo(target);
            return distance >= number("webMinRange", 3.0D) && distance <= number("webRange", 12.0D)
                    && getSensing().hasLineOfSight(target);
        }

        @Override
        public boolean canContinueToUse() {
            return this.windup > 0 && getTarget() != null && getTarget().isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            this.windup = Math.max(1, (int) number("webWindup", 20.0D));
            getNavigation().stop();
            entityData.set(SPITTING, true);
            playSound(SoundEvents.SPIDER_AMBIENT, 0.8F, 1.5F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (--this.windup <= 0 && getSensing().hasLineOfSight(target)) {
                // over its back, from the tip of the abdomen
                Vec3 from = position().add(0.0D, getBbHeight() + 0.25D, 0.0D);
                webLauncher.launch(WebSpider.this, target, from.x, from.y, from.z);
            }
        }

        @Override
        public void stop() {
            this.windup = 0;
            this.readyAt = tickCount + (int) number("webCooldown", 100.0D);
            entityData.set(SPITTING, false);
        }

        private double number(String key, double fallback) {
            return MobConfigHelper.get(WebSpider.this).number(key, fallback);
        }
    }
}
