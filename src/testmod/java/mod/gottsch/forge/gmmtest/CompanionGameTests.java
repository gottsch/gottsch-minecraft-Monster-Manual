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
package mod.gottsch.forge.gmmtest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

/**
 * Headless checks that companions find room on uneven ground: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/27/2026
 */
@GameTestHolder(GMMTest.MOD_ID)
@PrefixGameTestTemplate(false)
public class CompanionGameTests {
    private static final String FLOOR = "floor";
    private static final int MIDDLE = 6;

    /** The leader stands on a mound, with no ground at its own height for anyone else. */
    @GameTest(template = FLOOR)
    public static void companionsStandBelowTheirLeader(GameTestHelper helper) {
        helper.setBlock(new BlockPos(MIDDLE, 2, MIDDLE), Blocks.STONE);
        assertGroup(helper, GMMTest.KOBOLD.get(), 3);
        assertGroup(helper, GMMTest.DIRE_WOLF.get(), 3);
        helper.succeed();
    }

    /** The leader stands in a dip, and everything around it is a block higher. */
    @GameTest(template = FLOOR)
    public static void companionsStandAboveTheirLeader(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                if (x != MIDDLE || z != MIDDLE) {
                    helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
                }
            }
        }
        assertGroup(helper, GMMTest.KOBOLD.get(), 2);
        helper.succeed();
    }

    /** A real slope: a step up every other block. Everyone who comes has solid ground and headroom. */
    @GameTest(template = FLOOR)
    public static void companionsStandOnASlope(GameTestHelper helper) {
        for (int x = 0; x <= 12; x++) {
            for (int z = 0; z <= 12; z++) {
                for (int y = 2; y < 2 + slope(x); y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        for (int i = 0; i < 10; i++) {
            assertGroup(helper, GMMTest.KOBOLD.get(), 2 + slope(MIDDLE));
        }
        helper.succeed();
    }

    /** Looking up and down must not put anyone on the far side of a wall. */
    @GameTest(template = FLOOR)
    public static void companionsAreNotPutBehindWalls(GameTestHelper helper) {
        for (int x = MIDDLE - 1; x <= MIDDLE + 1; x++) {
            for (int z = MIDDLE - 1; z <= MIDDLE + 1; z++) {
                boolean middle = x == MIDDLE && z == MIDDLE;
                for (int y = 2; y <= 5; y++) {
                    // a closed cell whose floor is a block above the ground outside
                    if (!middle || y == 2 || y == 5) {
                        helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                    }
                }
            }
        }
        int count = spawnGroup(helper, GMMTest.KOBOLD.get(), 3);
        helper.killAllEntities();
        helper.assertTrue(count == 1, count - 1 + " were put outside the cell");
        helper.succeed();
    }

    private static int slope(int x) {
        return Math.min(x / 3, 3);
    }

    private static void assertGroup(GameTestHelper helper, EntityType<? extends Mob> type, int feetY) {
        int count = spawnGroup(helper, type, feetY);
        for (Mob mob : around(helper, type)) {
            helper.assertTrue(helper.getLevel().noCollision(mob), mob + " is stuck in a block");
            helper.assertTrue(!helper.getLevel().noCollision(mob, mob.getBoundingBox().move(0.0D, -0.1D, 0.0D)), mob + " is in mid-air");
        }
        helper.killAllEntities();
        helper.assertTrue(count >= 2, type.getDescriptionId() + " came alone");
    }

    private static int spawnGroup(GameTestHelper helper, EntityType<? extends Mob> type, int feetY) {
        GMMTest.spawnNaturally(helper.getLevel(), type, helper.absoluteVec(new Vec3(MIDDLE + 0.5D, feetY, MIDDLE + 0.5D)));
        return around(helper, type).size();
    }

    private static List<? extends Mob> around(GameTestHelper helper, EntityType<? extends Mob> type) {
        return helper.getLevel().getEntities(type, new AABB(helper.absolutePos(new BlockPos(MIDDLE, 3, MIDDLE))).inflate(6.0D),
                mob -> !mob.isRemoved());
    }
}
