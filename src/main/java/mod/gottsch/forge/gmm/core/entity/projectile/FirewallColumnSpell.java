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
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * One column of a Firewall: a row of flames that sweeps along the ground toward the target, with one
 * gap in it, never straight ahead of the target. Go through the gap or round the end.
 *
 * <p>Each column follows the ground, up and down a block at a time, and burns whoever it passes
 * through. A column that meets a wall, a tree or anything else over a block high bursts against it and
 * is gone, while the rest of the row goes on. Water and a long drop put it out.
 *
 * <p>Consumers cast the whole row with {@link #cast}: its shape belongs to the spell. Uses
 * {@code gmm:firewall_spell}, which is fire damage. {@code gmm:mob_config} keys, under this projectile's
 * own type id: {@code damage} (4), {@code fireSeconds} (3),
 * {@code burstDamage} (2), {@code burstRadius} (1.5), {@code columns} (9, the gap included),
 * {@code gap} (2 columns), {@code columnHeight} (2.5), {@code wallRange} (16 blocks), {@code speed} (0.35
 * blocks a tick).
 *
 * @author Mark Gottschling on 7/7/2026
 */
public class FirewallColumnSpell extends StraightSpell implements ItemSupplier {
    /** The color a caster's hand glows for this spell. */
    public static final int COLOR = 0xE02A12;

    private static final double SPACING = 1.0D;
    /** How far ahead of its caster the row starts. */
    private static final double START = 1.5D;
    private static final double HALF_WIDTH = 0.4D;
    private static final int MAX_DROP = 3;
    /** Narrower than a mage, so that a corridor a mage fits in lets a column through. */
    private static final double PROBE = 0.25D;
    /** Anything it can step onto is lower than this. */
    private static final double STEP = 1.01D;

    public FirewallColumnSpell(EntityType<FirewallColumnSpell> entityType, Level level) {
        super(entityType, level);
    }

    /** Cast the whole row at {@code target}. */
    public static void cast(EntityType<FirewallColumnSpell> type, LivingEntity caster, LivingEntity target) {
        Level level = caster.level();
        MobConfig config = MobConfigHelper.get(level, EntityType.getKey(type));
        int columns = (int) config.number("columns", 9);
        int gapWidth = (int) config.number("gap", 2);
        int gapStart = pickGap(columns, gapWidth, caster.getRandom());

        Vec3 forward = new Vec3(target.getX() - caster.getX(), 0.0D, target.getZ() - caster.getZ());
        forward = forward.lengthSqr() < 1.0E-6D ? Vec3.directionFromRotation(0.0F, caster.getYRot()) : forward.normalize();
        Vec3 side = new Vec3(-forward.z, 0.0D, forward.x);
        for (int i = 0; i < columns; i++) {
            if (i >= gapStart && i < gapStart + gapWidth) {
                continue;
            }
            Vec3 spot = caster.position().add(forward.scale(START)).add(side.scale((i - (columns - 1) / 2.0D) * SPACING));
            Vec3 chest = new Vec3(spot.x, caster.getY() + 1.0D, spot.z);
            // not on the far side of a wall from its caster
            if (level.clip(new ClipContext(caster.getEyePosition(), chest, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, caster)).getType() != HitResult.Type.MISS) {
                continue;
            }
            double ground = groundAt(level, spot.x, caster.getY(), spot.z);
            if (!Double.isNaN(ground) && !hitsWall(level, spot.x, ground, spot.z)) {
                FirewallColumnSpell column = new FirewallColumnSpell(type, level);
                column.init(caster, spot.x, ground, spot.z, forward.x, 0.0D, forward.z);
                level.addFreshEntity(column);
            }
        }
        caster.playSound(SoundEvents.FIRECHARGE_USE, 1.0F, 0.6F);
    }

    /** The first column of the gap: inside the row, and clear of its middle, which is where the target is. */
    private static int pickGap(int columns, int width, RandomSource random) {
        List<Integer> starts = new ArrayList<>();
        double middle = (columns - 1) / 2.0D;
        for (int start = 1; width > 0 && start + width < columns; start++) {
            if (middle < start - 0.5D || middle > start + width - 0.5D) {
                starts.add(start);
            }
        }
        return starts.isEmpty() ? columns : starts.get(random.nextInt(starts.size()));
    }

    /**
     * The top of the ground at x, z for something standing at y: at most a block up, or {@link #MAX_DROP}
     * down. NaN if there is a wall there, water, or nothing to stand on.
     */
    private static double groundAt(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        pos.set(BlockPos.containing(x, y + 0.01D, z));
        if (!shape(level, pos).isEmpty()) {
            double top = pos.getY() + shape(level, pos).max(Direction.Axis.Y);
            return shape(level, pos.above()).isEmpty() ? top : Double.NaN;
        }
        for (int i = 0; i <= MAX_DROP; i++) {
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return Double.NaN;
            }
            pos.move(Direction.DOWN);
            VoxelShape floor = shape(level, pos);
            if (!floor.isEmpty()) {
                return pos.getY() + floor.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /** Is there something too tall to step onto, for a column standing at y? */
    private static boolean hitsWall(Level level, double x, double y, double z) {
        return level.getBlockCollisions(null, new AABB(x - PROBE, y + STEP, z - PROBE, x + PROBE, y + 1.9D, z + PROBE)).iterator().hasNext();
    }

    private static VoxelShape shape(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos);
    }

    /** Level, whatever the slope to the target. */
    @Override
    protected void setHeading(Vec3 direction) {
        super.setHeading(new Vec3(direction.x, 0.0D, direction.z));
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 0.35D);
    }

    @Override
    protected int getLifetime() {
        return (int) (MobConfigHelper.get(this).number("wallRange", 16.0D) / Math.max(0.01D, getSpeed()));
    }

    public double getColumnHeight() {
        return MobConfigHelper.get(this).number("columnHeight", 2.5D);
    }

    @Override
    protected void fly() {
        Vec3 next = this.position().add(this.getDeltaMovement());
        double ground = groundAt(this.level(), next.x, this.getY(), next.z);
        boolean wall = hitsWall(this.level(), next.x, Double.isNaN(ground) ? this.getY() : ground, next.z);
        if (wall || Double.isNaN(ground)) {
            if (this.level() instanceof ServerLevel serverLevel) {
                if (wall) {
                    burst(serverLevel);
                }
                this.discard();
            }
            return;
        }
        this.setPos(next.x, ground, next.z);
        double height = getColumnHeight();
        if (this.level().isClientSide) {
            this.level().addParticle(getTrailParticle(), this.getX() + (this.random.nextDouble() - 0.5D) * 0.8D,
                    ground + this.random.nextDouble() * height, this.getZ() + (this.random.nextDouble() - 0.5D) * 0.8D, 0.0D, 0.04D, 0.0D);
            return;
        }
        if (this.tickCount % 10 == 1) {
            this.playSound(SoundEvents.FIRE_AMBIENT, 0.6F, 1.0F);
        }
        burn(new AABB(next.x - HALF_WIDTH, ground, next.z - HALF_WIDTH, next.x + HALF_WIDTH, ground + height, next.z + HALF_WIDTH),
                MobConfigHelper.get(this).number("damage", 4.0D), victim -> true);
    }

    /** Blows up against a wall. It breaks nothing, and whoever is behind the wall is safe. */
    private void burst(ServerLevel level) {
        MobConfig config = MobConfigHelper.get(this);
        Vec3 middle = this.position().add(0.0D, 1.0D, 0.0D);
        level.sendParticles(ParticleTypes.EXPLOSION, middle.x, middle.y, middle.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        level.sendParticles(ParticleTypes.FLAME, middle.x, middle.y, middle.z, 25, 0.2D, 0.6D, 0.2D, 0.08D);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, middle.x, middle.y, middle.z, 8, 0.2D, 0.6D, 0.2D, 0.02D);
        // quiet, because a whole row may meet a wall at once
        this.playSound(SoundEvents.GENERIC_EXPLODE, 0.5F, 1.5F);
        burn(new AABB(middle, middle).inflate(config.number("burstRadius", 1.5D)), config.number("burstDamage", 2.0D),
                victim -> level.clip(new ClipContext(middle, victim.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS);
    }

    private void burn(AABB box, double damage, Predicate<LivingEntity> reaches) {
        if (damage <= 0.0D) {
            return;
        }
        MobConfig config = MobConfigHelper.get(this);
        DamageSource source = GMMDamageTypes.source(this.level(), GMMDamageTypes.FIREWALL_SPELL, this, this.getOwner());
        int fireSeconds = (int) config.number("fireSeconds", 3);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                entity -> entity.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !spares(entity) && reaches.test(entity))) {
            if (victim.hurt(source, (float) damage) && fireSeconds > 0) {
                victim.setSecondsOnFire(fireSeconds);
            }
        }
    }

    /** A wall of fire cannot be knocked back. */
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
        return ParticleTypes.FLAME;
    }

    /** Only for a consumer that still draws it as an item; {@code FirewallColumnRenderer} draws flames. */
    @Override
    public ItemStack getItem() {
        return new ItemStack(Items.FIRE_CHARGE);
    }
}
