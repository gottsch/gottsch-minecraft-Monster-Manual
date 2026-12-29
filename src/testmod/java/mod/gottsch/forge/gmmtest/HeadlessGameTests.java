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

import mod.gottsch.forge.gmm.core.entity.monster.Headless;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Checks of the Headless: {@code gradlew runTestGameTestServer}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@PrefixGameTestTemplate(false)
@GameTestHolder(GMMTest.MOD_ID)
public class HeadlessGameTests {

    /** Arms out in the open, the near one in along a wall, both in between two, and just before a doorway. */
    @GameTest(template = "floor")
    public static void headlessFoldsItsArmsWhereItIsTight(GameTestHelper helper) {
        Headless headless = helper.spawnWithNoFreeWill(GMMTest.HEADLESS.get(), new BlockPos(6, 2, 6));
        check(helper, headless, 0.0F, false, false);
        wall(helper, 7, 6);
        check(helper, headless, 0.0F, true, false);
        check(helper, headless, 180.0F, false, true);
        wall(helper, 5, 6);
        check(helper, headless, 0.0F, true, true);
        for (int x : new int[]{5, 7}) {
            helper.setBlock(new BlockPos(x, 2, 6), Blocks.AIR);
            helper.setBlock(new BlockPos(x, 3, 6), Blocks.AIR);
            wall(helper, x, 7);
        }
        check(helper, headless, 0.0F, true, true);
        check(helper, headless, 180.0F, false, false);
        helper.succeed();
    }

    private static void wall(GameTestHelper helper, int x, int z) {
        helper.setBlock(new BlockPos(x, 2, z), Blocks.STONE);
        helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
    }

    private static void check(GameTestHelper helper, Headless headless, float yaw, boolean left, boolean right) {
        headless.yBodyRot = yaw;
        boolean isLeft = headless.isArmCramped(HumanoidArm.LEFT);
        boolean isRight = headless.isArmCramped(HumanoidArm.RIGHT);
        helper.assertTrue(isLeft == left && isRight == right, "at " + yaw + " left " + isLeft + ", right " + isRight);
    }
}
