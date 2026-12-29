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

import mod.gottsch.forge.gmm.core.entity.monster.spider.CryptSpiderling;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/**
 * @author Mark Gottschling on 12/28/2026
 */
public class CryptSpiderlingRenderer<T extends CryptSpiderling> extends CryptSpiderRenderer<T> {
    private static final float SCALE = 0.4F;

    public CryptSpiderlingRenderer(EntityRendererProvider.Context context) {
        super(context, SCALE);
    }
}
