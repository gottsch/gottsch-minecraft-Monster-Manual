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
 * One arm, down to its fingers, for a caster whose hands show.
 *
 * @author Mark Gottschling on 12/29/2026
 */
class FingeredArm {
    private static final int FINGERS = 3;

    final ModelPart arm;
    final ModelPart forearm;
    final ModelPart hand;
    private final ModelPart thumb;
    private final ModelPart[] fingers = new ModelPart[FINGERS];
    private final float side;

    FingeredArm(ModelPart body, String prefix, float side) {
        this.arm = body.getChild(prefix + "arm");
        this.forearm = this.arm.getChild(prefix + "forearm");
        this.hand = this.forearm.getChild(prefix + "hand");
        this.thumb = this.hand.getChild(prefix + "thumb");
        for (int i = 0; i < FINGERS; i++) {
            this.fingers[i] = this.hand.getChild(prefix + "finger_" + i);
        }
        this.side = side;
    }

    /** The arm alone, for a hand that is modelled closed. */
    void swing(float swing, float age) {
        this.arm.xRot += swing;
        this.arm.zRot -= (Mth.cos(age * 0.09F) * 0.04F + 0.04F) * this.side;
    }

    void pose(float swing, float age, boolean holding) {
        swing(swing, age);
        for (int i = 0; i < FINGERS; i++) {
            this.fingers[i].zRot += (holding ? 0.85F : Mth.sin(age * 0.08F + i * 0.7F) * 0.08F) * this.side;
        }
        if (holding) {
            this.thumb.zRot += 0.5F * this.side;
        }
    }

    /** Straight out along the line of sight, the fingers and thumb spread wide. */
    void reach(float amount, float pitch, float yaw, float age) {
        turn(this.arm, amount, pitch - Mth.HALF_PI + Mth.sin(age * 0.3F) * 0.03F, yaw, 0.0F);
        turn(this.forearm, amount, 0.0F, 0.0F, 0.0F);
        turn(this.hand, amount, 0.0F, 0.0F, 0.0F);
        for (int i = 0; i < FINGERS; i++) {
            turn(this.fingers[i], amount, (i - (FINGERS - 1) / 2.0F) * 0.42F, 0.0F, -0.12F * this.side);
        }
        turn(this.thumb, amount, -1.05F, 0.0F, 0.1F * this.side);
    }

    private static void turn(ModelPart part, float amount, float x, float y, float z) {
        part.xRot = Mth.lerp(amount, part.xRot, x);
        part.yRot = Mth.lerp(amount, part.yRot, y);
        part.zRot = Mth.lerp(amount, part.zRot, z);
    }
}
