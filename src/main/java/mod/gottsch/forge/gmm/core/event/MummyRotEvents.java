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
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Takes away the healing that {@link GMMMobEffects#MUMMY_ROT} denies its victim.
 *
 * @author Mark Gottschling on 12/29/2026
 */
@Mod.EventBusSubscriber(modid = GMM.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class MummyRotEvents {

    @SubscribeEvent
    public static void onHeal(LivingHealEvent event) {
        float share = GMMMobEffects.healingLeft(event.getEntity());
        if (share <= 0.0F) {
            event.setCanceled(true);
        } else if (share < 1.0F) {
            event.setAmount(event.getAmount() * share);
        }
    }
}
