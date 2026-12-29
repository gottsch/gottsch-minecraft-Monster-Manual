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

import mod.gottsch.forge.gmm.core.entity.monster.construct.FleshGolem;
import mod.gottsch.forge.gmm.core.entity.monster.Banshee;
import mod.gottsch.forge.gmm.core.entity.monster.spider.WebSpider;
import mod.gottsch.forge.gmm.core.entity.monster.spider.CryptSpider;
import mod.gottsch.forge.gmm.core.entity.monster.spider.CryptSpiderling;
import mod.gottsch.forge.gmm.core.entity.monster.Flameskull;
import mod.gottsch.forge.gmm.core.entity.projectile.SkullfireSpell;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Mummy;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.MummyLord;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Lich;
import mod.gottsch.forge.gmm.core.entity.monster.mage.Phylactery;
import mod.gottsch.forge.gmm.core.entity.projectile.GraspingWrapSpell;
import mod.gottsch.forge.gmm.core.entity.monster.spider.Cocoon;
import mod.gottsch.forge.gmm.core.entity.projectile.WebGlob;
import mod.gottsch.forge.gmm.core.entity.projectile.WebSnare;
import mod.gottsch.forge.gmm.core.entity.monster.Headless;
import mod.gottsch.forge.gmm.core.entity.monster.Shadow;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.FireSpoutSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.WitheringGazeSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DisarmSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.RayOfFrostSpell;
import mod.gottsch.forge.gmm.core.entity.monster.Daemon;
import mod.gottsch.forge.gmm.core.entity.monster.Shadowlord;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Spectator;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Gazer;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.DeathTyrant;
import mod.gottsch.forge.gmm.core.entity.monster.beholderkin.Beholder;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import mod.gottsch.forge.gmm.core.entity.monster.canine.DireWolf;
import mod.gottsch.forge.gmm.core.entity.monster.canine.Hellhound;
import mod.gottsch.forge.gmm.core.entity.monster.canine.WinterWolf;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.animal.BlinkDog;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BrownMage;
import mod.gottsch.forge.gmm.core.entity.monster.mage.RedMage;
import mod.gottsch.forge.gmm.core.entity.monster.Kobold;
import mod.gottsch.forge.gmm.core.entity.monster.Orc;
import mod.gottsch.forge.gmm.core.entity.monster.mage.BlackMage;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MagmaMephit;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.SmokeMephit;
import mod.gottsch.forge.gmm.core.entity.projectile.FireballSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.Rock;
import mod.gottsch.forge.gmm.core.entity.projectile.ScorchingRaySpell;
import mod.gottsch.forge.gmm.core.entity.projectile.SlingStone;
import mod.gottsch.forge.gmm.core.entity.projectile.FirewallColumnSpell;
import mod.gottsch.forge.gmm.core.entity.monster.zombie.Bodak;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DarkStarSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.FingerOfDeathSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.ParalysisSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.DisintegrateSpell;
import mod.gottsch.forge.gmm.core.entity.monster.mephit.MudMephit;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.BombardierBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.CarrionCrawler;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.FireBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantBeetle;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCentipede;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.GiantCockroach;
import mod.gottsch.forge.gmm.core.entity.monster.vermin.Stirge;
import mod.gottsch.forge.gmm.core.entity.projectile.MagicMissileSpell;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * Dev-only consumer of gmm, so its mobs can be tried without another mod: {@code gradlew
 * runTestClient}. Never packaged into the gmm jar. Holds the canine family, the giant centipede, the
 * blink dog and the mages; add other mobs as they are needed.
 *
 * <p>A spawn egg gives a single wolf, because gmm only brings companions on a natural spawn.
 * {@code /gmmtest pack <wolf>} spawns one as if it were natural, pack and all.
 *
 * @author Mark Gottschling on 12/25/2026
 */
@Mod(GMMTest.MOD_ID)
public class GMMTest {
    public static final String MOD_ID = "gmmtest";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<EntityType<DireWolf>> DIRE_WOLF = ENTITIES.register("dire_wolf",
            () -> EntityType.Builder.of(DireWolf::new, MobCategory.MONSTER)
                    .sized(DireWolf.WIDTH, DireWolf.HEIGHT).clientTrackingRange(10).build("dire_wolf"));
    public static final RegistryObject<EntityType<Hellhound>> HELLHOUND = ENTITIES.register("hellhound",
            () -> EntityType.Builder.of(Hellhound::new, MobCategory.MONSTER).fireImmune()
                    .sized(Hellhound.WIDTH, Hellhound.HEIGHT).clientTrackingRange(10).build("hellhound"));
    public static final RegistryObject<EntityType<WinterWolf>> WINTER_WOLF = ENTITIES.register("winter_wolf",
            () -> EntityType.Builder.of(WinterWolf::new, MobCategory.MONSTER)
                    .sized(WinterWolf.WIDTH, WinterWolf.HEIGHT).clientTrackingRange(10).build("winter_wolf"));
    public static final RegistryObject<EntityType<GiantCentipede>> GIANT_CENTIPEDE = ENTITIES.register("giant_centipede",
            () -> EntityType.Builder.of(GiantCentipede::new, MobCategory.MONSTER)
                    .sized(GiantCentipede.WIDTH, GiantCentipede.HEIGHT).clientTrackingRange(10).build("giant_centipede"));
    public static final RegistryObject<EntityType<GiantCockroach>> GIANT_COCKROACH = ENTITIES.register("giant_cockroach",
            () -> EntityType.Builder.of(GiantCockroach::new, MobCategory.MONSTER)
                    .sized(GiantCockroach.WIDTH, GiantCockroach.HEIGHT).clientTrackingRange(10).build("giant_cockroach"));
    public static final RegistryObject<EntityType<GiantBeetle>> GIANT_BEETLE = ENTITIES.register("giant_beetle",
            () -> EntityType.Builder.of(GiantBeetle::new, MobCategory.MONSTER)
                    .sized(GiantBeetle.WIDTH, GiantBeetle.HEIGHT).clientTrackingRange(10).build("giant_beetle"));
    public static final RegistryObject<EntityType<FireBeetle>> FIRE_BEETLE = ENTITIES.register("fire_beetle",
            () -> EntityType.Builder.of(FireBeetle::new, MobCategory.MONSTER)
                    .sized(FireBeetle.WIDTH, FireBeetle.HEIGHT).clientTrackingRange(10).build("fire_beetle"));
    public static final RegistryObject<EntityType<BombardierBeetle>> BOMBARDIER_BEETLE = ENTITIES.register("bombardier_beetle",
            () -> EntityType.Builder.of(BombardierBeetle::new, MobCategory.MONSTER)
                    .sized(BombardierBeetle.WIDTH, BombardierBeetle.HEIGHT).clientTrackingRange(10).build("bombardier_beetle"));
    public static final RegistryObject<EntityType<Stirge>> STIRGE = ENTITIES.register("stirge",
            () -> EntityType.Builder.of(Stirge::new, MobCategory.MONSTER)
                    .sized(Stirge.WIDTH, Stirge.HEIGHT).clientTrackingRange(10).build("stirge"));
    public static final RegistryObject<EntityType<CarrionCrawler>> CARRION_CRAWLER = ENTITIES.register("carrion_crawler",
            () -> EntityType.Builder.of(CarrionCrawler::new, MobCategory.MONSTER)
                    .sized(CarrionCrawler.WIDTH, CarrionCrawler.HEIGHT).clientTrackingRange(10).build("carrion_crawler"));

    public static final RegistryObject<EntityType<BrownMage>> BROWN_MAGE = ENTITIES.register("brown_mage",
            () -> EntityType.Builder.of(BrownMage::new, MobCategory.MONSTER)
                    .sized(BrownMage.WIDTH, BrownMage.HEIGHT).clientTrackingRange(10).build("brown_mage"));
    public static final RegistryObject<EntityType<MudMephit>> MUD_MEPHIT = ENTITIES.register("mud_mephit",
            () -> EntityType.Builder.of(MudMephit::new, MobCategory.MONSTER)
                    .sized(MudMephit.WIDTH, MudMephit.HEIGHT).clientTrackingRange(10).build("mud_mephit"));
    public static final RegistryObject<EntityType<BlinkDog>> BLINK_DOG = ENTITIES.register("blink_dog",
            () -> EntityType.Builder.<BlinkDog>of(BlinkDog::new, MobCategory.CREATURE)
                    .sized(BlinkDog.WIDTH, BlinkDog.HEIGHT).clientTrackingRange(10).build("blink_dog"));
    public static final RegistryObject<EntityType<MagicMissileSpell>> MAGIC_MISSILE = ENTITIES.register("magic_missile",
            () -> EntityType.Builder.of(MagicMissileSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("magic_missile"));

    public static final RegistryObject<EntityType<RedMage>> RED_MAGE = ENTITIES.register("red_mage",
            () -> EntityType.Builder.of(RedMage::new, MobCategory.MONSTER).fireImmune()
                    .sized(RedMage.WIDTH, RedMage.HEIGHT).clientTrackingRange(10).build("red_mage"));
    public static final RegistryObject<EntityType<BlackMage>> BLACK_MAGE = ENTITIES.register("black_mage",
            () -> EntityType.Builder.of(BlackMage::new, MobCategory.MONSTER)
                    .sized(BlackMage.WIDTH, BlackMage.HEIGHT).clientTrackingRange(10).build("black_mage"));
    public static final RegistryObject<EntityType<MagmaMephit>> MAGMA_MEPHIT = ENTITIES.register("magma_mephit",
            () -> EntityType.Builder.of(MagmaMephit::new, MobCategory.MONSTER).fireImmune()
                    .sized(MagmaMephit.WIDTH, MagmaMephit.HEIGHT).clientTrackingRange(10).build("magma_mephit"));
    public static final RegistryObject<EntityType<SmokeMephit>> SMOKE_MEPHIT = ENTITIES.register("smoke_mephit",
            () -> EntityType.Builder.of(SmokeMephit::new, MobCategory.MONSTER).fireImmune()
                    .sized(SmokeMephit.WIDTH, SmokeMephit.HEIGHT).clientTrackingRange(10).build("smoke_mephit"));
    public static final RegistryObject<EntityType<FireballSpell>> FIREBALL = ENTITIES.register("fireball",
            () -> EntityType.Builder.<FireballSpell>of(FireballSpell::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build("fireball"));
    public static final RegistryObject<EntityType<ScorchingRaySpell>> SCORCHING_RAY = ENTITIES.register("scorching_ray",
            () -> EntityType.Builder.<ScorchingRaySpell>of(ScorchingRaySpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("scorching_ray"));
    public static final RegistryObject<EntityType<FirewallColumnSpell>> FIREWALL_COLUMN = ENTITIES.register("firewall_column",
            () -> EntityType.Builder.<FirewallColumnSpell>of(FirewallColumnSpell::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F).clientTrackingRange(8).updateInterval(2).build("firewall_column"));
    public static final RegistryObject<EntityType<HarmSpell>> HARM = ENTITIES.register("harm",
            () -> EntityType.Builder.<HarmSpell>of(HarmSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("harm"));
    public static final RegistryObject<EntityType<DarkStarSpell>> DARK_STAR = ENTITIES.register("dark_star",
            () -> EntityType.Builder.<DarkStarSpell>of(DarkStarSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("dark_star"));
    public static final RegistryObject<EntityType<EnervationSpell>> ENERVATION = ENTITIES.register("enervation",
            () -> EntityType.Builder.<EnervationSpell>of(EnervationSpell::new, MobCategory.MISC).noSave()
                    .sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(2).build("enervation"));
    public static final RegistryObject<EntityType<FingerOfDeathSpell>> FINGER_OF_DEATH = ENTITIES.register("finger_of_death",
            () -> EntityType.Builder.<FingerOfDeathSpell>of(FingerOfDeathSpell::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(2).build("finger_of_death"));
    public static final RegistryObject<EntityType<ParalysisSpell>> PARALYSIS = ENTITIES.register("paralysis",
            () -> EntityType.Builder.<ParalysisSpell>of(ParalysisSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("paralysis"));
    public static final RegistryObject<EntityType<DisintegrateSpell>> DISINTEGRATE = ENTITIES.register("disintegrate",
            () -> EntityType.Builder.<DisintegrateSpell>of(DisintegrateSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("disintegrate"));

    public static final RegistryObject<EntityType<Kobold>> KOBOLD = ENTITIES.register("kobold",
            () -> EntityType.Builder.of(Kobold::new, MobCategory.MONSTER)
                    .sized(Kobold.WIDTH, Kobold.HEIGHT).clientTrackingRange(10).build("kobold"));
    public static final RegistryObject<EntityType<SlingStone>> SLING_STONE = ENTITIES.register("sling_stone",
            () -> EntityType.Builder.<SlingStone>of(SlingStone::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(2).build("sling_stone"));

    /** For an egg with a picture of its own: the egg colours would tint it. */
    private static final int WHITE = 0xFFFFFF;

    public static final RegistryObject<EntityType<Shadow>> SHADOW = ENTITIES.register("shadow",
            () -> EntityType.Builder.of(Shadow::new, MobCategory.MONSTER)
                    .sized(0.75F, 1.95F).clientTrackingRange(10).build("shadow"));
    public static final RegistryObject<EntityType<Headless>> HEADLESS = ENTITIES.register("headless",
            () -> EntityType.Builder.of(Headless::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.5F).clientTrackingRange(10).build("headless"));
    public static final RegistryObject<EntityType<Flameskull>> FLAMESKULL = ENTITIES.register("flameskull",
            () -> EntityType.Builder.of(Flameskull::new, MobCategory.MONSTER).fireImmune()
                    .sized(Flameskull.WIDTH, Flameskull.HEIGHT).clientTrackingRange(10).updateInterval(2).build("flameskull"));
    public static final RegistryObject<EntityType<SkullfireSpell>> SKULLFIRE = ENTITIES.register("skullfire",
            () -> EntityType.Builder.<SkullfireSpell>of(SkullfireSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("skullfire"));
    public static final RegistryObject<EntityType<WebSpider>> WEB_SPIDER = ENTITIES.register("web_spider",
            () -> EntityType.Builder.<WebSpider>of(WebSpider::new, MobCategory.MONSTER)
                    .sized(WebSpider.WIDTH, WebSpider.HEIGHT).clientTrackingRange(10).build("web_spider"));
    public static final RegistryObject<EntityType<CryptSpider>> CRYPT_SPIDER = ENTITIES.register("crypt_spider",
            () -> EntityType.Builder.<CryptSpider>of(CryptSpider::new, MobCategory.MONSTER)
                    .sized(CryptSpider.WIDTH, CryptSpider.HEIGHT).clientTrackingRange(10).build("crypt_spider"));
    public static final RegistryObject<EntityType<CryptSpiderling>> CRYPT_SPIDERLING = ENTITIES.register("crypt_spiderling",
            () -> EntityType.Builder.<CryptSpiderling>of(CryptSpiderling::new, MobCategory.MONSTER)
                    .sized(CryptSpiderling.WIDTH, CryptSpiderling.HEIGHT).clientTrackingRange(10).build("crypt_spiderling"));
    public static final RegistryObject<EntityType<Cocoon>> COCOON = ENTITIES.register("cocoon",
            () -> EntityType.Builder.<Cocoon>of(Cocoon::new, MobCategory.MONSTER)
                    .sized(Cocoon.WIDTH, Cocoon.HEIGHT).clientTrackingRange(10).build("cocoon"));
    public static final RegistryObject<EntityType<WebGlob>> WEB_GLOB = ENTITIES.register("web_glob",
            () -> EntityType.Builder.<WebGlob>of(WebGlob::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F).clientTrackingRange(4).build("web_glob"));
    public static final RegistryObject<EntityType<WebSnare>> WEB_SNARE = ENTITIES.register("web_snare",
            () -> EntityType.Builder.<WebSnare>of(WebSnare::new, MobCategory.MISC)
                    .sized(WebSnare.WIDTH, WebSnare.HEIGHT).clientTrackingRange(4).build("web_snare"));
    public static final RegistryObject<EntityType<Mummy>> MUMMY = ENTITIES.register("mummy",
            () -> EntityType.Builder.<Mummy>of(Mummy::new, MobCategory.MONSTER)
                    .sized(Mummy.WIDTH, Mummy.HEIGHT).clientTrackingRange(10).build("mummy"));
    /** The mummy with a finer model, to set beside the other. */
    public static final RegistryObject<EntityType<Mummy>> MUMMY_TWO = ENTITIES.register("mummy_two",
            () -> EntityType.Builder.<Mummy>of(Mummy::new, MobCategory.MONSTER)
                    .sized(Mummy.WIDTH, Mummy.HEIGHT).clientTrackingRange(10).build("mummy_two"));
    public static final RegistryObject<EntityType<MummyLord>> MUMMY_LORD = ENTITIES.register("mummy_lord",
            () -> EntityType.Builder.<MummyLord>of(MummyLord::new, MobCategory.MONSTER)
                    .sized(MummyLord.WIDTH, MummyLord.HEIGHT).clientTrackingRange(10).build("mummy_lord"));
    public static final RegistryObject<EntityType<Lich>> LICH = ENTITIES.register("lich",
            () -> EntityType.Builder.<Lich>of(Lich::new, MobCategory.MONSTER)
                    .sized(Lich.WIDTH, Lich.HEIGHT).clientTrackingRange(10).build("lich"));
    public static final RegistryObject<EntityType<Phylactery>> PHYLACTERY = ENTITIES.register("phylactery",
            () -> EntityType.Builder.<Phylactery>of(Phylactery::new, MobCategory.MONSTER)
                    .sized(Phylactery.WIDTH, Phylactery.HEIGHT).clientTrackingRange(10).build("phylactery"));
    public static final RegistryObject<EntityType<GraspingWrapSpell>> GRASPING_WRAP = ENTITIES.register("grasping_wrap",
            () -> EntityType.Builder.<GraspingWrapSpell>of(GraspingWrapSpell::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(2).build("grasping_wrap"));
    public static final RegistryObject<EntityType<Banshee>> BANSHEE = ENTITIES.register("banshee",
            () -> EntityType.Builder.of(Banshee::new, MobCategory.MONSTER)
                    .sized(Banshee.WIDTH, Banshee.HEIGHT).clientTrackingRange(10).build("banshee"));
    public static final RegistryObject<EntityType<FleshGolem>> FLESH_GOLEM = ENTITIES.register("flesh_golem",
            () -> EntityType.Builder.of(FleshGolem::new, MobCategory.MONSTER)
                    .sized(FleshGolem.WIDTH, FleshGolem.HEIGHT).clientTrackingRange(10).build("flesh_golem"));

    /** To try a Death Ward on. */
    public static final RegistryObject<EntityType<Bodak>> BODAK = ENTITIES.register("bodak",
            () -> EntityType.Builder.of(Bodak::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(12).build("bodak"));

    /** Always a thrower here, by its mob config, to show the rock. */
    public static final RegistryObject<EntityType<Orc>> ORC = ENTITIES.register("orc",
            () -> EntityType.Builder.of(Orc::new, MobCategory.MONSTER)
                    .sized(0.9F, 1.99F).clientTrackingRange(12).build("orc"));
    public static final RegistryObject<EntityType<Rock>> ROCK = ENTITIES.register("rock",
            () -> EntityType.Builder.<Rock>of(Rock::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(12).build("rock"));

    public static final RegistryObject<EntityType<Beholder>> BEHOLDER = ENTITIES.register("beholder",
            () -> EntityType.Builder.of(Beholder::new, MobCategory.MONSTER).fireImmune()
                    .sized(2.25F, 3.5F).clientTrackingRange(12).build("beholder"));
    public static final RegistryObject<EntityType<DeathTyrant>> DEATH_TYRANT = ENTITIES.register("death_tyrant",
            () -> EntityType.Builder.of(DeathTyrant::new, MobCategory.MONSTER).fireImmune()
                    .sized(2.25F, 3.5F).clientTrackingRange(12).build("death_tyrant"));
    public static final RegistryObject<EntityType<Gazer>> GAZER = ENTITIES.register("gazer",
            () -> EntityType.Builder.of(Gazer::new, MobCategory.MONSTER).fireImmune()
                    .sized(1.125F, 1.25F).clientTrackingRange(12).build("gazer"));
    public static final RegistryObject<EntityType<Spectator>> SPECTATOR = ENTITIES.register("spectator",
            () -> EntityType.Builder.of(Spectator::new, MobCategory.MONSTER)
                    .sized(0.84375F, 1.21875F).clientTrackingRange(12).build("spectator"));
    public static final RegistryObject<EntityType<Shadowlord>> SHADOWLORD = ENTITIES.register("shadowlord",
            () -> EntityType.Builder.of(Shadowlord::new, MobCategory.MONSTER)
                    .sized(1.25F, 2.8125F).clientTrackingRange(12).build("shadowlord"));
    public static final RegistryObject<EntityType<Daemon>> DAEMON = ENTITIES.register("daemon",
            () -> EntityType.Builder.of(Daemon::new, MobCategory.MONSTER).fireImmune()
                    .sized(1.0F, 3.0F).clientTrackingRange(12).build("daemon"));
    public static final RegistryObject<EntityType<RayOfFrostSpell>> RAY_OF_FROST = ENTITIES.register("ray_of_frost",
            () -> EntityType.Builder.<RayOfFrostSpell>of(RayOfFrostSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("ray_of_frost"));
    public static final RegistryObject<EntityType<DisarmSpell>> DISARM = ENTITIES.register("disarm",
            () -> EntityType.Builder.<DisarmSpell>of(DisarmSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("disarm"));
    public static final RegistryObject<EntityType<WitheringGazeSpell>> WITHERING_GAZE = ENTITIES.register("withering_gaze",
            () -> EntityType.Builder.<WitheringGazeSpell>of(WitheringGazeSpell::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F).clientTrackingRange(8).updateInterval(2).build("withering_gaze"));
    public static final RegistryObject<EntityType<FireSpoutSpell>> FIRE_SPOUT = ENTITIES.register("fire_spout",
            () -> EntityType.Builder.<FireSpoutSpell>of(FireSpoutSpell::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(2).build("fire_spout"));

    /** Stands in for a consumer's lesser shadow-slaying weapon, by its tag. */
    static final RegistryObject<Item> MINOR_BANE = ITEMS.register("minor_bane", () -> new SwordItem(Tiers.IRON, 3, -2.4F, new Item.Properties()));

    private static final List<RegistryObject<Item>> EGGS = List.of(
            ITEMS.register("beholder_egg", () -> new ForgeSpawnEggItem(BEHOLDER, 0x7A2E3A, 0xE8C84A, new Item.Properties())),
            ITEMS.register("death_tyrant_egg", () -> new ForgeSpawnEggItem(DEATH_TYRANT, 0xC8C0A8, 0xC01830, new Item.Properties())),
            ITEMS.register("gazer_egg", () -> new ForgeSpawnEggItem(GAZER, 0x3E6A8A, 0x9FE8FF, new Item.Properties())),
            ITEMS.register("spectator_egg", () -> new ForgeSpawnEggItem(SPECTATOR, 0x8A5A3A, 0xE0D060, new Item.Properties())),
            ITEMS.register("shadowlord_egg", () -> new ForgeSpawnEggItem(SHADOWLORD, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("daemon_egg", () -> new ForgeSpawnEggItem(DAEMON, 0x5A1410, 0xFF8A1E, new Item.Properties())),
            ITEMS.register("kobold_egg", () -> new ForgeSpawnEggItem(KOBOLD, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("shadow_egg", () -> new ForgeSpawnEggItem(SHADOW, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("mummy_egg", () -> new ForgeSpawnEggItem(MUMMY, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("mummy_two_egg", () -> new ForgeSpawnEggItem(MUMMY_TWO, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("mummy_lord_egg", () -> new ForgeSpawnEggItem(MUMMY_LORD, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("lich_egg", () -> new ForgeSpawnEggItem(LICH, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("phylactery_egg", () -> new ForgeSpawnEggItem(PHYLACTERY, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("banshee_egg", () -> new ForgeSpawnEggItem(BANSHEE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("flesh_golem_egg", () -> new ForgeSpawnEggItem(FLESH_GOLEM, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("headless_egg", () -> new ForgeSpawnEggItem(HEADLESS, 0xC79A78, 0x7A4A32, new Item.Properties())),
            ITEMS.register("flameskull_egg", () -> new ForgeSpawnEggItem(FLAMESKULL, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("web_spider_egg", () -> new ForgeSpawnEggItem(WEB_SPIDER, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("crypt_spider_egg", () -> new ForgeSpawnEggItem(CRYPT_SPIDER, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("bodak_egg", () -> new ForgeSpawnEggItem(BODAK, 0x8C8A86, 0x2A2A2E, new Item.Properties())),
            ITEMS.register("orc_egg", () -> new ForgeSpawnEggItem(ORC, 0x6B8E4E, 0x3F5C2C, new Item.Properties())),
            ITEMS.register("dire_wolf_egg", () -> new ForgeSpawnEggItem(DIRE_WOLF, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("hellhound_egg", () -> new ForgeSpawnEggItem(HELLHOUND, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("winter_wolf_egg", () -> new ForgeSpawnEggItem(WINTER_WOLF, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("giant_centipede_egg", () -> new ForgeSpawnEggItem(GIANT_CENTIPEDE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("giant_cockroach_egg", () -> new ForgeSpawnEggItem(GIANT_COCKROACH, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("giant_beetle_egg", () -> new ForgeSpawnEggItem(GIANT_BEETLE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("fire_beetle_egg", () -> new ForgeSpawnEggItem(FIRE_BEETLE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("bombardier_beetle_egg", () -> new ForgeSpawnEggItem(BOMBARDIER_BEETLE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("stirge_egg", () -> new ForgeSpawnEggItem(STIRGE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("carrion_crawler_egg", () -> new ForgeSpawnEggItem(CARRION_CRAWLER, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("mud_mephit_egg", () -> new ForgeSpawnEggItem(MUD_MEPHIT, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("brown_mage_egg", () -> new ForgeSpawnEggItem(BROWN_MAGE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("red_mage_egg", () -> new ForgeSpawnEggItem(RED_MAGE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("black_mage_egg", () -> new ForgeSpawnEggItem(BLACK_MAGE, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("magma_mephit_egg", () -> new ForgeSpawnEggItem(MAGMA_MEPHIT, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("smoke_mephit_egg", () -> new ForgeSpawnEggItem(SMOKE_MEPHIT, WHITE, WHITE, new Item.Properties())),
            ITEMS.register("blink_dog_egg", () -> new ForgeSpawnEggItem(BLINK_DOG, WHITE, WHITE, new Item.Properties())));

    public GMMTest() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(modEventBus);
        ITEMS.register(modEventBus);
        modEventBus.addListener(GMMTest::onCommonSetup);
        modEventBus.addListener(GMMTest::onAttributes);
        modEventBus.addListener(GMMTest::onSpawnPlacements);
        modEventBus.addListener(GMMTest::onCreativeTab);
        MinecraftForge.EVENT_BUS.addListener(GMMTest::onRegisterCommands);
    }

    /** The spells each mage knows. */
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        Flameskull.spellCaster = new WeightedCollection<Integer, CastSpellGoal.SpellLauncher>()
                .add(1, GMMHurtingProjectile.launcher(SKULLFIRE.get(), -1));
        WebSpider.webLauncher = (mob, target, x, y, z) -> WebGlob.spit(WEB_GLOB.get(), WEB_SNARE.get(), mob, target, x, y, z);
        CryptSpider.cocoonType = COCOON.get();
        Cocoon.spiderlingType = CRYPT_SPIDERLING.get();
        Kobold.stoneLauncher = (mob, target, x, y, z) -> SlingStone.sling(SLING_STONE.get(), mob, target, x, y, z);
        Orc.projectileLauncher = (mob, target, x, y, z) -> {
            Rock rock = new Rock(ROCK.get(), mob.level());
            rock.setPos(x, y, z);
            rock.lobTo(mob, target.getX(), target.getY(0.5D), target.getZ(), 0.8D);
            mob.level().addFreshEntity(rock);
        };

        BrownMage.summonMobs = new WeightedCollection<>();
        BrownMage.summonMobs.add(1.0D, MUD_MEPHIT.get());
        BrownMage.spellCaster = new WeightedCollection<>();
        BrownMage.spellCaster.add(1, CastSpellGoal.telegraphed(MagicMissileSpell.COLOR,
                (caster, target, x, y, z) -> MagicMissileSpell.cast(MAGIC_MISSILE.get(), caster, target)));

        RedMage.summonMobs = new WeightedCollection<>();
        RedMage.summonMobs.add(1.0D, MAGMA_MEPHIT.get());
        RedMage.spellCaster = new WeightedCollection<>();
        RedMage.spellCaster.add(3, CastSpellGoal.telegraphed(ScorchingRaySpell.COLOR,
                (caster, target, x, y, z) -> ScorchingRaySpell.cast(SCORCHING_RAY.get(), caster, target)));
        RedMage.spellCaster.add(2, CastSpellGoal.telegraphed(FireballSpell.COLOR,
                (caster, target, x, y, z) -> FireballSpell.cast(FIREBALL.get(), caster, target)));
        RedMage.spellCaster.add(1, CastSpellGoal.telegraphed(FirewallColumnSpell.COLOR,
                (caster, target, x, y, z) -> FirewallColumnSpell.cast(FIREWALL_COLUMN.get(), caster, target)));

        BlackMage.summonMobs = new WeightedCollection<>();
        BlackMage.summonMobs.add(1.0D, SMOKE_MEPHIT.get());
        BlackMage.spellCaster = BlackMage.createSpells(HARM.get(), DARK_STAR.get(), ENERVATION.get(), FINGER_OF_DEATH.get());

        Beholder.spellCaster = Beholder.createSpells(PARALYSIS.get(), ENERVATION.get(), DISINTEGRATE.get(), DISARM.get());
        DeathTyrant.spells = DeathTyrant.createSpells(HARM.get(), PARALYSIS.get(), FINGER_OF_DEATH.get());
        Gazer.spellCaster = Gazer.createSpells(RAY_OF_FROST.get(), PARALYSIS.get());
        Spectator.spells = Spectator.createSpells(HARM.get(), PARALYSIS.get());
        Shadowlord.spells = Shadowlord.createSpells(ENERVATION.get(), HARM.get());
        Shadowlord.shedMob = SHADOW.get();
        MummyLord.spells = MummyLord.createSpells(GRASPING_WRAP.get(), HARM.get());
        MummyLord.servantType = MUMMY.get();
        Lich.spells = Lich.createSpells(RAY_OF_FROST.get(), DISINTEGRATE.get(), PARALYSIS.get(), DARK_STAR.get(), FINGER_OF_DEATH.get());
        Lich.summonMobs = new WeightedCollection<>();
        Lich.summonMobs.add(3.0D, EntityType.SKELETON);
        Lich.summonMobs.add(2.0D, EntityType.ZOMBIE);
        Lich.phylacteryType = PHYLACTERY.get();
        Daemon.fireballLauncher = Daemon.createFireball(FIREBALL.get());
        Daemon.fireSpoutLauncher = (daemon, x, y, z, x2, y2, z2) -> {
            FireSpoutSpell spout = new FireSpoutSpell(FIRE_SPOUT.get(), daemon.level());
            spout.init(daemon, x, y, z, x2 - x, y2 - y, z2 - z);
            daemon.level().addFreshEntity(spout);
        };
        Bodak.spellCaster = GMMHurtingProjectile.launcher(WITHERING_GAZE.get(), -1);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(DIRE_WOLF.get(), DireWolf.createAttributes().build());
        event.put(HELLHOUND.get(), Hellhound.createAttributes().build());
        event.put(WINTER_WOLF.get(), WinterWolf.createAttributes().build());
        event.put(GIANT_CENTIPEDE.get(), GiantCentipede.createAttributes().build());
        event.put(GIANT_COCKROACH.get(), GiantCockroach.createAttributes().build());
        event.put(GIANT_BEETLE.get(), GiantBeetle.createAttributes().build());
        event.put(FIRE_BEETLE.get(), FireBeetle.createAttributes().build());
        event.put(BOMBARDIER_BEETLE.get(), BombardierBeetle.createAttributes().build());
        event.put(STIRGE.get(), Stirge.createAttributes().build());
        event.put(CARRION_CRAWLER.get(), CarrionCrawler.createAttributes().build());
        event.put(BROWN_MAGE.get(), BrownMage.createAttributes().build());
        event.put(MUD_MEPHIT.get(), MudMephit.createAttributes().build());
        event.put(RED_MAGE.get(), RedMage.createAttributes().build());
        event.put(BLACK_MAGE.get(), BlackMage.createAttributes().build());
        event.put(MAGMA_MEPHIT.get(), MagmaMephit.createAttributes().build());
        event.put(SMOKE_MEPHIT.get(), SmokeMephit.createAttributes().build());
        event.put(KOBOLD.get(), Kobold.createAttributes().build());
        event.put(SHADOW.get(), Shadow.createAttributes().build());
        event.put(HEADLESS.get(), Headless.createAttributes().build());
        event.put(FLAMESKULL.get(), Flameskull.createAttributes().build());
        event.put(WEB_SPIDER.get(), WebSpider.createAttributes().build());
        event.put(CRYPT_SPIDER.get(), CryptSpider.createAttributes().build());
        event.put(CRYPT_SPIDERLING.get(), CryptSpiderling.createAttributes().build());
        event.put(COCOON.get(), Cocoon.createAttributes().build());
        event.put(MUMMY.get(), Mummy.createAttributes().build());
        event.put(MUMMY_TWO.get(), Mummy.createAttributes().build());
        event.put(MUMMY_LORD.get(), MummyLord.createAttributes().build());
        event.put(LICH.get(), Lich.createAttributes().build());
        event.put(PHYLACTERY.get(), Phylactery.createAttributes().build());
        event.put(BANSHEE.get(), Banshee.createAttributes().build());
        event.put(FLESH_GOLEM.get(), FleshGolem.createAttributes().build());
        event.put(BODAK.get(), Bodak.createAttributes().build());
        event.put(BEHOLDER.get(), Beholder.prepareAttributes().build());
        event.put(DEATH_TYRANT.get(), DeathTyrant.prepareAttributes().build());
        event.put(GAZER.get(), Gazer.prepareAttributes().build());
        event.put(SPECTATOR.get(), Spectator.prepareAttributes().build());
        event.put(SHADOWLORD.get(), Shadowlord.createAttributes().build());
        event.put(DAEMON.get(), Daemon.createAttributes().build());
        event.put(ORC.get(), Orc.createAttributes().build());
        event.put(BLINK_DOG.get(), BlinkDog.createAttributes().build());
    }

    /** Companions are placed by these rules; without them a pack mate could spawn inside a wall. */
    private static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        placeOnGround(event, DIRE_WOLF.get());
        placeOnGround(event, HELLHOUND.get());
        placeOnGround(event, WINTER_WOLF.get());
        placeOnGround(event, GIANT_CENTIPEDE.get());
        placeOnGround(event, GIANT_COCKROACH.get());
        placeOnGround(event, GIANT_BEETLE.get());
        placeOnGround(event, FIRE_BEETLE.get());
        placeOnGround(event, BOMBARDIER_BEETLE.get());
        placeOnGround(event, STIRGE.get());
        placeOnGround(event, CARRION_CRAWLER.get());
        placeOnGround(event, BROWN_MAGE.get());
        placeOnGround(event, MUD_MEPHIT.get());
        placeOnGround(event, RED_MAGE.get());
        placeOnGround(event, BLACK_MAGE.get());
        placeOnGround(event, MAGMA_MEPHIT.get());
        placeOnGround(event, SMOKE_MEPHIT.get());
        placeOnGround(event, KOBOLD.get());
        placeOnGround(event, SHADOW.get());
        placeOnGround(event, HEADLESS.get());
        placeOnGround(event, FLAMESKULL.get());
        placeOnGround(event, WEB_SPIDER.get());
        placeOnGround(event, CRYPT_SPIDER.get());
        placeOnGround(event, CRYPT_SPIDERLING.get());
        placeOnGround(event, COCOON.get());
        placeOnGround(event, MUMMY.get());
        placeOnGround(event, MUMMY_LORD.get());
        placeOnGround(event, LICH.get());
        placeOnGround(event, PHYLACTERY.get());
        placeOnGround(event, BANSHEE.get());
        placeOnGround(event, FLESH_GOLEM.get());
        placeOnGround(event, BODAK.get());
        placeOnGround(event, ORC.get());
        event.register(BLINK_DOG.get(), SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Animal::checkAnimalSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static <T extends Monster> void placeOnGround(SpawnPlacementRegisterEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules, SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            EGGS.forEach(event::accept);
        }
    }

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> pack = Commands.literal("pack");
        for (RegistryObject<? extends EntityType<? extends Mob>> type : List.of(DIRE_WOLF, HELLHOUND, WINTER_WOLF, GIANT_COCKROACH, STIRGE, KOBOLD)) {
            pack.then(Commands.literal(type.getId().getPath()).executes(context -> {
                CommandSourceStack source = context.getSource();
                Mob leader = spawnNaturally(source.getLevel(), type.get(), source.getPosition());
                source.sendSuccess(() -> Component.literal("Spawned a pack led by ").append(leader.getDisplayName()), false);
                return Command.SINGLE_SUCCESS;
            }));
        }
        event.getDispatcher().register(Commands.literal(MOD_ID).requires(source -> source.hasPermission(2)).then(pack));
    }

    /** Spawn {@code type} the way the world would, so it brings its companions. */
    static Mob spawnNaturally(ServerLevel level, EntityType<? extends Mob> type, Vec3 pos) {
        Mob mob = type.create(level);
        mob.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        ForgeEventFactory.onFinalizeSpawn(mob, level, level.getCurrentDifficultyAt(BlockPos.containing(pos)),
                MobSpawnType.NATURAL, null, null);
        level.addFreshEntityWithPassengers(mob);
        return mob;
    }
}
