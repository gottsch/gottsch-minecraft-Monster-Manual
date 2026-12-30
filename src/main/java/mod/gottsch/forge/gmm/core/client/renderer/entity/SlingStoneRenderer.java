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
package mod.gottsch.forge.gmm.core.client.renderer.entity;

import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * Draws a slung stone: the {@link RockRenderer}'s stone, at pebble size.
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class SlingStoneRenderer extends RockRenderer {
    private static final float SCALE = 0.7F;

    public SlingStoneRenderer(EntityRendererProvider.Context context) {
        super(context, SCALE);
    }
}
