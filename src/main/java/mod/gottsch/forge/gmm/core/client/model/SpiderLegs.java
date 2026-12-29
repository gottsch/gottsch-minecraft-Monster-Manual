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
 * An eight-legged walk, neighbouring legs taking turns. Looks for children {@code right_hip_0..3} and
 * {@code left_hip_0..3}, front to back, which swing, each holding a {@code right_leg_n} or
 * {@code left_leg_n}, which lifts. Adds to the rest pose, so reset the parts first.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class SpiderLegs {
    private static final int PAIRS = 4;

    private final ModelPart[] rightHips = new ModelPart[PAIRS];
    private final ModelPart[] leftHips = new ModelPart[PAIRS];
    private final ModelPart[] rightLegs = new ModelPart[PAIRS];
    private final ModelPart[] leftLegs = new ModelPart[PAIRS];
    private final float stride;
    private final float lift;

    public SpiderLegs(ModelPart body, float stride, float lift) {
        for (int i = 0; i < PAIRS; i++) {
            this.rightHips[i] = body.getChild("right_hip_" + i);
            this.leftHips[i] = body.getChild("left_hip_" + i);
            this.rightLegs[i] = this.rightHips[i].getChild("right_leg_" + i);
            this.leftLegs[i] = this.leftHips[i].getChild("left_leg_" + i);
        }
        this.stride = stride;
        this.lift = lift;
    }

    public void animate(float phase, float amount) {
        for (int i = 0; i < PAIRS; i++) {
            float step = phase + (i & 1) * Mth.PI;
            pose(this.rightHips[i], this.rightLegs[i], step, amount, 1.0F);
            pose(this.leftHips[i], this.leftLegs[i], step + Mth.PI, amount, -1.0F);
        }
    }

    private void pose(ModelPart hip, ModelPart leg, float phase, float amount, float side) {
        hip.yRot += Mth.sin(phase) * this.stride * amount * side;
        // lifted while it swings forward
        leg.zRot += Math.max(0.0F, -Mth.cos(phase)) * this.lift * amount * side;
    }
}
