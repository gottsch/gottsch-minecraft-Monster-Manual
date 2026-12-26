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

import mod.gottsch.forge.gmm.core.client.model.CanineModel;
import mod.gottsch.forge.gmm.core.client.model.GiantCentipedeModel;
import mod.gottsch.forge.gmm.core.client.model.HellhoundModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DireWolfRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GiantCentipedeRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.HellhoundRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WinterWolfRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client wiring for the test mod: the model layers and renderers of its mobs.
 *
 * @author Mark Gottschling on 12/25/2026
 */
@Mod.EventBusSubscriber(modid = GMMTest.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class GMMTestClient {

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CanineModel.LAYER_LOCATION, CanineModel::createBodyLayer);
        event.registerLayerDefinition(HellhoundModel.LAYER_LOCATION, HellhoundModel::createBodyLayer);
        event.registerLayerDefinition(GiantCentipedeModel.LAYER_LOCATION, GiantCentipedeModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GMMTest.DIRE_WOLF.get(), DireWolfRenderer::new);
        event.registerEntityRenderer(GMMTest.HELLHOUND.get(), HellhoundRenderer::new);
        event.registerEntityRenderer(GMMTest.WINTER_WOLF.get(), WinterWolfRenderer::new);
        event.registerEntityRenderer(GMMTest.GIANT_CENTIPEDE.get(), GiantCentipedeRenderer::new);
    }
}
