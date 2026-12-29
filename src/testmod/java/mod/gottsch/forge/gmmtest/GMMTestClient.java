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

import mod.gottsch.forge.gmm.core.client.renderer.entity.FleshGolemRenderer;
import mod.gottsch.forge.gmm.core.client.model.MummyModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.MummyRenderer;
import mod.gottsch.forge.gmm.core.client.model.MummyLordModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.MummyLordRenderer;
import mod.gottsch.forge.gmm.core.client.model.LichModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.LichRenderer;
import mod.gottsch.forge.gmm.core.client.model.PhylacteryModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.PhylacteryRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GraspingWrapRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BansheeRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.HeadlessRenderer;
import mod.gottsch.forge.gmm.core.client.model.HeadlessModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.ShadowRenderer;
import mod.gottsch.forge.gmm.core.client.model.FleshGolemModel;
import mod.gottsch.forge.gmm.core.client.model.BansheeModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WebSpiderRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.CryptSpiderRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.CryptSpiderlingRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.CocoonRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WebGlobRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WebSnareRenderer;
import mod.gottsch.forge.gmm.core.client.model.WebSpiderModel;
import mod.gottsch.forge.gmm.core.client.model.CryptSpiderModel;
import mod.gottsch.forge.gmm.core.client.model.FlameskullModel;
import mod.gottsch.forge.gmm.core.client.model.SkullfireModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.FlameskullRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.SkullfireRenderer;
import mod.gottsch.forge.gmm.core.client.model.CocoonModel;
import mod.gottsch.forge.gmm.core.client.model.WebSnareModel;
import mod.gottsch.forge.gmm.core.client.model.ShadowModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WitheringGazeRenderer;
import mod.gottsch.forge.gmm.core.client.model.WitheringGazeModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DisarmRenderer;
import mod.gottsch.forge.gmm.core.client.model.DisarmModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.RayOfFrostRenderer;
import mod.gottsch.forge.gmm.core.client.model.RayOfFrostModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DaemonRenderer;
import mod.gottsch.forge.gmm.core.client.model.DaemonModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.ShadowlordRenderer;
import mod.gottsch.forge.gmm.core.client.model.ShadowlordModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.SpectatorRenderer;
import mod.gottsch.forge.gmm.core.client.model.SpectatorModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GazerRenderer;
import mod.gottsch.forge.gmm.core.client.model.GazerModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DeathTyrantRenderer;
import mod.gottsch.forge.gmm.core.client.model.DeathTyrantModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BeholderRenderer;
import mod.gottsch.forge.gmm.core.client.model.BeholderModel;
import mod.gottsch.forge.gmm.core.client.model.BlinkDogModel;
import mod.gottsch.forge.gmm.core.client.model.CanineModel;
import mod.gottsch.forge.gmm.core.client.model.BombardierBeetleModel;
import mod.gottsch.forge.gmm.core.client.model.CarrionCrawlerModel;
import mod.gottsch.forge.gmm.core.client.model.FireBeetleModel;
import mod.gottsch.forge.gmm.core.client.model.SlingStoneModel;
import mod.gottsch.forge.gmm.core.client.model.StirgeModel;
import mod.gottsch.forge.gmm.core.client.model.GiantBeetleModel;
import mod.gottsch.forge.gmm.core.client.model.GiantCockroachModel;
import mod.gottsch.forge.gmm.core.client.model.GiantCentipedeModel;
import mod.gottsch.forge.gmm.core.client.model.HellhoundModel;
import mod.gottsch.forge.gmm.core.client.model.KoboldModel;
import mod.gottsch.forge.gmm.core.client.model.MageModel;
import mod.gottsch.forge.gmm.core.client.model.MagicMissileModel;
import mod.gottsch.forge.gmm.core.client.model.FireballModel;
import mod.gottsch.forge.gmm.core.client.model.ScorchingRayModel;
import mod.gottsch.forge.gmm.core.client.model.MephitModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BlinkDogRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BrownMageRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DireWolfRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BombardierBeetleRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.CarrionCrawlerRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.FireBeetleRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.KoboldRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.SlingStoneRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.StirgeRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GiantBeetleRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GiantCockroachRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.GiantCentipedeRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.HellhoundRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.MagicMissileRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.MudMephitRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.WinterWolfRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.RedMageRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BlackMageRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.MagmaMephitRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.SmokeMephitRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.FireballRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.RockRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.ScorchingRayRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.FirewallColumnRenderer;
import mod.gottsch.forge.gmm.core.client.model.HarmModel;
import mod.gottsch.forge.gmm.core.client.model.DarkStarModel;
import mod.gottsch.forge.gmm.core.client.model.FingerOfDeathModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DarkStarRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.EnervationRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.FingerOfDeathRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.HarmRenderer;
import mod.gottsch.forge.gmm.core.client.model.BodakModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.BodakRenderer;
import mod.gottsch.forge.gmm.core.client.model.OrcModel;
import mod.gottsch.forge.gmm.core.client.model.ParalysisModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.OrcRenderer;
import mod.gottsch.forge.gmm.core.client.renderer.entity.ParalysisRenderer;
import mod.gottsch.forge.gmm.core.client.model.DisintegrateModel;
import mod.gottsch.forge.gmm.core.client.renderer.entity.DisintegrateRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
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
        event.registerLayerDefinition(GiantBeetleModel.LAYER_LOCATION, GiantBeetleModel::createBodyLayer);
        event.registerLayerDefinition(FireBeetleModel.LAYER_LOCATION, FireBeetleModel::createBodyLayer);
        event.registerLayerDefinition(BombardierBeetleModel.LAYER_LOCATION, BombardierBeetleModel::createBodyLayer);
        event.registerLayerDefinition(GiantCockroachModel.LAYER_LOCATION, GiantCockroachModel::createBodyLayer);
        event.registerLayerDefinition(StirgeModel.LAYER_LOCATION, StirgeModel::createBodyLayer);
        event.registerLayerDefinition(CarrionCrawlerModel.LAYER_LOCATION, CarrionCrawlerModel::createBodyLayer);
        event.registerLayerDefinition(MageModel.LAYER_LOCATION, MageModel::createBodyLayer);
        event.registerLayerDefinition(MagicMissileModel.LAYER_LOCATION, MagicMissileModel::createBodyLayer);
        event.registerLayerDefinition(FireballModel.LAYER_LOCATION, FireballModel::createBodyLayer);
        event.registerLayerDefinition(ScorchingRayModel.LAYER_LOCATION, ScorchingRayModel::createBodyLayer);
        event.registerLayerDefinition(HarmModel.LAYER_LOCATION, HarmModel::createBodyLayer);
        event.registerLayerDefinition(DarkStarModel.LAYER_LOCATION, DarkStarModel::createBodyLayer);
        event.registerLayerDefinition(FingerOfDeathModel.LAYER_LOCATION, FingerOfDeathModel::createBodyLayer);
        event.registerLayerDefinition(ParalysisModel.LAYER_LOCATION, ParalysisModel::createBodyLayer);
        event.registerLayerDefinition(DisintegrateModel.LAYER_LOCATION, DisintegrateModel::createBodyLayer);
        event.registerLayerDefinition(MephitModel.LAYER_LOCATION, MephitModel::createBodyLayer);
        event.registerLayerDefinition(ShadowModel.LAYER_LOCATION, ShadowModel::createBodyLayer);
        event.registerLayerDefinition(HeadlessModel.LAYER_LOCATION, HeadlessModel::createBodyLayer);
        event.registerLayerDefinition(WebSpiderModel.LAYER_LOCATION, WebSpiderModel::createBodyLayer);
        event.registerLayerDefinition(CryptSpiderModel.LAYER_LOCATION, CryptSpiderModel::createBodyLayer);
        event.registerLayerDefinition(FlameskullModel.LAYER_LOCATION, FlameskullModel::createBodyLayer);
        event.registerLayerDefinition(SkullfireModel.LAYER_LOCATION, SkullfireModel::createBodyLayer);
        event.registerLayerDefinition(CocoonModel.LAYER_LOCATION, CocoonModel::createBodyLayer);
        event.registerLayerDefinition(WebSnareModel.LAYER_LOCATION, WebSnareModel::createBodyLayer);
        event.registerLayerDefinition(MummyModel.LAYER_LOCATION, MummyModel::createBodyLayer);
        event.registerLayerDefinition(MummyTwoModel.LAYER_LOCATION, MummyTwoModel::createBodyLayer);
        event.registerLayerDefinition(MummyLordModel.LAYER_LOCATION, MummyLordModel::createBodyLayer);
        event.registerLayerDefinition(LichModel.LAYER_LOCATION, LichModel::createBodyLayer);
        event.registerLayerDefinition(PhylacteryModel.LAYER_LOCATION, PhylacteryModel::createBodyLayer);
        event.registerLayerDefinition(BansheeModel.LAYER_LOCATION, BansheeModel::createBodyLayer);
        event.registerLayerDefinition(FleshGolemModel.LAYER_LOCATION, FleshGolemModel::createBodyLayer);
        event.registerLayerDefinition(KoboldModel.LAYER_LOCATION, KoboldModel::createBodyLayer);
        event.registerLayerDefinition(SlingStoneModel.LAYER_LOCATION, SlingStoneModel::createBodyLayer);
        event.registerLayerDefinition(BodakModel.LAYER_LOCATION, BodakModel::createBodyLayer);
        event.registerLayerDefinition(BeholderModel.LAYER_LOCATION, BeholderModel::createBodyLayer);
        event.registerLayerDefinition(DeathTyrantModel.LAYER_LOCATION, DeathTyrantModel::createBodyLayer);
        event.registerLayerDefinition(GazerModel.LAYER_LOCATION, GazerModel::createBodyLayer);
        event.registerLayerDefinition(SpectatorModel.LAYER_LOCATION, SpectatorModel::createBodyLayer);
        event.registerLayerDefinition(ShadowlordModel.LAYER_LOCATION, ShadowlordModel::createBodyLayer);
        event.registerLayerDefinition(DaemonModel.LAYER_LOCATION, DaemonModel::createBodyLayer);
        event.registerLayerDefinition(RayOfFrostModel.LAYER_LOCATION, RayOfFrostModel::createBodyLayer);
        event.registerLayerDefinition(DisarmModel.LAYER_LOCATION, DisarmModel::createBodyLayer);
        event.registerLayerDefinition(WitheringGazeModel.LAYER_LOCATION, WitheringGazeModel::createBodyLayer);
        event.registerLayerDefinition(OrcModel.LAYER_LOCATION, OrcModel::createBodyLayer);
        event.registerLayerDefinition(BlinkDogModel.LAYER_LOCATION, BlinkDogModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(GMMTest.DIRE_WOLF.get(), DireWolfRenderer::new);
        event.registerEntityRenderer(GMMTest.HELLHOUND.get(), HellhoundRenderer::new);
        event.registerEntityRenderer(GMMTest.WINTER_WOLF.get(), WinterWolfRenderer::new);
        event.registerEntityRenderer(GMMTest.GIANT_CENTIPEDE.get(), GiantCentipedeRenderer::new);
        event.registerEntityRenderer(GMMTest.GIANT_BEETLE.get(), GiantBeetleRenderer::new);
        event.registerEntityRenderer(GMMTest.FIRE_BEETLE.get(), FireBeetleRenderer::new);
        event.registerEntityRenderer(GMMTest.BOMBARDIER_BEETLE.get(), BombardierBeetleRenderer::new);
        event.registerEntityRenderer(GMMTest.GIANT_COCKROACH.get(), GiantCockroachRenderer::new);
        event.registerEntityRenderer(GMMTest.STIRGE.get(), StirgeRenderer::new);
        event.registerEntityRenderer(GMMTest.CARRION_CRAWLER.get(), CarrionCrawlerRenderer::new);
        event.registerEntityRenderer(GMMTest.BROWN_MAGE.get(), BrownMageRenderer::new);
        event.registerEntityRenderer(GMMTest.MAGIC_MISSILE.get(), MagicMissileRenderer::new);
        event.registerEntityRenderer(GMMTest.MUD_MEPHIT.get(), MudMephitRenderer::new);
        event.registerEntityRenderer(GMMTest.RED_MAGE.get(), RedMageRenderer::new);
        event.registerEntityRenderer(GMMTest.BLACK_MAGE.get(), BlackMageRenderer::new);
        event.registerEntityRenderer(GMMTest.MAGMA_MEPHIT.get(), MagmaMephitRenderer::new);
        event.registerEntityRenderer(GMMTest.SMOKE_MEPHIT.get(), SmokeMephitRenderer::new);
        event.registerEntityRenderer(GMMTest.FIREBALL.get(), FireballRenderer::new);
        event.registerEntityRenderer(GMMTest.SCORCHING_RAY.get(), ScorchingRayRenderer::new);
        event.registerEntityRenderer(GMMTest.FIREWALL_COLUMN.get(), FirewallColumnRenderer::new);
        event.registerEntityRenderer(GMMTest.HARM.get(), HarmRenderer::new);
        event.registerEntityRenderer(GMMTest.DARK_STAR.get(), DarkStarRenderer::new);
        event.registerEntityRenderer(GMMTest.ENERVATION.get(), EnervationRenderer::new);
        event.registerEntityRenderer(GMMTest.FINGER_OF_DEATH.get(), FingerOfDeathRenderer::new);
        event.registerEntityRenderer(GMMTest.PARALYSIS.get(), ParalysisRenderer::new);
        event.registerEntityRenderer(GMMTest.DISINTEGRATE.get(), DisintegrateRenderer::new);
        event.registerEntityRenderer(GMMTest.SHADOW.get(), ShadowRenderer::new);
        event.registerEntityRenderer(GMMTest.HEADLESS.get(), HeadlessRenderer::new);
        event.registerEntityRenderer(GMMTest.WEB_SPIDER.get(), WebSpiderRenderer::new);
        event.registerEntityRenderer(GMMTest.CRYPT_SPIDER.get(), CryptSpiderRenderer::new);
        event.registerEntityRenderer(GMMTest.CRYPT_SPIDERLING.get(), CryptSpiderlingRenderer::new);
        event.registerEntityRenderer(GMMTest.FLAMESKULL.get(), FlameskullRenderer::new);
        event.registerEntityRenderer(GMMTest.SKULLFIRE.get(), SkullfireRenderer::new);
        event.registerEntityRenderer(GMMTest.COCOON.get(), CocoonRenderer::new);
        event.registerEntityRenderer(GMMTest.WEB_GLOB.get(), WebGlobRenderer::new);
        event.registerEntityRenderer(GMMTest.WEB_SNARE.get(), WebSnareRenderer::new);
        event.registerEntityRenderer(GMMTest.MUMMY.get(), MummyRenderer::new);
        event.registerEntityRenderer(GMMTest.MUMMY_TWO.get(), MummyTwoRenderer::new);
        event.registerEntityRenderer(GMMTest.MUMMY_LORD.get(), MummyLordRenderer::new);
        event.registerEntityRenderer(GMMTest.LICH.get(), LichRenderer::new);
        event.registerEntityRenderer(GMMTest.PHYLACTERY.get(), PhylacteryRenderer::new);
        event.registerEntityRenderer(GMMTest.GRASPING_WRAP.get(), GraspingWrapRenderer::new);
        event.registerEntityRenderer(GMMTest.BANSHEE.get(), BansheeRenderer::new);
        event.registerEntityRenderer(GMMTest.FLESH_GOLEM.get(), FleshGolemRenderer::new);
        event.registerEntityRenderer(GMMTest.KOBOLD.get(), KoboldRenderer::new);
        event.registerEntityRenderer(GMMTest.SLING_STONE.get(), SlingStoneRenderer::new);
        event.registerEntityRenderer(GMMTest.BODAK.get(), BodakRenderer::new);
        event.registerEntityRenderer(GMMTest.BEHOLDER.get(), BeholderRenderer::new);
        event.registerEntityRenderer(GMMTest.DEATH_TYRANT.get(), DeathTyrantRenderer::new);
        event.registerEntityRenderer(GMMTest.GAZER.get(), GazerRenderer::new);
        event.registerEntityRenderer(GMMTest.SPECTATOR.get(), SpectatorRenderer::new);
        event.registerEntityRenderer(GMMTest.SHADOWLORD.get(), ShadowlordRenderer::new);
        event.registerEntityRenderer(GMMTest.DAEMON.get(), DaemonRenderer::new);
        event.registerEntityRenderer(GMMTest.RAY_OF_FROST.get(), RayOfFrostRenderer::new);
        event.registerEntityRenderer(GMMTest.DISARM.get(), DisarmRenderer::new);
        event.registerEntityRenderer(GMMTest.WITHERING_GAZE.get(), WitheringGazeRenderer::new);
        event.registerEntityRenderer(GMMTest.FIRE_SPOUT.get(), context -> new ThrownItemRenderer<>(context, 1.5F, true));
        event.registerEntityRenderer(GMMTest.ORC.get(), OrcRenderer::new);
        event.registerEntityRenderer(GMMTest.ROCK.get(), RockRenderer::new);
        event.registerEntityRenderer(GMMTest.BLINK_DOG.get(), BlinkDogRenderer::new);
    }
}
