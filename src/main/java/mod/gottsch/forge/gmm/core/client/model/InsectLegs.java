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
package mod.gottsch.forge.gmm.core.client.model;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The six-legged walk the insects share: three feet down while the other three swing. Looks for children
 * {@code right_leg_0..2} and {@code left_leg_0..2}, front to back, and poses them around their rest pose.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public class InsectLegs {
    private static final int PAIRS = 3;

    private final ModelPart[] right = new ModelPart[PAIRS];
    private final ModelPart[] left = new ModelPart[PAIRS];
    private final float stride;
    private final float lift;

    public InsectLegs(ModelPart body, float stride, float lift) {
        for (int i = 0; i < PAIRS; i++) {
            this.right[i] = body.getChild("right_leg_" + i);
            this.left[i] = body.getChild("left_leg_" + i);
        }
        this.stride = stride;
        this.lift = lift;
    }

    public void animate(float phase, float amount) {
        for (int i = 0; i < PAIRS; i++) {
            float step = phase + (i & 1) * Mth.PI;
            pose(this.right[i], step, amount, 1.0F);
            pose(this.left[i], step + Mth.PI, amount, -1.0F);
        }
    }

    private void pose(ModelPart leg, float phase, float amount, float side) {
        leg.yRot = leg.getInitialPose().yRot + Mth.sin(phase) * this.stride * amount * side;
        // lifted while it swings forward
        leg.zRot = leg.getInitialPose().zRot + Math.max(0.0F, -Mth.cos(phase)) * this.lift * amount * side;
    }
}
