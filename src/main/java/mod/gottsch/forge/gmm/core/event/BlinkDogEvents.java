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
import mod.gottsch.forge.gmm.core.entity.animal.BlinkDog;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

/**
 * Lets a wild {@link BlinkDog} notice a player killing a monster nearby.
 *
 * @author Mark Gottschling on 12/26/2026
 */
@Mod.EventBusSubscriber(modid = GMM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class BlinkDogEvents {
    /** Widest search; each dog's own {@code friendshipRange} decides within it. */
    private static final double SEARCH_RANGE = 32.0D;

    /** Last, so a death another mod cancels is never counted. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide || !(victim instanceof Enemy)
                || !(event.getSource().getEntity() instanceof Player player) || player instanceof FakePlayer) {
            return;
        }
        victim.level().getEntitiesOfClass(BlinkDog.class, victim.getBoundingBox().inflate(SEARCH_RANGE),
                        dog -> dog.canBefriend(player) && dog.distanceTo(victim) <= dog.getFriendshipRange()).stream()
                .min(Comparator.comparingDouble(dog -> dog.distanceToSqr(victim)))
                .ifPresent(dog -> dog.onPlayerKill(player));
    }
}
