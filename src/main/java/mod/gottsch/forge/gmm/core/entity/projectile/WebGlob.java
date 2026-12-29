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
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A ball of wet silk, lobbed. It does no damage: it spreads into a {@link WebSnare} on the floor where it
 * lands, or under whoever it hits. Drawn in 3D by {@code WebGlobRenderer}.
 *
 * <p>{@code gmm:mob_config} key, under this projectile's own type id: {@code speed} (0.6 blocks a tick,
 * along the ground).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WebGlob extends Rock {
    private static final double DROP = 4.0D;

    /** What it becomes. Not saved: a glob that was unloaded in flight comes to nothing. */
    @Nullable
    private EntityType<? extends WebSnare> webType;

    public WebGlob(EntityType<? extends WebGlob> entityType, Level level) {
        super(entityType, level);
    }

    /** Lob one from the given point to the feet of {@code target}, where it is now. */
    public static void spit(EntityType<? extends WebGlob> type, EntityType<? extends WebSnare> webType,
                            LivingEntity shooter, LivingEntity target, double x, double y, double z) {
        WebGlob glob = new WebGlob(type, shooter.level());
        glob.webType = webType;
        glob.setPos(x, y, z);
        glob.lobTo(shooter, target.getX(), target.getY(0.2D), target.getZ(), MobConfigHelper.get(glob).number("speed", 0.6D));
        shooter.level().addFreshEntity(glob);
        shooter.playSound(SoundEvents.LLAMA_SPIT, 1.0F, 0.8F + shooter.getRandom().nextFloat() * 0.2F);
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return super.canHitEntity(entity) && !spares(entity) && !(entity instanceof WebSnare)
                && !entity.getType().is(GMMTags.EntityTypes.WEB_IMMUNE);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        // it only tangles
    }

    @Override
    protected void onHit(HitResult result) {
        if (!this.level().isClientSide && this.webType != null) {
            Vec3 at = result.getLocation();
            if (result instanceof EntityHitResult hit) {
                at = hit.getEntity().position();
            } else if (result instanceof BlockHitResult hit) {
                at = at.add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.2D));
            }
            HitResult floor = this.level().clip(new ClipContext(at.add(0.0D, 0.1D, 0.0D), at.subtract(0.0D, DROP, 0.0D),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (floor.getType() == HitResult.Type.BLOCK) {
                WebSnare.spread(this.webType, this.level(), floor.getLocation(), this.getOwner());
            }
        }
        super.onHit(result);
    }
}
