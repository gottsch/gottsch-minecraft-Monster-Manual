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
package mod.gottsch.forge.gmm.core.event;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.effect.SkullfireEffect;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * What {@link SkullfireEffect} cannot do itself: be put out as fire is, by water, rain, powder snow or a splash
 * water bottle, and be seen by others. A client is only ever told of its own player's effects, but it accepts
 * vanilla's packets for any living entity, so these go to everyone who can see one burn.
 *
 * @author Mark Gottschling on 12/28/2026
 */
@Mod.EventBusSubscriber(modid = GMM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class SkullfireEvents {

    @SubscribeEvent
    public static void onTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!entity.level().isClientSide && entity.hasEffect(GMMMobEffects.SKULLFIRE.get())
                && (entity.isInWaterRainOrBubble() || entity.isInPowderSnow)) {
            extinguish(entity);
        }
    }

    /** Within the reach a splash water bottle puts out ordinary fire. */
    @SubscribeEvent
    public static void onPotionBreaks(ProjectileImpactEvent event) {
        if (event.getProjectile() instanceof ThrownPotion potion && !potion.level().isClientSide
                && PotionUtils.getPotion(potion.getItem()) == Potions.WATER) {
            for (LivingEntity entity : potion.level().getEntitiesOfClass(LivingEntity.class, potion.getBoundingBox().inflate(4.0D, 2.0D, 4.0D),
                    entity -> entity.hasEffect(GMMMobEffects.SKULLFIRE.get()) && entity.distanceToSqr(potion) < 16.0D)) {
                extinguish(entity);
            }
        }
    }

    private static void extinguish(LivingEntity entity) {
        if (entity.removeEffect(GMMMobEffects.SKULLFIRE.get())) {
            entity.playSound(SoundEvents.GENERIC_EXTINGUISH_FIRE, 0.7F, 1.6F);
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        MobEffectInstance effect = event.getEffectInstance();
        MobEffectInstance old = event.getOldEffectInstance();
        // a shorter burn does not replace a longer one
        if (isSkullfire(effect) && (old == null || old.getDuration() <= effect.getDuration())) {
            broadcast(event.getEntity(), new ClientboundUpdateMobEffectPacket(event.getEntity().getId(), effect));
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (isSkullfire(event.getEffectInstance())) {
            broadcastRemoval(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (isSkullfire(event.getEffectInstance())) {
            broadcastRemoval(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof LivingEntity entity && event.getEntity() instanceof ServerPlayer player) {
            MobEffectInstance effect = entity.getEffect(GMMMobEffects.SKULLFIRE.get());
            if (effect != null) {
                player.connection.send(new ClientboundUpdateMobEffectPacket(entity.getId(), effect));
            }
        }
    }

    private static boolean isSkullfire(MobEffectInstance effect) {
        return effect != null && effect.getEffect() == GMMMobEffects.SKULLFIRE.get();
    }

    private static void broadcastRemoval(LivingEntity entity) {
        broadcast(entity, new ClientboundRemoveMobEffectPacket(entity.getId(), GMMMobEffects.SKULLFIRE.get()));
    }

    /** To everyone who can see it; vanilla tells the burning player itself. */
    private static void broadcast(LivingEntity entity, Packet<?> packet) {
        if (entity.level() instanceof ServerLevel level) {
            level.getChunkSource().broadcast(entity, packet);
        }
    }
}
