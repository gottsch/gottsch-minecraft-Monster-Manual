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
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Mummy Lord's bandage, thrown out in a straight line from his hand. It drags whoever it catches to his feet. It is
 * fixed as it leaves, so a step to the side beats it, and it does not get past a raised shield.
 *
 * @author Mark Gottschling on 12/29/2026
 */
public class GraspingWrapSpell extends StraightSpell {
    /** The color of the charge for this spell: old linen. */
    public static final int COLOR = 0xE8D8A8;

    /** Closer than this there is nothing to drag. */
    private static final double MIN_DISTANCE = 4.0D;
    private static final double MAX_PULL = 1.7D;

    public GraspingWrapSpell(EntityType<GraspingWrapSpell> entityType, Level level) {
        super(entityType, level);
    }

    /** For a caster's pool. Cast only at a target far enough off, and within reach. */
    public static CastSpellGoal.SpellLauncher launcher(EntityType<GraspingWrapSpell> type) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                launch(new GraspingWrapSpell(type, caster.level()), caster, target);
                caster.playSound(SoundEvents.FISHING_BOBBER_THROW, 1.5F, 0.5F);
            }

            @Override
            public int chargeColor() {
                return COLOR;
            }

            @Override
            public boolean canCast(Mob caster, LivingEntity target) {
                MobConfig config = MobConfigHelper.get(caster.level(), EntityType.getKey(type));
                double distance = caster.distanceTo(target);
                return distance >= MIN_DISTANCE && distance <= config.number("speed", 0.9D) * config.number("lifetime", 14);
            }
        };
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.9D);
    }

    @Override
    protected int getLifetime() {
        return (int) MobConfigHelper.get(this).number("lifetime", 14);
    }

    /** It hangs from a hand: with nobody to hold it, it is gone. */
    @Override
    public void tick() {
        if (!this.level().isClientSide && !(this.getOwner() instanceof LivingEntity owner && owner.isAlive())) {
            this.discard();
            return;
        }
        super.tick();
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        Entity victim = hitResult.getEntity();
        Entity owner = this.getOwner();
        if (this.level().isClientSide || owner == null) {
            return;
        }
        MobConfig config = MobConfigHelper.get(this);
        if (victim.hurt(GMMDamageTypes.source(this.level(), GMMDamageTypes.GRASPING_WRAP, this, owner), (float) config.number("damage", 4.0D))) {
            drag(victim, owner, config.number("pull", 0.2D));
        }
    }

    private static void drag(Entity victim, Entity owner, double pull) {
        Vec3 way = owner.position().subtract(victim.position());
        double held = victim instanceof LivingEntity living ? living.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) : 0.0D;
        double speed = Math.min(MAX_PULL, way.horizontalDistance() * pull) * (1.0D - held);
        if (speed <= 0.0D) {
            return;
        }
        Vec3 along = way.multiply(1.0D, 0.0D, 1.0D).normalize().scale(speed);
        victim.setDeltaMovement(along.x, 0.3D * (1.0D - held), along.z);
        victim.hurtMarked = true;
        victim.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 1.5F, 0.6F);
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (!this.level().isClientSide) {
            this.playSound(SoundEvents.WOOL_HIT, 1.0F, 0.7F);
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.WHITE_ASH;
    }
}
