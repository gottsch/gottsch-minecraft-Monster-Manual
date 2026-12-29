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

import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A heavy tomb spider that arrives with its clutch: a few {@link Cocoon}s on the floor around it, each of
 * which hatches once. It lays them only when it first appears, and never wraps anyone up.
 *
 * <p>{@code gmm:mob_config} keys: {@code cocoons} (flag, true), {@code cocoonMin} (2), {@code cocoonMax} (3).
 * The hatching is configured on {@link Cocoon}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class CryptSpider extends GMMSpider {
    /** Narrow enough for a one-block doorway. */
    public static final float WIDTH = 0.95F;
    public static final float HEIGHT = 0.9F;

    private static final String CLUTCH_TAG = "clutchDue";
    private static final int ATTEMPTS = 24;
    private static final int[] HEIGHTS = {0, 1, -1};

    /** Consumer-supplied. Without it the spider comes alone. */
    public static EntityType<? extends Cocoon> cocoonType;

    private boolean clutchDue;

    public CryptSpider(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
        this.xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.ARMOR, 4.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 20.0D);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
                                        @Nullable SpawnGroupData groupData, @Nullable CompoundTag tag) {
        // laid on its first tick, when it is in the world for certain; one that is conjured comes alone
        this.clutchDue = spawnType != MobSpawnType.MOB_SUMMONED && spawnType != MobSpawnType.CONVERSION;
        return super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.clutchDue && !this.level().isClientSide) {
            this.clutchDue = false;
            layClutch();
        }
    }

    private void layClutch() {
        MobConfig config = MobConfigHelper.get(this);
        if (cocoonType == null || !config.flag("cocoons", true)) {
            return;
        }
        int min = (int) config.number("cocoonMin", 2.0D);
        int left = min + this.random.nextInt(Math.max(0, (int) config.number("cocoonMax", 3.0D) - min) + 1);
        for (int attempt = 0; attempt < ATTEMPTS && left > 0; attempt++) {
            double angle = this.random.nextDouble() * Math.PI * 2.0D;
            double radius = 1.5D + this.random.nextDouble() * 1.5D;
            BlockPos column = BlockPos.containing(this.getX() + Math.cos(angle) * radius, this.getY() + 0.1D, this.getZ() + Math.sin(angle) * radius);
            for (int height : HEIGHTS) {
                if (layAt(column.above(height))) {
                    left--;
                    break;
                }
            }
        }
    }

    /**
     * On solid floor, with room, and in its sight, so that none ends up in the next room. Not among plants
     * either: whoever breaks the clutch in time should not be caught out by one that could not be seen.
     */
    private boolean layAt(BlockPos pos) {
        Vec3 at = Vec3.atBottomCenterOf(pos);
        AABB space = cocoonType.getAABB(at.x, at.y, at.z);
        if (!this.level().getBlockState(pos.below()).isFaceSturdy(this.level(), pos.below(), Direction.UP)
                || !this.level().getBlockState(pos).isAir() || !this.level().noCollision(space)
                || !this.level().getEntitiesOfClass(Cocoon.class, space.inflate(0.5D)).isEmpty()
                || this.level().clip(new ClipContext(this.getEyePosition(), space.getCenter(), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) {
            return false;
        }
        Cocoon cocoon = cocoonType.create(this.level());
        cocoon.moveTo(at.x, at.y, at.z, this.random.nextFloat() * 360.0F, 0.0F);
        cocoon.yBodyRot = cocoon.yHeadRot = cocoon.getYRot();
        return this.level().addFreshEntity(cocoon);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean(CLUTCH_TAG, this.clutchDue);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.clutchDue = tag.getBoolean(CLUTCH_TAG);
    }
}
