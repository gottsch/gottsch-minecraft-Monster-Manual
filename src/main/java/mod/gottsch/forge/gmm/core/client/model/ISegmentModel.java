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

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * A model that can also draw the body behind its head, one segment at a time. The caller has already
 * moved the pose to the segment: the usual entity-model space, facing -z, with the ground at y 24.
 *
 * @author Mark Gottschling on 12/26/2026
 */
public interface ISegmentModel {
    /**
     * @param index           0 is the segment next to the head
     * @param count           how many segments there are; {@code count - 1} is the tail
     * @param limbSwing       walk cycle position
     * @param limbSwingAmount walk cycle strength, 0 to 1
     */
    void renderSegment(int index, int count, float limbSwing, float limbSwingAmount, float ageInTicks,
                       PoseStack pose, VertexConsumer buffer, int light, int overlay, float alpha);
}
