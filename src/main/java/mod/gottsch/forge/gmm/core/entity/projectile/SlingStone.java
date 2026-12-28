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

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.HitResult;

/**
 * A pebble slung in a low arc: a small, quick {@link Rock} drawn as a 3D model by
 * {@code SlingStoneRenderer}. It passes through the slinger's allies.
 *
 * <p>{@code gmm:mob_config} keys, under this projectile's own type id: {@code damage} (2),
 * {@code speed} (0.8 blocks a tick, along the ground).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class SlingStone extends Rock {

    public SlingStone(EntityType<? extends SlingStone> entityType, Level level) {
        super(entityType, level);
    }

    /** Sling one from the given point at the middle of {@code target}, where it is now. */
    public static void sling(EntityType<? extends SlingStone> type, LivingEntity shooter, LivingEntity target,
                             double x, double y, double z) {
        SlingStone stone = new SlingStone(type, shooter.level());
        stone.setPos(x, y, z);
        stone.lobTo(shooter, target.getX(), target.getY(0.5D), target.getZ(), MobConfigHelper.get(stone).number("speed", 0.8D));
        shooter.level().addFreshEntity(stone);
        shooter.playSound(SoundEvents.SNOWBALL_THROW, 0.6F, 0.7F + shooter.getRandom().nextFloat() * 0.2F);
    }

    @Override
    protected float getDamage() {
        return (float) MobConfigHelper.get(this).number("damage", 2.0D);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !spares(entity);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (this.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()),
                    this.getX(), this.getY(), this.getZ(), 5, 0.05D, 0.05D, 0.05D, 0.0D);
            this.playSound(SoundEvents.STONE_HIT, 0.6F, 1.4F);
        }
    }
}
