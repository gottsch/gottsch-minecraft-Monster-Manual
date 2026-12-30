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
package mod.gottsch.forge.gmm.core.potion;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.crafting.PartialNBTIngredient;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

/**
 * GMM's potions. A potion is no new item: vanilla's bottles, splash and lingering potions and tipped
 * arrows carry it, so registering it here gives every consumer the same one. Loot is the consumer's
 * to add, with {@code minecraft:set_potion} and the id {@code gmm:death_ward}.
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class GMMPotions {
    public static final DeferredRegister<Potion> POTIONS = DeferredRegister.create(ForgeRegistries.POTIONS, GMM.MOD_ID);

    private static final int DEATH_WARD_TICKS = 8 * 60 * 20;

    /** Awkward potion and a golden apple. See {@link GMMMobEffects#DEATH_WARD}. */
    public static final RegistryObject<Potion> DEATH_WARD = POTIONS.register("death_ward",
            () -> new Potion("gmm.death_ward", new MobEffectInstance(GMMMobEffects.DEATH_WARD.get(), DEATH_WARD_TICKS)));

    /** Called from the GMM constructor. */
    public static void register(IEventBus modEventBus) {
        POTIONS.register(modEventBus);
        modEventBus.addListener(GMMPotions::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (Item bottle : List.of(Items.POTION, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
                addMix(bottle, Potions.AWKWARD, Items.GOLDEN_APPLE, DEATH_WARD.get());
            }
        });
    }

    /** Vanilla's own {@code addMix} is private. Turning a finished potion into a splash one needs no recipe. */
    private static void addMix(Item bottle, Potion from, Item ingredient, Potion to) {
        CompoundTag tag = PotionUtils.setPotion(new ItemStack(bottle), from).getOrCreateTag();
        BrewingRecipeRegistry.addRecipe(PartialNBTIngredient.of(bottle, tag), Ingredient.of(ingredient),
                PotionUtils.setPotion(new ItemStack(bottle), to));
    }
}
