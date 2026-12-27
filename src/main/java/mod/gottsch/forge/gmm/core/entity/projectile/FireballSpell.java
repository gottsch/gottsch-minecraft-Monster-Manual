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
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;
import org.jetbrains.annotations.Nullable;

/**
 * D&amp;D's Fireball: a slow, bright ball that bursts on whatever it meets, burning everyone close to
 * the burst and setting them alight. The further from the burst, the less it hurts. Cover from the
 * burst is cover, and a raised shield stops it. Hit it in flight and it goes back.
 *
 * <p>It never breaks blocks. It leaves a few fires behind where {@code mobGriefing} allows.
 *
 * <p>Cast with {@link #cast}. Uses {@code gmm:fireball_spell}, which is fire damage. {@code gmm:mob_config}
 * keys, under this projectile's own type id: {@code damage} (8), {@code edgeDamage} (0.4 of that, at the
 * rim), {@code radius} (2.5), {@code fireSeconds} (4), {@code speed} (0.45 blocks a tick),
 * {@code lifetime} (100 ticks), {@code lightFires} (flag, true).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FireballSpell extends StraightSpell {
    /** The color a caster's hand glows for this spell. */
    public static final int COLOR = 0xFF8A1E;

    private static final float FIRE_CHANCE = 0.25F;

    public FireballSpell(EntityType<FireballSpell> entityType, Level level) {
        super(entityType, level);
    }

    public static void cast(EntityType<FireballSpell> type, LivingEntity caster, LivingEntity target) {
        FireballSpell ball = new FireballSpell(type, caster.level());
        launch(ball, caster, target);
        ball.playSound(SoundEvents.BLAZE_SHOOT, 1.0F, 0.7F);
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.45D);
    }

    @Override
    protected int getLifetime() {
        return (int) MobConfigHelper.get(this).number("lifetime", 100);
    }

    @Override
    protected void fly() {
        super.fly();
        if (this.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(ParticleTypes.FLAME, this.getRandomX(0.6D), this.getRandomY(), this.getRandomZ(0.6D), 0.0D, 0.01D, 0.0D);
            }
        }
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel serverLevel) {
            // in front of whoever it hit, not inside, or a shield could not tell where it came from;
            // a block hit is on the face, so step off it
            if (hitResult instanceof EntityHitResult entityHit) {
                burst(serverLevel, this.position(), entityHit.getEntity());
            } else {
                burst(serverLevel, hitResult.getLocation().subtract(getHeading().scale(0.25D)), null);
            }
        }
    }

    @Override
    protected void expire() {
        burst((ServerLevel) this.level(), this.position(), null);
    }

    private void burst(ServerLevel level, Vec3 center, @Nullable Entity struck) {
        MobConfig config = MobConfigHelper.get(this);
        double radius = config.number("radius", 2.5D);
        double damage = config.number("damage", 8.0D);
        double edge = config.number("edgeDamage", 0.4D);
        int fireSeconds = (int) config.number("fireSeconds", 4);
        this.setPos(center);
        DamageSource source = GMMDamageTypes.source(level, GMMDamageTypes.FIREBALL_SPELL, this, this.getOwner());
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                entity -> entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !spares(entity))) {
            // a direct hit always does it all; for the rest, to the nearest part of them
            double distance = victim == struck ? 0.0D : Math.sqrt(victim.getBoundingBox().distanceToSqr(center));
            if (distance > radius || victim != struck && !reaches(level, center, victim)) {
                continue;
            }
            if (victim.hurt(source, (float) (damage * (1.0D - (1.0D - edge) * distance / radius))) && fireSeconds > 0) {
                victim.setSecondsOnFire(fireSeconds);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, radius * 0.25D, radius * 0.2D, radius * 0.25D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, center.x, center.y, center.z, 70, radius * 0.3D, radius * 0.25D, radius * 0.3D, 0.08D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 20, radius * 0.3D, radius * 0.25D, radius * 0.3D, 0.03D);
        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 1.3F);
        if (config.flag("lightFires", true) && ForgeEventFactory.getMobGriefingEvent(level, this.getOwner())) {
            lightFires(level, BlockPos.containing(center));
        }
        this.discard();
    }

    private boolean reaches(ServerLevel level, Vec3 center, LivingEntity victim) {
        return clear(level, center, victim.getBoundingBox().getCenter()) || clear(level, center, victim.getEyePosition());
    }

    private boolean clear(ServerLevel level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private void lightFires(ServerLevel level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (this.random.nextFloat() < FIRE_CHANCE && level.isEmptyBlock(pos)
                    && level.getBlockState(pos.below()).isSolidRender(level, pos.below())) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return ParticleTypes.LARGE_SMOKE;
    }
}
